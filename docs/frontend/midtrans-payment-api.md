# Integrasi pembayaran Midtrans untuk frontend

Frontend selalu membuat order dan membaca status melalui REST API PastiSiap. Setelah checkout dibuat, frontend
memilih tampilan berdasarkan `paymentFlow` dari respons, bukan berdasarkan nama metode:

- `SNAP_REDIRECT`: buka `redirectUrl` Midtrans.
- `CORE_API`: arahkan ke halaman status PastiSiap dan render `presentation` dari backend.

Backend mengaktifkan Premium hanya setelah pembayaran diverifikasi melalui status Midtrans.

## Base URL dan sesi

Contoh lokal memakai `/api/v1` pada origin yang sama. Jika frontend berjalan pada port berbeda, proxy-kan path
tersebut ke backend. Siswa login sebagai `CUSTOMER`; setiap request menyertakan cookie sesi dengan
`credentials: "include"`. Ambil token dari `GET /api/v1/csrf` dan kirim header yang diberikan ketika membuat
checkout.

| Method dan path | Kapan dipakai |
|---|---|
| `GET /api/v1/plans?offset=0&limit=20` | Ambil paket aktif. |
| `GET /api/v1/csrf` | Ambil token CSRF. |
| `GET /api/v1/payment-methods` | Ambil metode aktif dan flow masing-masing. |
| `POST /api/v1/checkout-sessions` | Buat atau ulangi checkout idempoten. |
| `GET /api/v1/checkout-sessions/{id}` | Pulihkan detail checkout, flow, dan presentation. |
| `GET /api/v1/checkout-sessions/{id}/qr` | Tampilkan QR yang diproxy backend. Gunakan `?download=true` untuk unduh. |
| `GET /api/v1/payments/{id}` | Baca status pembayaran. |
| `POST /api/v1/payments/{id}/refresh` | Sinkronkan order pending dengan Midtrans ketika halaman pembayaran/Premium aktif. Memerlukan CSRF. |
| `GET /api/v1/users/current/membership` | Segarkan status Premium setelah order lunas. |

## Daftar metode pembayaran

Contoh respons `GET /api/v1/payment-methods`:

```json
{
  "selectionEnabled": true,
  "items": [
    {
      "code": "QRIS",
      "displayName": "QRIS",
      "category": "QR_CODE",
      "enabled": true,
      "paymentFlow": "CORE_API"
    },
    {
      "code": "CREDIT_CARD",
      "displayName": "Kartu kredit/debit",
      "category": "CARD",
      "enabled": true,
      "paymentFlow": "SNAP_REDIRECT"
    }
  ]
}
```

Tampilkan hanya item dengan `enabled: true`. `paymentFlow` pada endpoint ini adalah capability saat ini; flow
final tetap harus dibaca lagi dari checkout karena flow tersebut disimpan bersama order.

## Membuat checkout

Setiap pembelian baru mendapat satu `Idempotency-Key`. Simpan key sebelum request agar dapat digunakan lagi
setelah gangguan jaringan, klik berulang, atau reload. Gunakan key yang sama hanya untuk paket, metode, dan
percobaan pembelian yang sama, termasuk kode voucher. Mengganti metode, mengganti voucher, atau memulai pembelian baru membutuhkan key baru.

```http
POST /api/v1/checkout-sessions HTTP/1.1
Content-Type: application/json
X-CSRF-TOKEN: <token dari GET /api/v1/csrf>
Idempotency-Key: 8576614e-bcff-44d4-8c12-11108aac0af2

{
  "planId": "ac78d457-1217-4dd7-87b7-ea15979311ed",
  "paymentMethod": "BCA_VA"
}
```

### Voucher nominal

Tambahkan `voucherCode` pada body checkout jika siswa memilih voucher. Gunakan kode yang sama untuk retry order dengan `Idempotency-Key` yang sama. Untuk memulai checkout dengan voucher berbeda, buat key baru.

```json
{
  "planId": "ac78d457-1217-4dd7-87b7-ea15979311ed",
  "paymentMethod": "BCA_VA",
  "voucherCode": "HEMAT10K"
}
```

Respons checkout memuat `amountMinor` sebagai nominal yang dibayarkan ke Midtrans dan breakdown opsional pada `voucher`.

```json
{
  "amountMinor": 40000,
  "currency": "IDR",
  "voucher": {
    "code": "HEMAT10K",
    "originalAmountMinor": 50000,
    "discountMinor": 10000
  }
}
```

Kuota ditahan ketika order `PENDING`. Backend mencatat pemakaian pada `PAID` dan melepas kuota pada `FAILED`, `CANCELLED`, atau `EXPIRED`. Perubahan aturan voucher berlaku untuk order baru. Jika Midtrans kemudian mengonfirmasi pembayaran sah atas order yang sempat terminal, backend tetap menyelesaikan order dan mencatat pemakaiannya.

| Kode error | Arti |
| --- | --- |
| `INVALID_VOUCHER_CODE` | Format kode tidak sesuai. |
| `VOUCHER_NOT_AVAILABLE` | Kode tidak tersedia untuk paket atau waktu checkout. |
| `VOUCHER_DISCOUNT_INVALID` | Potongan harus menyisakan nominal positif. |
| `VOUCHER_QUOTA_EXHAUSTED` | Kuota total sudah terpakai atau sedang ditahan. |
| `VOUCHER_ACCOUNT_LIMIT_REACHED` | Akun sudah mencapai batas pemakaian atau reservasi. |
| `IDEMPOTENCY_CONFLICT` | Key checkout sudah dipakai untuk kombinasi paket, metode, atau voucher lain. |

[Kontrak lengkap API voucher](voucher-api.md).

### Respons Snap redirect

```json
{
  "id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "status": "PENDING",
  "planId": "ac78d457-1217-4dd7-87b7-ea15979311ed",
  "planCode": "PREMIUM-1M",
  "paymentMethod": "CREDIT_CARD",
  "paymentFlow": "SNAP_REDIRECT",
  "amountMinor": 50000,
  "currency": "IDR",
  "provider": "MIDTRANS",
  "providerReference": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "snapToken": "contoh-token",
  "redirectUrl": "https://app.sandbox.midtrans.com/snap/v3/redirection/contoh-token",
  "expiresAt": "2026-12-19T04:00:00Z",
  "presentation": null,
  "createdAt": "2026-12-18T04:00:00Z"
}
```

Simpan `id`, lalu buka `redirectUrl` hanya ketika flow bernilai `SNAP_REDIRECT`, status masih `PENDING`, URL
tersedia, dan order belum kedaluwarsa.

### Respons Core API QRIS

```json
{
  "id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "status": "PENDING",
  "planId": "ac78d457-1217-4dd7-87b7-ea15979311ed",
  "planCode": "PREMIUM-1M",
  "paymentMethod": "QRIS",
  "paymentFlow": "CORE_API",
  "amountMinor": 50000,
  "currency": "IDR",
  "provider": "MIDTRANS",
  "providerReference": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "snapToken": null,
  "redirectUrl": null,
  "expiresAt": "2026-12-19T04:00:00Z",
  "presentation": {
    "type": "QR_CODE",
    "imageUrl": "/api/v1/checkout-sessions/4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39/qr",
    "downloadUrl": "/api/v1/checkout-sessions/4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39/qr?download=true",
    "instructions": []
  },
  "createdAt": "2026-12-18T04:00:00Z"
}
```

Render `imageUrl` memakai request dengan cookie sesi. Jangan mengambil URL QR provider secara langsung. Endpoint
QR hanya tersedia bagi pemilik order ketika status masih pending dan order belum kedaluwarsa.

### Respons Core API Virtual Account

```json
{
  "paymentMethod": "BCA_VA",
  "paymentFlow": "CORE_API",
  "presentation": {
    "type": "VIRTUAL_ACCOUNT",
    "bank": "BCA",
    "accountNumber": "1234567890123456",
    "instructions": []
  }
}
```

### Respons Core API Mandiri Bill

```json
{
  "paymentMethod": "MANDIRI_BILL",
  "paymentFlow": "CORE_API",
  "presentation": {
    "type": "BILL_PAYMENT",
    "billerCode": "70012",
    "billKey": "123456789012",
    "instructions": []
  }
}
```

### Respons Core API e-wallet

```json
{
  "paymentMethod": "GOPAY",
  "paymentFlow": "CORE_API",
  "presentation": {
    "type": "E_WALLET",
    "wallet": "GOPAY",
    "deeplinkUrl": "https://simulator.sandbox.midtrans.com/gopay/partner/app/payment-pin",
    "fallbackUrl": "https://api.sandbox.midtrans.com/v2/gopay/qr-code",
    "instructions": []
  }
}
```

Utamakan `deeplinkUrl` bila tersedia. Jika tidak tersedia atau tidak dapat dibuka pada device, gunakan
`fallbackUrl`. Salah satu URL dapat bernilai `null`, tetapi backend memastikan setidaknya ada satu aksi.

Field `instructions` disediakan untuk pengembangan instruksi dinamis dan saat ini dapat berupa array kosong.

## Navigasi setelah checkout

Gunakan flow dari respons:

```js
function continueCheckout(order) {
  sessionStorage.setItem("pastisiap:payment-order-id", order.id);

  if (order.paymentFlow === "SNAP_REDIRECT" && order.redirectUrl) {
    window.location.assign(order.redirectUrl);
    return;
  }

  if (order.paymentFlow === "CORE_API" && order.presentation) {
    window.location.assign("/pembayaran/status?order=" + encodeURIComponent(order.id));
    return;
  }

  throw new Error("Data pembayaran belum lengkap");
}
```

Halaman `/pembayaran/status` membaca query `order`, memanggil `GET /api/v1/checkout-sessions/{id}` untuk
presentation, dan memanggil endpoint refresh/status untuk status terbaru. Checkout yang dibaca ulang
mengembalikan presentation yang sama dengan respons awal.

Untuk Snap, simpan order ID sebelum membuka Midtrans. `MIDTRANS_FINISH_REDIRECT_URL` mengarahkan browser ke
`/premium?payment=return`, tetapi parameter tersebut hanya marker navigasi. Halaman Premium harus mengambil order
ID dari state yang tersimpan, melakukan refresh backend, dan tidak pernah mengaktifkan Premium berdasarkan query
parameter atau hasil redirect provider.

## Status pembayaran

Contoh `GET /api/v1/payments/{id}`:

```json
{
  "id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "status": "PAID",
  "provider": "MIDTRANS",
  "providerReference": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "amountMinor": 50000,
  "currency": "IDR",
  "updatedAt": "2026-12-18T04:04:23Z",
  "accessGrant": {
    "startsAt": "2027-03-19T03:49:53Z",
    "endsAt": "2027-06-19T03:49:53Z"
  }
}
```

`accessGrant` adalah proyeksi entitlement yang dibuat oleh order tersebut dan bernilai `null` sebelum aktivasi.
Untuk renewal, gunakan tanggal ini sebagai bukti order-to-grant yang exact; jangan menyimpulkan aktivasi hanya dari
kesamaan plan ID. Order `PAID` tanpa `accessGrant` merupakan anomaly aktivasi dan harus ditampilkan sebagai akses
yang masih diperiksa, bukan sebagai alasan untuk membuat pembayaran ulang otomatis.

`POST /api/v1/payments/{id}/refresh` mengembalikan bentuk `PaymentStatus` yang sama. Gunakan endpoint ini untuk
order `PENDING` saat user kembali dari Midtrans atau membuka halaman pembayaran. Backend membatasi refresh per
order; panggilan yang masih berada dalam cooldown mengembalikan status lokal terbaru tanpa provider call baru.

| Status order | Perilaku frontend |
|---|---|
| `PENDING` | Tampilkan instruksi dan panggil refresh saat halaman aktif, maksimal sekitar tiap 5 detik dengan batas waktu UI. |
| `PAID` | Arahkan ke `/premium`, lalu segarkan `GET /api/v1/users/current/membership`. |
| `FAILED`, `CANCELLED`, `EXPIRED` | Hentikan polling dan sediakan aksi pembelian baru dengan key baru. |

Endpoint status backend adalah sumber kebenaran. Respons dari simulator atau redirect provider tidak boleh langsung
dianggap sebagai pembayaran berhasil.

Contoh helper refresh dengan CSRF:

```js
async function refreshPayment(orderId) {
  const csrf = await api("/csrf");
  return api(`/payments/${encodeURIComponent(orderId)}/refresh`, {
    method: "POST",
    headers: { [csrf.headerName]: csrf.token }
  });
}
```

Jika hasilnya `PAID`, hentikan polling, buka `/premium`, lalu refetch membership. Jika masih `PENDING`, tampilkan
status netral seperti "Pembayaran sedang diverifikasi". Jangan membuat checkout baru hanya karena webhook belum
tiba.

## Contoh JavaScript checkout

```js
const apiBase = "/api/v1";
const purchaseStorageKey = "pastisiap:premium-checkout";

async function api(path, options = {}) {
  const response = await fetch(apiBase + path, {
    ...options,
    credentials: "include"
  });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw Object.assign(new Error(body.message ?? "Request gagal"), {
      status: response.status,
      code: body.code,
      requestId: body.requestId
    });
  }
  return body;
}

async function startPurchase(planId, paymentMethod) {
  sessionStorage.setItem(purchaseStorageKey, JSON.stringify({
    planId,
    paymentMethod,
    key: crypto.randomUUID()
  }));
  return retryCheckout();
}

async function retryCheckout() {
  const purchase = JSON.parse(sessionStorage.getItem(purchaseStorageKey) ?? "null");
  if (!purchase) throw new Error("Pilih paket terlebih dahulu");

  const csrf = await api("/csrf");
  const order = await api("/checkout-sessions", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      [csrf.headerName]: csrf.token,
      "Idempotency-Key": purchase.key
    },
    body: JSON.stringify({
      planId: purchase.planId,
      paymentMethod: purchase.paymentMethod
    })
  });

  sessionStorage.setItem(purchaseStorageKey, JSON.stringify({ ...purchase, orderId: order.id }));
  continueCheckout(order);
  return order;
}
```

## Penanganan error

Respons error memuat `code`, `message`, dan `requestId`.

| HTTP dan kode | Tindakan frontend |
|---|---|
| `400 IDEMPOTENCY_KEY_REQUIRED` | Buat atau pulihkan `Idempotency-Key` yang valid. |
| `400 PAYMENT_METHOD_REQUIRED` | Minta siswa memilih metode. |
| `401 AUTHENTICATION_REQUIRED` | Login ulang dan lanjutkan konteks order tersimpan. |
| `403 CSRF_INVALID` | Ambil CSRF baru dan ulangi dengan key yang sama. |
| `403 ACCESS_DENIED` | Tampilkan bahwa akun tidak memiliki izin. |
| `404 PLAN_NOT_FOUND` | Segarkan daftar paket. |
| `404 ORDER_NOT_FOUND` | Order tidak ada atau bukan milik akun yang login. Perlakukan respons QR serupa. |
| `409 CHECKOUT_IN_PROGRESS` | Tunggu lalu ulangi menggunakan key yang sama. |
| `409 IDEMPOTENCY_CONFLICT` | Pastikan paket dan metode cocok; gunakan key baru hanya untuk pembelian baru. |
| `422 PAYMENT_METHOD_NOT_AVAILABLE` | Segarkan daftar metode. |
| `422 PLAN_NOT_PAYABLE` | Segarkan katalog paket. |
| `502 PAYMENT_PROVIDER_ERROR` | Pertahankan key dan sediakan opsi coba lagi. |
| `503 PAYMENT_PROVIDER_NOT_CONFIGURED` | Tampilkan bahwa pembayaran belum tersedia. |

Lihat konfigurasi, rollback, dan webhook di [alur pembayaran backend](../backend/midtrans-payment-flow.md).
