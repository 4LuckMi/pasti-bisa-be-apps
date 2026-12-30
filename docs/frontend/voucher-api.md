# API voucher Premium

Voucher memberi potongan nominal dalam rupiah untuk satu paket Premium. Kontrak ini mencakup pengelolaan voucher oleh admin dan pemakaiannya saat checkout Midtrans oleh pelanggan.

- Backend Docker lokal: `http://localhost:8080`
- Semua path di bawah memakai awalan `/api/v1`. Ganti origin dengan origin backend pada environment yang dipakai frontend.
- Semua nominal IDR berupa bilangan bulat dalam rupiah. `10000` berarti Rp10.000.

## Sesi dan CSRF

- Endpoint admin memakai sesi dengan role `PLATFORM_ADMIN`. Endpoint checkout dan status pembayaran memakai sesi `CUSTOMER`.
- Sertakan cookie sesi pada setiap request. Jika memakai `fetch`, gunakan `credentials: "include"`.
- Sebelum `POST`, `PATCH`, atau `DELETE`, panggil `GET /api/v1/csrf` dengan sesi yang sama. Respons mengembalikan `headerName` dan `token`. Gunakan nama header sesuai respons, biasanya `X-CSRF-TOKEN`.
- Request dengan body JSON memakai `Content-Type: application/json`. `DELETE /api/v1/admin/vouchers/{id}` cukup mengirim cookie dan header CSRF.

## Endpoint admin

| Method dan path | Respons |
| --- | --- |
| `GET /api/v1/admin/vouchers?offset=0&limit=20&includeArchived=false` | `200 OK` dengan `{ items, total, offset, limit }`. |
| `GET /api/v1/admin/vouchers/{id}` | `200 OK` dengan detail voucher berdasarkan UUID, termasuk voucher yang sudah diarsipkan. |
| `POST /api/v1/admin/vouchers` | `201 Created` dengan detail voucher baru. |
| `PATCH /api/v1/admin/vouchers/{id}` | `200 OK` dengan detail terbaru. |
| `DELETE /api/v1/admin/vouchers/{id}` | `204 No Content`. Mengarsipkan voucher dan mempertahankan riwayat pemakaian. |
| `GET /api/v1/admin/plans?offset=0&limit=20` | Daftar paket untuk mengisi pilihan `planId` di form admin. |

Pada daftar voucher, `offset` minimal `0` dan default `0`. `limit` berada di rentang `1–100` dan default `20`. Daftar diurutkan dari voucher terbaru. Gunakan `includeArchived=true` untuk menyertakan voucher arsip. Daftar default tetap menampilkan voucher nonaktif yang belum diarsipkan.

### Buat voucher

Kirim seluruh field berikut. Ambil `planId` dari katalog admin pada environment yang sedang dipakai. Contoh membuat kode baru `PROMO10K` pada paket IDR seharga Rp50.000. Sesuaikan tanggal promonya sebelum mencoba.

```json
{
  "code": "PROMO10K",
  "planId": "47fa4a81-a31f-47ce-9ebc-23048aa50702",
  "discountMinor": 10000,
  "startsAt": "2027-01-01T00:00:00+07:00",
  "endsAt": "2027-02-01T00:00:00+07:00",
  "totalQuota": 100,
  "perAccountLimit": 1,
  "active": true,
  "reason": "Promo Premium Januari"
}
```

| Field | Validasi |
| --- | --- |
| `code` | String wajib. Setelah spasi awal dan akhir dipangkas serta huruf diubah ke kapital, formatnya `[A-Z0-9][A-Z0-9_-]{1,39}`. Batasi input mentah maksimal 40 karakter. Kode unik di seluruh voucher, termasuk arsip. |
| `planId` | UUID paket IDR yang sudah ada. Voucher berlaku untuk UUID paket tersebut. Paket harus aktif agar bisa dibeli saat checkout. |
| `discountMinor` | Bilangan bulat positif dan lebih kecil dari harga paket. |
| `startsAt`, `endsAt` | Timestamp ISO 8601 dengan zona waktu. `endsAt > startsAt`. Voucher berlaku mulai `startsAt` hingga sebelum `endsAt`. |
| `totalQuota` | Bilangan bulat positif. |
| `perAccountLimit` | Bilangan bulat dari `1` sampai `totalQuota`. Reservasi dan pemakaian yang sudah tercatat sama-sama dihitung terhadap batas akun. |
| `active` | Boolean wajib. Hanya voucher aktif yang bisa dipakai pada checkout baru. |
| `showToStudents` | Boolean opsional, default `false`. Jika `true`, voucher muncul di `GET /users/current/voucher-offers`. |
| `showBanner`, `showPopup` | Boolean opsional, default `true`. Minimal satu harus `true` jika `showToStudents` aktif. |
| `repeatAfterDays` | Bilangan bulat `1–365` atau `null`, default `3`. Jeda hari sebelum popup tampil lagi setelah ditutup. `null` berarti sekali saja. |
| `reason` | Teks wajib, minimal satu karakter selain spasi, maksimal 500 karakter. Tersimpan di audit log. |

### Ubah atau arsipkan voucher

`PATCH` mengubah field yang dikirim. Field yang dilewati atau bernilai `null` mempertahankan nilai sebelumnya. `reason` tetap wajib. Field yang bisa diubah adalah `planId`, `discountMinor`, `startsAt`, `endsAt`, `totalQuota`, `perAccountLimit`, `active`, `showToStudents`, `showBanner`, `showPopup`, dan `repeatAfterDays`. Kode voucher bersifat tetap. Khusus `repeatAfterDays`, nilai `null` berarti popup cukup tampil sekali; field yang tidak dikirim mempertahankan nilai lama.

Contoh menonaktifkan promo sementara melalui `PATCH /api/v1/admin/vouchers/{id}`.

```json
{
  "active": false,
  "reason": "Promo dihentikan sementara"
}
```

Gunakan `DELETE` untuk mengarsipkan permanen melalui API. Backend menetapkan `active=false` dan `archivedAt`. Mengarsipkan ulang voucher yang sama mengembalikan `204`. Perubahan admin berlaku pada checkout baru. Order yang sudah dibuat tetap menyimpan harga dan potongan awal. Jika kuota total diturunkan, reservasi dan pemakaian yang sudah tercatat tetap dihitung.

### Bentuk respons

`POST`, `GET` detail, dan `PATCH` mengembalikan objek berikut. `GET` daftar memakai objek yang sama di setiap elemen `items`.

```json
{
  "id": "6abca971-395a-47df-a45f-98433ac686d5",
  "code": "PROMO10K",
  "planId": "47fa4a81-a31f-47ce-9ebc-23048aa50702",
  "discountMinor": 10000,
  "startsAt": "2026-12-31T17:00:00Z",
  "endsAt": "2027-01-31T17:00:00Z",
  "totalQuota": 100,
  "perAccountLimit": 1,
  "active": true,
  "archivedAt": null,
  "reserved": 0,
  "used": 0,
  "available": 100,
  "showToStudents": false,
  "showBanner": true,
  "showPopup": true,
  "repeatAfterDays": 3
}
```

`reserved` adalah kuota yang ditahan oleh order, `used` adalah pemakaian yang tercatat, dan `available` dihitung sebagai `max(0, totalQuota - reserved - used)`. Nilai `available` menunjukkan jumlah kuota. Status aktif, periode, kecocokan paket, dan batas akun tetap menentukan apakah pelanggan dapat menggunakannya.

## Voucher yang ditampilkan ke siswa

`GET /api/v1/users/current/voucher-offers` memakai sesi `CUSTOMER`. Isinya voucher aktif dengan `showToStudents=true` yang masih dalam masa berlaku, paketnya masih dijual, kuotanya tersisa, dan batas akun ini belum habis. Urutannya dari potongan terbesar. Akun Premium mendapat `items` kosong.

```json
{
  "items": [
    {
      "code": "PROMO10K",
      "discountMinor": 10000,
      "endsAt": "2027-01-31T17:00:00Z",
      "showBanner": true,
      "showPopup": true,
      "repeatAfterDays": 3,
      "plan": {
        "id": "47fa4a81-a31f-47ce-9ebc-23048aa50702",
        "name": "Premium 1 bulan",
        "months": 1,
        "amountMinor": 50000,
        "currency": "IDR"
      }
    }
  ]
}
```

Voucher yang tidak ditampilkan tetap bisa dipakai saat checkout dengan mengetik kodenya.

## Pakai voucher saat checkout

1. Ambil paket dari `GET /api/v1/plans` (bisa dibaca tanpa login) dan metode aktif dari `GET /api/v1/payment-methods`.
2. Saat pelanggan menekan tombol bayar, kirim `POST /api/v1/checkout-sessions` dengan kode opsional `voucherCode`. Jika pelanggan mengosongkan input voucher, abaikan field tersebut. Checkout adalah titik validasi voucher dan sekaligus membuat order serta reservasi jika valid.
3. Buat `Idempotency-Key` sekali untuk setiap percobaan pembelian baru. Gunakan kembali key yang sama saat retry termasuk ketika koneksi putus atau provider mengembalikan `502`. Gunakan key baru saat pelanggan mengganti paket, metode, atau voucher. Key berisi 8–128 karakter dari himpunan `[A-Za-z0-9._:-]`.
4. Gunakan `amountMinor` dari respons untuk nominal bayar. Tampilkan `voucher.originalAmountMinor` dan `voucher.discountMinor` ketika objek `voucher` tersedia.
5. Untuk `SNAP_REDIRECT`, buka `redirectUrl` saat order masih `PENDING`. Untuk `CORE_API`, render `presentation`. QRIS memakai `presentation.imageUrl` untuk mengambil gambar melalui backend dengan cookie sesi.
6. Baca `GET /api/v1/payments/{id}` untuk status resmi. Saat masih `PENDING`, frontend juga dapat memanggil `POST /api/v1/payments/{id}/refresh` dengan CSRF. Tampilkan akses Premium aktif setelah backend melaporkan `PAID` beserta `accessGrant`.

Contoh request untuk paket lokal Rp50.000. Gunakan metode yang aktif pada target environment. Field `paymentMethod` wajib jika pemilihan metode aktif di `GET /api/v1/payment-methods`.

```http
POST /api/v1/checkout-sessions HTTP/1.1
Content-Type: application/json
X-CSRF-TOKEN: <token sesi pelanggan>
Idempotency-Key: 923efcc3-5bce-457e-b23d-f9af47435b24

{
  "planId": "47fa4a81-a31f-47ce-9ebc-23048aa50702",
  "paymentMethod": "QRIS",
  "voucherCode": "HEMAT10K"
}
```

Potongan respons `201 Created` untuk QRIS Core API pada lingkungan lokal.

```json
{
  "id": "511af0f9-8218-4524-93f1-2bfd039f3d64",
  "status": "PENDING",
  "planName": "Premium 1 bulan",
  "planMonths": 1,
  "paymentMethod": "QRIS",
  "paymentFlow": "CORE_API",
  "amountMinor": 40000,
  "currency": "IDR",
  "presentation": {
    "type": "QR_CODE",
    "imageUrl": "/api/v1/checkout-sessions/511af0f9-8218-4524-93f1-2bfd039f3d64/qr",
    "downloadUrl": "/api/v1/checkout-sessions/511af0f9-8218-4524-93f1-2bfd039f3d64/qr?download=true"
  },
  "voucher": {
    "code": "HEMAT10K",
    "originalAmountMinor": 50000,
    "discountMinor": 10000
  }
}
```

### Perubahan kuota

| Status order | Efek pada voucher |
| --- | --- |
| `PENDING` | `reserved` bertambah satu dan `available` berkurang satu saat reservasi dibuat. |
| `PAID` | Reservasi menjadi pemakaian. `reserved` turun satu, `used` naik satu, dan `available` tetap pada angka setelah reservasi. |
| `FAILED`, `CANCELLED`, `EXPIRED` | Backend melepas reservasi setelah perubahan status terkonfirmasi. Kuota yang dilepas bisa dipakai kembali sesuai aturan voucher. |

Jika Midtrans kemudian mengonfirmasi pembayaran sah pada order yang sudah berstatus terminal, backend dapat menandai order `PAID` dan mencatat pemakaian voucher. Retry checkout dan event pembayaran duplikat untuk order yang sama hanya menghasilkan satu pemakaian per order.

## Respons error

Frontend dapat memetakan `code` ke pesan atau tindakan UI. `fieldErrors` berisi error per field bila ada. Simpan `requestId` saat melaporkan masalah.

```json
{
  "code": "VOUCHER_ACCOUNT_LIMIT_REACHED",
  "message": "Account voucher limit has been reached",
  "fieldErrors": {},
  "requestId": "3d23a814-3dab-4659-86a9-183e3422fefa"
}
```

| HTTP | Kode | Penanganan frontend |
| --- | --- | --- |
| `400` | `VALIDATION_FAILED` | Tampilkan pesan pada field yang dilaporkan backend. |
| `400` | `INVALID_VOUCHER_CODE` | Minta pelanggan atau admin memperbaiki format kode. |
| `401` | `AUTHENTICATION_REQUIRED` | Minta pengguna login. |
| `403` | `CSRF_INVALID` | Ambil token CSRF baru dengan sesi yang sama sebelum mengulang. |
| `403` | `ACCESS_DENIED` | Tampilkan pembatasan akses sesuai role. |
| `404` | `VOUCHER_NOT_FOUND` | Muat ulang tabel admin jika voucher tidak ditemukan. |
| `404` | `PLAN_NOT_FOUND` | Minta pelanggan memilih lagi dari katalog paket aktif. |
| `409` | `VOUCHER_CODE_EXISTS` | Minta admin memasukkan kode baru. Kode yang diarsipkan tetap dianggap terpakai. |
| `409` | `VOUCHER_ARCHIVED` | Tampilkan voucher sebagai arsip. |
| `409` | `VOUCHER_QUOTA_EXHAUSTED` | Beri tahu pelanggan bahwa kuota sudah terpakai atau sedang ditahan. |
| `409` | `VOUCHER_ACCOUNT_LIMIT_REACHED` | Beri tahu pelanggan bahwa akun mencapai batas pemakaian atau reservasi. |
| `409` | `IDEMPOTENCY_CONFLICT` | Gunakan key baru hanya jika pengguna memang memulai percobaan berbeda. |
| `409` | `CHECKOUT_IN_PROGRESS` | Ulangi dengan key dan data yang sama setelah jeda. |
| `422` | `VOUCHER_NOT_AVAILABLE` | Minta pelanggan memeriksa kode. Error ini mencakup kode tak dikenal, voucher nonaktif atau arsip, paket berbeda, dan periode di luar masa berlaku. |
| `422` | `VOUCHER_PLAN_INVALID`, `VOUCHER_DISCOUNT_INVALID` | Periksa paket IDR dan potongan. Nominal akhir harus lebih dari nol. |
| `422` | `INVALID_VOUCHER_PERIOD`, `INVALID_VOUCHER_QUOTA` | Periksa rentang tanggal dan batas pemakaian per akun. |
| `422` | `INVALID_VOUCHER_DISPLAY` | Minta admin memilih banner, popup, atau keduanya. |
| `502` | `PAYMENT_PROVIDER_ERROR` | Pertahankan key checkout dan coba lagi. Order mungkin sudah dibuat dan masih menahan kuota. |

Lihat [kontrak pembayaran Midtrans](midtrans-payment-api.md) untuk payload pembayaran yang lengkap dan cara menampilkan Virtual Account atau e-wallet.
