# Penyesuaian backend upload dan review petugas — 23 November 2026

Acuan: bagian terbaru `STAFF-BACKEND-NOTES.md` pada repo FE, refactor gabungan A+B.

## Perubahan yang tersedia

| Kebutuhan | Kontrak backend |
|---|---|
| Metrik kartu koleksi tanpa request tambahan per kartu | `GET /api/v1/staff/upload-history` menambah `invalidUnsavedCount`, `validUnsavedCount`, `draftCount`, `publishedCount`, `poolEligibleCount`, `snapshotToken` |
| Empat tab dengan satu snapshot | `GET /api/v1/staff/uploads/{batchId}/summary` |
| Search lintas halaman | `upload-history?search=...&examTypeId=...&stage=CORRECTION|READY|DRAFT|PUBLISHED`; filter bisa digabung dengan format/status/trashed/offset/limit |
| Header saat membuka detail langsung | Detail workbook menambah `originalName` dan `uploader:{id,displayName}`; `createdAt` sudah tersedia |
| Publish yang cocok dengan isi terakhir direview | `POST /api/v1/staff/questions/{id}/publish` sekarang menerima token versi/revisi dan alasan; `/publish-reviewed` selalu mewajibkan token |
| Koleksi upload ulang tidak kehilangan master | Filter `question-bank?batchId=...` memakai hubungan kandidat asal **dan** resolvedQuestionId, tanpa menduplikasi master |

Data lama dan field response lama dipertahankan. Migrasi V17 menambahkan view ringkasan dan relasi koleksi;
tidak mengubah isi soal, status publikasi atau hasil siswa.

## Arti hitungan dan token

- `invalidUnsavedCount`: kandidat belum disimpan dengan validationErrors tidak kosong.
- `validUnsavedCount`: kandidat belum disimpan dengan validationErrors kosong.
- `draftCount` / `publishedCount`: status **versi terbaru** master terkait koleksi, sesuai filter tab BankQuery;
  soal arsip dan withdrawn tidak masuk dua hitungan ini. Satu master dihitung sekali per koleksi.
- `poolEligibleCount`: master terkait koleksi yang masih ada di pool siswa. Revisi DRAFT dapat membuat
  publishedCount nol meskipun versi PUBLISHED sebelumnya tetap layak. Unggahan di trash mengikuti blok V16.
- `savedQuestionCount` tetap menghitung master tersimpan, termasuk master arsip; jangan dipakai sebagai draftCount.
- `snapshotToken`: token pembanding perubahan ringkasan, termasuk revisi import, versi/revisi master,
  publikasi/arsip/withdrawal dan stok pool. Bukan token otorisasi atau pengganti expectedRevision untuk mutasi.
- `revision` pada summary dan upload-history tetap **revisi import untuk trash/restore**, bukan revisi draft soal.

Summary mengembalikan `{id,originalName,sourceTitle,uploader,createdAt,revision,snapshotToken,
invalidUnsavedCount,validUnsavedCount,draftCount,publishedCount,poolEligibleCount}`.
Hitungannya mencakup seluruh koleksi, tanpa filter sheet. Daftar soal/kandidat tetap memakai pagination
dan filter sheet/subtes existing. Satu transaksi REPEATABLE_READ menjaga konsistensi respons summary/history.
Koleksi di trash memberi `410 IMPORT_TRASHED` pada endpoint summary; metadata/metrik trash tetap bisa dibaca di history.

Search menggunakan nama sumber dan nama file, tidak peka kapital, di server sebelum pagination. examTypeId
memakai question_set pada Excel dan subtest impor pada PDF. stage memilih koleksi dengan jumlah tahap tersebut
lebih dari nol; satu koleksi bisa cocok dengan beberapa stage jika tahap kerjanya bercampur.

## Publish dengan pemeriksaan konflik

Ambil `question.versionId` dan `revision` dari `GET /staff/questions/{id}/draft`, lalu kirim:

```json
{
  "expectedVersionId": "UUID versi yang benar-benar ditinjau",
  "expectedRevision": 0,
  "reason": "Isi, kunci dan pembahasan telah diperiksa"
}
```

Role QUESTION_STAFF, session dan CSRF tetap wajib. Revisi **0 valid**. Backend mengunci publikasi dan master,
memeriksa token versi/revisi, lalu memvalidasi dan menerbitkan dalam transaksi yang sama. Konflik menghasilkan
`409 REVISION_CONFLICT`; tidak ada publikasi sebagian. Request ulang untuk versi terbit yang sama aman dan
tidak menggandakan audit `QUESTION_PUBLISHED_REVIEWED`. Edit/revisi baru setelah review menolak token lama.
Alasan dicatat bersama actor dan requestId. Withdrawn tetap harus menggunakan proses republish terpisah.

Untuk kompatibilitas FE lama, POST `/publish` tanpa body atau `{}` tetap memakai perilaku legacy; **jalur ini
belum memiliki pemeriksaan token**. Jika salah satu field baru dikirim, semua field wajib lengkap, bukan
fallback ke legacy. FE terbaru sebaiknya mengirim body lengkap ke `/publish`, atau menggunakan endpoint
`/publish-reviewed` yang menolak request tanpa token. Tidak ada klaim review manusia otomatis dari kelengkapan data.

## Penyesuaian FE yang diperlukan

1. Ambil metrik kartu langsung dari upload-history; pindahkan pencarian nama ke parameter search server.
2. Ganti empat query hitungan tab dengan endpoint summary; invalidasi summary setelah koreksi/save/edit/publish/restore.
3. Gunakan metadata workbook untuk header detail dan uploader server, bukan akun yang sedang login.
4. Kirim token draft yang tampil saat petugas menyetujui publish. Saat 409, muat ulang dan minta review ulang.
5. Izinkan endpoint summary pada proxy FE jika memakai `/api/backend`; endpoint publish existing sudah dapat
   dipakai tanpa menambah route alias baru.

## Di luar penyesuaian ini

Publikasi massal tersedia melalui `POST /api/v1/staff/questions/bulk-publish`. Request wajib memakai
`Idempotency-Key`, alasan, dan maksimal 100 item berisi `questionId`, `expectedVersionId`, serta
`expectedRevision`. Operasi bersifat atomic: satu item stale/tidak valid membatalkan seluruh batch. Replay
dengan key dan payload yang sama mengembalikan `replayed: true`; payload berbeda dengan key lama ditolak
`IDEMPOTENCY_CONFLICT`. Status persetujuan reviewer terpisah belum ditambahkan. Alur
existing tetap publish per soal. Tidak ada auto-publish saat upload/save atau otomatis menerbitkan paket admin.
Kesiapan personal dan paket soal tetap merupakan kebutuhan opsional, bukan penghambat upload/review sekarang.

## Verifikasi

Tes SQL `src/test/resources/sql/staff-collection-summary.sql` memeriksa perpindahan kandidat → draft → terbit,
revisi draft dengan versi terbit lama, perubahan token, arsip/withdrawal serta relasi upload ulang tanpa duplikasi.
Tes integrasi HTTP dan tes kontrak publish ditambahkan. Hasil pengujian dicatat terpisah dari penerapan migrasi
ke database aplikasi yang sedang berjalan.
