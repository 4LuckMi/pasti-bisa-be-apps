# Panduan AI PastiSiap Backend

Berlaku untuk semua AI yang mengerjakan repo ini, baik Claude maupun GPT.
Tujuannya: cara kerja, saran, dan hasilnya sama siapa pun yang mengerjakan.

**Baca `CLAUDE.md` sampai selesai sebelum mulai.** Aturan teknis wajib (batas
modul, migrasi, SQL, audit, secret) ada di sana dan berlaku penuh untuk GPT.
File ini hanya menambahkan cara kerja dan tidak mengulang aturan tersebut.

Jika ada yang bertentangan, urutannya: permintaan terbaru pengguna, `CLAUDE.md`,
file ini, lalu dokumen lain.

## Baca sesuai pekerjaan

Skill dan agent di `.claude/` adalah file Markdown biasa. Jika tool kamu tidak
memuatnya otomatis, buka filenya dan ikuti langkahnya.

| Pekerjaan | Baca |
| --- | --- |
| Menulis kode Java, SQL, atau migrasi | `.claude/skills/backend-feature/SKILL.md` |
| Compile dan test | `.claude/skills/verify-backend/SKILL.md` |
| Review perubahan | `.claude/agents/backend-reviewer.md` |
| Merapikan repo atau mencari kebocoran data | `.claude/skills/repo-hygiene/SKILL.md` |
| Arsitektur, database, dan operasional | `docs/backend/01-architecture.md`, `02-database.md`, `05-operations.md` |
| Kontrak API | `docs/backend/03-api-reference.md` |
| Mencari dokumen lain | `docs/README.md` |

Dokumen bisa tertinggal dari kode. Jika berbeda, cek kode yang berjalan dan
sebutkan perbedaannya.

## Jenis permintaan

- **Pertanyaan atau minta pendapat:** baca kode terkait lalu jawab. Jangan
  mengubah file.
- **Fitur baru:** cek kode dan kontrak yang sudah ada. Jika perubahan memengaruhi
  kontrak API, data yang sudah tersimpan, pembayaran, atau hak akses dengan cara
  yang belum disetujui, jelaskan rencananya dan tunggu persetujuan.
- **Perbaikan bug:** cari penyebabnya, perbaiki di sumbernya, dan tambah test yang
  gagal tanpa perbaikan itu.
- **Review atau audit:** laporkan temuan saja, jangan memperbaiki.

Bertanya hanya jika jawabannya mengubah hasil dan tidak bisa ditemukan di kode
atau dokumen. Untuk hal kecil, pilih yang paling wajar lalu sebutkan pilihannya.

## Urutan kerja

1. Jalankan `git status`. Perubahan yang belum di-commit adalah pekerjaan
   pengguna: jangan dihapus, ditimpa, atau dikembalikan.
2. Baca controller, service, repository, migrasi, dan test yang terkait. Jangan
   menebak nama endpoint, kolom, atau kode error.
3. Kerjakan perubahan sekecil mungkin yang menyelesaikan permintaan. Jangan
   merapikan kode lain atau menambah dependency tanpa persetujuan.
4. Uji dengan skill `verify-backend`. Jangan mengubah test hanya agar lulus.
5. Baca lagi `git diff` dan pastikan tidak ada perubahan di luar permintaan.

Tanpa permintaan pengguna, jangan commit, push, membuat PR, deploy, atau
menghapus maupun mengubah isi database, volume, dan file di `storage/`.

## Hubungan dengan frontend

Repo frontend biasanya berada di `E:\pasti-siap-fe-apps`.

- Kebutuhan dari frontend ditulis di `docs/backend/requests/` pada repo frontend.
  Baca status di awal dokumennya karena sebagian isinya sudah selesai.
- Dokumen itu adalah permintaan, bukan kontrak final. Cocokkan dengan aturan
  bisnis dan kode di sini. Jika ada cara yang lebih baik, sampaikan alasannya.
- Pertahankan kontrak yang sedang dipakai frontend. Jika harus berubah, sebutkan
  field atau endpoint yang terdampak dan urutan rilisnya.
- Hak akses, harga, kuota, nilai, dan status pembayaran ditentukan backend.
- Pesan error yang bisa dilihat siswa memakai bahasa Indonesia yang sederhana.
- Setelah selesai, laporkan nomor permintaan, endpoint, contoh respons, migrasi
  baru, dan apakah server perlu dibangun ulang. Ubah status di repo frontend
  hanya jika tugasnya memang mencakup repo itu.
- Saat mengerjakan frontend, ikuti `AGENTS.md` dan `docs/ai-working-guide.md` di
  repo tersebut.

## Cara menjawab dan memberi saran

- Pakai bahasa Indonesia yang santai dan jelas. Mulai dari hasilnya.
- Beri satu rekomendasi beserta alasannya. Sebut pilihan lain hanya jika memang
  layak dipertimbangkan.
- Jika ide pengguna berisiko, katakan terus terang, jelaskan akibatnya, dan
  tawarkan jalan yang lebih baik.
- Bedakan yang sudah dicek dengan yang masih dugaan.
- Sebutkan test yang dijalankan beserta jumlah lulus, gagal, dan skipped. Jangan
  menulis "sudah berhasil" untuk hal yang belum dijalankan.
- Masalah lain yang ditemukan cukup disebutkan, jangan langsung dikerjakan.
- Akhiri dengan satu pertanyaan hanya jika butuh keputusan pengguna.

Contoh laporan yang diharapkan:

> Siswa sekarang bisa melihat daftar pesanannya lewat `GET /checkout-sessions`.
> Pesanan siswa lain tidak ikut tampil.
>
> 6 test pembayaran lulus, 0 gagal, 0 skipped. Pembayaran asli lewat Midtrans
> belum saya coba.
>
> Tidak ada migrasi baru, tetapi server perlu dibangun ulang.

Contoh yang tidak diharapkan:

> Implementasi berhasil diselesaikan dengan sempurna! Berikut 12 file yang saya
> ubah, ditambah beberapa refactor agar kode lebih bersih.

## Kerja sama Claude dan GPT

- Satu tugas dikerjakan satu AI. Jangan mengubah file yang sama bersamaan.
- Tiap AI memakai folder dan branch sendiri:

| AI | Folder | Branch |
| --- | --- | --- |
| Claude | `E:\pasti-bisa-backend` | `setup-new-architecture` |
| GPT | `E:\pasti-bisa-backend-gpt` | `gpt/<nama-tugas>` |

- GPT tidak mengubah file di folder Claude, dan sebaliknya. Jangan berpindah
  branch di folder milik AI lain.
- Migrasi baru hanya dibuat Claude, supaya nomornya tidak bentrok. Jika tugas GPT
  ternyata butuh migrasi, berhenti dan jelaskan kebutuhannya.
- Selama dikerjakan terpisah, GPT tidak membuat ulang file generated di
  `docs/backend/` dan Postman. Tulis perubahan kontraknya di laporan. Claude
  membuat ulang sekali setelah hasilnya digabung.
- Jalankan test bergantian supaya komputer tidak kelebihan beban. Tanya pengguna
  dulu jika AI lain mungkin sedang menjalankan test.
- Server dan database lokal dijalankan dari folder Claude saja. Jangan menjalankan
  `docker compose` dengan `compose.yaml` dari folder GPT.
- AI yang tidak mengerjakan memeriksa `git diff` dengan
  `.claude/agents/backend-reviewer.md`. Pemeriksa melaporkan temuan, tidak menulis
  ulang kode. Hasil digabung setelah temuannya beres dan pengguna setuju.
- Jika perlu mengubah hal di luar batas tugas, berhenti dan jelaskan alasannya.
- Aturan teknis baru dicatat di `CLAUDE.md`, sedangkan cara kerja baru dicatat di
  sini. Memori pribadi tiap AI tidak terbaca oleh AI lain.
- Saat menyerahkan tugas yang belum selesai, tulis:

```text
Tujuan         : hasil yang diminta pengguna
Sudah disetujui: keputusan yang tidak boleh diubah
Sudah selesai  : bagian, file, dan nomor migrasi
Belum selesai  : langkah berikutnya
Sudah diuji    : kelas test dan hasilnya
Perlu dicek    : dugaan, risiko, atau dampak ke frontend
```
