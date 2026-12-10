# Kontrak API payment gateway

Gunakan base path `/api/v1` melalui origin frontend atau reverse proxy. Secara lokal port backend default adalah `8080`. Request memakai sesi siswa yang sudah login. Sertakan cookie sesi dengan `credentials: "include"`. Endpoint checkout dan status order memerlukan role `CUSTOMER`. Kedua endpoint GET per order hanya bisa dibaca oleh pemiliknya.

## Endpoint frontend

| Method dan path | Hasil |
| --- | --- |
| `GET /api/v1/plans?offset=0&limit=20` | `200`. Katalog paket aktif. Ambil UUID dari `items[].id` untuk checkout. |
| `GET /api/v1/csrf` | `200`. Ambil `headerName` dan `token` setelah login. |
| `POST /api/v1/checkout-sessions` | `201`. Membuat checkout atau mengembalikan checkout yang sudah ada untuk key yang sama. |
| `GET /api/v1/checkout-sessions/{id}` | `200`. Detail checkout. Bentuk respons sama dengan POST. |
| `GET /api/v1/payments/{id}` | `200`. Status pembayaran dari backend. `id` berasal dari respons checkout. |
| `GET /api/v1/users/current/membership` | `200`. Membership akun yang sedang login. Panggil kembali setelah order `PAID`. |

Katalog mengembalikan `{ items, total, offset, limit }`. Setiap paket memiliki `id`, `code`, `familyCode`, `revision`, `name`, `months`, `amountMinor`, `currency`, dan `benefits`. Untuk harga `IDR`, nilai `50000` ditampilkan sebagai Rp50.000. Checkout memakai harga dari katalog backend.

## Validasi yang dipakai frontend

| Bagian | Validasi sebelum request atau navigasi |
| --- | --- |
| Sesi | Lakukan checkout dalam sesi siswa yang aktif. Ambil CSRF dengan cookie yang sama dan pasang header dari `headerName`. Simpan state per akun dan environment agar login akun lain tidak meneruskan pembelian sebelumnya. |
| Paginasi | `offset` harus bilangan bulat minimal 0. `limit` harus bilangan bulat dari 1 sampai 100. Contoh client memakai `0` dan `20`. |
| Paket | Ambil `planId` dari `items[].id` pada katalog. Pakai UUID berbentuk `8-4-4-4-12` karakter heksadesimal. Tampilkan tombol Bayar hanya jika paket yang dipilih memakai `IDR` dan `amountMinor` berupa bilangan bulat positif. Kirim hanya `planId`, karena harga ditentukan backend. |
| Klik dan retry | Buat key sekali dan simpan bersama `planId` sebelum POST. Nonaktifkan tombol saat request berjalan. Pertahankan key saat koneksi putus, respons CSRF perlu diperbarui, atau backend masih memproses checkout. Saat siswa secara eksplisit membeli lagi, buat key baru. |
| ID order | Pakai `id` dari respons checkout untuk GET detail dan pembayaran. Jika menerima ID melalui route internal, periksa format UUID. Backend memeriksa kepemilikan order. |
| Buka Snap | Ambil `redirectUrl` dari respons checkout. Buka hanya jika status `PENDING`, `expiresAt` masih di masa depan, dan URL menggunakan HTTPS pada origin Midtrans yang diizinkan. Contoh client mengizinkan origin Sandbox dan Production resmi. [Panduan Snap](https://docs.midtrans.com/docs/snap-snap-integration-guide) |
| Halaman kembali | Gunakan ID order yang tersimpan atau ID dari route internal. Ambil status dari `GET /payments/{id}` sebelum menampilkan hasil pembayaran. Untuk status baru yang belum dikenali, tampilkan pesan umum dan sediakan cek ulang. |
| Akses Premium | Setelah `PAID`, ambil membership terbaru dari backend. Gunakan `tier` dan batas waktu dari respons membership. Tampilkan tanggal dalam zona waktu yang dipakai antarmuka, dengan parsing timestamp ISO 8601. |

`redirectUrl` dan `snapToken` dapat kosong saat URL Snap belum tersedia. Checkout HTTP `201` berarti server berhasil merespons request checkout. Pembayaran dikonfirmasi melalui endpoint status.

## Request membuat checkout

Contoh respons CSRF adalah `{"headerName":"X-CSRF-TOKEN","token":"<token sesi>"}`. Gunakan nama header dari respons pada POST berikut.

```http
POST /api/v1/checkout-sessions HTTP/1.1
Content-Type: application/json
X-CSRF-TOKEN: <token sesi dari endpoint csrf>
Idempotency-Key: 96cbdbb6-38c7-458b-a127-105a4d906cbf

{"planId":"ac78d457-1217-4dd7-87b7-ea15979311ed"}
```

Buat satu `Idempotency-Key` per pembelian baru. Backend menerima 8 sampai 128 karakter dengan pola `[A-Za-z0-9._:-]+`. UUID dari `crypto.randomUUID()` memenuhi pola tersebut. Simpan key dan `planId` sebelum request pertama agar dapat digunakan kembali saat belum menerima respons.

Contoh respons `201` dari POST atau `200` dari GET detail.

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
  "expiresAt": "2027-01-11T04:00:00Z",
  "createdAt": "2027-01-10T04:00:00Z"
}
```

Simpan `id` sebelum membuka `redirectUrl`. Jika `redirectUrl` kosong, `expiresAt` sudah lewat, atau replay mengembalikan status akhir, tampilkan halaman status order.

## Response status pembayaran

Contoh respons `GET /api/v1/payments/4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39`.

```json
{
  "id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "status": "PAID",
  "provider": "MIDTRANS",
  "providerReference": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "amountMinor": 50000,
  "currency": "IDR",
  "updatedAt": "2027-01-10T04:04:23Z"
}
```

| Status | Tampilan |
| --- | --- |
| `PENDING` | Menunggu konfirmasi. Cek ulang secara berkala selama halaman status dibuka. |
| `PAID` | Pembayaran berhasil. Ambil membership terbaru. |
| `FAILED` | Pembayaran gagal. Sediakan aksi pembelian baru. |
| `CANCELLED` | Pembayaran dibatalkan. Sediakan aksi pembelian baru. |
| `EXPIRED` | Pembayaran kedaluwarsa. Sediakan aksi pembelian baru. |

Membership mengembalikan `tier`, `startsAt`, `endsAt`, `plan`, `benefits`, `leaderboardPreviewLimit`, dan `dailyTryoutLimit`. Untuk akun `FREE`, `startsAt`, `endsAt`, dan `plan` dapat bernilai `null`. Gunakan data tersebut untuk menampilkan akses Premium. Saat halaman kembali dari Snap, gunakan status dari backend untuk menentukan hasil pembayaran. Midtrans mengirim notifikasi server-to-server ke `POST /api/v1/payments/webhooks/midtrans`. Frontend terhubung ke endpoint PastiSiap dengan cookie sesi. Server Key dan Signature Secret Key disimpan di backend.

## Error yang perlu ditangani

Respons error aplikasi memuat `code`, `message`, `fieldErrors`, dan `requestId`. Simpan `requestId` saat membuat laporan.

| HTTP dan kode | Tindakan |
| --- | --- |
| `400 VALIDATION_FAILED`, `INVALID_REQUEST`, `MALFORMED_JSON`, `IDEMPOTENCY_KEY_REQUIRED`, atau `HTTP_400` | Periksa UUID paket, format JSON, serta keberadaan dan format header checkout. |
| `401 AUTHENTICATION_REQUIRED` | Minta siswa login lagi dan lanjutkan dengan order atau key yang sama. |
| `403 CSRF_INVALID` | Ambil token CSRF baru, lalu ulangi dengan key yang sama. |
| `403 ACCESS_DENIED` | Tampilkan pesan bahwa akun tidak punya izin. |
| `404 PLAN_NOT_FOUND` | Ambil daftar paket terbaru. |
| `404 ORDER_NOT_FOUND` | Tampilkan bahwa order tidak tersedia untuk akun tersebut. |
| `409 CHECKOUT_IN_PROGRESS` | Tawarkan retry dengan key yang sama. Klaim checkout dapat bertahan 30 detik. |
| `409 IDEMPOTENCY_CONFLICT` | Pulihkan `planId` yang tersimpan untuk key tersebut. Gunakan key baru untuk pembelian lain. |
| `422 PLAN_NOT_PAYABLE` | Tampilkan bahwa paket tidak bisa dibeli. Checkout membutuhkan harga IDR positif. |
| `502 PAYMENT_PROVIDER_ERROR` atau gangguan jaringan | Tawarkan retry dengan key yang sama. |
| `503 PAYMENT_PROVIDER_NOT_CONFIGURED` | Tampilkan bahwa pembayaran belum tersedia di environment tersebut. |

[Konfigurasi Midtrans untuk backend](../../backend/midtrans-payment-flow.md)
