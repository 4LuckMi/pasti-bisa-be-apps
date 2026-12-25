# Checklist backend Midtrans Core API Phase 2

Status: **IMPLEMENTED LOCALLY - PENDING SANDBOX E2E AND PRODUCTION ROLLOUT**

Implementasi ini mengikuti kontrak pada `payment-core-api-phase-2-plan.md` milik frontend dan mempertahankan
Snap sebagai fallback. Frontend tetap mengirim `planId` serta `paymentMethod`; backend menentukan dan menyimpan
`paymentFlow` sehingga replay order tidak berubah ketika konfigurasi rollout berubah.

## Implementasi selesai

- [x] Menambahkan `PaymentFlow`: `SNAP_REDIRECT` dan `CORE_API`.
- [x] Menambahkan capability `paymentFlow` pada `GET /api/v1/payment-methods`.
- [x] Menyimpan flow aktual pada `purchase_order` melalui migration V32.
- [x] Menyimpan presentation allowlisted pada tabel `payment_presentation`, bukan payload provider mentah.
- [x] Menambahkan presentation `QR_CODE`, `VIRTUAL_ACCOUNT`, `BILL_PAYMENT`, dan `E_WALLET`.
- [x] Memulihkan flow dan presentation yang sama melalui `GET /api/v1/checkout-sessions/{id}`.
- [x] Mempertahankan kartu pada Snap dan menyediakan rollback Core API melalui feature flag.
- [x] Membuat adapter terpisah untuk Snap, QRIS, VA, Mandiri Bill, dan e-wallet.
- [x] Memulihkan charge yang respons pertamanya terputus melalui Get Transaction Status dengan order ID stabil.
- [x] Memvalidasi order ID, nominal, currency, transaction ID, dan bentuk presentation dari respons Midtrans.
- [x] Memvalidasi action URL berdasarkan scheme dan host allowlist.
- [x] Menambahkan proxy QR terautentikasi dengan ownership check dan batas ukuran satu MiB.
- [x] Mempertahankan signature webhook, status verification, rekonsiliasi, dan aktivasi Premium idempoten.
- [x] Menambahkan integration test Core API dan regresi Snap pada verifikasi Java 25.

## Kontrak runtime

Endpoint checkout tetap:

```http
POST /api/v1/checkout-sessions
```

Respons selalu memuat `paymentFlow`:

- `SNAP_REDIRECT`: `redirectUrl` tersedia dan `presentation` bernilai `null`.
- `CORE_API`: `redirectUrl` bernilai `null` dan `presentation` memuat instruksi terstruktur.

QRIS menggunakan URL backend berikut agar URL provider tidak diekspos sebagai image source:

```http
GET /api/v1/checkout-sessions/{orderId}/qr
GET /api/v1/checkout-sessions/{orderId}/qr?download=true
```

Kedua endpoint membutuhkan sesi `CUSTOMER`, hanya dapat membaca order milik akun tersebut, dan hanya tersedia
saat order QRIS masih `PENDING` serta belum melewati expiry.

## Konfigurasi

```dotenv
PAYMENT_METHOD_SELECTION_ENABLED=true
MIDTRANS_ALLOWED_PAYMENT_METHODS=QRIS,BCA_VA,BNI_VA,BRI_VA,MANDIRI_BILL,GOPAY,SHOPEEPAY,CREDIT_CARD

PAYMENT_CORE_API_ENABLED=true
MIDTRANS_CORE_PAYMENT_METHODS=QRIS
MIDTRANS_ACTION_ALLOWED_HOSTS=api.sandbox.midtrans.com,simulator.sandbox.midtrans.com,app.sandbox.midtrans.com
```

- `PAYMENT_CORE_API_ENABLED=false` mengembalikan seluruh metode ke Snap tanpa migration rollback.
- `MIDTRANS_CORE_PAYMENT_METHODS` mengatur rollout per metode. `CREDIT_CARD` sengaja ditolak saat startup jika
  dimasukkan ke daftar Core API.
- `MIDTRANS_ACTION_ALLOWED_HOSTS` harus mengikuti host action yang benar-benar dikembalikan merchant/environment.
  Jangan memakai wildcard.
- API dan worker harus memakai konfigurasi merchant, server key, dan environment yang sama.

## Verifikasi otomatis

Integration test mencakup:

- [x] Migration V1 sampai V32 pada PostgreSQL 17.
- [x] Payload Core API untuk QRIS, BCA/BNI/BRI VA, Mandiri Bill, GoPay, dan ShopeePay.
- [x] Persistence serta recovery presentation setelah reload.
- [x] Core charge recovery ketika respons provider terputus.
- [x] QR proxy, download header, dan penolakan akses akun lain.
- [x] Capability flow serta fallback kartu ke Snap.
- [x] Idempotency, concurrent retry, webhook, nominal/fraud verification, dan aktivasi Premium.
- [x] Hasil suite Midtrans: `6` test, `0` failure, `0` error.

## Masih diperlukan sebelum staging/production

- [ ] Konfirmasi kanal yang aktif pada merchant Sandbox.
- [ ] Jalankan E2E Sandbox per metode yang dimasukkan ke `MIDTRANS_CORE_PAYMENT_METHODS`.
- [ ] Catat host action aktual dan persempit `MIDTRANS_ACTION_ALLOWED_HOSTS`.
- [ ] Verifikasi webhook HTTPS publik dan route frontend `/pembayaran/status?order={id}`.
- [ ] Mulai rollout dari QRIS, lalu VA, Mandiri Bill, GoPay, dan ShopeePay satu per satu.
- [ ] Tetapkan kebijakan retensi presentation setelah status final sebelum production.
- [ ] Tambahkan dashboard/alert untuk charge error, pending duration, webhook delay, dan activation failure.

## Rollback

Set `PAYMENT_CORE_API_ENABLED=false` lalu redeploy API dan worker. Order Core API yang sudah dibuat tetap memakai
flow serta presentation yang tersimpan; hanya order baru yang kembali ke Snap. Jangan menghapus migration V32
atau tabel presentation ketika rollback.
