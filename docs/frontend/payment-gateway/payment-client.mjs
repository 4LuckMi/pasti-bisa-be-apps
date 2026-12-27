const uuidPattern = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const snapOrigins = new Set(["https://app.sandbox.midtrans.com", "https://app.midtrans.com"]);

function requireUuid(value, field) {
  if (typeof value !== "string" || !uuidPattern.test(value)) throw new TypeError(field + " harus berupa UUID");
}

export class PaymentApiError extends Error {
  constructor(status, body) {
    super(body?.message ?? "Request pembayaran gagal");
    this.name = "PaymentApiError";
    this.status = status;
    this.code = body?.code;
    this.requestId = body?.requestId;
    this.fieldErrors = body?.fieldErrors;
  }
}

export function createPaymentClient({ accountId, apiBase = "/api/v1" }) {
  if (!accountId) throw new Error("ID akun siswa diperlukan");
  const base = apiBase.replace(/\/+$/, "");
  const storageKey = "pastisiap:payment:" + base + ":" + accountId;

  async function request(path, options) {
    const response = await fetch(base + path, { ...options, credentials: "include" });
    const body = await response.json().catch(() => null);
    if (!response.ok) throw new PaymentApiError(response.status, body);
    if (!body) throw new Error("Respons API pembayaran tidak valid");
    return body;
  }

  function currentCheckout() {
    return JSON.parse(sessionStorage.getItem(storageKey) ?? "null");
  }

  function clearCheckout() {
    if (inFlight) throw new Error("Tunggu request checkout selesai");
    sessionStorage.removeItem(storageKey);
  }

  let inFlight;

  function checkout(planId) {
    requireUuid(planId, "planId");
    const stored = currentCheckout();
    if (stored && stored.planId !== planId) {
      throw new Error("Selesaikan atau tutup pembelian sebelumnya sebelum memilih paket lain");
    }
    if (inFlight) return inFlight;

    const purchase = stored ?? { planId, key: crypto.randomUUID(), orderId: null };
    sessionStorage.setItem(storageKey, JSON.stringify(purchase));

    inFlight = (async () => {
      const csrf = await request("/csrf");
      const order = await request("/checkout-sessions", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
          "Idempotency-Key": purchase.key,
        },
        body: JSON.stringify({ planId }),
      });
      requireUuid(order.id, "order.id");
      sessionStorage.setItem(storageKey, JSON.stringify({ ...purchase, orderId: order.id }));
      return order;
    })().finally(() => { inFlight = undefined; });

    return inFlight;
  }

  function listPlans({ offset = 0, limit = 20 } = {}) {
    if (!Number.isInteger(offset) || offset < 0) throw new RangeError("offset harus bilangan bulat minimal 0");
    if (!Number.isInteger(limit) || limit < 1 || limit > 100) throw new RangeError("limit harus bilangan bulat 1 sampai 100");
    return request("/plans?" + new URLSearchParams({ offset, limit }));
  }

  function getCheckout(orderId) {
    requireUuid(orderId, "orderId");
    return request("/checkout-sessions/" + encodeURIComponent(orderId));
  }

  function getPayment(orderId, { signal } = {}) {
    requireUuid(orderId, "orderId");
    return request("/payments/" + encodeURIComponent(orderId), { signal });
  }

  function getMembership({ signal } = {}) {
    return request("/users/current/membership", { signal });
  }

  async function pollPayment(orderId, { signal, onStatus, maxChecks = 12, intervalMs = 5000 } = {}) {
    if (!Number.isInteger(maxChecks) || maxChecks < 1) throw new RangeError("maxChecks harus bilangan bulat positif");
    for (let attempt = 0; attempt < maxChecks; attempt += 1) {
      signal?.throwIfAborted();
      const payment = await getPayment(orderId, { signal });
      signal?.throwIfAborted();
      onStatus?.(payment);
      if (payment.status !== "PENDING" || attempt + 1 === maxChecks) return payment;
      await new Promise((resolve) => setTimeout(resolve, intervalMs));
    }
  }

  return { listPlans, checkout, currentCheckout, clearCheckout, getCheckout, getPayment, getMembership, pollPayment };
}

export function canOpenSnap(order) {
  if (order.status !== "PENDING" || !order.redirectUrl || !(Date.parse(order.expiresAt) > Date.now())) return false;
  try {
    const url = new URL(order.redirectUrl);
    return snapOrigins.has(url.origin) && !url.username && !url.password;
  } catch {
    return false;
  }
}
