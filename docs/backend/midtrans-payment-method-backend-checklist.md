# Checklist backend pemilihan metode pembayaran Midtrans

Status: **IMPLEMENTED LOCALLY - PENDING STAGING E2E**

Implementasi lanjutan Core API dilacak pada
[checklist backend Midtrans Core API Phase 2](midtrans-core-api-phase-2-checklist.md).

Checklist ini melacak implementasi backend Tahap 1 dari
[rencana pemilihan metode pembayaran](../frontend/midtrans-payment-method-selection-plan.md). Frontend dikerjakan
terpisah dan bukan bagian dari perubahan ini.

## Kontrak dan domain

- [x] Menetapkan enum internal `PaymentMethod` tanpa menerima kode provider bebas dari client.
- [x] Memetakan enum internal ke `enabled_payments` Midtrans.
- [x] Menambahkan `paymentMethod` pada request dan response checkout.
- [x] Menambahkan endpoint `GET /api/v1/payment-methods` untuk availability per environment.
- [x] Mempertahankan kontrak checkout lama ketika feature flag masih mati.

## Persistence dan idempotensi

- [x] Menambahkan migration Flyway V31 untuk `purchase_order.selected_payment_method`.
- [x] Membuat kolom nullable agar order lama tetap dapat dibaca.
- [x] Menyimpan metode internal sebelum membuat transaksi Snap.
- [x] Memasukkan metode ke hash idempotensi ketika method selection aktif.
- [x] Menolak key yang sama jika dipakai dengan metode berbeda.

## Integrasi Midtrans

- [x] Mengubah port `PaymentProvider.create(...)` agar menerima metode terpilih.
- [x] Mengirim tepat satu nilai `enabled_payments` ketika feature flag aktif.
- [x] Tidak mengirim `enabled_payments` ketika feature flag mati.
- [x] Mempertahankan webhook, status API verification, nominal, fraud check, dan aktivasi Premium.
- [x] Mempertahankan recovery checkout dan rekonsiliasi order pending.

## Konfigurasi dan deployment

- [x] Menambahkan `PAYMENT_METHOD_SELECTION_ENABLED` dengan default `false`.
- [x] Menambahkan `MIDTRANS_ALLOWED_PAYMENT_METHODS` dengan default kosong pada aplikasi.
- [x] Menambahkan contoh allowlist ke `.env.example`.
- [x] Meneruskan konfigurasi ke API dan worker pada `compose.yaml`.
- [x] Menambahkan key ke `.env` lokal dengan feature flag tetap `false` agar frontend lama tidak langsung rusak.
- [ ] Mengisi allowlist staging sesuai kanal yang aktif di merchant Sandbox.
- [ ] Mengaktifkan feature flag staging bersamaan dengan frontend yang sudah mengirim `paymentMethod`.

## Verifikasi

- [x] Menambahkan integration test untuk availability, required method, allowlist, persistence, mapping Snap,
  idempotency conflict, retry, webhook, dan aktivasi Premium.
- [x] Menjalankan test Java 25 di container verifikasi (`4` test Midtrans, `0` failure, `0` error).
- [ ] Menjalankan E2E Sandbox untuk QRIS, satu VA, dan satu e-wallet yang aktif.
- [ ] Memastikan callback finish kembali ke route status frontend staging.
- [ ] Memastikan webhook staging dapat dijangkau Midtrans melalui HTTPS.

## Konfigurasi staging yang diperlukan

```dotenv
PAYMENT_METHOD_SELECTION_ENABLED=true
MIDTRANS_ALLOWED_PAYMENT_METHODS=QRIS,BCA_VA,BNI_VA,BRI_VA,MANDIRI_BILL,GOPAY,SHOPEEPAY,CREDIT_CARD
```

Daftar allowlist harus dipersempit jika sebagian kanal belum aktif pada merchant Sandbox. Jangan mengaktifkan
feature flag sebelum frontend mengirim `paymentMethod`, karena request tanpa metode akan ditolak dengan
`PAYMENT_METHOD_REQUIRED`.

## Rollback

Set `PAYMENT_METHOD_SELECTION_ENABLED=false` dan redeploy API. Backend kembali membuat Snap tanpa
`enabled_payments`; migration V31 dan data metode yang sudah tersimpan tidak perlu dihapus.
