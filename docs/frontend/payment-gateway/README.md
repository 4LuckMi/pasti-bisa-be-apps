# Integrasi payment gateway untuk frontend

Salin `payment-client.mjs` ke proyek frontend. Modul ES ini memakai `fetch` dan `sessionStorage` bawaan browser. Contoh mengasumsikan satu pembelian yang sedang ditangani per akun per tab. Siapkan route kembali, misalnya `/pembayaran/status`, lalu gunakan route itu sebagai URL kembali di konfigurasi Snap staging.

- [Dokumentasi HTML Payment Gateway](index.html)
- [Kontrak API, contoh JSON, dan validasi frontend](api-contract.md)
- [Modul JavaScript untuk frontend](payment-client.mjs)

## Halaman paket

Setelah siswa login, buat client dengan ID akun dari sesi aplikasi. Gunakan `listPlans()` untuk mengisi daftar paket. Tampilkan tombol Bayar hanya untuk paket dengan mata uang `IDR` dan harga bilangan bulat positif. Hubungkan tombol ke `pay(plan.id)` dan nonaktifkan selama request masih berjalan.

```js
import { createPaymentClient, canOpenSnap } from "./payment-client.mjs";

const payment = createPaymentClient({ accountId: currentUser.id });
const returnPath = "/pembayaran/status";
const { items: plans } = await payment.listPlans();

async function pay(planId) {
  const order = await payment.checkout(planId);
  if (canOpenSnap(order)) {
    window.location.assign(order.redirectUrl);
    return;
  }
  window.location.assign(returnPath);
}
```

Saat request gagal, tombol **Coba lagi** memanggil `pay(planId)` dengan paket yang sama. Modul mengambil CSRF terbaru dan memakai key checkout yang tersimpan. Jika siswa memulai pembelian baru setelah order akhir, panggil `payment.clearCheckout()` sebelum `pay(planId)`. Untuk order pending yang sudah punya URL, gunakan `getCheckout(orderId)` dan buka kembali hanya saat `canOpenSnap(order)` bernilai benar. Memulai pembelian baru setelah melepas catatan lokal sebaiknya menjadi tindakan eksplisit, karena order lama dapat masih menunggu pembayaran.

## Halaman status pembayaran

Ambil ID order dari URL internal aplikasi jika rute tersebut menyertakannya. Untuk kembali dari Snap pada tab yang sama, gunakan ID yang disimpan oleh client. Contoh berikut mulai memeriksa setelah akun tersedia. Sambungkan fungsi `renderPaymentStatus`, `renderMembership`, dan `showStatusCheckButton` ke komponen halaman.

```js
import { createPaymentClient } from "./payment-client.mjs";

const payment = createPaymentClient({ accountId: currentUser.id });
const orderId = payment.currentCheckout()?.orderId;
const checks = new AbortController();

if (orderId) {
  const result = await payment.pollPayment(orderId, {
    signal: checks.signal,
    onStatus: renderPaymentStatus,
  });

  if (result.status === "PAID") {
    renderMembership(await payment.getMembership({ signal: checks.signal }));
  } else if (result.status === "PENDING") {
    showStatusCheckButton(async () => {
      const latest = await payment.getPayment(orderId, { signal: checks.signal });
      renderPaymentStatus(latest);
      if (latest.status === "PAID") {
        renderMembership(await payment.getMembership({ signal: checks.signal }));
      }
    });
  }
}
```

Saat komponen dilepas, panggil `checks.abort()`. Tangani error API di komponen yang memanggil modul. Jika sesi berakhir, arahkan siswa ke login lalu lanjutkan route status dengan ID order yang sama. Jika halaman dibuka di tab baru, gunakan ID dari route internal atau arahkan siswa kembali ke halaman pembayaran yang mencatat order.

## Uji integrasi di staging

1. Login sebagai siswa, ambil katalog, pilih paket, lalu buka Snap dari `redirectUrl`.
2. Simulasikan respons checkout terputus. Tombol **Coba lagi** harus mengirim key yang sama dan membuka ulang order yang sama ketika checkout sudah tersedia.
3. Selesaikan pembayaran Sandbox. Halaman status bisa menampilkan `PENDING` terlebih dahulu. Saat backend mengembalikan `PAID`, tampilan membership harus diperbarui.
4. Bangun ulang halaman status setelah reload dan pastikan halaman membaca order yang sama. Uji juga pembayaran kedaluwarsa serta akses order dari akun lain.
