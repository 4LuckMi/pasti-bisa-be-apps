# Alur pembayaran Midtrans Snap

## Ruang lingkup MVP

Alur ini memakai pembelian Premium sekali bayar. Paket aktif di katalog menentukan harga dan durasi, misalnya 1 bulan. Jika siswa masih memiliki Premium aktif, periode berikutnya dimulai saat periode sebelumnya berakhir. Metode pembayaran dipilih di halaman Snap dari kanal yang diaktifkan untuk akun merchant. Perpanjangan dilakukan melalui pembelian baru. Kebijakan refund dan pembaruan otomatis perlu keputusan tersendiri.

## Alur dari checkout sampai Premium aktif

```mermaid
sequenceDiagram
    actor S as Siswa
    participant F as Frontend PastiSiap
    participant B as Backend PastiSiap
    participant M as Midtrans Snap

    S->>F: Pilih paket dan klik Bayar
    F->>B: Buat checkout dengan planId dan Idempotency-Key
    B->>B: Validasi paket dan simpan order beserta harga
    B->>M: Buat transaksi Snap dengan ID order yang stabil
    M-->>B: Token dan redirectUrl
    B-->>F: ID checkout dan redirectUrl
    F->>M: Arahkan siswa ke halaman pembayaran
    S->>M: Pilih metode dan bayar
    M->>B: Kirim webhook perubahan status
    B->>M: Ambil status transaksi
    M-->>B: Status, ID order, nominal, dan informasi fraud
    B->>B: Simpan status dan aktifkan akses jika terkonfirmasi
    M-->>F: Arahkan siswa kembali ke PastiSiap
    F->>B: Baca status pembayaran
    B-->>F: Tampilkan status terbaru
```

Redirect dan webhook bisa tiba dalam urutan berbeda. Jika siswa kembali lebih dulu, tampilkan **Menunggu konfirmasi pembayaran** dan perbarui status dari API. Siswa juga bisa menutup halaman Snap dan membuka kembali checkout yang masih berlaku. [Panduan integrasi Snap](https://docs.midtrans.com/docs/snap-snap-integration-guide)

## Kontrak API yang tersedia

| Endpoint | Kegunaan |
|---|---|
| `POST /api/v1/checkout-sessions` | Menerima `planId` dan header `Idempotency-Key`. Harga diambil dari katalog. Respons memuat ID checkout, `redirectUrl`, `snapToken`, dan `expiresAt`. |
| `GET /api/v1/checkout-sessions/{id}` | Membaca detail checkout milik siswa yang login. |
| `GET /api/v1/payments/{id}` | Membaca status pembayaran untuk ID order milik siswa yang login. |
| `POST /api/v1/payments/webhooks/midtrans` | Menerima notifikasi dari Midtrans. Backend memverifikasi notifikasi dan mencocokkan transaksi dengan order lokal. |

Frontend PastiSiap memakai sesi siswa dan menyertakan token CSRF saat membuat checkout. Untuk percobaan ulang dari pembelian yang sama, frontend menggunakan kembali `Idempotency-Key` yang sama. Jika Snap belum merespons dan percobaan sebelumnya masih memegang klaim, checkout mengembalikan HTTP 409 dengan kode `CHECKOUT_IN_PROGRESS`. Klaim tersebut habis dalam 30 detik. Jika URL sudah tersimpan, percobaan ulang memakai URL tersebut.

## Aturan status dan aktivasi akses

| Status Midtrans | Perilaku backend |
|---|---|
| `pending` | Tampilkan status menunggu pembayaran. |
| `settlement` atau `capture` untuk kartu | Jika status terverifikasi, order dan nominal cocok, dan status fraud bernilai `accept` ketika tersedia, tandai order lunas dan beri akses. |
| `deny`, `cancel`, atau `expire` sebelum lunas | Tampilkan gagal, dibatalkan, atau kedaluwarsa sesuai status. Siswa bisa memulai pembelian baru. |
| Notifikasi berulang atau terlambat | Pemrosesan tetap idempoten. Notifikasi `pending` yang terlambat tidak mengubah order lunas kembali menjadi menunggu. |

Aktivasi langganan dan pencatatan hak akses dilakukan bersama pembaruan order dalam satu transaksi database. Jadikan ID order sebagai dasar untuk memastikan satu pembelian hanya memberi akses sekali. Jika notifikasi terlambat atau statusnya meragukan, sinkronkan lewat Get Transaction Status. Pada Snap, status tersebut bisa belum tersedia sebelum siswa memilih metode pembayaran. [Webhook Midtrans](https://docs.midtrans.com/docs/https-notification-webhooks) · [Get Transaction Status](https://docs.midtrans.com/reference/get-transaction-status)

## Konfigurasi Sandbox dan Production

| Variabel | Sandbox | Production |
|---|---|---|
| `MIDTRANS_ENABLED` | `true` saat siap menguji | `true` saat siap menerima pembayaran |
| `MIDTRANS_SERVER_KEY` | Server Key Sandbox dengan akses membuat transaksi Snap dan membaca status | Server Key Production dengan akses yang sama |
| `MIDTRANS_SIGNATURE_SECRET_KEY` | Kosongkan agar signature memakai Server Key Sandbox | Kosongkan agar signature memakai Server Key Production |
| `MIDTRANS_SNAP_URL` | `https://app.sandbox.midtrans.com/snap/v1/transactions` (default) | `https://app.midtrans.com/snap/v1/transactions` |
| `MIDTRANS_API_URL` | `https://api.sandbox.midtrans.com/v2` (default) | `https://api.midtrans.com/v2` |
| `MIDTRANS_NOTIFICATION_URL` | URL HTTPS webhook backend staging | URL HTTPS webhook backend production |
| `MIDTRANS_FINISH_REDIRECT_URL` | Halaman status pembayaran frontend staging | Halaman status pembayaran frontend production |

Simpan kredensial di konfigurasi privat. Signature notifikasi standar Midtrans memakai Server Key, sehingga `MIDTRANS_SIGNATURE_SECRET_KEY` sebaiknya dikosongkan; variabel tersebut hanya dipertahankan untuk provider kompatibel yang memang memberi secret terpisah. API dan worker perlu memakai konfigurasi merchant dan environment yang sama. [Kredensial Midtrans](https://docs.midtrans.com/docs/access-keys) · [Panduan Production](https://docs.midtrans.com/docs/switching-to-production-mode)

Backend mengirim `MIDTRANS_NOTIFICATION_URL` melalui header `X-Override-Notification` ketika membuat transaksi dan mengirim `MIDTRANS_FINISH_REDIRECT_URL` sebagai callback finish Snap. Nilai dashboard Midtrans tetap dapat diisi sebagai fallback. Frontend membuka `redirectUrl` dari respons checkout dan membaca status order dari PastiSiap saat siswa kembali. [Panduan Snap](https://docs.midtrans.com/docs/snap-snap-integration-guide) · [Pengaturan webhook](https://docs.midtrans.com/docs/https-notification-webhooks)

Contoh staging:

```dotenv
MIDTRANS_ENABLED=true
MIDTRANS_SERVER_KEY=<sandbox-server-key-yang-disimpan-sebagai-secret>
MIDTRANS_SIGNATURE_SECRET_KEY=
MIDTRANS_SNAP_URL=https://app.sandbox.midtrans.com/snap/v1/transactions
MIDTRANS_API_URL=https://api.sandbox.midtrans.com/v2
MIDTRANS_NOTIFICATION_URL=https://staging-be.pastisiap.my.id/api/v1/payments/webhooks/midtrans
MIDTRANS_FINISH_REDIRECT_URL=https://staging.pastisiap.my.id/
```

Gunakan root frontend sebagai finish redirect sementara jika route status pembayaran belum tersedia. Setelah frontend menyediakan route yang menyimpan atau menerima konteks order dan membaca `GET /api/v1/payments/{id}`, ubah nilainya ke `https://staging.pastisiap.my.id/payment/status`.

## Rekonsiliasi dan pengujian

Worker memeriksa ulang order Midtrans yang masih menunggu pembayaran. Webhook dan worker memakai validasi dan transaksi aktivasi yang sama. Jika Midtrans belum punya catatan pembayaran setelah masa checkout habis dan masa tunggu tambahan 5 menit terlewati, worker menandai order kedaluwarsa. Konfirmasi pembayaran yang sah dan baru tiba kemudian masih diproses untuk order tersebut.

Pengujian integrasi lokal menjalankan Spring Boot dan PostgreSQL dengan server Midtrans simulasi. Pengujian mencakup replay checkout setelah respons terputus, checkout bersamaan, signature, nominal, status fraud, konfirmasi berulang, masa berlaku Premium saat perpanjangan, dan rekonsiliasi ketika webhook terlewat. Uji terpisah di Sandbox menggunakan kredensial merchant dan URL webhook publik.

[Kode modul commerce](../../src/main/java/com/pasti_bisa/backend/modules/commerce)
