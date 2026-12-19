# Alur pembayaran Midtrans Snap dan Core API

## Ruang lingkup

Pembelian Premium memakai order sekali bayar. Harga dan durasi selalu diambil dari katalog backend. Jika siswa
masih memiliki Premium aktif, periode berikutnya dimulai setelah periode sebelumnya berakhir.

Backend mendukung dua flow pembayaran:

- `SNAP_REDIRECT`: backend membuat transaksi Snap dan frontend membuka `redirectUrl` Midtrans.
- `CORE_API`: backend membuat charge langsung, menyimpan data pembayaran yang sudah dinormalisasi, lalu frontend
  menampilkan QR, virtual account, bill payment, atau aksi e-wallet di halaman PastiSiap.

Flow ditentukan saat order dibuat dan disimpan pada order. Perubahan feature flag setelah itu tidak mengubah flow
order lama. Kartu kredit/debit selalu memakai `SNAP_REDIRECT` dan aplikasi gagal startup jika `CREDIT_CARD`
dimasukkan ke allowlist Core API.

## Alur checkout sampai Premium aktif

```mermaid
sequenceDiagram
    actor S as Siswa
    participant F as Frontend PastiSiap
    participant B as Backend PastiSiap
    participant M as Midtrans

    S->>F: Pilih paket dan metode pembayaran
    F->>B: POST checkout dengan planId, paymentMethod, dan Idempotency-Key
    B->>B: Validasi dan simpan order, harga, metode, serta flow
    alt SNAP_REDIRECT
        B->>M: Buat transaksi Snap dengan enabled_payments tunggal
        M-->>B: Token dan redirectUrl
        B-->>F: Checkout dengan paymentFlow SNAP_REDIRECT
        F->>M: Buka redirectUrl
    else CORE_API
        B->>M: Charge metode yang dipilih
        M-->>B: Transaction ID dan data pembayaran
        B->>B: Validasi dan simpan presentation terstruktur
        B-->>F: Checkout dengan paymentFlow CORE_API dan presentation
        F->>F: Tampilkan instruksi pembayaran PastiSiap
    end
    S->>M: Menyelesaikan pembayaran
    M->>B: Webhook perubahan status
    B->>M: Ambil status transaksi
    M-->>B: Status, order ID, nominal, mata uang, dan fraud status
    B->>B: Verifikasi, simpan status, dan aktifkan Premium
    F->>B: POST refresh atau GET status pembayaran
    B-->>F: Status terbaru
    F->>B: GET membership setelah status PAID
    B-->>F: Premium aktif atau renewal terjadwal
```

Redirect, webhook, dan polling frontend dapat terjadi dalam urutan berbeda. Endpoint status backend tetap menjadi
sumber kebenaran. Jika respons charge Core API terputus setelah Midtrans menerima transaksi, backend mencari
transaksi dengan order ID yang sama dan memulihkan presentation tanpa membuat charge duplikat.

## Kontrak API

| Endpoint | Kegunaan |
|---|---|
| `GET /api/v1/payment-methods` | Mengembalikan status selection, metode yang aktif, dan `paymentFlow` masing-masing metode. |
| `POST /api/v1/checkout-sessions` | Membuat checkout idempoten. Respons memuat `paymentFlow`; Snap memuat redirect, Core memuat `presentation`. |
| `GET /api/v1/checkout-sessions/{id}` | Membaca ulang checkout milik siswa, termasuk flow dan presentation yang sama. |
| `GET /api/v1/checkout-sessions/{id}/qr` | Proxy PNG QR milik siswa untuk order Core API yang masih pending dan belum kedaluwarsa. Tambahkan `?download=true` untuk attachment. |
| `GET /api/v1/payments/{id}` | Membaca status pembayaran order milik siswa. |
| `POST /api/v1/payments/{id}/refresh` | Menyinkronkan order pending milik siswa dengan status resmi Midtrans. Endpoint memiliki claim/cooldown agar polling tidak membanjiri provider. |
| `POST /api/v1/payments/webhooks/midtrans` | Menerima notifikasi Midtrans dan memverifikasi transaksi terhadap order lokal. |

Frontend memakai sesi siswa dan token CSRF saat membuat checkout. Untuk percobaan ulang paket dan metode yang
sama, gunakan `Idempotency-Key` yang sama. Mengganti metode membutuhkan key baru. Jika percobaan sebelumnya
masih diproses, backend mengembalikan HTTP 409 `CHECKOUT_IN_PROGRESS`; klaim tersebut habis dalam 30 detik.

### Bentuk presentation Core API

| `presentation.type` | Metode | Field khusus |
|---|---|---|
| `QR_CODE` | QRIS | `imageUrl`, `downloadUrl`, `instructions` |
| `VIRTUAL_ACCOUNT` | BCA, BNI, BRI VA | `bank`, `accountNumber`, `instructions` |
| `BILL_PAYMENT` | Mandiri Bill | `billerCode`, `billKey`, `instructions` |
| `E_WALLET` | GoPay, ShopeePay | `wallet`, `deeplinkUrl`, `fallbackUrl`, `instructions` |

Backend hanya menyimpan field presentation yang diizinkan, bukan JSON mentah provider. URL aksi provider harus
HTTPS, tidak boleh memiliki credentials atau fragment, dan host-nya harus ada di `MIDTRANS_ACTION_ALLOWED_HOSTS`.
Endpoint QR memvalidasi ulang URL, menerima PNG saja, dan membatasi ukuran respons menjadi 1 MiB.

## Status dan aktivasi akses

| Status Midtrans | Perilaku backend |
|---|---|
| `pending` | Order tetap menunggu pembayaran. |
| `settlement` atau `capture` | Jika order, nominal, mata uang, transaction ID, dan fraud status valid, order dilunasi dan akses diberikan. |
| `deny`, `cancel`, atau `expire` sebelum lunas | Order menjadi gagal, dibatalkan, atau kedaluwarsa. |
| Notifikasi berulang atau terlambat | Pemrosesan idempoten; status lama tidak menurunkan order yang sudah lunas. |

Aktivasi langganan dan pembaruan order berjalan dalam satu transaksi database. Webhook, refresh foreground, dan
worker rekonsiliasi memakai validasi dan state transition yang sama. Get Transaction Status dipakai untuk
memastikan data provider sebelum aktivasi. Order terminal tidak memanggil Midtrans lagi ketika endpoint refresh
dipanggil ulang.

## Konfigurasi Sandbox dan Production

| Variabel | Fungsi |
|---|---|
| `MIDTRANS_ENABLED` | Mengaktifkan provider Midtrans. |
| `MIDTRANS_SERVER_KEY` | Server Key sesuai environment Midtrans. Simpan sebagai secret deployment. |
| `MIDTRANS_SIGNATURE_SECRET_KEY` | Kosongkan untuk signature standar yang memakai Server Key. |
| `MIDTRANS_SNAP_URL` | Endpoint transaksi Snap. |
| `MIDTRANS_API_URL` | Base URL API Midtrans, termasuk `/v2`; charge dikirim ke `${MIDTRANS_API_URL}/charge`. |
| `MIDTRANS_NOTIFICATION_URL` | URL HTTPS webhook backend yang dapat diakses Midtrans. |
| `MIDTRANS_FINISH_REDIRECT_URL` | Halaman status frontend untuk flow Snap. |
| `PAYMENT_METHOD_SELECTION_ENABLED` | Mewajibkan frontend mengirim `paymentMethod`. |
| `MIDTRANS_ALLOWED_PAYMENT_METHODS` | Metode yang boleh dipilih pada environment tersebut. |
| `PAYMENT_CORE_API_ENABLED` | Mengizinkan metode yang terdaftar memakai Core API. |
| `MIDTRANS_CORE_PAYMENT_METHODS` | Subset metode Core API; jangan masukkan `CREDIT_CARD`. |
| `MIDTRANS_ACTION_ALLOWED_HOSTS` | Daftar exact host yang boleh dipakai untuk QR/deeplink/fallback provider. |

Contoh staging Sandbox:

```dotenv
MIDTRANS_ENABLED=true
MIDTRANS_SERVER_KEY=<sandbox-server-key-dari-secret-deployment>
MIDTRANS_SIGNATURE_SECRET_KEY=
MIDTRANS_SNAP_URL=https://app.sandbox.midtrans.com/snap/v1/transactions
MIDTRANS_API_URL=https://api.sandbox.midtrans.com/v2
MIDTRANS_NOTIFICATION_URL=https://<backend-staging-host>/api/v1/payments/webhooks/midtrans
MIDTRANS_FINISH_REDIRECT_URL=https://staging.pastisiap.my.id/premium?payment=return
PAYMENT_METHOD_SELECTION_ENABLED=true
MIDTRANS_ALLOWED_PAYMENT_METHODS=QRIS,BCA_VA,BNI_VA,BRI_VA,MANDIRI_BILL,GOPAY,SHOPEEPAY,CREDIT_CARD
PAYMENT_CORE_API_ENABLED=true
MIDTRANS_CORE_PAYMENT_METHODS=QRIS
MIDTRANS_ACTION_ALLOWED_HOSTS=api.sandbox.midtrans.com,simulator.sandbox.midtrans.com,app.sandbox.midtrans.com
```

`MIDTRANS_CORE_PAYMENT_METHODS` sebaiknya merupakan subset `MIDTRANS_ALLOWED_PAYMENT_METHODS`. Metode yang
tidak ada di daftar Core tetap memakai Snap. Untuk rollback tanpa merusak order aktif, ubah
`PAYMENT_CORE_API_ENABLED=false`; checkout baru kembali ke Snap sedangkan checkout lama tetap mengikuti flow
yang tersimpan.

Mulai rollout Core API dengan QRIS. Tambahkan BCA VA dan kanal lain satu per satu hanya setelah create, retry,
settlement, expiry, webhook/status refresh, dan aktivasi Premium lulus di Sandbox. Ganti placeholder webhook
setelah DNS/reverse proxy staging tersedia dan Midtrans Test Notification lulus. Jangan mengisi override dengan
host yang belum resolve atau route frontend yang mengembalikan 404.

Untuk production, ganti URL dan allowlist host ke domain production Midtrans serta gunakan Production Server Key.
Jangan menaruh kredensial nyata di repository.

## Rekonsiliasi dan pengujian

Worker memeriksa ulang order Midtrans yang masih pending. Jika Midtrans belum memiliki pembayaran setelah masa
checkout dan grace period berakhir, worker menandai order kedaluwarsa. Konfirmasi sah yang tiba kemudian tetap
diproses sesuai aturan status.

Pengujian integrasi lokal memakai PostgreSQL dan server Midtrans simulasi. Cakupan Phase 2 meliputi payload QRIS,
VA, Mandiri Bill, e-wallet, fallback kartu ke Snap, persistence presentation, pemulihan respons charge yang
terputus, proxy/download QR, ownership, webhook, idempotency, concurrency, dan rekonsiliasi.

[Kode modul commerce](../../src/main/java/com/pasti_bisa/backend/modules/commerce)
