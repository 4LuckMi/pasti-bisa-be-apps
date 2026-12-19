# Rencana pemilihan metode pembayaran Midtrans

Status: **PHASE 1 AND PHASE 2 BACKEND IMPLEMENTED LOCALLY - FRONTEND AND SANDBOX E2E PENDING**.

## Tujuan

Memberi siswa pengalaman memilih metode pembayaran di UI PastiSiap sebelum diarahkan ke Midtrans, tanpa
mengurangi validasi pembayaran yang sudah ada. Implementasi dibagi menjadi dua tahap:

1. **Tahap 1 - direkomendasikan:** siswa memilih metode di PastiSiap, lalu backend membuat transaksi Snap
   yang hanya menampilkan metode tersebut melalui `enabled_payments`.
2. **Tahap 2 - lanjutan:** PastiSiap menampilkan instruksi pembayaran sendiri dengan Midtrans Core API,
   seperti QR, nomor virtual account, bill key, atau deeplink dompet digital.

Tahap 1 dipilih sebagai langkah awal karena perubahan lebih kecil, keamanan kartu tetap ditangani Midtrans,
dan alur webhook serta aktivasi Premium yang sudah ada dapat dipertahankan.

## Kondisi saat ini dan batasannya

- `POST /api/v1/checkout-sessions` hanya menerima `planId`.
- Hash idempotensi hanya menggunakan `planId`.
- Backend membuat transaksi Snap tanpa `enabled_payments`, sehingga siswa memilih metode di halaman Snap.
- Respons checkout belum menyimpan atau mengembalikan metode yang dipilih.
- Status pembayaran tetap harus berasal dari backend PastiSiap setelah diverifikasi ke Midtrans.
- Midtrans Simulator adalah alat pengujian Sandbox, bukan halaman pembayaran yang boleh dijadikan tujuan
  otomatis untuk production.

PastiSiap tidak dapat mengandalkan klik di dalam Snap untuk membuka dan mengoperasikan Midtrans Simulator.
Snap berjalan pada halaman milik Midtrans dan simulator memerlukan aksi pengujian tersendiri. Karena itu,
Tahap 1 membatasi metode di Snap, tetapi penyelesaian pembayaran Sandbox melalui simulator tetap manual.

## Arsitektur target

```mermaid
sequenceDiagram
    actor S as Siswa
    participant F as Frontend PastiSiap
    participant B as Backend PastiSiap
    participant M as Midtrans

    S->>F: Pilih paket dan metode pembayaran
    F->>B: Checkout(planId, paymentMethod, Idempotency-Key)
    B->>B: Validasi paket, metode, nominal, dan idempotensi
    B->>M: Buat Snap dengan enabled_payments=[metode]
    M-->>B: snapToken dan redirectUrl
    B-->>F: Order PENDING dan redirectUrl
    F->>M: Redirect ke Snap
    S->>M: Selesaikan pembayaran
    M->>B: Webhook perubahan status
    B->>M: Verifikasi status transaksi
    B->>B: Aktifkan Premium secara idempoten
    F->>B: Baca status pembayaran
    B-->>F: PENDING, PAID, FAILED, CANCELLED, atau EXPIRED
```

Backend tetap menjadi sumber kebenaran untuk nominal, ketersediaan metode, status pembayaran, dan aktivasi
Premium. Frontend tidak boleh mengirim nominal ataupun kode mentah milik Midtrans.

## Tahap 1 - pemilihan metode di PastiSiap dan Snap terbatas

### Kontrak metode internal

Gunakan enum internal yang stabil pada API. Backend yang bertanggung jawab memetakan enum tersebut ke nilai
`enabled_payments` milik Midtrans.

| Metode internal | Nilai `enabled_payments` | Tampilan frontend |
| --- | --- | --- |
| `QRIS` | `qris` | QRIS |
| `BCA_VA` | `bca_va` | Virtual Account BCA |
| `BNI_VA` | `bni_va` | Virtual Account BNI |
| `BRI_VA` | `bri_va` | Virtual Account BRI |
| `MANDIRI_BILL` | `echannel` | Mandiri Bill Payment |
| `GOPAY` | `gopay` | GoPay |
| `SHOPEEPAY` | `shopeepay` | ShopeePay |
| `CREDIT_CARD` | `credit_card` | Kartu kredit/debit |

Daftar di atas harus disesuaikan dengan kanal yang aktif pada merchant Midtrans. Konfigurasi backend adalah
allowlist aplikasi; aktivasi kanal pada dashboard merchant tetap menjadi prasyarat terpisah.

### Perubahan backend

1. Tambahkan enum `PaymentMethod` pada domain/application commerce. Enum menyimpan pemetaan ke kode Midtrans,
   tetapi controller hanya menerima nama enum internal.
2. Ubah `CheckoutRequest` menjadi `planId` dan `paymentMethod`.
3. Tambahkan metode terpilih ke `CheckoutSession` agar frontend dapat memulihkan tampilan setelah reload.
4. Tambahkan endpoint ketersediaan, misalnya `GET /api/v1/payment-methods`, agar frontend tidak hardcode
   metode yang sedang diaktifkan pada environment.
5. Validasi metode terhadap allowlist backend sebelum order dibuat. Metode yang dikenal tetapi dinonaktifkan
   mengembalikan `422 PAYMENT_METHOD_NOT_AVAILABLE`; nilai enum yang tidak dikenal tetap menjadi `400`.
6. Simpan metode internal pada `purchase_order.selected_payment_method` sebelum memanggil Midtrans.
7. Ubah signature `PaymentProvider.create(...)` agar menerima `PaymentMethod`.
8. Tambahkan `enabled_payments: [paymentMethod.midtransCode()]` pada payload Snap. Array harus berisi tepat
   satu nilai pada Tahap 1.
9. Ubah hash idempotensi menjadi hash kanonis dari `planId + paymentMethod`. Key yang sama dengan metode
   berbeda harus menghasilkan `409 IDEMPOTENCY_CONFLICT`.
10. Pertahankan verifikasi webhook, verifikasi nominal, rekonsiliasi, transaksi aktivasi Premium, dan aturan
    status yang sudah ada.
11. Catat `payment_type` aktual dari status Midtrans untuk audit. Jangan membatalkan pembayaran sah hanya
    dengan membandingkan string langsung karena beberapa VA dilaporkan sebagai `bank_transfer` dengan detail
    bank pada field lain.

### Konfigurasi baru

```dotenv
PAYMENT_METHOD_SELECTION_ENABLED=true
MIDTRANS_ALLOWED_PAYMENT_METHODS=QRIS,BCA_VA,BNI_VA,BRI_VA,MANDIRI_BILL,GOPAY,SHOPEEPAY,CREDIT_CARD
```

- `PAYMENT_METHOD_SELECTION_ENABLED=false`: pertahankan kontrak lama sementara rollout berlangsung dan biarkan
  Snap menampilkan metode merchant yang tersedia.
- `PAYMENT_METHOD_SELECTION_ENABLED=true`: `paymentMethod` wajib dan payload Snap dibatasi ke satu metode.
- `MIDTRANS_ALLOWED_PAYMENT_METHODS`: allowlist per environment. Nilai kosong berarti tidak ada metode yang
  dapat dipilih, bukan mengaktifkan semua metode secara diam-diam.
- Key Midtrans, URL Sandbox/Production, notification URL, dan finish redirect URL tetap memakai konfigurasi
  yang sudah ada.

Konfigurasi production dan staging sebaiknya eksplisit. Jangan menjadikan status Sandbox sebagai alasan untuk
melewati verifikasi backend atau menandai order sukses tanpa status sah dari Midtrans.

### Perubahan frontend

1. Ambil daftar metode dari `GET /api/v1/payment-methods` ketika halaman paket atau checkout dibuka.
2. Tampilkan kartu metode dengan nama, logo, deskripsi singkat, dan status tersedia/tidak tersedia.
3. Wajibkan satu metode terpilih sebelum tombol bayar aktif.
4. Simpan `planId`, `paymentMethod`, `Idempotency-Key`, dan kemudian `orderId` dalam `sessionStorage` untuk satu
   percobaan pembayaran per tab.
5. Saat retry untuk percobaan yang sama, kirim key dan metode yang sama. Jika siswa mengganti metode, mulai
   percobaan baru dengan key baru.
6. Setelah checkout berhasil dibuat, arahkan browser ke `redirectUrl` dari backend. Jangan membentuk URL
   Midtrans atau simulator di frontend.
7. Setelah kembali, baca `GET /api/v1/payments/{id}` dan tampilkan status dari backend.
8. Poll status hanya saat halaman aktif, misalnya setiap 5 detik selama satu menit, lalu tampilkan tombol
   **Cek status**.
9. Untuk `FAILED`, `CANCELLED`, atau `EXPIRED`, tampilkan aksi **Pilih metode lain** yang membuat percobaan dan
   `Idempotency-Key` baru.

### API yang diusulkan

Daftar metode yang tersedia:

```http
GET /api/v1/payment-methods HTTP/1.1
```

```json
{
  "items": [
    {
      "code": "QRIS",
      "displayName": "QRIS",
      "category": "QR_CODE",
      "enabled": true
    },
    {
      "code": "BCA_VA",
      "displayName": "Virtual Account BCA",
      "category": "VIRTUAL_ACCOUNT",
      "enabled": true
    }
  ]
}
```

Request checkout:

```http
POST /api/v1/checkout-sessions HTTP/1.1
Content-Type: application/json
X-CSRF-TOKEN: <token>
Idempotency-Key: 8576614e-bcff-44d4-8c12-11108aac0af2

{
  "planId": "ac78d457-1217-4dd7-87b7-ea15979311ed",
  "paymentMethod": "BCA_VA"
}
```

Respons checkout:

```json
{
  "id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "status": "PENDING",
  "planId": "ac78d457-1217-4dd7-87b7-ea15979311ed",
  "planCode": "PREMIUM-1M",
  "paymentMethod": "BCA_VA",
  "amountMinor": 50000,
  "currency": "IDR",
  "provider": "MIDTRANS",
  "providerReference": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "snapToken": "contoh-token",
  "redirectUrl": "https://app.sandbox.midtrans.com/snap/v3/redirection/contoh-token",
  "expiresAt": "2026-12-16T04:00:00Z",
  "createdAt": "2026-12-15T04:00:00Z"
}
```

Payload backend ke Snap memuat:

```json
{
  "transaction_details": {
    "order_id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
    "gross_amount": 50000
  },
  "enabled_payments": ["bca_va"]
}
```

### Migration database

Buat migration Flyway baru setelah versi terakhir yang tersedia pada saat implementasi. Jangan mengubah
migration lama yang sudah pernah berjalan.

Perubahan minimum:

```sql
ALTER TABLE purchase_order
    ADD COLUMN selected_payment_method VARCHAR(32);

ALTER TABLE purchase_order
    ADD CONSTRAINT purchase_order_selected_payment_method_check
    CHECK (selected_payment_method IS NULL OR selected_payment_method IN (
        'QRIS','BCA_VA','BNI_VA','BRI_VA','MANDIRI_BILL','GOPAY','SHOPEEPAY','CREDIT_CARD'
    ));
```

Kolom dibuat nullable untuk order lama dan rollout bertahap. Setelah seluruh environment memakai kontrak baru
dan tidak ada writer lama, evaluasi migration lanjutan untuk menjadikannya `NOT NULL`. Jika data audit provider
dibutuhkan, tambahkan kolom terpisah seperti `provider_payment_type`; jangan menimpa metode internal dengan
nilai mentah dari Midtrans.

### Idempotensi dan retry

- Bentuk input hash secara kanonis, misalnya `planId + "\n" + paymentMethod.name()` sebelum SHA-256.
- Key yang sama, paket sama, dan metode sama harus mengembalikan order yang sama.
- Key yang sama dengan paket atau metode berbeda harus mengembalikan `409 IDEMPOTENCY_CONFLICT`.
- Gangguan jaringan saat membuat Snap harus dapat dicoba ulang dengan key yang sama.
- Mengganti metode merupakan intent pembayaran baru dan harus memakai key baru.
- Nominal selalu diambil dari tabel `plan`, tidak pernah dari request frontend.

### Keamanan dan validasi

- Jangan menerima kode Midtrans bebas seperti `bca_va` langsung dari frontend.
- Jangan pernah mengirim `MIDTRANS_SERVER_KEY` atau secret lain ke frontend.
- Pertahankan autentikasi `CUSTOMER`, CSRF, kepemilikan order, signature webhook, status API verification,
  validasi nominal, currency, fraud status, dan aktivasi idempoten.
- Redirect hanya memakai URL yang diterima backend dari endpoint Snap yang dikonfigurasi.
- Log tidak boleh berisi server key, signature, snap token utuh, atau data kartu.
- Sandbox dan production harus memakai pasangan server key, URL API, dan merchant yang konsisten.

### Matriks pengujian Tahap 1

| Area | Skenario minimum | Hasil yang diharapkan |
| --- | --- | --- |
| DTO/validation | Metode kosong saat flag aktif | `400` dengan error validasi |
| Allowlist | Metode valid tetapi disabled | `422 PAYMENT_METHOD_NOT_AVAILABLE` |
| Mapping | Setiap enum internal | Menghasilkan tepat satu kode Midtrans yang benar |
| Snap payload | Checkout BCA VA | `enabled_payments` berisi hanya `bca_va` |
| Idempotensi | Key dan payload sama diulang | Order yang sama dikembalikan |
| Idempotensi | Key sama, metode berbeda | `409 IDEMPOTENCY_CONFLICT` |
| Recovery | Respons Snap terputus lalu retry | Tidak membuat order lokal kedua |
| Webhook | Notifikasi valid berulang | Premium hanya aktif satu kali |
| Security | Nominal buatan frontend | Diabaikan/tidak ada dalam kontrak request |
| Frontend | Reload sebelum redirect | Pilihan metode dan order dapat dipulihkan |
| Frontend | Kembali saat status masih pending | UI menunggu dan polling terbatas |
| Sandbox E2E | QRIS, satu VA, dan satu e-wallet | Snap hanya menawarkan metode yang dipilih dan status akhir terbaca |

Unit test provider sebaiknya memakai HTTP stub untuk memeriksa JSON yang dikirim. Integration test repository
harus mencakup kolom baru dan konflik idempotensi. Pengujian Sandbox dilakukan terpisah karena bergantung pada
akun merchant dan kanal pembayaran yang aktif.

### Rollout Tahap 1

1. Deploy migration nullable dan backend yang masih menerima kontrak lama saat feature flag mati.
2. Isi `MIDTRANS_ALLOWED_PAYMENT_METHODS` di staging berdasarkan kanal merchant Sandbox yang benar-benar aktif.
3. Deploy frontend dengan method picker yang membaca endpoint ketersediaan.
4. Aktifkan `PAYMENT_METHOD_SELECTION_ENABLED=true` di staging.
5. Uji minimal QRIS, satu VA, satu e-wallet, webhook, redirect kembali, retry, dan expiry.
6. Pantau error pembuatan Snap, rasio order pending, webhook gagal, dan waktu sampai status `PAID`.
7. Ulangi konfigurasi serta smoke test pada production sebelum membuka UI ke seluruh pengguna.
8. Setelah stabil, hapus fallback kontrak lama dan pertimbangkan `selected_payment_method NOT NULL`.

Rollback dilakukan dengan mematikan feature flag. Migration nullable dan kolom baru tetap aman dibiarkan ada.

### Kriteria penerimaan Tahap 1

- Siswa dapat memilih satu metode yang diizinkan sebelum checkout.
- Snap hanya menampilkan metode yang dipilih.
- Refresh dan retry tidak membuat order ganda.
- Perubahan metode tidak memakai ulang key pembelian lama.
- Nominal dan status tetap ditentukan serta diverifikasi backend.
- Pembayaran valid mengaktifkan Premium tepat satu kali.
- Pembayaran Sandbox tidak ditandai sukses sebelum Midtrans memberikan status pembayaran sah.
- Frontend menangani pending, paid, failed, cancelled, expired, dan gangguan provider dengan jelas.

## Tahap 2 - custom payment UI dengan Midtrans Core API

Tahap ini baru dimulai setelah Tahap 1 stabil dan kebutuhan UX membenarkan tambahan kompleksitas. PastiSiap
akan menampilkan detail pembayaran sendiri, tetapi pembuatan charge, status, expiry, webhook, dan verifikasi
tetap dilakukan backend.

### Desain backend Tahap 2

1. Buat adapter charge per keluarga metode, bukan satu payload besar dengan banyak percabangan:
   `QrisChargeAdapter`, `VirtualAccountChargeAdapter`, `MandiriBillChargeAdapter`, dan
   `EWalletChargeAdapter`.
2. Pertahankan enum internal Tahap 1 dan petakan ke payload Core API di dalam adapter.
3. Kembangkan respons checkout menjadi model instruksi yang terstruktur, misalnya:

```json
{
  "id": "4c7cd5f5-a170-4d1d-bea0-4feb5d98ef39",
  "status": "PENDING",
  "paymentMethod": "BCA_VA",
  "presentation": {
    "type": "VIRTUAL_ACCOUNT",
    "accountNumber": "1234567890123456",
    "bank": "BCA",
    "expiresAt": "2026-12-16T04:00:00Z",
    "instructions": []
  }
}
```

4. Untuk QRIS, kembalikan URL/data QR yang berasal dari action Midtrans; jangan membuat payload QR sendiri.
5. Untuk VA, simpan dan kembalikan nomor VA serta bank. Mandiri Bill memakai `bill_key` dan `biller_code`.
6. Untuk e-wallet, kembalikan deeplink/action URL yang relevan dan sediakan fallback instruksi untuk desktop.
7. Simpan detail provider yang diperlukan untuk pemulihan halaman tanpa menyimpan secret atau data sensitif.
8. Gunakan expiry dari provider sebagai sumber batas waktu dan hentikan pembayaran baru pada order kedaluwarsa.
9. Pertahankan webhook sebagai jalur utama dan status API/polling sebagai rekonsiliasi.
10. Tambahkan abstraction versi flow, misalnya `payment_flow = SNAP_REDIRECT | CORE_API`, agar order lama tetap
    dapat dibaca saat migrasi berlangsung.

### Desain frontend Tahap 2

- Gunakan method picker yang sama dari Tahap 1.
- Setelah charge dibuat, render komponen berdasarkan `presentation.type`: QR, VA, bill payment, atau deeplink.
- Sediakan tombol salin nomor, instruksi per bank, countdown expiry, buka aplikasi e-wallet, dan cek status.
- Polling harus berhenti pada status final, saat tab tidak aktif untuk waktu lama, atau saat batas polling habis.
- Setelah `PAID`, segarkan membership dari backend sebelum menampilkan akses Premium aktif.
- Jangan menampilkan sukses hanya karena pengguna kembali dari aplikasi bank/e-wallet.

### Urutan metode Tahap 2

1. QRIS.
2. BCA/BNI/BRI Virtual Account dan Mandiri Bill.
3. GoPay dan ShopeePay.
4. Kartu kredit/debit paling akhir.

Data kartu tidak boleh melewati backend PastiSiap kecuali scope PCI DSS telah dinilai dan dipenuhi. Untuk kartu,
pilihan yang lebih aman adalah tetap memakai Snap atau tokenisasi resmi Midtrans.js sehingga backend hanya
menerima token, bukan PAN, CVV, atau data kartu mentah.

### Kriteria masuk Tahap 2

- Tahap 1 stabil di production dan metrik kegagalan tersedia.
- Tim sudah menetapkan metode pertama yang akan dipindahkan ke Core API.
- Desain UI untuk pending, expiry, retry, dan mobile deeplink sudah disetujui.
- Kontrak penyimpanan detail provider dan kebijakan retensinya sudah direview.
- Pengujian webhook dan rekonsiliasi untuk adapter metode pertama sudah tersedia.

## Bukan ruang lingkup

- Otomasi browser, scraping, atau manipulasi `simulator.sandbox.midtrans.com`.
- Menandai pembayaran sukses secara otomatis hanya karena environment memakai Sandbox.
- Bypass pembayaran atau webhook pada production.
- Mengirim nominal dari frontend sebagai sumber harga.
- Menyimpan data kartu mentah di frontend, backend, database, atau log PastiSiap.
- Memigrasikan seluruh metode ke Core API sekaligus pada Tahap 1.

## Urutan implementasi dan pembagian pekerjaan

| Urutan | Backend | Frontend | Hasil |
| --- | --- | --- | --- |
| 1 | Finalisasi enum, mapping, allowlist, dan kontrak API | Finalisasi desain kartu metode dan state UX | Kontrak FE/BE disepakati |
| 2 | Tambah migration dan field repository/DTO | Siapkan model TypeScript dan API client | Data metode dapat disimpan/dibaca |
| 3 | Tambah endpoint availability dan validasi | Render method picker dari availability | Metode environment tampil akurat |
| 4 | Tambah `enabled_payments` dan hash baru | Kirim metode, simpan key/order, redirect | Checkout Snap terbatas bekerja |
| 5 | Tambah unit/integration test dan observability | Tambah status, retry, expiry, dan error UX | Alur tahan terhadap kegagalan |
| 6 | Konfigurasi dan E2E Sandbox | Verifikasi mobile/desktop | Tahap 1 siap rollout |
| 7 | Rancang adapter Core API per metode | Rancang komponen QR/VA/deeplink | Persiapan Tahap 2 |

## Keputusan yang perlu dikunci sebelum coding

1. Metode Sandbox mana yang sudah aktif pada merchant staging.
2. Apakah rollout awal mewajibkan metode pada request atau membutuhkan masa kompatibilitas kontrak lama.
3. Route frontend final untuk status pembayaran dan nilai `MIDTRANS_FINISH_REDIRECT_URL`.
4. Metode pertama untuk proof of concept Core API; rekomendasi: QRIS.
5. Apakah kartu tetap permanen di Snap atau akan dinilai terpisah untuk tokenisasi Midtrans.js.

Dokumen kontrak frontend yang aktif tetap berada di [midtrans-payment-api.md](midtrans-payment-api.md), sedangkan
alur verifikasi backend berada di [midtrans-payment-flow.md](../backend/midtrans-payment-flow.md). Kedua dokumen
tersebut baru diperbarui saat Tahap 1 benar-benar diimplementasikan.
