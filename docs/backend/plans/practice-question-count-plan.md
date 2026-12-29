# Plan: jumlah soal per sesi latihan

Status: selesai dikerjakan 29 Desember 2026 (migrasi V48).
Desain: [canvas](https://claude.ai/artifact/6PjczjH8xXBMeKZjyidUNA).

## Keadaan sekarang

- Halaman siswa selalu memulai `min(50, stok)` soal. Siswa dan admin tidak bisa mengubahnya.
- Backend membagi jumlah itu rata antar subtes (`practiceSectionCounts`).
- Endpoint mulai latihan sudah menerima `questionCount` 1–50 dan `subtestId`, tetapi frontend tidak menawarkannya.
- Halaman siswa menampilkan stok tiap subtes (misalnya 100, 100, 70), padahal sesinya 50 soal.

## Perubahan alur

Tidak ada menu atau persetujuan baru. Langkah publish yang sudah ada mendapat satu isian.

1. Petugas mengunggah dan mengajukan soal (tetap).
2. Admin menyetujui isi soal (tetap).
3. Admin mengisi jumlah soal per subtes, lalu publish (**berubah**).
4. Siswa memilih jumlah soal sampai batas tersebut (**berubah**).

Jumlah berlaku per sesi, bukan membatasi bank soal. Soal tetap diambil dari semua soal yang disetujui,
dan yang belum pernah dikerjakan siswa didahulukan (`RECYCLE_OLDEST`, sudah ada).

## Aturan

- Angka 0 berarti subtes tidak ikut. Total minimal 1 dan maksimal 50 per sesi.
- Jumlah per subtes tidak boleh melebihi soal yang disetujui saat disimpan.
- Mengubah jumlah tidak memengaruhi sesi yang sudah dimulai.
- Jika stok kemudian berkurang, sesi memakai soal yang tersisa dan admin melihat peringatan.
  Halaman siswa selalu menampilkan jumlah yang benar-benar tersedia.
- Menarik sumber menyimpan pengaturan, sehingga publish ulang tidak mulai dari kosong.
- Paket tryout tidak berubah.

## Pekerjaan

**Backend**

- Migrasi baru: tabel `question_set_practice_section(question_set_id, subtest_id, question_count)`.
- `PATCH /admin/question-sets/{id}/publication` menerima `practiceSections`. Jika kosong, pengaturan tersimpan dipakai lagi,
  atau dibagi rata maksimal 50 jika belum pernah diatur.
  Endpoint yang sama dipakai untuk mengubah jumlah pada sumber yang sudah terbit.
- `GET /admin/question-sets/{id}/availability` mengembalikan stok dan jumlah per subtes.
- Detail latihan siswa mengembalikan jumlah per sesi. Mulai sesi memakai pengaturan admin, bukan bagi rata.
- Audit, test, dokumentasi API, dan Postman.

**Frontend**

- Halaman `/admin/paket/sumber/{id}` dengan pemetaan seperti paket tryout menggantikan dialog Publish. Dialog Tarik tetap.
- Daftar sumber menampilkan jumlah per sesi dan tombol "Ubah jumlah".
- Halaman latihan siswa mengikuti jumlah dari backend.

Latihan per topik (`/practice/topics`) sudah punya jumlah sendiri dan tidak dipakai halaman latihan saat ini,
jadi tidak termasuk.

## Keputusan

| Pertanyaan | Hasil |
| --- | --- |
| Siapa yang menentukan jumlah? | Admin menentukan batas per subtes, siswa memilih 10, 20, 30, dan seterusnya sampai batas itu (3B). |
| Arti "jumlah soal"? | Per sesi. |
| Batas per sesi? | Tetap 50. |
| Card per jumlah soal? | Tidak. Satu card per sumber, jumlah dipilih di halaman detail. |
