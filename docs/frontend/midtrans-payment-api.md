# Integrasi pembayaran Midtrans untuk frontend

Frontend memakai REST API PastiSiap untuk membuat order dan memeriksa pembayarannya. Siswa memilih metode pembayaran di halaman Midtrans Snap. Backend mengaktifkan Premium setelah pembayaran terverifikasi.

## Base URL dan sesi

Contoh lokal memakai `http://localhost:8080/api/v1`. Contoh JavaScript memakai `/api/v1` pada origin yang sama. Jika frontend berjalan pada port development terpisah, proxy-kan `/api/v1` dari dev server ke backend. Untuk deployment, sesuaikan URL publik dengan reverse proxy yang melayani frontend dan API.

Siswa login sebagai `CUSTOMER` melalui alur autentikasi PastiSiap. Sertakan cookie sesi pada setiap request dengan `credentials: "include"`. Ambil token dari `GET /api/v1/csrf` setelah login dan gunakan `headerName` dari respons sebagai nama header saat membuat checkout. Untuk login email/password, ambil token sebelum memanggil `POST /api/v1/auth/login`, lalu ambil token lagi setelah login.

| Method dan path | Kapan dipakai |
| --- | --- |
| `GET /api/v1/plans?offset=0&limit=20` | Ambil paket aktif. Gunakan `items[].id` sebagai `planId`. Respons paginasi memuat `items`, `total`, `offset`, dan `limit`. |
| `GET /api/v1/csrf` | Ambil `headerName` dan `token` untuk request checkout. |
| `POST /api/v1/checkout-sessions` | Buat atau ulangi checkout untuk pembelian yang sama. |
| `GET /api/v1/checkout-sessions/{id}` | Baca detail order, `redirectUrl`, dan `expiresAt` saat siswa ingin melanjutkan checkout. |
| `GET /api/v1/payments/{id}` | Baca status pembayaran setelah kembali dari Snap atau saat siswa membuka ulang halaman status. |
| `GET /api/v1/users/current/membership` | Segarkan informasi Premium dan masa aktifnya setelah pembayaran terkonfirmasi. |

## Membuat checkout

Setiap pembelian baru mendapat satu `Idempotency-Key`. Simpan key sebelum mengirim request agar bisa dipakai lagi sesudah gangguan jaringan, klik berulang, atau reload. Gunakan key yang sama hanya untuk paket dan percobaan pembelian yang sama. UUID dari `crypto.randomUUID()` sesuai dengan format API. Nonaktifkan tombol Bayar selama request berlangsung. Jika request gagal, hubungkan tombol Coba lagi ke checkout dengan key yang tersimpan.

```http
POST /api/v1/checkout-sessions HTTP/1.1
Content-Type: application/json
X-CSRF-TOKEN: <token dari GET /api/v1/csrf>
Idempotency-Key: 8576614e-bcff-44d4-8c12-11108aac0af2

{"planId":"ac78d457-1217-4dd7-87b7-ea15979311ed"}
```

Contoh respons `201 Created`.

```json
{
  "id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "status": "PENDING",
  "planId": "ac78d457-1217-4dd7-87b7-ea15979311ed",
  "planCode": "PREMIUM-1M",
  "amountMinor": 50000,
  "currency": "IDR",
  "provider": "MIDTRANS",
  "providerReference": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "snapToken": "contoh-token",
  "redirectUrl": "https://app.sandbox.midtrans.com/snap/v3/redirection/contoh-token",
  "expiresAt": "2026-12-11T04:00:00Z",
  "createdAt": "2026-12-10T04:00:00Z"
}
```

- Backend mengambil harga dari katalog. Untuk `IDR`, tampilkan `amountMinor: 50000` sebagai Rp50.000.
- Simpan `id` dari respons sebelum membuka `redirectUrl`. ID tersebut digunakan untuk kedua endpoint GET per order.
- Buka `redirectUrl` jika status masih `PENDING`, URL tersedia, dan `expiresAt` masih di masa depan. Jika salah satu syarat tidak terpenuhi, tampilkan halaman status order.
- Respons replay juga memakai HTTP `201` dan bisa mengembalikan status order terbaru, termasuk `PAID`.

## Halaman kembali dan status pembayaran

Daftarkan route halaman status pembayaran frontend sebagai URL kembali di konfigurasi Snap. Pada route tersebut, baca ID order yang disimpan sebelum redirect, lalu panggil `GET /api/v1/payments/{id}`. Jika sesi login berakhir, arahkan siswa untuk login ulang dan lanjutkan dengan ID order yang sama. Jika ID belum tersedia pada tab tersebut, UI dapat menggunakan ID dari route order yang sebelumnya disimpan oleh aplikasi.

Contoh respons `200 OK` dari `GET /api/v1/payments/4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39`.

```json
{
  "id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "status": "PAID",
  "provider": "MIDTRANS",
  "providerReference": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "amountMinor": 50000,
  "currency": "IDR",
  "updatedAt": "2026-12-10T04:04:23Z"
}
```

| Status order | Perilaku frontend |
| --- | --- |
| `PENDING` | Tampilkan **Menunggu konfirmasi pembayaran**. Polling dapat dilakukan saat halaman aktif, misalnya setiap 5 detik selama satu menit, lalu tampilkan tombol **Cek status**. |
| `PAID` | Tampilkan **Pembayaran berhasil**. Panggil `GET /api/v1/users/current/membership` dan gunakan `tier`, `startsAt`, dan `endsAt` untuk tampilan Premium. |
| `FAILED`, `CANCELLED`, `EXPIRED` | Tampilkan status dan sediakan aksi pembelian baru dengan key baru. |

Gunakan endpoint status backend sebagai sumber status order. Selesaikan polling ketika hasilnya mencapai status akhir atau siswa meninggalkan halaman. Webhook `POST /api/v1/payments/webhooks/midtrans` menerima notifikasi langsung dari Midtrans.

## Contoh JavaScript

Contoh ini memakai `sessionStorage` untuk satu percobaan pembelian per tab. Panggil `retryCheckout` untuk percobaan yang sama, dan `startPurchase` ketika pengguna secara eksplisit memulai pembelian baru. Sambungkan `readPayment` ke halaman status yang sebenarnya.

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

async function startPurchase(planId) {
  sessionStorage.setItem(purchaseStorageKey, JSON.stringify({
    planId,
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
    body: JSON.stringify({ planId: purchase.planId })
  });

  sessionStorage.setItem(purchaseStorageKey, JSON.stringify({ ...purchase, orderId: order.id }));
  if (order.status === "PENDING" && order.redirectUrl && Date.parse(order.expiresAt) > Date.now()) {
    window.location.assign(order.redirectUrl);
  }
  return order;
}

async function readPayment() {
  const purchase = JSON.parse(sessionStorage.getItem(purchaseStorageKey) ?? "null");
  if (!purchase?.orderId) return null;
  const payment = await api("/payments/" + encodeURIComponent(purchase.orderId));
  const membership = payment.status === "PAID" ? await api("/users/current/membership") : null;
  return { payment, membership };
}
```

## Penanganan error

Respons error API memuat `code` dan `message`. Simpan `requestId` saat melaporkan masalah.

| HTTP dan kode | Tindakan frontend |
| --- | --- |
| `400 IDEMPOTENCY_KEY_REQUIRED` | Periksa header `Idempotency-Key`. Gunakan 8–128 karakter yang diizinkan atau UUID. |
| `401 AUTHENTICATION_REQUIRED` | Minta siswa login lagi, lalu lanjutkan dengan konteks pembelian yang tersimpan. |
| `403 CSRF_INVALID` | Ambil CSRF token baru dalam sesi yang sama dan ulangi dengan key checkout yang sama. |
| `403 ACCESS_DENIED` | Tampilkan bahwa akun tidak memiliki izin untuk checkout. |
| `404 PLAN_NOT_FOUND` | Segarkan daftar paket. |
| `404 ORDER_NOT_FOUND` | Tampilkan bahwa order tidak tersedia untuk akun yang sedang login. |
| `409 CHECKOUT_IN_PROGRESS` | Biarkan percobaan selesai dan ulangi dengan key yang sama. Klaim checkout berlaku 30 detik. |
| `409 IDEMPOTENCY_CONFLICT` | Pastikan paket sesuai dengan pembelian yang tersimpan. Buat key baru jika siswa benar-benar memulai pembelian lain. |
| `422 PLAN_NOT_PAYABLE` | Paket harus memiliki harga IDR positif. Segarkan daftar paket dan tampilkan pesan. |
| `502 PAYMENT_PROVIDER_ERROR` atau gangguan jaringan | Tampilkan opsi coba lagi dan pertahankan key yang sama. |
| `503 PAYMENT_PROVIDER_NOT_CONFIGURED` | Tampilkan bahwa pembayaran belum tersedia pada environment tersebut. |

Lihat pengaturan Sandbox, Production, dan webhook di [alur pembayaran backend](../backend/midtrans-payment-flow.md).
