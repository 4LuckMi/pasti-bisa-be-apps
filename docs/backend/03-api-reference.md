# Referensi endpoint backend

[Indeks](README.md) · [Kamus semua DTO](data-contracts.md) · [OpenAPI lengkap](openapi.json)

Snapshot 28 Desember 2026. **218 operasi controller** dicocokkan dengan runtime; **226 operasi total** mencakup logout/OAuth/Actuator/Swagger. Resource statis internal library tidak didaftar satu per satu.

## Konvensi request dan response

- Base URL lokal: `http://localhost:8080`. Semua contoh memakai ID/data sintetis; ganti dengan ID response nyata.
- Cookie `JSESSIONID` adalah session aplikasi. Tidak ada bearer access/refresh JWT untuk API ini.
- POST/PUT/PATCH/DELETE mengirim CSRF dari `GET /api/v1/csrf` dan cookie yang sama, termasuk login/register. Pengecualian hanya webhook pembayaran.
- Header Content-Type JSON untuk body JSON; upload memakai multipart dengan part metadata application/json.
- GET tidak mempunyai body kecuali dinyatakan lain. Path ID memakai UUID; position nomor mulai 1.
- Sukses dapat berupa object, array, 200 kosong, 204 kosong, redirect atau binary. Jangan selalu memanggil response.json().
- Respons error API biasanya mempunyai X-Request-ID dan envelope di bawah; exception binary/non-API dijelaskan per endpoint.
- Field camelCase/snake_case mengikuti DTO aktual. Semua key dijelaskan pada kamus DTO; tidak ada key password/token pada response user.

### Bentuk error umum

```json
{
  "code": "REVISION_CONFLICT",
  "message": "Fetch the latest question before saving again",
  "fieldErrors": {},
  "requestId": "00000000-0000-4000-8000-000000000099"
}
```

| Status | Kode umum | Makna |
|---|---|---|
| 400 | VALIDATION_FAILED / MALFORMED_JSON / INVALID_REQUEST / HTTP_400 | Body, header atau parameter tidak valid |
| 401 | AUTHENTICATION_REQUIRED / INVALID_CREDENTIALS | Session/login tidak valid |
| 403 | CSRF_INVALID / ACCESS_DENIED | Token session tidak cocok atau role tidak cukup |
| 404 | NOT_FOUND / HTTP_404 | Resource tidak ada/tidak dimiliki; asset bisa body kosong |
| 409 | Kode konflik spesifik | Quota, replay, pool, revision, status atau publish |
| 413 | FILE_TOO_LARGE / HTTP_413 | Limit file/request |
| 500 | INTERNAL_ERROR | Telusuri requestId pada log server |

Contoh fieldErrors untuk validasi: `{"email":"must be a well-formed email address"}`. Pesan validator bisa berbeda; frontend sebaiknya menggunakan status/code dan map fieldErrors.

## Indeks endpoint

| No | Method | Path | Fungsi |
|---|---|---|---|
| 1 | GET | [`/api/v1/health`](#e1) | Health aplikasi |
| 2 | GET | [`/api/v1/csrf`](#e2) | Ambil token CSRF |
| 3 | POST | [`/api/v1/auth/register`](#e3) | Registrasi password |
| 4 | POST | [`/api/v1/auth/login`](#e4) | Login password |
| 5 | POST | [`/api/v1/auth/logout`](#e5) | Logout |
| 6 | GET | [`/api/v1/users/current`](#e6) | Ringkasan akun aktif |
| 7 | GET | [`/api/v1/users/current/profile`](#e7) | Profil dan target siswa |
| 8 | PATCH | [`/api/v1/users/current/profile`](#e8) | Update profil dan target |
| 9 | GET | [`/api/v1/tryouts`](#e9) | Katalog tryout |
| 10 | GET | [`/api/v1/tryouts/{id}`](#e10) | Detail dan kesiapan katalog |
| 11 | GET | [`/api/v1/practice/topics`](#e11) | Topik practice |
| 12 | GET | [`/api/v1/practice/topics/{id}`](#e12) | Detail topik dan batas latihan |
| 13 | GET | [`/api/v1/users/current/tryout-quota`](#e13) | Kuota harian WIB |
| 14 | GET | [`/api/v1/users/current/attempts`](#e14) | Riwayat sesi sendiri |
| 15 | GET | [`/api/v1/users/current/subscription`](#e15) | Daftar subscription sendiri |
| 16 | GET | [`/api/v1/leaderboard`](#e16) | Baca leaderboard |
| 17 | POST | [`/api/v1/attempts`](#e17) | Mulai tryout |
| 18 | POST | [`/api/v1/practice/attempts`](#e18) | Mulai practice |
| 19 | GET | [`/api/v1/users/current/attempts/active`](#e19) | Resume sesi aktif |
| 20 | GET | [`/api/v1/users/current/attempts/{id}`](#e20) | Navigator dan status sesi |
| 21 | GET | [`/api/v1/users/current/attempts/{attemptId}/questions/{position}`](#e21) | Baca satu soal dalam sesi |
| 22 | GET | [`/api/v1/users/current/attempts/{attemptId}/questions/{position}/assets/{assetId}`](#e22) | Baca asset privat soal |
| 23 | PUT | [`/api/v1/users/current/attempts/{id}/answers/{position}`](#e23) | Simpan jawaban/revision |
| 24 | POST | [`/api/v1/users/current/attempts/{id}/finalize`](#e24) | Submit atau abandon |
| 25 | GET | [`/api/v1/users/current/attempts/{id}/result`](#e25) | Status dan hasil scoring |
| 26 | GET | [`/api/v1/users/current/attempts/{id}/review`](#e26) | Review seluruh soal |
| 27 | GET | [`/api/v1/staff/taxonomy`](#e27) | Taksonomi aktif untuk petugas |
| 28 | POST | [`/api/v1/staff/imports`](#e28) | Upload sumber PDF |
| 29 | GET | [`/api/v1/staff/imports`](#e29) | Daftar riwayat impor |
| 30 | GET | [`/api/v1/staff/imports/{id}`](#e30) | Status batch dan job |
| 31 | GET | [`/api/v1/staff/imports/{id}/candidates`](#e31) | Daftar kandidat ekstraksi |
| 32 | PATCH | [`/api/v1/staff/imports/{id}/candidates/{candidateId}`](#e32) | Koreksi satu kandidat |
| 33 | POST | [`/api/v1/staff/imports/{id}/candidates/{candidateId}/save`](#e33) | Kandidat menjadi draft master |
| 34 | GET | [`/api/v1/staff/imports/{id}/source`](#e34) | Download PDF sumber |
| 35 | POST | [`/api/v1/staff/questions`](#e35) | Buat soal manual |
| 36 | GET | [`/api/v1/staff/questions`](#e36) | Cari master soal |
| 37 | GET | [`/api/v1/staff/questions/{id}`](#e37) | Detail master terbaru |
| 38 | POST | [`/api/v1/staff/questions/{id}/versions`](#e38) | Buat versi draft baru |
| 39 | POST | [`/api/v1/staff/questions/{id}/publish`](#e39) | Publish versi terbaru |
| 40 | POST | [`/api/v1/staff/questions/{id}/archive`](#e40) | Arsip keluarga soal |
| 41 | GET | [`/oauth2/authorization/google`](#e41) | Mulai login Google |
| 42 | GET | [`/login/oauth2/code/google`](#e42) | Callback Google |
| 43 | GET | [`/actuator/health`](#e43) | Health komponen |
| 44 | GET | [`/actuator/info`](#e44) | Info Actuator |
| 45 | GET | [`/actuator`](#e45) | Discovery Actuator |
| 46 | GET | [`/swagger-ui.html`](#e46) | Buka Swagger UI |
| 47 | GET | [`/api-docs`](#e47) | OpenAPI runtime |
| 48 | GET | [`/api/v1/users/current/dashboard`](#e48) | Dashboard sesuai kategori |
| 49 | GET | [`/api/v1/users/current/learning-history`](#e49) | Riwayat berhalaman |
| 50 | GET | [`/api/v1/users/current/membership`](#e50) | Ringkasan hak premium |
| 51 | GET | [`/api/v1/plans`](#e51) | Daftar paket aktif |
| 52 | GET | [`/api/v1/plans/{id}`](#e52) | Detail versi paket aktif |
| 53 | GET | [`/api/v1/catalog/tryouts`](#e53) | Katalog tryout berhalaman |
| 54 | GET | [`/api/v1/catalog/practice-topics`](#e54) | Katalog topik berhalaman |
| 55 | GET | [`/api/v1/leaderboards/cohorts`](#e55) | Pilih kelompok leaderboard |
| 56 | GET | [`/api/v1/leaderboards/cohorts/{id}/entries`](#e56) | Peringkat satu cohort |
| 57 | GET | [`/api/v1/users/current/privacy`](#e57) | Baca persetujuan leaderboard |
| 58 | PATCH | [`/api/v1/users/current/privacy`](#e58) | Ubah persetujuan leaderboard |
| 59 | GET | [`/api/v1/staff/questions/{id}/draft`](#e59) | Baca atau simpan draft |
| 60 | PUT | [`/api/v1/staff/questions/{id}/draft`](#e60) | Baca atau simpan draft |
| 61 | PUT | [`/api/v1/admin/users/{id}/roles`](#e61) | Ganti role akun |
| 62 | GET | [`/api/v1/staff/questions/{id}/versions`](#e62) | Riwayat versi master |
| 63 | POST | [`/api/v1/staff/imports/{id}/save`](#e63) | Simpan kandidat terpilih sebagai draft |
| 64 | POST | [`/api/v1/staff/imports/{id}/retry`](#e64) | Retry impor gagal |
| 65 | GET | [`/api/v1/admin/users`](#e65) | Daftar atau buat akun internal |
| 66 | POST | [`/api/v1/admin/users`](#e66) | Daftar atau buat akun internal |
| 67 | POST | [`/api/v1/admin/topics`](#e67) | Buat topik |
| 68 | POST | [`/api/v1/admin/subtests`](#e68) | Buat subtes |
| 69 | POST | [`/api/v1/admin/subscriptions/{id}/revoke`](#e69) | Cabut hak langganan |
| 70 | GET | [`/api/v1/admin/scoring-policies`](#e70) | Daftar atau buat policy skor |
| 71 | POST | [`/api/v1/admin/scoring-policies`](#e71) | Daftar atau buat policy skor |
| 72 | GET | [`/api/v1/admin/plans`](#e72) | Daftar atau buat keluarga paket |
| 73 | POST | [`/api/v1/admin/plans`](#e73) | Daftar atau buat keluarga paket |
| 74 | POST | [`/api/v1/admin/plans/{id}/versions`](#e74) | Buat revisi harga baru |
| 75 | POST | [`/api/v1/admin/orders/{id}/refunds`](#e75) | Catat permintaan refund |
| 76 | POST | [`/api/v1/admin/orders/{id}/reconcile`](#e76) | Rekonsiliasi belum dikonfigurasi |
| 77 | POST | [`/api/v1/admin/jobs/{id}/retry`](#e77) | Retry job gagal |
| 78 | POST | [`/api/v1/admin/exam-types`](#e78) | Buat jenis ujian |
| 79 | POST | [`/api/v1/admin/categories`](#e79) | Buat kategori |
| 80 | GET | [`/api/v1/admin/blueprints`](#e80) | Daftar atau buat paket tryout |
| 81 | POST | [`/api/v1/admin/blueprints`](#e81) | Daftar atau buat paket tryout |
| 82 | POST | [`/api/v1/admin/blueprints/{id}/versions`](#e82) | Buat komposisi draft baru |
| 83 | POST | [`/api/v1/admin/blueprints/{id}/versions/{versionId}/publish`](#e83) | Terbitkan versi blueprint |
| 84 | PATCH | [`/api/v1/admin/users/{id}/status`](#e84) | Suspend atau pulihkan akun |
| 85 | PATCH | [`/api/v1/admin/topics/{id}`](#e85) | Perbarui topik |
| 86 | PATCH | [`/api/v1/admin/subtests/{id}`](#e86) | Perbarui subtes |
| 87 | PATCH | [`/api/v1/admin/plans/{id}/availability`](#e87) | Buka atau hentikan penjualan |
| 88 | PATCH | [`/api/v1/admin/exam-types/{id}`](#e88) | Perbarui jenis ujian |
| 89 | PATCH | [`/api/v1/admin/categories/{id}`](#e89) | Perbarui kategori |
| 90 | PATCH | [`/api/v1/admin/blueprints/{id}/status`](#e90) | Aktifkan atau arsip katalog |
| 91 | GET | [`/api/v1/staff/questions/{id}/versions/{versionId}`](#e91) | Baca versi soal tertentu |
| 92 | GET | [`/api/v1/staff/question-bank`](#e92) | Cari master dengan pagination |
| 93 | GET | [`/api/v1/staff/pool-requirements`](#e93) | Kebutuhan stok blueprint |
| 94 | GET | [`/api/v1/staff/import-history`](#e94) | Cari riwayat unggahan |
| 95 | GET | [`/api/v1/staff/dashboard`](#e95) | Ringkasan bank soal |
| 96 | GET | [`/api/v1/staff/audit`](#e96) | Audit ruang konten |
| 97 | GET | [`/api/v1/admin/users/{id}`](#e97) | Detail akun untuk dukungan |
| 98 | GET | [`/api/v1/admin/users/{id}/attempts`](#e98) | Riwayat sesi untuk dukungan |
| 99 | GET | [`/api/v1/admin/taxonomy`](#e99) | Hierarki kategori lengkap |
| 100 | GET | [`/api/v1/admin/subscriptions`](#e100) | Daftar langganan dan grant |
| 101 | GET | [`/api/v1/admin/roles`](#e101) | Matriks peran |
| 102 | GET | [`/api/v1/admin/plans/{id}`](#e102) | Detail revisi harga |
| 103 | GET | [`/api/v1/admin/orders`](#e103) | Daftar transaksi |
| 104 | GET | [`/api/v1/admin/orders/{id}`](#e104) | Detail transaksi |
| 105 | GET | [`/api/v1/admin/jobs`](#e105) | Daftar job tersensor |
| 106 | GET | [`/api/v1/admin/dashboard`](#e106) | Ringkasan operasional |
| 107 | GET | [`/api/v1/admin/blueprints/{id}`](#e107) | Detail blueprint dan versinya |
| 108 | GET | [`/api/v1/admin/blueprints/{id}/versions/{versionId}/readiness`](#e108) | Cek kebutuhan pool |
| 109 | GET | [`/api/v1/admin/audit`](#e109) | Audit operasional |
| 110 | GET | [`/api/v1/staff/question-sets`](#e110) | Daftar sumber soal |
| 111 | POST | [`/api/v1/staff/question-sets`](#e111) | Buat sumber soal |
| 112 | GET | [`/api/v1/staff/question-sets/{id}`](#e112) | Detail sumber soal |
| 113 | PATCH | [`/api/v1/staff/question-sets/{id}/status`](#e113) | Arsip atau aktifkan sumber |
| 114 | GET | [`/api/v1/staff/question-sets/{id}/items`](#e114) | Anggota sumber soal |
| 115 | POST | [`/api/v1/staff/question-sets/{id}/items`](#e115) | Hubungkan master yang sudah ada |
| 116 | GET | [`/api/v1/staff/question-sets/{id}/template-mapping`](#e116) | Pemetaan sheet template |
| 117 | GET | [`/api/v1/staff/question-sets/{id}/template`](#e117) | Unduh template XLSX |
| 118 | POST | [`/api/v1/staff/workbook-imports`](#e118) | Upload Excel per sheet |
| 119 | GET | [`/api/v1/staff/workbook-imports`](#e119) | Daftar impor Excel |
| 120 | GET | [`/api/v1/staff/workbook-imports/{id}`](#e120) | Detail hasil impor Excel |
| 121 | GET | [`/api/v1/staff/workbook-imports/{id}/candidates`](#e121) | Preview kandidat Excel |
| 122 | PATCH | [`/api/v1/staff/workbook-imports/{id}/candidates/{candidateId}`](#e122) | Koreksi kandidat Excel |
| 123 | POST | [`/api/v1/staff/workbook-imports/{id}/save`](#e123) | Simpan kandidat Excel terpilih |
| 124 | GET | [`/api/v1/admin/question-sets`](#e124) | Daftar sumber untuk komposisi |
| 125 | GET | [`/api/v1/admin/question-sets/{id}`](#e125) | Detail metadata sumber untuk admin |
| 126 | GET | [`/api/v1/staff/questions/{id}/publication`](#e126) | Status publikasi dan revision |
| 127 | POST | [`/api/v1/staff/questions/{id}/unpublish`](#e127) | Tarik publikasi soal |
| 128 | POST | [`/api/v1/staff/questions/{id}/republish`](#e128) | Terbitkan kembali soal yang ditarik |
| 129 | GET | [`/api/v1/staff/action-queue`](#e129) | Antrean perlu tindakan |
| 130 | POST | [`/api/v1/staff/workbook-imports/{id}/retry`](#e130) | Retry workbook gagal sementara |
| 131 | GET | [`/api/v1/staff/workbook-templates`](#e131) | Template resmi per jenis ujian |
| 132 | GET | [`/api/v1/staff/workbook-templates/{id}`](#e132) | Detail template terversi |
| 133 | GET | [`/api/v1/staff/workbook-templates/{id}/download`](#e133) | Unduh template resmi |
| 134 | GET | [`/api/v1/staff/assets/{id}`](#e134) | Gambar kandidat dan master privat |
| 135 | POST | [`/api/v1/staff/workbook-imports/{id}/refresh-answer-keys`](#e135) | Baca ulang kunci Excel lama |
| 136 | GET | [`/api/v1/staff/upload-history`](#e136) | Riwayat unggahan terpadu dan tempat sampah |
| 137 | POST | [`/api/v1/staff/imports/{id}/trash`](#e137) | Buang unggahan PDF |
| 138 | POST | [`/api/v1/staff/imports/{id}/restore`](#e138) | Pulihkan unggahan PDF |
| 139 | POST | [`/api/v1/staff/workbook-imports/{id}/trash`](#e139) | Buang unggahan Excel |
| 140 | POST | [`/api/v1/staff/workbook-imports/{id}/restore`](#e140) | Pulihkan unggahan Excel |
| 141 | GET | [`/api/v1/catalog/question-sets`](#e141) | Katalog sumber soal terbit |
| 142 | GET | [`/api/v1/catalog/question-sets/{id}`](#e142) | Detail sumber dan subtes |
| 143 | POST | [`/api/v1/question-sets/{id}/attempts`](#e143) | Mulai sesi dari sumber soal |
| 144 | POST | [`/api/v1/admin/blueprints/{id}/preview-readiness`](#e144) | Preview kesiapan komposisi |
| 145 | GET | [`/api/v1/admin/blueprints/{id}/visibility`](#e145) | Diagnosa visibilitas blueprint |
| 146 | GET | [`/api/v1/admin/question-sets/{id}/availability`](#e146) | Preview dampak sumber soal |
| 147 | PATCH | [`/api/v1/admin/question-sets/{id}/status`](#e147) | Ubah status sumber dengan revision check |
| 148 | PATCH | [`/api/v1/admin/question-sets/{id}/publication`](#e148) | Terbitkan atau tarik sumber dari siswa |
| 149 | GET | [`/api/v1/staff/uploads/{id}/summary`](#e149) | Ringkasan tahap koleksi unggahan |
| 150 | POST | [`/api/v1/staff/questions/{id}/publish-reviewed`](#e150) | Publikasi setelah review ketat |
| 151 | GET | [`/api/v1/staff/workbook-imports/{id}/correction-file`](#e151) | Unduh file perbaikan |
| 152 | POST | [`/api/v1/staff/workbook-imports/{id}/submit`](#e152) | Kirim paket ke admin |
| 153 | GET | [`/api/v1/users/current/points`](#e153) | Saldo dan riwayat poin |
| 154 | GET | [`/api/v1/quota-products`](#e154) | Produk penukaran poin |
| 155 | POST | [`/api/v1/points/redemptions`](#e155) | Tukar poin dengan kuota |
| 156 | GET | [`/api/v1/admin/engagement/goals`](#e156) | Riwayat target belajar |
| 157 | POST | [`/api/v1/admin/engagement/goals`](#e157) | Atur target belajar |
| 158 | POST | [`/api/v1/admin/engagement/points/adjustments`](#e158) | Koreksi saldo poin |
| 159 | POST | [`/api/v1/leaderboards/cohorts/{cohortId}/registrations`](#e159) | Daftar event |
| 160 | GET | [`/api/v1/leaderboards/cohorts/{cohortId}/registration`](#e160) | Status pendaftaran event |
| 161 | POST | [`/api/v1/leaderboards/cohorts/{cohortId}/attempts`](#e161) | Mulai sesi event |
| 162 | POST | [`/api/v1/admin/leaderboards`](#e162) | Buat event |
| 163 | POST | [`/api/v1/admin/leaderboards/weekly-challenges`](#e163) | Buat tantangan mingguan |
| 164 | POST | [`/api/v1/admin/leaderboards/{cohortId}/open`](#e164) | Buka event |
| 165 | POST | [`/api/v1/admin/leaderboards/{cohortId}/close`](#e165) | Tutup event |
| 166 | POST | [`/api/v1/admin/leaderboards/{cohortId}/recalculate`](#e166) | Hitung peringkat |
| 167 | POST | [`/api/v1/admin/leaderboards/{cohortId}/participants/{userId}/approve`](#e167) | Loloskan peserta |
| 168 | POST | [`/api/v1/admin/leaderboards/{cohortId}/participants/{userId}/disqualify`](#e168) | Diskualifikasi peserta |
| 169 | POST | [`/api/v1/admin/leaderboards/{cohortId}/publish`](#e169) | Umumkan peringkat |
| 170 | POST | [`/api/v1/admin/engagement/leaderboards/{cohortId}/snapshots`](#e170) | Simpan pembanding peringkat |
| 171 | POST | [`/api/v1/visitor-events`](#e171) | Catat kunjungan |
| 172 | GET | [`/api/v1/admin/analytics/overview`](#e172) | Ringkasan bisnis |
| 173 | GET | [`/api/v1/admin/visitor-analytics/summary`](#e173) | Ringkasan pengunjung |
| 174 | GET | [`/api/v1/admin/visitor-analytics/events`](#e174) | Daftar kejadian pengunjung |
| 175 | GET | [`/api/v1/admin/user-analysis`](#e175) | Analisis pengguna |
| 176 | DELETE | [`/api/v1/admin/scoring-policies/{id}`](#e176) | Hapus skema penilaian |
| 177 | PATCH | [`/api/v1/admin/blueprints/{id}/metadata`](#e177) | Ubah metadata paket |
| 178 | GET | [`/api/v1/payment-methods`](#e178) | Daftar metode pembayaran |
| 179 | POST | [`/api/v1/checkout-sessions`](#e179) | Buat checkout paket |
| 180 | GET | [`/api/v1/checkout-sessions/{id}`](#e180) | Baca checkout sendiri |
| 181 | GET | [`/api/v1/checkout-sessions/{id}/qr`](#e181) | Gambar QR pembayaran |
| 182 | GET | [`/api/v1/payments/{id}`](#e182) | Status pembayaran |
| 183 | POST | [`/api/v1/payments/{id}/refresh`](#e183) | Perbarui status pembayaran |
| 184 | POST | [`/api/v1/payments/webhooks/midtrans`](#e184) | Notifikasi Midtrans |
| 185 | GET | [`/api/v1/admin/vouchers`](#e185) | Daftar voucher |
| 186 | GET | [`/api/v1/admin/vouchers/{id}`](#e186) | Detail voucher |
| 187 | POST | [`/api/v1/admin/vouchers`](#e187) | Buat voucher |
| 188 | PATCH | [`/api/v1/admin/vouchers/{id}`](#e188) | Ubah voucher |
| 189 | DELETE | [`/api/v1/admin/vouchers/{id}`](#e189) | Arsipkan voucher |
| 190 | GET | [`/api/v1/users/current/initial-assessment`](#e190) | Status asesmen terakhir |
| 191 | GET | [`/api/v1/users/current/initial-assessments/{examTypeId}`](#e191) | Status asesmen per jenis ujian |
| 192 | POST | [`/api/v1/initial-assessments/attempts`](#e192) | Mulai asesmen tanpa memilih jenis ujian |
| 193 | POST | [`/api/v1/initial-assessments/{examTypeId}/attempts`](#e193) | Mulai asesmen per jenis ujian |
| 194 | GET | [`/api/v1/initial-assessments/attempts/{id}`](#e194) | Sesi asesmen |
| 195 | PUT | [`/api/v1/initial-assessments/attempts/{id}/answers/{position}`](#e195) | Simpan jawaban asesmen |
| 196 | POST | [`/api/v1/initial-assessments/attempts/{id}/finalize`](#e196) | Selesaikan asesmen |
| 197 | GET | [`/api/v1/initial-assessments/attempts/{id}/result`](#e197) | Hasil asesmen |
| 198 | GET | [`/api/v1/staff/initial-assessments`](#e198) | Daftar versi asesmen |
| 199 | GET | [`/api/v1/staff/initial-assessments/question-options`](#e199) | Cari soal untuk asesmen |
| 200 | GET | [`/api/v1/staff/initial-assessments/{id}`](#e200) | Detail versi asesmen |
| 201 | POST | [`/api/v1/staff/initial-assessments`](#e201) | Buat draft asesmen |
| 202 | POST | [`/api/v1/staff/initial-assessments/{id}/publish`](#e202) | Terbitkan asesmen |
| 203 | GET | [`/api/v1/admin/initial-assessments`](#e203) | Daftar versi asesmen untuk admin |
| 204 | GET | [`/api/v1/admin/initial-assessments/{id}`](#e204) | Detail asesmen untuk admin |
| 205 | POST | [`/api/v1/staff/question-sets/{questionSetId}/releases/preview`](#e205) | Pratinjau isi rilis |
| 206 | POST | [`/api/v1/staff/question-sets/{questionSetId}/releases`](#e206) | Buat draft rilis |
| 207 | GET | [`/api/v1/staff/question-sets/{questionSetId}/releases`](#e207) | Daftar rilis satu sumber |
| 208 | GET | [`/api/v1/staff/question-sets/{questionSetId}/releases/{releaseId}`](#e208) | Detail rilis |
| 209 | GET | [`/api/v1/staff/question-sets/{questionSetId}/releases/{releaseId}/items`](#e209) | Isi rilis |
| 210 | POST | [`/api/v1/staff/question-sets/{questionSetId}/releases/{releaseId}/submit`](#e210) | Kirim rilis ke admin |
| 211 | GET | [`/api/v1/admin/question-set-releases`](#e211) | Antrean persetujuan rilis |
| 212 | GET | [`/api/v1/admin/question-set-releases/{id}`](#e212) | Detail rilis untuk admin |
| 213 | GET | [`/api/v1/admin/question-set-releases/{id}/items`](#e213) | Isi rilis untuk admin |
| 214 | POST | [`/api/v1/admin/question-set-releases/{id}/approve`](#e214) | Setujui rilis |
| 215 | POST | [`/api/v1/admin/question-set-releases/{id}/reject`](#e215) | Tolak rilis |
| 216 | POST | [`/api/v1/staff/questions/bulk-publish`](#e216) | Terbitkan banyak soal |
| 217 | POST | [`/api/v1/staff/blueprints/{blueprintId}/versions/{versionId}/form-sets`](#e217) | Buat form set |
| 218 | GET | [`/api/v1/staff/blueprint-versions/{versionId}/form-sets`](#e218) | Daftar form set |
| 219 | GET | [`/api/v1/staff/form-sets/{id}`](#e219) | Detail form set |
| 220 | POST | [`/api/v1/users/current/attempts/{id}/integrity-events`](#e220) | Catat pelanggaran sesi tryout |
| 221 | GET | [`/api/v1/practice/categories`](#e221) | Kategori latihan campuran |
| 222 | GET | [`/api/v1/admin/practice-limits`](#e222) | Batas soal latihan per jenis ujian |
| 223 | PUT | [`/api/v1/admin/practice-limits/{examTypeId}`](#e223) | Ubah batas soal latihan |
| 224 | GET | [`/api/v1/users/current/voucher-offers`](#e224) | Voucher yang ditampilkan ke siswa |
| 225 | GET | [`/api/v1/users/current/trial-result`](#e225) | Baca skor coba 5 soal |
| 226 | PUT | [`/api/v1/users/current/trial-result`](#e226) | Simpan skor coba 5 soal |

## Publik dan identity

<a id="e1"></a>
### 1. Health aplikasi

**GET `/api/v1/health`**

Memeriksa proses API dan waktu UTC. Ini bukan pemeriksaan lengkap semua dependency.

Akses: **Publik**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/health HTTP/1.1
Host: localhost:8080
```

Body request: **tidak ada**.

#### Response

Schema: [ServiceStatus](data-contracts.md#servicestatus).

```json
{
  "status": "UP",
  "service": "pastisiap-backend",
  "timestamp": "2026-11-19T07:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e2"></a>
### 2. Ambil token CSRF

**GET `/api/v1/csrf`**

Membuat/menggunakan session dan memberikan headerName serta token untuk mutasi.

Akses: **Publik**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/csrf HTTP/1.1
Host: localhost:8080
```

Body request: **tidak ada**.

#### Response

Schema: [CsrfResponse](data-contracts.md#csrfresponse).

```json
{
  "headerName": "X-CSRF-TOKEN",
  "token": "example-csrf-token"
}
```

- Simpan cookie dari respons; kirim token dengan cookie session yang sama. Token contoh dalam dokumen tidak dapat dipakai.

#### Error/kondisi yang perlu ditangani

- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e3"></a>
### 3. Registrasi password

**POST `/api/v1/auth/register`**

Membuat SISWA dengan role CUSTOMER dan login otomatis.

Akses: **Publik**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/auth/register HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [RegisterRequest](data-contracts.md#registerrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "email": "siswa@example.com",
  "displayName": "Nama Siswa",
  "password": "PasswordAman123!"
}
```

#### Response

Schema: [AuthResponse](data-contracts.md#authresponse).

```json
{
  "user": {
    "id": "00000000-0000-4000-8000-000000000001",
    "email": "siswa@example.com",
    "displayName": "Nama Siswa",
    "userType": "SISWA",
    "roles": [
      "CUSTOMER"
    ]
  }
}
```

- Password 8–72 karakter dan maksimal 72 byte. Kata sandi yang umum ditolak dengan 400 VALIDATION_FAILED pada fieldErrors.password. Login tetap menerima kata sandi lama.
- Aturan lain: displayName 2–120, email valid maksimal 320. Tidak menerima pilihan role/userType/premium.
- Respons membuat/merotasi cookie session. Tidak ada accessToken atau refreshToken.

#### Error/kondisi yang perlu ditangani

- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 EMAIL_ALREADY_REGISTERED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e4"></a>
### 4. Login password

**POST `/api/v1/auth/login`**

Memverifikasi email/password lalu membentuk session.

Akses: **Publik**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/auth/login HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [LoginRequest](data-contracts.md#loginrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "email": "siswa@example.com",
  "password": "PasswordAman123!"
}
```

#### Response

Schema: [AuthResponse](data-contracts.md#authresponse).

```json
{
  "user": {
    "id": "00000000-0000-4000-8000-000000000001",
    "email": "siswa@example.com",
    "displayName": "Nama Siswa",
    "userType": "SISWA",
    "roles": [
      "CUSTOMER"
    ]
  }
}
```

- Login password untuk akun SSO tanpa password tidak tersedia. Email dinormalisasi oleh service.

#### Error/kondisi yang perlu ditangani

- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 401 INVALID_CREDENTIALS.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e5"></a>
### 5. Logout

**POST `/api/v1/auth/logout`**

Ditangani filter Spring Security; menghapus session saat ini.

Akses: **Session CSRF; tidak memerlukan autentikasi aktif untuk menghapus session**. Sukses utama: **HTTP 204**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/auth/logout HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

HTTP 204, **body kosong**.

- Body respons kosong; jangan memanggil response.json(). Logout juga bisa mengembalikan 204 jika tidak ada autentikasi aktif, selama CSRF valid.

#### Error/kondisi yang perlu ditangani

- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Profil dan read API siswa

<a id="e6"></a>
### 6. Ringkasan akun aktif

**GET `/api/v1/users/current`**

Membaca akun dari principal session, tanpa user ID dari client.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [UserProfileResponse](data-contracts.md#userprofileresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "siswa@example.com",
  "displayName": "Nama Siswa",
  "userType": "SISWA",
  "roles": [
    "CUSTOMER"
  ]
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e7"></a>
### 7. Profil dan target siswa

**GET `/api/v1/users/current/profile`**

Membaca sekolah, kelas, target dan skor sasaran.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/profile HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [StudentProfileResponse](data-contracts.md#studentprofileresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "siswa@example.com",
  "displayName": "Nama Siswa",
  "userType": "SISWA",
  "schoolName": "SMA Negeri 1 Bandung",
  "schoolGrade": "XII",
  "leaderboardOptIn": false,
  "targetScore": 800,
  "targetKind": "CAMPUS",
  "targetInstitution": "Universitas Contoh",
  "targetProgram": "Informatika"
}
```

- Field sekolah/target boleh null sebelum pengguna melengkapinya. Role tersedia pada ringkasan akun, bukan response profil ini.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e8"></a>
### 8. Update profil dan target

**PATCH `/api/v1/users/current/profile`**

Partial PATCH: field yang tidak dikirim dipertahankan. Explicit null menghapus field opsional. Perubahan diserialisasi dengan lock akun.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/users/current/profile HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [UpdateStudentProfileRequest](data-contracts.md#updatestudentprofilerequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "displayName": "Nama Siswa",
  "schoolName": "SMA Negeri 1 Bandung",
  "schoolGrade": "XII",
  "targetCategory": "UTBK",
  "targetInstitution": "Universitas Contoh",
  "targetProgram": "Informatika",
  "targetScore": 800
}
```

#### Response

Schema: [StudentProfileResponse](data-contracts.md#studentprofileresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "siswa@example.com",
  "displayName": "Nama Siswa",
  "userType": "SISWA",
  "schoolName": "SMA Negeri 1 Bandung",
  "schoolGrade": "XII",
  "leaderboardOptIn": false,
  "targetScore": 800,
  "targetKind": "CAMPUS",
  "targetInstitution": "Universitas Contoh",
  "targetProgram": "Informatika"
}
```

- displayName jika dikirim harus non-null dan minimal dua karakter setelah trim. targetCategory: UTBK→CAMPUS, CPNS→CIVIL_SERVICE, KEDINASAN→ACADEMY, SEKOLAH→SCHOOL.
- Institusi, sekolah, dan kelas opsional untuk semua kategori, jadi target bisa disimpan dulu lalu dilengkapi. targetCategory:null menghapus target; targetScore dapat dihapus terpisah dengan null.
- leaderboardOptIn hanya lewat endpoint privacy; email, roles dan userType tidak bisa diedit lewat profil.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED dengan fieldErrors.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e9"></a>
### 9. Katalog tryout

**GET `/api/v1/tryouts`**

Membaca paket TRYOUT aktif, jumlah soal dan riwayat ringkas lintas versi dalam keluarga blueprint yang sama.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| category | query | Tidak | string; — |
| category | query | Tidak | string; — |

#### Contoh request

```http
GET /api/v1/tryouts?category=UTBK HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [TryoutResponse](data-contracts.md#tryoutresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000002",
    "code": "DEMO_TRYOUT",
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "exam_type": "Tes Numerik Contoh",
    "blueprint_version_id": "00000000-0000-4000-8000-000000000003",
    "duration_seconds": 5400,
    "question_count": 3,
    "attempt_count": 0,
    "latest_score": null,
    "latest_completed_at": null
  }
]
```

- Array kosong valid. attempt_count dan latest_score tetap mencakup sesi versi blueprint sebelumnya; blueprint_version_id menunjuk versi aktif.
- Beberapa key sengaja snake_case, sesuai DTO legacy.
- Skor sesi EVENT dan WEEKLY_CHALLENGE belum dihitung di sini sampai peringkat diumumkan.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e10"></a>
### 10. Detail dan kesiapan katalog

**GET `/api/v1/tryouts/{id}`**

Menampilkan durasi, metode/skala dan kapasitas pool section.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/tryouts/00000000-0000-4000-8000-000000000002 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [TryoutDetail](data-contracts.md#tryoutdetail).

```json
{
  "id": "00000000-0000-4000-8000-000000000002",
  "title": "Tryout UTBK - Contoh",
  "category": "UTBK",
  "durationSeconds": 5400,
  "scoringMethod": "BINARY",
  "scale": 100,
  "demo": true,
  "ready": true,
  "sections": [
    {
      "id": "00000000-0000-4000-8000-000000000023",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "name": "Penalaran Numerik Contoh",
      "position": 1,
      "questionCount": 3,
      "available": 12
    }
  ]
}
```

- ready mengukur stok global, bukan ketersediaan personal setelah exposure harian. Start dapat tetap menolak POOL_NOT_READY.
- id adalah blueprint/package ID, bukan blueprint_version_id.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e11"></a>
### 11. Topik practice

**GET `/api/v1/practice/topics`**

Daftar topik aktif dan hitungan soal terbit yang tidak diarsipkan.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| category | query | Tidak | string; — |
| category | query | Tidak | string; — |

#### Contoh request

```http
GET /api/v1/practice/topics?category=UTBK HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [PracticeTopicResponse](data-contracts.md#practicetopicresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000005",
    "topic": "Aritmetika Dasar Contoh",
    "subtest_code": "NUMERIK",
    "subtest": "Penalaran Numerik Contoh",
    "category": "UTBK",
    "question_count": 12
  }
]
```

- Topik dengan question_count=0 dapat muncul. Ketersediaan final diverifikasi pada start.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e12"></a>
### 12. Detail topik dan batas latihan

**GET `/api/v1/practice/topics/{id}`**

Membaca satu topik dengan scope, stok terbit dan pilihan jumlah/durasi latihan.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/practice/topics/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PracticeTopicDetail](data-contracts.md#practicetopicdetail).

```json
{
  "id": "00000000-0000-4000-8000-000000000005",
  "topic": "Aritmetika Dasar Contoh",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestCode": "NUMERIK",
  "subtest": "Penalaran Numerik Contoh",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examType": "Tes Numerik Contoh",
  "category": "UTBK",
  "questionCount": 12,
  "defaultQuestionCount": 10,
  "maxQuestionCount": 12,
  "secondsPerQuestion": 120,
  "ready": true
}
```

- questionCount adalah stok global. maxQuestionCount=min(stok,50); defaultQuestionCount=min(stok,10). Jika stok nol keduanya 0 dan ready=false.
- secondsPerQuestion saat ini 120. UI memilih bilangan bulat 1..maxQuestionCount lalu mengirimnya ke StartPracticeRequest.
- id adalah topic ID, bukan ID blueprint practice internal.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e13"></a>
### 13. Kuota harian WIB

**GET `/api/v1/users/current/tryout-quota`**

Menghitung pemakaian dan sisa start tryout per tanggal Asia/Jakarta.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/tryout-quota HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [QuotaResponse](data-contracts.md#quotaresponse).

```json
{
  "dateWib": "2026-11-19",
  "used": 1,
  "limit": 2,
  "remaining": 1
}
```

- Practice tidak memakai kuota ini. Batas dibaca dari quota_configuration; isi awalnya 2 untuk FREE dan 5 untuk PREMIUM.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e14"></a>
### 14. Riwayat sesi sendiri

**GET `/api/v1/users/current/attempts`**

Riwayat milik akun, dengan filter mode/paket/topik dan pagination offset/limit.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| mode | query | Tidak | string; pattern=TRYOUT\|PRACTICE |
| tryoutId | query | Tidak | string (uuid); — |
| topicId | query | Tidak | string (uuid); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/users/current/attempts?offset=0&limit=20 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [AttemptHistoryResponse](data-contracts.md#attempthistoryresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000006",
    "tryout_id": "00000000-0000-4000-8000-000000000002",
    "tryout_title": "Tryout UTBK - Contoh",
    "mode": "TRYOUT",
    "status": "COMPLETED",
    "started_at": "2026-11-19T07:00:00Z",
    "finalized_at": "2026-11-19T07:05:00Z",
    "total_score": 33.3333,
    "details": "{\"label\":\"Indeks latihan PastiSiap; bukan skor resmi\",\"correct\":1,\"wrong\":0,\"empty\":2}",
    "topic_id": null,
    "topic_name": null,
    "category": "UTBK",
    "terminal_reason": "SUBMITTED",
    "question_count": 3,
    "duration_seconds": 5400
  }
]
```

- Query opsional: mode=TRYOUT/PRACTICE, tryoutId atau topicId, offset>=0, limit=1..100 (default 100). Array response lama tetap dipertahankan.
- Untuk riwayat latihan kirim mode=PRACTICE&topicId=<uuid>; jangan membandingkan tryout_id internal dengan ID topik. Paket tryout difilter memakai tryoutId dan mencakup seluruh versi.
- tryoutId dan topicId tidak boleh dikirim bersamaan; mode harus cocok dengan filter. Filter selalu diterapkan sesudah pembatasan akun sehingga data pengguna lain tidak terbuka.
- terminal_reason membedakan SUBMITTED, ABANDONED dan TIMED_OUT walaupun status telah COMPLETED. details tetap string JSON/null.
- total_score dan finalized_at dapat null untuk sesi yang belum selesai.
- Skor sesi EVENT dan WEEKLY_CHALLENGE bernilai null sampai peringkat diumumkan, walaupun status sesi sudah COMPLETED.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_HISTORY_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e15"></a>
### 15. Daftar subscription sendiri

**GET `/api/v1/users/current/subscription`**

Mengembalikan periode langganan dan active berdasarkan entitlement grant yang masih berlaku.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/subscription HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [SubscriptionResponse](data-contracts.md#subscriptionresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000040",
    "starts_at": "2026-11-01T00:00:00Z",
    "ends_at": "2026-12-01T00:00:00Z",
    "status": "ACTIVE",
    "active": true
  }
]
```

- Tanpa langganan mengembalikan []. Langganan dibuat setelah pembayaran checkout diterima.
- Bukan satu objek boolean premium; active dibaca server dari interval grant yang tidak dicabut.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e16"></a>
### 16. Baca leaderboard

**GET `/api/v1/leaderboard`**

Array legacy dari satu cohort aktif terbaru sesuai kategori. Gratis dibatasi tiga; fullLeaderboard maksimal 100. Gunakan API cohort untuk pilihan periode, pagination, filter dan ownRank.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| category | query | Tidak | string; — |
| category | query | Tidak | string; — |

#### Contoh request

```http
GET /api/v1/leaderboard?category=UTBK HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [LeaderboardResponse](data-contracts.md#leaderboardresponse).

```json
[
  {
    "rank": 1,
    "display_name": "Siswa Contoh",
    "total_score": 80,
    "category": "UTBK",
    "period_start": "2026-11-01T00:00:00Z",
    "period_end": "2026-12-01T00:00:00Z"
  }
]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Lifecycle tryout dan practice

<a id="e17"></a>
### 17. Mulai tryout

**POST `/api/v1/attempts`**

Membuat attempt TRYOUT dari blueprint aktif, atau mengembalikan replay/sesi aktif.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/attempts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [StartTryoutRequest](data-contracts.md#starttryoutrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "tryoutId": "00000000-0000-4000-8000-000000000002"
}
```

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "TRYOUT",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": {
    "violationCount": 0,
    "maximumViolations": 3
  }
}
```

- Key 8–128 karakter dari huruf, angka, titik, underscore, colon atau hyphen. Key sama + body berbeda ditolak.
- Jika sesi aktif ada, response bisa berupa sesi berbeda dari paket yang diminta. Selalu baca attemptId/mode/status response.
- Pool kurang rollback seluruh start dan tidak memakai kuota; start berhasil memakai satu kuota.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 409 IDEMPOTENCY_CONFLICT.
- 409 DAILY_QUOTA_EXHAUSTED.
- 409 POOL_NOT_READY.
- 409 OVERLAPPING_SECTIONS.
- 409 UNSUPPORTED_SCORING_POLICY.
- 409 UNSUPPORTED_BLUEPRINT_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e18"></a>
### 18. Mulai practice

**POST `/api/v1/practice/attempts`**

Memulai latihan campuran per kategori, atau latihan satu topik dengan cara lama.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/practice/attempts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [StartPracticeRequest](data-contracts.md#startpracticerequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "topicId": "00000000-0000-4000-8000-000000000005",
  "questionCount": 3
}
```

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000070",
  "mode": "PRACTICE",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T07:06:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Latihan Aritmetika Dasar Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "topicName": "Aritmetika Dasar Contoh",
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": {
    "violationCount": 0,
    "maximumViolations": 3
  }
}
```

- questionCount wajib dikirim 1–50. Durasi saat ini questionCount × 120 detik; tidak mengambil quota tryout.
- Satu sesi aktif dibagi dengan tryout. tryoutId response tetap ID blueprint internal demi kompatibilitas; link kembali ke detail latihan menggunakan context.topicId.
- Latihan campuran: kirim category (UTBK, CPNS, KEDINASAN, SEKOLAH) tanpa topicId. subtestId wajib untuk SEKOLAH dan ditolak untuk kategori lain.
- Soal dibagi ke subtes menurut porsi pemetaan admin. questionCount di atas maxQuestionCount dari GET /practice/categories mendapat 409 POOL_NOT_READY.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 409 IDEMPOTENCY_CONFLICT.
- 409 POOL_NOT_READY.
- 400 INVALID_PRACTICE_SELECTION.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e19"></a>
### 19. Resume sesi aktif

**GET `/api/v1/users/current/attempts/active`**

Mengembalikan sesi IN_PROGRESS/FINALIZING, atau memfinalisasi sesi yang sudah kedaluwarsa.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/attempts/active HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "TRYOUT",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": {
    "violationCount": 0,
    "maximumViolations": 3
  }
}
```

- Jika tidak ada sesi, HTTP 200 dengan body kosong. Client perlu memeriksa body sebelum parsing JSON.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Tidak ada sesi aktif adalah sukses 200 kosong, bukan error.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e20"></a>
### 20. Navigator dan status sesi

**GET `/api/v1/users/current/attempts/{id}`**

Membaca deadline server, status, navigator dan konteks sesi milik pengguna.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "TRYOUT",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": {
    "violationCount": 0,
    "maximumViolations": 3
  }
}
```

- context menyediakan title/category/examType, topicId/topicName untuk practice, serta nama/jumlah soal subtes versi blueprint sesi. Frontend tidak perlu menebak kategori atau memanggil detail katalog terbaru.
- finalizedAt berasal dari attempt dan null sebelum finalize; hasil tidak perlu mencari timestamp di 100 history terbaru.
- GET ini dapat mengubah sesi kedaluwarsa menjadi FINALIZING dan membuat job scoring.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e21"></a>
### 21. Baca satu soal dalam sesi

**GET `/api/v1/users/current/attempts/{attemptId}/questions/{position}`**

Membaca versi soal dan urutan opsi snapshot milik pengguna. images berisi assetId, target, optionCode, position dan URL privat; stem/option.content juga menyertakan assetIds untuk kompatibilitas. Gambar pembahasan tidak dikirim sebelum scoring selesai. answerType menentukan radio/checkbox. selectedOptionIds selalu daftar UUID opsi snapshot. Seluruh options.correct dan correct tetap null sebelum hasil siap.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| attemptId | path | Ya | string (uuid); — |
| position | path | Ya | integer (int32); — |

#### Contoh request

```http
GET /api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006/questions/1 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [AttemptQuestionResponse](data-contracts.md#attemptquestionresponse).

```json
{
  "position": 1,
  "stem": {
    "text": "Berapa hasil 2 + 3?"
  },
  "options": [
    {
      "id": "00000000-0000-4000-8000-000000000011",
      "code": "A",
      "content": {
        "text": "4"
      },
      "correct": null,
      "score": null
    },
    {
      "id": "00000000-0000-4000-8000-000000000012",
      "code": "B",
      "content": {
        "text": "5"
      },
      "correct": null,
      "score": null
    }
  ],
  "selectedOptionId": null,
  "flagged": false,
  "revision": 0,
  "correct": null,
  "explanation": null,
  "scope": {
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "subtestName": "Penalaran Numerik Contoh",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "topicName": "Aritmetika Dasar Contoh"
  },
  "images": [],
  "answerType": "SINGLE_CHOICE",
  "selectedOptionIds": [],
  "response": null,
  "passage": null
}
```

- position dimulai dari 1. selectedOptionId adalah UUID opsi, bukan huruf display.
- Sebelum score tersedia, options[].correct, correct dan explanation bernilai null. Tidak mengirim score_weight.
- Setelah scoring, correct null juga dapat berarti soal belum dijawab. Response siswa tidak berisi sumber PDF/kunci file.
- Jika soal punya bacaan terpisah, passage berisi bacaannya dan stem.text hanya pertanyaannya. Tampilkan keduanya. Soal lama tetap satu teks dengan passage null.
- Kunci dan pembahasan sesi EVENT atau WEEKLY_CHALLENGE tetap null sampai peringkat diumumkan.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e22"></a>
### 22. Baca asset privat soal

**GET `/api/v1/users/current/attempts/{attemptId}/questions/{position}/assets/{assetId}`**

Memeriksa kepemilikan attempt dan relasi asset dengan versi soal sebelum mengirim binary. Gambar pembahasan pada sesi siswa hanya dapat dibaca setelah score_run tersedia; kepemilikan attempt selalu diperiksa.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| attemptId | path | Ya | string (uuid); — |
| position | path | Ya | integer (int32); — |
| assetId | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006/questions/1/assets/00000000-0000-4000-8000-000000000030 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 200 OK
Content-Type: application/pdf atau MIME file
Cache-Control: no-store

[binary file]
```

- 200 binary dengan Content-Disposition inline dan Cache-Control no-store.
- 404 asset tidak ditemukan dapat memiliki body kosong, bukan ApiError. File IMPORT_SOURCE selalu dikecualikan.
- Tidak ada endpoint upload/attach asset baru pada flow siswa.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e23"></a>
### 23. Simpan jawaban/revision

**PUT `/api/v1/users/current/attempts/{id}/answers/{position}`**

Autosave jawaban terakhir dengan optimistic revision. Multi-jawaban memakai selectedOptionIds (maksimal lima UUID unik). Penilaian BINARY benar hanya jika himpunan pilihan persis sama dengan seluruh kunci; tidak ada nilai parsial. MULTIPLE_CHOICE dikecualikan dari pool OPTION_WEIGHT.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| position | path | Ya | integer (int32); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PUT /api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006/answers/1 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [AnswerRequest](data-contracts.md#answerrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "selectedOptionId": "00000000-0000-4000-8000-000000000012",
  "flagged": false,
  "expectedRevision": 0
}
```

#### Response

Schema: [AnswerResponse](data-contracts.md#answerresponse).

```json
{
  "position": 1,
  "selectedOptionId": "00000000-0000-4000-8000-000000000012",
  "flagged": false,
  "revision": 1,
  "receivedAt": "2026-11-19T07:01:00Z",
  "selectedOptionIds": [
    "00000000-0000-4000-8000-000000000012"
  ],
  "response": null
}
```

- Gunakan selectedOptionId legacy untuk satu pilihan ATAU selectedOptionIds untuk daftar; mengirim keduanya non-null ditolak AMBIGUOUS_SELECTION.
- Daftar kosong menghapus jawaban. Saat mengubah flagged, kirim ulang semua pilihan yang ingin dipertahankan.
- expectedRevision wajib dan stale revision menghasilkan 409. ID dari versi soal lain ditolak.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_OPTION.
- 409 REVISION_CONFLICT.
- 409 ATTEMPT_CLOSED.
- 400 INVALID_SELECTION / AMBIGUOUS_SELECTION.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e24"></a>
### 24. Submit atau abandon

**POST `/api/v1/users/current/attempts/{id}/finalize`**

Menutup attempt dan membuat job scoring idempoten.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006/finalize HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [FinalizeRequest](data-contracts.md#finalizerequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "abandon": false
}
```

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "TRYOUT",
  "status": "FINALIZING",
  "terminalReason": "SUBMITTED",
  "serverNow": "2026-11-19T07:05:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": {
    "violationCount": 0,
    "maximumViolations": 3
  }
}
```

- Body boleh kosong atau {}; abandon false/null berarti submit. abandon true berarti keluar/abandon.
- Jika deadline lewat, terminalReason TIMED_OUT mengalahkan parameter abandon.
- Status normal berikutnya FINALIZING, bukan nilai langsung. Request berulang tidak membuat hasil/job ganda.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e25"></a>
### 25. Status dan hasil scoring

**GET `/api/v1/users/current/attempts/{id}/result`**

Membaca status attempt dan score terbaru.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006/result HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [ResultResponse](data-contracts.md#resultresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "status": "COMPLETED",
  "terminalReason": "SUBMITTED",
  "method": "BINARY",
  "policyVersion": "DEMO_BINARY:1",
  "totalScore": 33.3333,
  "details": {
    "label": "Indeks latihan PastiSiap; bukan skor resmi",
    "correct": 1,
    "wrong": 0,
    "empty": 2
  },
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "correct": 1,
      "wrong": 0,
      "empty": 2,
      "points": 1,
      "maxPoints": 3,
      "accuracy": 33.3333
    }
  ],
  "finalizedAt": "2026-11-19T07:05:00Z",
  "processing": {
    "state": "READY",
    "poll": false,
    "retryAfterSeconds": 0,
    "errorCode": null
  }
}
```

- totalScore/method/policyVersion/details null sebelum siap; jangan dianggap nol. processing.state=NOT_STARTED/QUEUED/PROCESSING/RETRY_WAIT/FAILED/READY.
- Poll hanya ketika processing.poll=true, dengan jeda minimal retryAfterSeconds. FAILED menghentikan polling; tampilkan pesan dukungan dan requestId. Admin dapat retry job FAILED. Attempt tetap FINALIZING agar snapshot dan satu sesi aktif aman; belum ada cancel/regrade siswa.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 409 RESULT_EMBARGOED untuk sesi EVENT dan WEEKLY_CHALLENGE sebelum admin mengumumkan peringkat.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e26"></a>
### 26. Review seluruh soal

**GET `/api/v1/users/current/attempts/{id}/review`**

Mengembalikan semua nomor snapshot beserta jawaban/kunci/pembahasan setelah COMPLETED. answerType menentukan radio/checkbox. selectedOptionIds selalu daftar UUID opsi snapshot. Seluruh options.correct dan correct tetap null sebelum hasil siap.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006/review HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [AttemptQuestionResponse](data-contracts.md#attemptquestionresponse).

```json
[
  {
    "position": 1,
    "stem": {
      "text": "Berapa hasil 2 + 3?"
    },
    "options": [
      {
        "id": "00000000-0000-4000-8000-000000000011",
        "code": "A",
        "content": {
          "text": "4"
        },
        "correct": false,
        "score": null
      },
      {
        "id": "00000000-0000-4000-8000-000000000012",
        "code": "B",
        "content": {
          "text": "5"
        },
        "correct": true,
        "score": null
      }
    ],
    "selectedOptionId": "00000000-0000-4000-8000-000000000012",
    "flagged": false,
    "revision": 1,
    "correct": true,
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "scope": {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Numerik Contoh",
      "topicId": "00000000-0000-4000-8000-000000000005",
      "topicName": "Aritmetika Dasar Contoh"
    },
    "answerType": "SINGLE_CHOICE",
    "selectedOptionIds": [
      "00000000-0000-4000-8000-000000000012"
    ],
    "response": null,
    "images": [],
    "passage": null
  }
]
```

- Array ini bukan master soal terbaru. Jumlah contoh dipersingkat menjadi satu item untuk keterbacaan.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 409 RESULT_PROCESSING.
- 409 RESULT_EMBARGOED untuk sesi EVENT dan WEEKLY_CHALLENGE sebelum admin mengumumkan peringkat.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Bank soal dan impor

<a id="e27"></a>
### 27. Taksonomi aktif untuk petugas

**GET `/api/v1/staff/taxonomy`**

Mengambil kategori, exam type, subtes dan topik dalam bentuk baris datar.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/staff/taxonomy HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [TaxonomyResponse](data-contracts.md#taxonomyresponse).

```json
[
  {
    "categoryId": "00000000-0000-4000-8000-000000000024",
    "categoryCode": "UTBK",
    "categoryName": "UTBK",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "examTypeCode": "DEMO",
    "examTypeName": "Tes Numerik Contoh",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "subtestName": "Penalaran Numerik Contoh",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "topicName": "Aritmetika Dasar Contoh"
  }
]
```

- Satu subtes dengan beberapa topik muncul beberapa baris. topicId/topicName boleh null jika subtes belum mempunyai topik.
- Pengelolaan taxonomy tersedia melalui endpoint admin, terpisah dari izin petugas.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e28"></a>
### 28. Upload sumber PDF

**POST `/api/v1/staff/imports`**

Menyimpan sumber privat dan enqueue IMPORT_PDF di luar thread ekstraksi HTTP. usageScope opsional untuk kompatibilitas klien lama; tanpa field memakai BOTH. Klien baru harus mengirim tujuan eksplisit.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 202**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/imports HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: multipart/form-data; boundary=example-boundary

--example-boundary
Content-Disposition: form-data; name="metadata"
Content-Type: application/json

{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourceYear": 2026,
  "usageScope": "PRACTICE"
}
--example-boundary
Content-Disposition: form-data; name="file"; filename="sample-questions.pdf"
Content-Type: application/pdf

[binary file]
--example-boundary--
```

Key `file` berisi binary PDF dan `metadata` mengikuti [ImportMetadata](data-contracts.md#importmetadata). Gunakan file picker Postman agar boundary dibentuk otomatis.

#### Response

Schema: [ImportResponse](data-contracts.md#importresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "status": "QUEUED",
  "fileId": "00000000-0000-4000-8000-000000000021",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourceYear": 2026,
  "pageCount": null,
  "candidateCount": 0,
  "validCount": 0,
  "invalidCount": 0,
  "errorCode": null,
  "jobStatus": "QUEUED",
  "jobErrorCode": null,
  "createdAt": "2026-11-19T07:00:00Z"
}
```

- Multipart file + metadata; part metadata wajib application/json. Body metadata mengikuti ImportMetadata.
- Maksimal 25MB, request 26MB. PDF invalid/encrypted/page limit dapat baru gagal pada worker; 202 bukan jaminan konten valid.
- Checksum sama dalam uploader/subtest/topic yang sama mengembalikan batch lama, termasuk bila sourceTitle/sourceYear input berbeda. Tidak otomatis membuat ulang batch yang FAILED.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 PDF_REQUIRED.
- 400 INVALID_PDF_SIGNATURE.
- 400 INVALID_CONTENT_SCOPE.
- 413 FILE_TOO_LARGE / HTTP_413.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e29"></a>
### 29. Daftar riwayat impor

**GET `/api/v1/staff/imports`**

Daftar batch seluruh petugas, terbaru dahulu.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| offset | query | Tidak | integer (int32); default=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100; default=20 |

#### Contoh request

```http
GET /api/v1/staff/imports?offset=0&limit=20 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [ImportResponse](data-contracts.md#importresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000020",
    "status": "READY",
    "fileId": "00000000-0000-4000-8000-000000000021",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "sourceTitle": "Contoh PDF PastiSiap",
    "sourceYear": 2026,
    "pageCount": 1,
    "candidateCount": 2,
    "validCount": 2,
    "invalidCount": 0,
    "errorCode": null,
    "jobStatus": "SUCCEEDED",
    "jobErrorCode": null,
    "createdAt": "2026-11-19T07:00:00Z"
  }
]
```

- Bukan hanya unggahan akun sendiri. Daftar berupa array tanpa total count/pagination envelope.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e30"></a>
### 30. Status batch dan job

**GET `/api/v1/staff/imports/{id}`**

Memantau status impor, jumlah kandidat dan error/status job.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/imports/00000000-0000-4000-8000-000000000020 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [ImportResponse](data-contracts.md#importresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "status": "READY",
  "fileId": "00000000-0000-4000-8000-000000000021",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourceYear": 2026,
  "pageCount": 1,
  "candidateCount": 2,
  "validCount": 2,
  "invalidCount": 0,
  "errorCode": null,
  "jobStatus": "SUCCEEDED",
  "jobErrorCode": null,
  "createdAt": "2026-11-19T07:00:00Z"
}
```

- READY berarti semua kandidat dinilai lengkap oleh validator; belum otomatis terbit.
- Batch status dan jobStatus berbeda. Batch FAILED dapat bersamaan dengan job RETRY_WAIT.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e31"></a>
### 31. Daftar kandidat ekstraksi

**GET `/api/v1/staff/imports/{id}/candidates`**

Membaca kandidat, koreksi, validationErrors dan questionId jika sudah disimpan.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| offset | query | Tidak | integer (int32); default=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100; default=20 |

#### Contoh request

```http
GET /api/v1/staff/imports/00000000-0000-4000-8000-000000000020/candidates?offset=0&limit=20 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [CandidateResponse](data-contracts.md#candidateresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000022",
    "sourcePage": 1,
    "sourceItemNo": 1,
    "extractedContent": {
      "stemText": "Berapa hasil 2 + 3?",
      "options": [
        {
          "code": "A",
          "text": "4",
          "correct": false,
          "weight": 0
        },
        {
          "code": "B",
          "text": "5",
          "correct": true,
          "weight": 1
        }
      ],
      "explanation": "Dua ditambah tiga sama dengan lima.",
      "shuffleAllowed": false,
      "images": [],
      "answerType": "SINGLE_CHOICE",
      "answerPayload": null,
      "passage": null
    },
    "draftContent": null,
    "validationErrors": [],
    "questionId": null
  }
]
```

- extractedContent bisa belum lengkap dan tidak memenuhi batas request QuestionContent; tampilkan error untuk perbaikan.
- sourceItemNo adalah nomor asal yang dinormalisasi per halaman untuk dedup, tidak selalu nomor cetak asli PDF.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e32"></a>
### 32. Koreksi satu kandidat

**PATCH `/api/v1/staff/imports/{id}/candidates/{candidateId}`**

Menulis draft_content dan menghitung ulang validationErrors/batch counts.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| candidateId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/staff/imports/00000000-0000-4000-8000-000000000020/candidates/00000000-0000-4000-8000-000000000022 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [QuestionContent](data-contracts.md#questioncontent). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "stemText": "Berapa hasil 2 + 3?",
  "options": [
    {
      "code": "A",
      "text": "4",
      "correct": false,
      "weight": 0
    },
    {
      "code": "B",
      "text": "5",
      "correct": true,
      "weight": 1
    }
  ],
  "explanation": "Dua ditambah tiga sama dengan lima.",
  "shuffleAllowed": false,
  "images": [],
  "answerType": "SINGLE_CHOICE",
  "answerPayload": null,
  "passage": null
}
```

#### Response

HTTP 200, **body kosong**.

- 200 body kosong. Kirim seluruh konten, bukan JSON Patch.
- Hasil ekstraksi asli tetap tersimpan. Kandidat yang sudah menjadi master tidak dapat dikoreksi lewat endpoint ini.
- Bean validation body berlaku; kunci/pembahasan yang belum valid tetap ditandai oleh validator publikasi.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 CANDIDATE_ALREADY_SAVED.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e33"></a>
### 33. Kandidat menjadi draft master

**POST `/api/v1/staff/imports/{id}/candidates/{candidateId}/save`**

Membuat keluarga question dan versi DRAFT dari koreksi terakhir atau ekstraksi asli.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| candidateId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/imports/00000000-0000-4000-8000-000000000020/candidates/00000000-0000-4000-8000-000000000022/save HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 1,
  "status": "DRAFT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourcePage": 1,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

- Request berulang pada kandidat yang sudah disimpan mengembalikan master yang sama.
- Save bukan publish; draft belum lengkap masih dapat dibuat, kemudian publish menolak konten tidak lengkap.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e34"></a>
### 34. Download PDF sumber

**GET `/api/v1/staff/imports/{id}/source`**

Unduh sumber privat PDF atau XLSX. Content-Type dan nama ekstensi mengikuti format; tetap hanya QUESTION_STAFF.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/imports/00000000-0000-4000-8000-000000000020/source HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 200 OK
Content-Type: application/octet-stream
Cache-Control: no-store

[binary file]
```

- 200 binary; Content-Disposition attachment; filename=source.pdf; Cache-Control no-store.
- Semua QUESTION_STAFF dapat membaca batch yang valid, bukan hanya uploader. File tidak tersedia dapat menghasilkan error internal yang harus dilacak log.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e35"></a>
### 35. Buat soal manual

**POST `/api/v1/staff/questions`**

Membuat master DRAFT tanpa perlu upload PDF. usageScope opsional untuk kompatibilitas klien lama; tanpa field memakai BOTH. Klien baru harus mengirim tujuan eksplisit.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/questions HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [CreateQuestionRequest](data-contracts.md#createquestionrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceTitle": "Soal manual contoh",
  "sourceYear": 2026,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  },
  "usageScope": "TRYOUT"
}
```

#### Response

Schema: [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 1,
  "status": "DRAFT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Soal manual contoh",
  "sourcePage": null,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

- subtestId/topicId harus satu lingkup aktif. Konten body harus memenuhi validasi request; aturan lengkap publikasi tetap diperiksa saat publish.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_CONTENT_SCOPE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e36"></a>
### 36. Cari master soal

**GET `/api/v1/staff/questions`**

Daftar question yang belum diarsipkan beserta versi paling baru.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| subtestId | query | Tidak | string (uuid); — |
| search | query | Tidak | string; — |
| offset | query | Tidak | integer (int32); default=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100; default=20 |

#### Contoh request

```http
GET /api/v1/staff/questions?offset=0&limit=20 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000007",
    "versionId": "00000000-0000-4000-8000-000000000008",
    "code": "Q-00000000-0000-4000-8000-000000000007",
    "version": 1,
    "status": "DRAFT",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "sourceYear": 2026,
    "sourceTitle": "Contoh PDF PastiSiap",
    "sourcePage": 1,
    "content": {
      "stemText": "Berapa hasil 2 + 3?",
      "options": [
        {
          "code": "A",
          "text": "4",
          "correct": false,
          "weight": 0
        },
        {
          "code": "B",
          "text": "5",
          "correct": true,
          "weight": 1
        }
      ],
      "explanation": "Dua ditambah tiga sama dengan lima.",
      "shuffleAllowed": false,
      "images": [],
      "answerType": "SINGLE_CHOICE",
      "answerPayload": null,
      "passage": null
    }
  }
]
```

- Filter opsional subtestId dan search. Search mencocokkan kode atau stem pada versi yang tersimpan.
- Versi terbaru yang dikembalikan bisa DRAFT walaupun versi PUBLISHED lama masih dipakai sesi baru.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e37"></a>
### 37. Detail master terbaru

**GET `/api/v1/staff/questions/{id}`**

Detail versi paling baru dengan konten/kunci/bobot dan provenance sumber.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/questions/00000000-0000-4000-8000-000000000007 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 1,
  "status": "DRAFT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourcePage": 1,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

- Bukan endpoint untuk memilih nomor versi historis. Detail by ID masih dapat dibaca setelah archive.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e38"></a>
### 38. Buat versi draft baru

**POST `/api/v1/staff/questions/{id}/versions`**

Menambahkan versi berikutnya tanpa menimpa versi PUBLISHED sebelumnya.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/versions HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [QuestionContent](data-contracts.md#questioncontent). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "stemText": "Berapa hasil 2 + 3?",
  "options": [
    {
      "code": "A",
      "text": "4",
      "correct": false,
      "weight": 0
    },
    {
      "code": "B",
      "text": "5",
      "correct": true,
      "weight": 1
    }
  ],
  "explanation": "Dua ditambah tiga sama dengan lima.",
  "shuffleAllowed": false,
  "images": [],
  "answerType": "SINGLE_CHOICE",
  "answerPayload": null,
  "passage": null
}
```

#### Response

Schema: [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000080",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 2,
  "status": "DRAFT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourcePage": 1,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

- Endpoint ini tidak idempoten: pengiriman ulang membuat versi berikutnya lagi.
- Edit draft memakai PUT /staff/questions/{id}/draft dengan version ID dan revision; publish menargetkan versi terbaru.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e39"></a>
### 39. Publish versi terbaru

**POST `/api/v1/staff/questions/{id}/publish`**

Memvalidasi sumber/stem/opsi/kunci/bobot/pembahasan lalu menerbitkan DRAFT terbaru.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/publish HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PublishOptions](data-contracts.md#publishoptions). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 0,
  "reason": "Isi dan kunci sudah diperiksa"
}
```

#### Response

Schema: [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 1,
  "status": "PUBLISHED",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourcePage": 1,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

- SINGLE_CHOICE wajib tepat satu opsi benar; MULTIPLE_CHOICE minimal dua. Kode unik A–E, 2–5 opsi, pembahasan dan sumber wajib.
- Tidak menerbitkan draft secara otomatis.
- Body opsional. Jika dikirim, expectedVersionId, expectedRevision, dan reason harus lengkap.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 QUESTION_INCOMPLETE.
- 400 PUBLICATION_TOKEN_REQUIRED.
- 409 REVISION_CONFLICT.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e40"></a>
### 40. Arsip keluarga soal

**POST `/api/v1/staff/questions/{id}/archive`**

Menetapkan archived_at agar soal tidak masuk pemilihan sesi baru.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/archive HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

HTTP 200, **body kosong**.

- 200 body kosong. Pengulangan tidak mengubah timestamp arsip yang sudah ada.
- Snapshot sesi lama tetap dapat dibaca; tidak menghapus versi/hasil. Belum ada endpoint unarchive.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## OAuth dan infrastruktur

<a id="e41"></a>
### 41. Mulai login Google

**GET `/oauth2/authorization/google`**

Mengarahkan browser ke Google; hanya aktif bila profil oauth dikonfigurasi.

Akses: **Publik**. Sukses utama: **HTTP 302**.

#### Contoh request

```http
GET /oauth2/authorization/google HTTP/1.1
Host: localhost:8080
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 302 Found
Location: https://accounts.google.com/o/oauth2/v2/auth?...
```

- Tidak ada body JSON request. Selesaikan login dan consent dalam browser; bukan request credential password ke backend.
- Cookie/state OAuth harus tetap pada browser/session yang sama.

#### Error/kondisi yang perlu ditangani

- Handler/format non-API dapat berbeda dari envelope JSON API; lihat catatan respons dan konfigurasi Security.

<a id="e42"></a>
### 42. Callback Google

**GET `/login/oauth2/code/google`**

Endpoint filter OIDC menerima authorization code dan state dari Google.

Akses: **Publik**. Sukses utama: **HTTP 302**.

#### Contoh request

```http
GET /login/oauth2/code/google HTTP/1.1
Host: localhost:8080
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 302 Found
Location: nilai OAUTH_SUCCESS_REDIRECT
```

- Parameter code/state dibuat provider/Spring, bukan nilai yang dibuat frontend secara manual.
- Sukses membuat session lalu redirect. Gagal OAuth mengikuti handler/redirect Security, tidak selalu ApiError JSON.

#### Error/kondisi yang perlu ditangani

- Handler/format non-API dapat berbeda dari envelope JSON API; lihat catatan respons dan konfigurasi Security.

<a id="e43"></a>
### 43. Health komponen

**GET `/actuator/health`**

Health deployment dengan detail komponen disembunyikan.

Akses: **Publik**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /actuator/health HTTP/1.1
Host: localhost:8080
```

Body request: **tidak ada**.

#### Response

```json
{
  "status": "UP"
}
```

- Status tidak sehat dapat memberi HTTP 503. Endpoint /api/v1/health hanya status aplikasi sederhana.

#### Error/kondisi yang perlu ditangani

- Handler/format non-API dapat berbeda dari envelope JSON API; lihat catatan respons dan konfigurasi Security.

<a id="e44"></a>
### 44. Info Actuator

**GET `/actuator/info`**

Endpoint info yang diekspos konfigurasi Actuator.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /actuator/info HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```json
{}
```

- Dapat kosong karena contributor info tidak seluruhnya aktif. Tidak dijamin mengembalikan info.app sebagai JSON.
- Di luar prefix /api/, request anonim dapat mengikuti redirect OAuth atau respons Security berbeda, tergantung profil.

#### Error/kondisi yang perlu ditangani

- Handler/format non-API dapat berbeda dari envelope JSON API; lihat catatan respons dan konfigurasi Security.

<a id="e45"></a>
### 45. Discovery Actuator

**GET `/actuator`**

Discovery links Actuator untuk endpoint yang diekspos.

Akses: **Session login**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /actuator HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```json
{
  "_links": {
    "self": {
      "href": "http://localhost:8080/actuator",
      "templated": false
    },
    "health": {
      "href": "http://localhost:8080/actuator/health",
      "templated": false
    },
    "health-path": {
      "href": "http://localhost:8080/actuator/health/{*path}",
      "templated": true
    },
    "info": {
      "href": "http://localhost:8080/actuator/info",
      "templated": false
    }
  }
}
```

- Bukan API data siswa. Host/links mengikuti deployment. Penjagaan anonim sama seperti /actuator/info.

#### Error/kondisi yang perlu ditangani

- Handler/format non-API dapat berbeda dari envelope JSON API; lihat catatan respons dan konfigurasi Security.

<a id="e46"></a>
### 46. Buka Swagger UI

**GET `/swagger-ui.html`**

Redirect ke halaman Swagger UI untuk mencoba endpoint.

Akses: **Publik**. Sukses utama: **HTTP 302**.

#### Contoh request

```http
GET /swagger-ui.html HTTP/1.1
Host: localhost:8080
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 302 Found
Location: /swagger-ui/index.html
```

- Resource HTML/JS/CSS internal Swagger tidak diinventarisasi satu per satu. UI memakai cookie/CSRF yang sama; bukan bypass security.

#### Error/kondisi yang perlu ditangani

- Handler/format non-API dapat berbeda dari envelope JSON API; lihat catatan respons dan konfigurasi Security.

<a id="e47"></a>
### 47. OpenAPI runtime

**GET `/api-docs`**

Membaca spesifikasi controller yang dibangkitkan Springdoc.

Akses: **Publik**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api-docs HTTP/1.1
Host: localhost:8080
```

Body request: **tidak ada**.

#### Response

```json
{
  "openapi": "3.1.0",
  "info": {
    "title": "OpenAPI definition",
    "version": "v0"
  },
  "paths": {},
  "components": {}
}
```

- Contoh struktur dipersingkat; file runtime lengkap ada pada openapi-runtime.json.
- Endpoint filter logout/OAuth dan Actuator dilengkapi pada openapi.json dokumentasi ini.

#### Error/kondisi yang perlu ditangani



## Pengalaman siswa terbaru

<a id="e48"></a>
### 48. Dashboard sesuai kategori

**GET `/api/v1/users/current/dashboard`**

Filter category dan mode. Menghitung seluruh sesi milik akun, bukan 100 baris pertama. scoreGroups memisahkan examType dan policyVersion; jangan menggabungkan rerata kelompok berbeda. Trend maksimal 12 per kelompok, urut waktu naik. elapsedSeconds adalah wall time sesi yang dibatasi deadline dan waktu server, bukan waktu interaksi aktif. Streak memakai tanggal penyelesaian WIB; skor/penyelesaian mengecualikan abandon.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| category | query | Tidak | string; — |
| mode | query | Tidak | string; pattern=TRYOUT\|PRACTICE |

#### Contoh request

```http
GET /api/v1/users/current/dashboard HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [StudentDashboard](data-contracts.md#studentdashboard).

```json
{
  "category": "UTBK",
  "mode": "TRYOUT",
  "totalTryouts": 10,
  "totalPractices": 0,
  "completed": 8,
  "elapsedSeconds": 3600,
  "currentStreakDays": 1,
  "scoreGroups": [
    {
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "TPS",
      "policyVersion": "DEMO_BINARY:1",
      "count": 8,
      "average": 80,
      "trend": [
        {
          "attemptId": "00000000-0000-4000-8000-000000000006",
          "completedAt": "2026-11-21T07:00:00Z",
          "score": 80
        }
      ]
    }
  ],
  "recentActivity": [
    {
      "attemptId": "00000000-0000-4000-8000-000000000006",
      "tryoutId": "00000000-0000-4000-8000-000000000002",
      "title": "Tryout UTBK Contoh",
      "category": "UTBK",
      "mode": "TRYOUT",
      "status": "COMPLETED",
      "terminalReason": "SUBMITTED",
      "topicId": null,
      "topicName": null,
      "startedAt": "2026-11-21T06:50:00Z",
      "finalizedAt": "2026-11-21T07:00:00Z",
      "totalScore": 80,
      "questionCount": 3,
      "durationSeconds": 5400,
      "processing": {
        "state": "READY",
        "poll": false,
        "retryAfterSeconds": 0,
        "errorCode": null
      }
    }
  ],
  "quota": {
    "dateWib": "2026-11-19",
    "used": 1,
    "limit": 2,
    "remaining": 1
  },
  "membership": {
    "tier": "PREMIUM",
    "startsAt": "2026-11-01T00:00:00Z",
    "endsAt": "2026-12-01T00:00:00Z",
    "plan": {
      "id": "00000000-0000-4000-8000-000000000060",
      "code": "PREMIUM_MONTH_R1",
      "name": "Premium 1 bulan",
      "months": 1,
      "amountMinor": 39000,
      "currency": "IDR"
    },
    "benefits": {
      "fullLeaderboard": true
    },
    "leaderboardPreviewLimit": 3,
    "dailyTryoutLimit": 2,
    "accessEndsAt": "2026-12-01T00:00:00Z",
    "scheduledRenewals": []
  },
  "dailyGoal": {
    "targetQuestions": 30,
    "answeredQuestions": 12,
    "completed": false
  },
  "weeklyGoal": {
    "targetSessions": 7,
    "completedSessions": 1,
    "periodStart": "2026-12-28",
    "periodEnd": "2027-01-03",
    "percentage": 14,
    "completed": false,
    "rewardEligible": false,
    "days": [
      {
        "date": "2026-12-28",
        "day": "MONDAY",
        "completedSessions": 1,
        "studySeconds": 900,
        "active": true
      },
      {
        "date": "2026-12-29",
        "day": "TUESDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2026-12-30",
        "day": "WEDNESDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2026-12-31",
        "day": "THURSDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2027-01-01",
        "day": "FRIDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2027-01-02",
        "day": "SATURDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2027-01-03",
        "day": "SUNDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      }
    ]
  },
  "dailyStudyGoal": {
    "date": "2026-12-28",
    "targetMinutes": 20,
    "completedSeconds": 900,
    "completedMinutes": 15,
    "percentage": 75,
    "completed": false,
    "rewardEligible": false
  },
  "points": {
    "balance": 125,
    "updatedAt": "2026-12-28T07:00:00Z"
  },
  "recommendation": {
    "resourceType": "ATTEMPT",
    "resourceId": "00000000-0000-4000-8000-000000000006",
    "title": "Tryout UTBK Contoh",
    "reasonCode": "RESUME_ATTEMPT",
    "reasonLabel": "Lanjutkan sesi yang belum selesai"
  }
}
```

- Skor sesi EVENT dan WEEKLY_CHALLENGE belum dihitung di sini sampai peringkat diumumkan.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e49"></a>
### 49. Riwayat berhalaman

**GET `/api/v1/users/current/learning-history`**

Filter category, mode, status, search, tryoutId atau topicId; from/to tanggal WIB inklusif menurut startedAt. period=WEEK berarti hari ini dan enam hari sebelumnya; MONTH berarti awal bulan sampai hari ini. period tidak dapat digabung dengan rentang tanggal. total dan summary dihitung pada seluruh hasil filter, offset default 0, limit default 6 maksimal 100.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| category | query | Tidak | string; — |
| mode | query | Tidak | string; pattern=TRYOUT\|PRACTICE |
| status | query | Tidak | string; pattern=IN_PROGRESS\|FINALIZING\|COMPLETED\|ABANDONED\|EXPIRED |
| search | query | Tidak | string; minLength=0; maxLength=120 |
| tryoutId | query | Tidak | string (uuid); — |
| topicId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date); — |
| to | query | Tidak | string (date); — |
| period | query | Tidak | string; pattern=ALL\|WEEK\|MONTH |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/users/current/learning-history HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [HistoryPage](data-contracts.md#historypage).

```json
{
  "items": [
    {
      "attemptId": "00000000-0000-4000-8000-000000000006",
      "tryoutId": "00000000-0000-4000-8000-000000000002",
      "title": "Tryout UTBK Contoh",
      "category": "UTBK",
      "mode": "TRYOUT",
      "status": "COMPLETED",
      "terminalReason": "SUBMITTED",
      "topicId": null,
      "topicName": null,
      "startedAt": "2026-11-21T06:50:00Z",
      "finalizedAt": "2026-11-21T07:00:00Z",
      "totalScore": 80,
      "questionCount": 3,
      "durationSeconds": 5400,
      "processing": {
        "state": "READY",
        "poll": false,
        "retryAfterSeconds": 0,
        "errorCode": null
      }
    }
  ],
  "total": 10,
  "offset": 0,
  "limit": 6,
  "summary": {
    "total": 10,
    "completed": 8,
    "inProgress": 1,
    "scoring": 1,
    "scoringFailed": 0
  }
}
```

- Skor sesi EVENT dan WEEKLY_CHALLENGE bernilai null sampai peringkat diumumkan, walaupun status sesi sudah COMPLETED.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e50"></a>
### 50. Ringkasan hak premium

**GET `/api/v1/users/current/membership`**

FREE/PREMIUM berasal dari grant aktif yang belum dicabut dan order PAID. fullLeaderboard memakai benefits_snapshot, bukan konfigurasi paket saat ini. plan name merupakan label versi paket; harga, kode dan months dari snapshot order. Menonaktifkan penjualan paket tidak mencabut hak yang sudah dibeli.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/membership HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [Membership](data-contracts.md#membership).

```json
{
  "tier": "PREMIUM",
  "startsAt": "2026-11-01T00:00:00Z",
  "endsAt": "2026-12-01T00:00:00Z",
  "plan": {
    "id": "00000000-0000-4000-8000-000000000060",
    "code": "PREMIUM_MONTH_R1",
    "name": "Premium 1 bulan",
    "months": 1,
    "amountMinor": 39000,
    "currency": "IDR"
  },
  "benefits": {
    "fullLeaderboard": true
  },
  "leaderboardPreviewLimit": 3,
  "dailyTryoutLimit": 2,
  "accessEndsAt": "2026-12-01T00:00:00Z",
  "scheduledRenewals": []
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e51"></a>
### 51. Daftar paket aktif

**GET `/api/v1/plans`**

Harga integer amountMinor dan currency dari database. Hanya versi paket active. Default limit 12 maksimal 100. Tidak membuat checkout atau pembayaran. Bisa dibaca tanpa login.

Akses: **Publik**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/plans HTTP/1.1
Host: localhost:8080
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponsePlan](data-contracts.md#pageresponseplan).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000060",
      "code": "PREMIUM_MONTH_R1",
      "familyCode": "PREMIUM_MONTH",
      "revision": 1,
      "name": "Premium 1 bulan",
      "months": 1,
      "amountMinor": 39000,
      "currency": "IDR",
      "benefits": {
        "fullLeaderboard": true
      }
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e52"></a>
### 52. Detail versi paket aktif

**GET `/api/v1/plans/{id}`**

ID versi paket aktif; paket nonaktif/tidak ditemukan mendapat 404. Gunakan harga dan mata uang dari server.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/plans/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [Plan](data-contracts.md#plan).

```json
{
  "id": "00000000-0000-4000-8000-000000000060",
  "code": "PREMIUM_MONTH_R1",
  "familyCode": "PREMIUM_MONTH",
  "revision": 1,
  "name": "Premium 1 bulan",
  "months": 1,
  "amountMinor": 39000,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  }
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e53"></a>
### 53. Katalog tryout berhalaman

**GET `/api/v1/catalog/tryouts`**

Filter category, examTypeId, subtestId, search dan ready. sort NEWEST (default), POPULAR (paling banyak dicoba siswa berbeda) atau TITLE; default limit 12 maksimal 100. Stok readiness mengikuti versi soal PUBLISHED terbaru dan taksonomi aktif; start tetap memeriksa stock/exposure personal. Tidak mengarang editionYear dari sourceYear soal.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| category | query | Tidak | string; — |
| search | query | Tidak | string; minLength=0; maxLength=120 |
| examTypeId | query | Tidak | string (uuid); — |
| subtestId | query | Tidak | string (uuid); — |
| ready | query | Tidak | boolean; — |
| sort | query | Tidak | string; pattern=TITLE\|NEWEST\|POPULAR |
| status | query | Tidak | string; pattern=NOT_STARTED\|COMPLETED |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/catalog/tryouts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [TryoutPage](data-contracts.md#tryoutpage).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000002",
      "code": "DEMO_TRYOUT",
      "title": "Tryout UTBK Contoh",
      "category": "UTBK",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "TPS",
      "blueprintVersionId": "00000000-0000-4000-8000-000000000003",
      "durationSeconds": 5400,
      "questionCount": 3,
      "ready": true,
      "attemptCount": 2,
      "latestScore": 80,
      "latestCompletedAt": "2026-11-21T07:00:00Z",
      "packageNumber": 1,
      "editionYear": 2027,
      "description": "Paket latihan UTBK edisi 2027"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 12,
  "counts": {
    "CPNS": 14,
    "UTBK": 22
  }
}
```

- status=COMPLETED berarti sudah pernah dicoba (attemptCount di atas 0), NOT_STARTED berarti belum.
- counts berisi jumlah paket per kategori untuk pencarian yang sama, tanpa saringan category dan status. Kategori tanpa paket tidak muncul.
- Skor sesi EVENT dan WEEKLY_CHALLENGE belum dihitung di sini sampai peringkat diumumkan.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e54"></a>
### 54. Katalog topik berhalaman

**GET `/api/v1/catalog/practice-topics`**

Filter category, examTypeId, subtestId, search dan ready. Urutan TITLE; NEWEST, POPULAR dan status ditolak. Default limit 12 maksimal 100. ready berarti stok global >0; batas/jumlah personal tetap diperiksa saat start.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| category | query | Tidak | string; — |
| search | query | Tidak | string; minLength=0; maxLength=120 |
| examTypeId | query | Tidak | string (uuid); — |
| subtestId | query | Tidak | string (uuid); — |
| ready | query | Tidak | boolean; — |
| sort | query | Tidak | string; pattern=TITLE\|NEWEST\|POPULAR |
| status | query | Tidak | string; pattern=NOT_STARTED\|COMPLETED |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/catalog/practice-topics HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseTopicCard](data-contracts.md#pageresponsetopiccard).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000005",
      "topic": "Aritmetika",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestCode": "NUMERIK",
      "subtest": "Penalaran Numerik",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "TPS",
      "category": "UTBK",
      "questionCount": 12,
      "ready": true
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e55"></a>
### 55. Pilih kelompok leaderboard

**GET `/api/v1/leaderboards/cohorts`**

Filter category, examTypeId dan includeEnded (default false). Hanya cohort ACTIVE yang sudah dimulai; calon cohort masa depan tidak tampil. Satu cohort menunjuk tepat satu form/policy/periode/attemptPolicy. Tidak membuat cohort atau entry otomatis.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| category | query | Tidak | string; — |
| examTypeId | query | Tidak | string (uuid); — |
| includeEnded | query | Tidak | boolean; — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/leaderboards/cohorts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseCohort](data-contracts.md#pageresponsecohort).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000061",
      "title": "Tryout UTBK Contoh",
      "category": "UTBK",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "formId": "00000000-0000-4000-8000-000000000062",
      "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
      "periodStart": "2026-11-01T00:00:00Z",
      "periodEnd": "2026-12-01T00:00:00Z",
      "attemptPolicy": "BEST",
      "ended": false,
      "cohortType": "WEEKLY_PERFORMANCE",
      "code": "UTBK_2026_11",
      "eventStatus": "OPEN",
      "registrationStart": null,
      "registrationEnd": null,
      "attemptStart": null,
      "attemptEnd": null,
      "publicationAt": null
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e56"></a>
### 56. Peringkat satu cohort

**GET `/api/v1/leaderboards/cohorts/{id}/entries`**

Preview gratis maksimal tiga baris pertama; offset tidak dapat melewati batas itu. ownRank tersedia terpisah bila pengguna sudah masuk entry dan menyetujui publikasi. Hak fullLeaderboard membuka pagination dan filter targetKind/targetInstitution/targetProgram (persamaan persis). Filter target tanpa hak mendapat 403 PREMIUM_REQUIRED. Rank tetap peringkat cohort ketika difilter, bukan dihitung ulang. totalParticipants mengikuti filter; accessibleTotal dibatasi 3 pada preview. Akun suspended/opt-out dan hasil abandon tidak tampil. Tidak membocorkan email/ID akun.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| targetInstitution | query | Tidak | string; minLength=0; maxLength=180 |
| targetProgram | query | Tidak | string; minLength=0; maxLength=180 |
| targetKind | query | Tidak | string; pattern=CAMPUS\|CIVIL_SERVICE\|ACADEMY\|SCHOOL |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/leaderboards/cohorts/00000000-0000-4000-8000-000000000006/entries HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [Rankings](data-contracts.md#rankings).

```json
{
  "cohort": {
    "id": "00000000-0000-4000-8000-000000000061",
    "title": "Tryout UTBK Contoh",
    "category": "UTBK",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "formId": "00000000-0000-4000-8000-000000000062",
    "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
    "periodStart": "2026-11-01T00:00:00Z",
    "periodEnd": "2026-12-01T00:00:00Z",
    "attemptPolicy": "BEST",
    "ended": false,
    "cohortType": "WEEKLY_PERFORMANCE",
    "code": "UTBK_2026_11",
    "eventStatus": "OPEN",
    "registrationStart": null,
    "registrationEnd": null,
    "attemptStart": null,
    "attemptEnd": null,
    "publicationAt": null
  },
  "accessTier": "FULL",
  "leaderboardOptIn": true,
  "totalParticipants": 1,
  "accessibleTotal": 1,
  "offset": 0,
  "limit": 20,
  "items": [
    {
      "rank": 1,
      "displayName": "Siswa Contoh",
      "totalScore": 80,
      "targetKind": "CAMPUS",
      "targetInstitution": "Universitas Contoh",
      "targetProgram": "Informatika",
      "currentUser": true,
      "previousRank": 2,
      "rankDelta": 1,
      "previousTotalScore": 75,
      "scoreDelta": 5,
      "comparisonAt": "2026-11-20T17:00:00Z",
      "rankMovement": "UP",
      "completedAttempts": 2
    }
  ],
  "ownRank": {
    "rank": 1,
    "displayName": "Siswa Contoh",
    "totalScore": 80,
    "targetKind": "CAMPUS",
    "targetInstitution": "Universitas Contoh",
    "targetProgram": "Informatika",
    "currentUser": true,
    "previousRank": 2,
    "rankDelta": 1,
    "previousTotalScore": 75,
    "scoreDelta": 5,
    "comparisonAt": "2026-11-20T17:00:00Z",
    "rankMovement": "UP",
    "completedAttempts": 2
  },
  "scope": {
    "type": "GLOBAL",
    "targetKind": null,
    "targetInstitution": null,
    "targetProgram": null,
    "label": "Peringkat Global"
  },
  "statistics": {
    "averageScore": 80,
    "highestScore": 80,
    "lowestScore": 80,
    "completedAttempts": 2,
    "rankedParticipants": 1
  },
  "rankingPolicy": {
    "version": "CURRENT_RANK_V1",
    "attemptPolicy": "BEST",
    "scorePolicy": "COHORT_SCORE",
    "tieBreakers": [
      "TOTAL_SCORE_DESC"
    ],
    "integrityReviewRequired": false
  },
  "calculatedAt": "2026-11-21T07:00:00Z",
  "publishedAt": null
}
```

- rankMovement: NEW, UP, DOWN, atau SAME, dihitung dari snapshot pembanding.
- WEEKLY_PERFORMANCE tidak memakai tahap publish, jadi peringkatnya selalu bisa dibaca.
- rankingPolicy.scorePolicy: FIXED_EVENT_FORM untuk EVENT, BALANCED_VARIANT_FORMS untuk WEEKLY_CHALLENGE, dan COHORT_SCORE untuk WEEKLY_PERFORMANCE.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 INVALID_FILTER.
- 409 LEADERBOARD_NOT_PUBLISHED untuk EVENT dan WEEKLY_CHALLENGE yang belum diumumkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e57"></a>
### 57. Baca persetujuan leaderboard

**GET `/api/v1/users/current/privacy`**

Default opt-out. updatedAt null jika belum pernah mengubah persetujuan.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/privacy HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PrivacyResponse](data-contracts.md#privacyresponse).

```json
{
  "leaderboardOptIn": true,
  "updatedAt": "2026-11-21T07:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e58"></a>
### 58. Ubah persetujuan leaderboard

**PATCH `/api/v1/users/current/privacy`**

Body eksplisit leaderboardOptIn wajib. Persetujuan/waktu dan audit request dicatat atomik. Opt-out langsung menyembunyikan entry lama; opt-in tidak otomatis membuat ranking.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/users/current/privacy HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PrivacyRequest](data-contracts.md#privacyrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "leaderboardOptIn": true
}
```

#### Response

Schema: [PrivacyResponse](data-contracts.md#privacyresponse).

```json
{
  "leaderboardOptIn": true,
  "updatedAt": "2026-11-21T07:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Petugas soal lanjutan

<a id="e59"></a>
### 59. Baca atau simpan draft

**GET `/api/v1/staff/questions/{id}/draft`**

GET latest question + editor revision. PUT hanya DRAFT nonarsip; expectedVersionId dan expectedRevision wajib cocok. Opsi diganti atomik, revision naik sekali; konflik 409 REVISION_CONFLICT.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/draft HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [DraftView](data-contracts.md#draftview).

```json
{
  "question": {
    "id": "00000000-0000-4000-8000-000000000007",
    "versionId": "00000000-0000-4000-8000-000000000008",
    "code": "Q-00000000-0000-4000-8000-000000000007",
    "version": 1,
    "status": "DRAFT",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "sourceYear": 2026,
    "sourceTitle": "Contoh PDF PastiSiap",
    "sourcePage": 1,
    "content": {
      "stemText": "Berapa hasil 2 + 3?",
      "options": [
        {
          "code": "A",
          "text": "4",
          "correct": false,
          "weight": 0
        },
        {
          "code": "B",
          "text": "5",
          "correct": true,
          "weight": 1
        }
      ],
      "explanation": "Dua ditambah tiga sama dengan lima.",
      "shuffleAllowed": false,
      "images": [],
      "answerType": "SINGLE_CHOICE",
      "answerPayload": null,
      "passage": null
    }
  },
  "revision": 0
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e60"></a>
### 60. Baca atau simpan draft

**PUT `/api/v1/staff/questions/{id}/draft`**

GET latest question + editor revision. PUT hanya DRAFT nonarsip; expectedVersionId dan expectedRevision wajib cocok. Opsi diganti atomik, revision naik sekali; konflik 409 REVISION_CONFLICT.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PUT /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/draft HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [DraftRequest](data-contracts.md#draftrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 0,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  },
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [DraftView](data-contracts.md#draftview).

```json
{
  "question": {
    "id": "00000000-0000-4000-8000-000000000007",
    "versionId": "00000000-0000-4000-8000-000000000008",
    "code": "Q-00000000-0000-4000-8000-000000000007",
    "version": 1,
    "status": "DRAFT",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "sourceYear": 2026,
    "sourceTitle": "Contoh PDF PastiSiap",
    "sourcePage": 1,
    "content": {
      "stemText": "Berapa hasil 2 + 3?",
      "options": [
        {
          "code": "A",
          "text": "4",
          "correct": false,
          "weight": 0
        },
        {
          "code": "B",
          "text": "5",
          "correct": true,
          "weight": 1
        }
      ],
      "explanation": "Dua ditambah tiga sama dengan lima.",
      "shuffleAllowed": false,
      "images": [],
      "answerType": "SINGLE_CHOICE",
      "answerPayload": null,
      "passage": null
    }
  },
  "revision": 0
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Admin platform

<a id="e61"></a>
### 61. Ganti role akun

**PUT `/api/v1/admin/users/{id}/roles`**

Mengganti seluruh himpunan role. Registrasi publik tidak bisa memakai endpoint ini. Perubahan menaikkan auth_revision dan mencabut sesi lama; satu admin aktif wajib dipertahankan, termasuk permintaan bersamaan.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PUT /api/v1/admin/users/00000000-0000-4000-8000-000000000006/roles HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [RolesRequest](data-contracts.md#rolesrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "roles": [
    "QUESTION_STAFF"
  ],
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [AdminUserResponse](data-contracts.md#adminuserresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "petugas@example.com",
  "displayName": "Petugas Contoh",
  "userType": "INTERNAL",
  "status": "ACTIVE",
  "roles": [
    "QUESTION_STAFF"
  ],
  "createdAt": "2026-11-20T07:00:00Z",
  "updatedAt": "2026-11-20T07:00:00Z"
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Petugas soal lanjutan

<a id="e62"></a>
### 62. Riwayat versi master

**GET `/api/v1/staff/questions/{id}/versions`**

Metadata versi/revisi/editor/timestamp, terbaru dahulu.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/versions HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [VersionSummary](data-contracts.md#versionsummary).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000008",
    "version": 1,
    "status": "DRAFT",
    "revision": 0,
    "createdBy": "00000000-0000-4000-8000-000000000001",
    "createdAt": "2026-11-20T07:00:00Z"
  }
]
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e63"></a>
### 63. Simpan kandidat terpilih sebagai draft

**POST `/api/v1/staff/imports/{id}/save`**

candidateIds maksimal 100, satu batch, transaksi semua atau rollback. Replay kandidat tersimpan mengembalikan master sama. Tidak otomatis publish.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/imports/00000000-0000-4000-8000-000000000020/save HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [SaveCandidatesRequest](data-contracts.md#savecandidatesrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "candidateIds": [
    "00000000-0000-4000-8000-000000000022"
  ],
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: array dari [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000007",
    "versionId": "00000000-0000-4000-8000-000000000008",
    "code": "Q-00000000-0000-4000-8000-000000000007",
    "version": 1,
    "status": "DRAFT",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "sourceYear": 2026,
    "sourceTitle": "Contoh PDF PastiSiap",
    "sourcePage": 1,
    "content": {
      "stemText": "Berapa hasil 2 + 3?",
      "options": [
        {
          "code": "A",
          "text": "4",
          "correct": false,
          "weight": 0
        },
        {
          "code": "B",
          "text": "5",
          "correct": true,
          "weight": 1
        }
      ],
      "explanation": "Dua ditambah tiga sama dengan lima.",
      "shuffleAllowed": false,
      "images": [],
      "answerType": "SINGLE_CHOICE",
      "answerPayload": null,
      "passage": null
    }
  }
]
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e64"></a>
### 64. Retry impor gagal

**POST `/api/v1/staff/imports/{id}/retry`**

Hanya job FAILED setelah retry otomatis habis. Memakai job/batch/file yang sama tanpa duplikasi. Belum mendukung retry per halaman/lampiran kunci terpisah.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/imports/00000000-0000-4000-8000-000000000020/retry HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [MutationReason](data-contracts.md#mutationreason). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [ImportResponse](data-contracts.md#importresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "status": "READY",
  "fileId": "00000000-0000-4000-8000-000000000021",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourceYear": 2026,
  "pageCount": 1,
  "candidateCount": 2,
  "validCount": 2,
  "invalidCount": 0,
  "errorCode": null,
  "jobStatus": "SUCCEEDED",
  "jobErrorCode": null,
  "createdAt": "2026-11-19T07:00:00Z"
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Admin platform

<a id="e65"></a>
### 65. Daftar atau buat akun internal

**GET `/api/v1/admin/users`**

GET mencari nama/email/UUID, status dan periode dengan pagination. POST membuat akun INTERNAL tanpa password, dengan email yang akan dipakai Google SSO; tidak mengirim undangan email. Email duplikat ditolak.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/users HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseAdminUserResponse](data-contracts.md#pageresponseadminuserresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000001",
      "email": "petugas@example.com",
      "displayName": "Petugas Contoh",
      "userType": "INTERNAL",
      "status": "ACTIVE",
      "roles": [
        "QUESTION_STAFF"
      ],
      "createdAt": "2026-11-20T07:00:00Z",
      "updatedAt": "2026-11-20T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e66"></a>
### 66. Daftar atau buat akun internal

**POST `/api/v1/admin/users`**

GET mencari nama/email/UUID, status dan periode dengan pagination. POST membuat akun INTERNAL tanpa password, dengan email yang akan dipakai Google SSO; tidak mengirim undangan email. Email duplikat ditolak.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/users HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [InternalUserRequest](data-contracts.md#internaluserrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "email": "petugas-baru@example.com",
  "displayName": "Petugas Contoh",
  "roles": [
    "QUESTION_STAFF"
  ],
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [AdminUserResponse](data-contracts.md#adminuserresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "petugas@example.com",
  "displayName": "Petugas Contoh",
  "userType": "INTERNAL",
  "status": "ACTIVE",
  "roles": [
    "QUESTION_STAFF"
  ],
  "createdAt": "2026-11-20T07:00:00Z",
  "updatedAt": "2026-11-20T07:00:00Z"
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e67"></a>
### 67. Buat topik

**POST `/api/v1/admin/topics`**

Parent subtes harus ada.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/topics HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [TopicRequest](data-contracts.md#topicrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "name": "Aritmetika",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
  "code": "ARITMETIKA"
}
```

#### Response

Schema: [TaxonomyItem](data-contracts.md#taxonomyitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e68"></a>
### 68. Buat subtes

**POST `/api/v1/admin/subtests`**

Parent jenis ujian harus ada.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/subtests HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [SubtestRequest](data-contracts.md#subtestrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "NUMERIK",
  "name": "Penalaran Numerik",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [TaxonomyItem](data-contracts.md#taxonomyitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e69"></a>
### 69. Cabut hak langganan

**POST `/api/v1/admin/subscriptions/{id}/revoke`**

Mencabut seluruh grant dari subscription dan memberi status REVOKED, dengan alasan/audit. Ini tindakan akses, bukan refund keuangan.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/subscriptions/00000000-0000-4000-8000-000000000006/revoke HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [MutationReason](data-contracts.md#mutationreason). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [AdminSubscriptionResponse](data-contracts.md#adminsubscriptionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "userId": "00000000-0000-4000-8000-000000000090",
  "startsAt": "2026-11-20T07:00:00Z",
  "endsAt": "2026-11-20T07:00:00Z",
  "status": "ACTIVE",
  "grants": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "orderId": "00000000-0000-4000-8000-000000000090",
      "startsAt": "2026-11-20T07:00:00Z",
      "endsAt": "2026-11-20T07:00:00Z",
      "revokedAt": "2026-11-20T07:00:00Z"
    }
  ]
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e70"></a>
### 70. Daftar atau buat policy skor

**GET `/api/v1/admin/scoring-policies`**

POST code yang sama membentuk version berikutnya. Hanya BINARY/OPTION_WEIGHT, SUM/HALF_UP dan aturan yang didukung kalkulator; policy yang dirujuk tidak ditimpa.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/scoring-policies HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponsePolicyResponse](data-contracts.md#pageresponsepolicyresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000070",
      "code": "BINARY_100",
      "version": 1,
      "method": "BINARY",
      "scale": 100,
      "rules": {
        "correctPoints": 1,
        "wrongPoints": 0,
        "emptyPoints": 0
      },
      "status": "ACTIVE",
      "deletable": false,
      "usage": {
        "blueprintVersions": 1,
        "assessmentVersions": 0,
        "scoreRuns": 0,
        "leaderboardCohorts": 0,
        "total": 1
      }
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e71"></a>
### 71. Daftar atau buat policy skor

**POST `/api/v1/admin/scoring-policies`**

POST code yang sama membentuk version berikutnya. Hanya BINARY/OPTION_WEIGHT, SUM/HALF_UP dan aturan yang didukung kalkulator; policy yang dirujuk tidak ditimpa.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/scoring-policies HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PolicyRequest](data-contracts.md#policyrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "code": "BINARY_100",
  "method": "BINARY",
  "scale": 100,
  "rules": {
    "correctPoints": 1,
    "wrongPoints": 0,
    "emptyPoints": 0
  },
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [PolicyResponse](data-contracts.md#policyresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000070",
  "code": "BINARY_100",
  "version": 1,
  "method": "BINARY",
  "scale": 100,
  "rules": {
    "correctPoints": 1,
    "wrongPoints": 0,
    "emptyPoints": 0
  },
  "status": "ACTIVE",
  "deletable": false,
  "usage": {
    "blueprintVersions": 1,
    "assessmentVersions": 0,
    "scoreRuns": 0,
    "leaderboardCohorts": 0,
    "total": 1
  }
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e72"></a>
### 72. Daftar atau buat keluarga paket

**GET `/api/v1/admin/plans`**

GET pagination/pencarian nama/family code. POST membuat revisi pertama; harga minor unit integer dan manfaat eksplisit.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/plans HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponsePlanResponse](data-contracts.md#pageresponseplanresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "familyCode": "PREMIUM_1_MONTH",
      "revision": 1,
      "name": "Nama contoh",
      "months": 1,
      "amountMinor": 1,
      "currency": "IDR",
      "benefits": {
        "fullLeaderboard": true
      },
      "active": true
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e73"></a>
### 73. Daftar atau buat keluarga paket

**POST `/api/v1/admin/plans`**

GET pagination/pencarian nama/family code. POST membuat revisi pertama; harga minor unit integer dan manfaat eksplisit.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/plans HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PlanRequest](data-contracts.md#planrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "code": "PREMIUM_1_MONTH",
  "name": "Premium 1 bulan",
  "months": 1,
  "amountMinor": 39000,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  },
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [PlanResponse](data-contracts.md#planresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "familyCode": "PREMIUM_1_MONTH",
  "revision": 1,
  "name": "Nama contoh",
  "months": 1,
  "amountMinor": 1,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  },
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e74"></a>
### 74. Buat revisi harga baru

**POST `/api/v1/admin/plans/{id}/versions`**

Harus berasal dari revisi terakhir dan family code sama. Versi lama nonaktif untuk penjualan; field harga/manfaat lama tidak ditimpa.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/plans/00000000-0000-4000-8000-000000000006/versions HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PlanRequest](data-contracts.md#planrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "code": "PREMIUM_1_MONTH",
  "name": "Premium 1 bulan",
  "months": 1,
  "amountMinor": 39000,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  },
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [PlanResponse](data-contracts.md#planresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "familyCode": "PREMIUM_1_MONTH",
  "revision": 1,
  "name": "Nama contoh",
  "months": 1,
  "amountMinor": 1,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  },
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e75"></a>
### 75. Catat permintaan refund

**POST `/api/v1/admin/orders/{id}/refunds`**

202 PENDING_PROVIDER hanya mencatat kasus; belum memindahkan uang, merevoke grant atau menandai REFUNDED. Hanya order PAID; jumlah kumulatif reserved/succeeded tidak melebihi nilai order. Key scoped ke order, replay nominal sama mengembalikan request lama.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 202**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| Idempotency-Key | header | Tidak | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/orders/00000000-0000-4000-8000-000000000006/refunds HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [RefundRequest](data-contracts.md#refundrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "amountMinor": 10000,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [RefundResponse](data-contracts.md#refundresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000080",
  "orderId": "00000000-0000-4000-8000-000000000081",
  "amountMinor": 10000,
  "currency": "IDR",
  "status": "PENDING_PROVIDER",
  "createdAt": "2026-11-20T07:00:00Z",
  "completedAt": null
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e76"></a>
### 76. Rekonsiliasi belum dikonfigurasi

**POST `/api/v1/admin/orders/{id}/reconcile`**

Resource order diperiksa. Selalu 503 PAYMENT_PROVIDER_NOT_CONFIGURED sampai adapter gateway dipilih/diimplementasikan. Tidak mengubah order menjadi PAID.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 503**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/orders/00000000-0000-4000-8000-000000000006/reconcile HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [MutationReason](data-contracts.md#mutationreason). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [ApiError](data-contracts.md#apierror).

```json
{
  "code": "PAYMENT_PROVIDER_NOT_CONFIGURED",
  "message": "Gateway reconciliation is unavailable until a payment provider is configured; order status was not changed",
  "fieldErrors": {},
  "requestId": "example-request-id"
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e77"></a>
### 77. Retry job gagal

**POST `/api/v1/admin/jobs/{id}/retry`**

Hanya FAILED dan jenis IMPORT_PDF/IMPORT_XLSX/SCORE_ATTEMPT. Reset attempts/lease dan antrekan ID yang sama; PROCESSING/QUEUED/SUCCEEDED ditolak. Bukan regrade hasil selesai.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/jobs/00000000-0000-4000-8000-000000000006/retry HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [MutationReason](data-contracts.md#mutationreason). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [JobResponse](data-contracts.md#jobresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000082",
  "type": "IMPORT_PDF",
  "status": "FAILED",
  "attempts": 5,
  "maxAttempts": 5,
  "runAfter": "2026-11-20T07:00:00Z",
  "leaseUntil": null,
  "errorCode": "EXTRACTION_FAILED",
  "createdAt": "2026-11-20T07:00:00Z"
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e78"></a>
### 78. Buat jenis ujian

**POST `/api/v1/admin/exam-types`**

Parent kategori harus ada.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/exam-types HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [ExamTypeRequest](data-contracts.md#examtyperequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "categoryId": "00000000-0000-4000-8000-000000000024",
  "code": "TPS",
  "name": "Tes Potensi Skolastik",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [TaxonomyItem](data-contracts.md#taxonomyitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e79"></a>
### 79. Buat kategori

**POST `/api/v1/admin/categories`**

Kode stabil, nama dan status aktif.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/categories HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [CategoryRequest](data-contracts.md#categoryrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "code": "UTBK",
  "name": "Ujian Tulis Berbasis Komputer",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [TaxonomyItem](data-contracts.md#taxonomyitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e80"></a>
### 80. Daftar atau buat paket tryout

**GET `/api/v1/admin/blueprints`**

Hanya mode TRYOUT; blueprint internal latihan tidak dikelola melalui endpoint admin ini.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/blueprints HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseBlueprintResponse](data-contracts.md#pageresponseblueprintresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000002",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "code": "TRYOUT_UTBK_01",
      "title": "Tryout UTBK 01",
      "status": "ACTIVE",
      "activeVersionId": "00000000-0000-4000-8000-000000000003",
      "packageNumber": 1,
      "editionYear": 2027,
      "description": "Paket latihan UTBK edisi 2027",
      "revision": 0
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e81"></a>
### 81. Daftar atau buat paket tryout

**POST `/api/v1/admin/blueprints`**

Hanya mode TRYOUT; blueprint internal latihan tidak dikelola melalui endpoint admin ini.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| Idempotency-Key | header | Tidak | string; — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/blueprints HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [BlueprintRequest](data-contracts.md#blueprintrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "TRYOUT_UTBK_01",
  "title": "Tryout UTBK 01",
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [BlueprintResponse](data-contracts.md#blueprintresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000002",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "TRYOUT_UTBK_01",
  "title": "Tryout UTBK 01",
  "status": "ACTIVE",
  "activeVersionId": "00000000-0000-4000-8000-000000000003",
  "packageNumber": 1,
  "editionYear": 2027,
  "description": "Paket latihan UTBK edisi 2027",
  "revision": 0
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e82"></a>
### 82. Buat komposisi draft baru

**POST `/api/v1/admin/blueprints/{id}/versions`**

Durasi 60–86400 detik, policy aktif dan section dalam jenis ujian yang sama. Satu section per subtes mencegah overlap. Filter topik/tahun eksplisit. Tidak mengubah versi terbit. questionSetIds membatasi pool ke kumpulan sumber aktif dari examType yang sama; kosong mempertahankan pool legacy. Jangan gabungkan dengan sourceYear. difficultyQuotas berisi EASY/MEDIUM/HARD unik dengan jumlah tepat questionCount. repeatPolicy=UNSEEN_TODAY (default tryout), NEVER_SEEN, atau RECYCLE_OLDEST. Tidak menurunkan jumlah/komposisi saat stok personal habis: 409 POOL_NOT_READY tanpa kuota terpakai.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| Idempotency-Key | header | Tidak | string; — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/blueprints/00000000-0000-4000-8000-000000000006/versions HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [BlueprintVersionRequest](data-contracts.md#blueprintversionrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "durationSeconds": 5400,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "questionCount": 3,
      "topicId": "00000000-0000-4000-8000-000000000005",
      "sourceYear": null,
      "questionSetIds": [
        "00000000-0000-4000-8000-000000000100"
      ],
      "difficultyQuotas": [
        {
          "difficulty": "EASY",
          "count": 1
        },
        {
          "difficulty": "MEDIUM",
          "count": 2
        }
      ],
      "repeatPolicy": "UNSEEN_TODAY"
    }
  ],
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [BlueprintVersion](data-contracts.md#blueprintversion).

```json
{
  "id": "00000000-0000-4000-8000-000000000003",
  "version": 1,
  "status": "ACTIVE",
  "durationSeconds": 5400,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "sections": [
    {
      "id": "00000000-0000-4000-8000-000000000023",
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Numerik",
      "questionCount": 3,
      "topicId": "00000000-0000-4000-8000-000000000005",
      "sourceYear": null,
      "available": 12,
      "questionSetIds": [
        "00000000-0000-4000-8000-000000000100"
      ],
      "difficultyQuotas": [
        {
          "difficulty": "EASY",
          "count": 1
        },
        {
          "difficulty": "MEDIUM",
          "count": 2
        }
      ],
      "repeatPolicy": "UNSEEN_TODAY",
      "sources": [
        {
          "id": "00000000-0000-4000-8000-000000000100",
          "code": "UTBK_2025_A",
          "title": "Sumber UTBK 2025 paket A",
          "sourceYear": 2025,
          "status": "ACTIVE",
          "usageScope": "BOTH"
        }
      ]
    }
  ],
  "ready": true,
  "scoringPolicy": {
    "id": "00000000-0000-4000-8000-000000000070",
    "code": "BINARY_100",
    "version": 1,
    "method": "BINARY",
    "scale": 100,
    "rules": {
      "correctPoints": 1,
      "wrongPoints": 0,
      "emptyPoints": 0
    },
    "status": "ACTIVE",
    "deletable": false,
    "usage": {
      "blueprintVersions": 1,
      "assessmentVersions": 0,
      "scoreRuns": 0,
      "leaderboardCohorts": 0,
      "total": 1
    }
  }
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e83"></a>
### 83. Terbitkan versi blueprint

**POST `/api/v1/admin/blueprints/{id}/versions/{versionId}/publish`**

Pool kurang ditolak. expectedActiveVersionId=null untuk publikasi pertama; sesudahnya kirim active version terakhir agar konflik penulisan terdeteksi. Versi/sesi lama tetap immutable.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| versionId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/blueprints/00000000-0000-4000-8000-000000000006/versions/00000000-0000-4000-8000-000000000003/publish HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PublishRequest](data-contracts.md#publishrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedActiveVersionId": null,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [BlueprintDetail](data-contracts.md#blueprintdetail).

```json
{
  "blueprint": {
    "id": "00000000-0000-4000-8000-000000000002",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "code": "TRYOUT_UTBK_01",
    "title": "Tryout UTBK 01",
    "status": "ACTIVE",
    "activeVersionId": "00000000-0000-4000-8000-000000000003",
    "packageNumber": 1,
    "editionYear": 2027,
    "description": "Paket latihan UTBK edisi 2027",
    "revision": 0
  },
  "versions": [
    {
      "id": "00000000-0000-4000-8000-000000000003",
      "version": 1,
      "status": "ACTIVE",
      "durationSeconds": 5400,
      "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
      "sections": [
        {
          "id": "00000000-0000-4000-8000-000000000023",
          "position": 1,
          "subtestId": "00000000-0000-4000-8000-000000000004",
          "subtestName": "Penalaran Numerik",
          "questionCount": 3,
          "topicId": "00000000-0000-4000-8000-000000000005",
          "sourceYear": null,
          "available": 12,
          "questionSetIds": [
            "00000000-0000-4000-8000-000000000100"
          ],
          "difficultyQuotas": [
            {
              "difficulty": "EASY",
              "count": 1
            },
            {
              "difficulty": "MEDIUM",
              "count": 2
            }
          ],
          "repeatPolicy": "UNSEEN_TODAY",
          "sources": [
            {
              "id": "00000000-0000-4000-8000-000000000100",
              "code": "UTBK_2025_A",
              "title": "Sumber UTBK 2025 paket A",
              "sourceYear": 2025,
              "status": "ACTIVE",
              "usageScope": "BOTH"
            }
          ]
        }
      ],
      "ready": true,
      "scoringPolicy": {
        "id": "00000000-0000-4000-8000-000000000070",
        "code": "BINARY_100",
        "version": 1,
        "method": "BINARY",
        "scale": 100,
        "rules": {
          "correctPoints": 1,
          "wrongPoints": 0,
          "emptyPoints": 0
        },
        "status": "ACTIVE",
        "deletable": false,
        "usage": {
          "blueprintVersions": 1,
          "assessmentVersions": 0,
          "scoreRuns": 0,
          "leaderboardCohorts": 0,
          "total": 1
        }
      }
    }
  ]
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e84"></a>
### 84. Suspend atau pulihkan akun

**PATCH `/api/v1/admin/users/{id}/status`**

ACTIVE/SUSPENDED dengan alasan. Sesi lama tidak hidup kembali setelah restore; pengguna harus login lagi. Jawaban/snapshot ujian tidak diubah. Admin aktif terakhir dilindungi.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/users/00000000-0000-4000-8000-000000000006/status HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [StatusRequest](data-contracts.md#statusrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "status": "SUSPENDED",
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [AdminUserResponse](data-contracts.md#adminuserresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "petugas@example.com",
  "displayName": "Petugas Contoh",
  "userType": "INTERNAL",
  "status": "ACTIVE",
  "roles": [
    "QUESTION_STAFF"
  ],
  "createdAt": "2026-11-20T07:00:00Z",
  "updatedAt": "2026-11-20T07:00:00Z"
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e85"></a>
### 85. Perbarui topik

**PATCH `/api/v1/admin/topics/{id}`**

Parent immutable; nonaktifkan tanpa menghapus soal dan sesi lama.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/topics/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [TopicRequest](data-contracts.md#topicrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "name": "Aritmetika",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
  "code": "ARITMETIKA"
}
```

#### Response

Schema: [TaxonomyItem](data-contracts.md#taxonomyitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e86"></a>
### 86. Perbarui subtes

**PATCH `/api/v1/admin/subtests/{id}`**

Parent dan kode immutable untuk mencegah pemindahan bank soal lintas ujian.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/subtests/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [SubtestRequest](data-contracts.md#subtestrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "NUMERIK",
  "name": "Penalaran Numerik",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [TaxonomyItem](data-contracts.md#taxonomyitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e87"></a>
### 87. Buka atau hentikan penjualan

**PATCH `/api/v1/admin/plans/{id}/availability`**

Hanya revisi terakhir dapat diaktifkan; tidak mengubah snapshot order/akses yang sudah dibeli.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/plans/00000000-0000-4000-8000-000000000006/availability HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [ActiveRequest](data-contracts.md#activerequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "active": false,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [PlanResponse](data-contracts.md#planresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "familyCode": "PREMIUM_1_MONTH",
  "revision": 1,
  "name": "Nama contoh",
  "months": 1,
  "amountMinor": 1,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  },
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e88"></a>
### 88. Perbarui jenis ujian

**PATCH `/api/v1/admin/exam-types/{id}`**

Parent dan kode immutable; buat master baru untuk pindah lingkup.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/exam-types/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [ExamTypeRequest](data-contracts.md#examtyperequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "categoryId": "00000000-0000-4000-8000-000000000024",
  "code": "TPS",
  "name": "Tes Potensi Skolastik",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [TaxonomyItem](data-contracts.md#taxonomyitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e89"></a>
### 89. Perbarui kategori

**PATCH `/api/v1/admin/categories/{id}`**

Nama/status dapat berubah; kode stabil tidak diganti.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/categories/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [CategoryRequest](data-contracts.md#categoryrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "code": "UTBK",
  "name": "Ujian Tulis Berbasis Komputer",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [TaxonomyItem](data-contracts.md#taxonomyitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e90"></a>
### 90. Aktifkan atau arsip katalog

**PATCH `/api/v1/admin/blueprints/{id}/status`**

Reaktivasi memerlukan active version dan stok cukup. Archive menghentikan start baru; sesi/history lama tetap dapat dibaca.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/blueprints/00000000-0000-4000-8000-000000000006/status HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [BlueprintStatusRequest](data-contracts.md#blueprintstatusrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "status": "ARCHIVED",
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
  "expectedRevision": 0
}
```

#### Response

Schema: [BlueprintDetail](data-contracts.md#blueprintdetail).

```json
{
  "blueprint": {
    "id": "00000000-0000-4000-8000-000000000002",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "code": "TRYOUT_UTBK_01",
    "title": "Tryout UTBK 01",
    "status": "ACTIVE",
    "activeVersionId": "00000000-0000-4000-8000-000000000003",
    "packageNumber": 1,
    "editionYear": 2027,
    "description": "Paket latihan UTBK edisi 2027",
    "revision": 0
  },
  "versions": [
    {
      "id": "00000000-0000-4000-8000-000000000003",
      "version": 1,
      "status": "ACTIVE",
      "durationSeconds": 5400,
      "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
      "sections": [
        {
          "id": "00000000-0000-4000-8000-000000000023",
          "position": 1,
          "subtestId": "00000000-0000-4000-8000-000000000004",
          "subtestName": "Penalaran Numerik",
          "questionCount": 3,
          "topicId": "00000000-0000-4000-8000-000000000005",
          "sourceYear": null,
          "available": 12,
          "questionSetIds": [
            "00000000-0000-4000-8000-000000000100"
          ],
          "difficultyQuotas": [
            {
              "difficulty": "EASY",
              "count": 1
            },
            {
              "difficulty": "MEDIUM",
              "count": 2
            }
          ],
          "repeatPolicy": "UNSEEN_TODAY",
          "sources": [
            {
              "id": "00000000-0000-4000-8000-000000000100",
              "code": "UTBK_2025_A",
              "title": "Sumber UTBK 2025 paket A",
              "sourceYear": 2025,
              "status": "ACTIVE",
              "usageScope": "BOTH"
            }
          ]
        }
      ],
      "ready": true,
      "scoringPolicy": {
        "id": "00000000-0000-4000-8000-000000000070",
        "code": "BINARY_100",
        "version": 1,
        "method": "BINARY",
        "scale": 100,
        "rules": {
          "correctPoints": 1,
          "wrongPoints": 0,
          "emptyPoints": 0
        },
        "status": "ACTIVE",
        "deletable": false,
        "usage": {
          "blueprintVersions": 1,
          "assessmentVersions": 0,
          "scoreRuns": 0,
          "leaderboardCohorts": 0,
          "total": 1
        }
      }
    }
  ]
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Petugas soal lanjutan

<a id="e91"></a>
### 91. Baca versi soal tertentu

**GET `/api/v1/staff/questions/{id}/versions/{versionId}`**

Versi wajib milik question yang dituju; konten/kunci/pembahasan historis untuk petugas saja.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| versionId | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/versions/00000000-0000-4000-8000-000000000008 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 1,
  "status": "DRAFT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourcePage": 1,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e92"></a>
### 92. Cari master dengan pagination

**GET `/api/v1/staff/question-bank`**

Filter search, categoryId, examTypeId, subtestId, topicId, sourceYear, status, batchId. Default 10 per halaman; total dan ringkasan versi terbaru. Versi terbit lama masih bisa dipakai walau versi terbaru draft.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| categoryId | query | Tidak | string (uuid); — |
| examTypeId | query | Tidak | string (uuid); — |
| subtestId | query | Tidak | string (uuid); — |
| topicId | query | Tidak | string (uuid); — |
| sourceYear | query | Tidak | integer (int32); minimum=1900; maximum=2200 |
| status | query | Tidak | string; pattern=DRAFT\|PUBLISHED\|UNPUBLISHED\|ARCHIVED |
| batchId | query | Tidak | string (uuid); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/staff/question-bank HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseQuestionSummary](data-contracts.md#pageresponsequestionsummary).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000007",
      "code": "Q-EXAMPLE",
      "versionId": "00000000-0000-4000-8000-000000000008",
      "version": 1,
      "status": "DRAFT",
      "revision": 0,
      "category": "UTBK",
      "examType": "TPS",
      "subtest": "Penalaran Numerik",
      "topic": "Aritmetika",
      "sourceYear": 2026,
      "sourceTitle": "Sumber contoh",
      "stemPreview": "Berapa hasil satu tambah satu?",
      "batchId": null
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e93"></a>
### 93. Kebutuhan stok blueprint

**GET `/api/v1/staff/pool-requirements`**

Ringkasan section versi terakhir tiap blueprint nonarsip, filter topik/tahun dan jumlah terbit. Ini indikator pasokan; readiness admin melakukan pemeriksaan opsi/scope lebih lengkap.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| offset | query | Tidak | integer (int32); minimum=0; default=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100; default=10 |

#### Contoh request

```http
GET /api/v1/staff/pool-requirements HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponsePoolRequirement](data-contracts.md#pageresponsepoolrequirement).

```json
{
  "items": [
    {
      "blueprintId": "00000000-0000-4000-8000-000000000090",
      "blueprintTitle": "Tryout contoh",
      "versionId": "00000000-0000-4000-8000-000000000090",
      "version": 1,
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000090",
      "subtestName": "Penalaran Numerik",
      "required": 1,
      "publishedAvailable": 1
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e94"></a>
### 94. Cari riwayat unggahan

**GET `/api/v1/staff/import-history`**

Pagination total dengan search nama berkas/sumber/UUID, subtestId, uploaderId dan status. Seluruh ruang konten sesuai izin petugas. Riwayat legacy tetap tersedia dan mengecualikan tempat sampah; FE terbaru memakai /staff/upload-history untuk metadata/permissions terpadu.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| subtestId | query | Tidak | string (uuid); — |
| uploaderId | query | Tidak | string (uuid); — |
| status | query | Tidak | string; pattern=QUEUED\|READY\|NEEDS_INPUT\|FAILED |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/staff/import-history HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseImportSummary](data-contracts.md#pageresponseimportsummary).

```json
{
  "items": [
    {
      "batch": {
        "id": "00000000-0000-4000-8000-000000000020",
        "status": "READY",
        "fileId": "00000000-0000-4000-8000-000000000021",
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "topicId": "00000000-0000-4000-8000-000000000005",
        "sourceTitle": "Contoh PDF PastiSiap",
        "sourceYear": 2026,
        "pageCount": 1,
        "candidateCount": 2,
        "validCount": 2,
        "invalidCount": 0,
        "errorCode": null,
        "jobStatus": "SUCCEEDED",
        "jobErrorCode": null,
        "createdAt": "2026-11-19T07:00:00Z"
      },
      "originalName": "soal-contoh.pdf",
      "uploaderId": "00000000-0000-4000-8000-000000000090"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e95"></a>
### 95. Ringkasan bank soal

**GET `/api/v1/staff/dashboard`**

Jumlah soal published/draft/arsip dan impor. Tidak menyertakan akun customer/transaksi.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/staff/dashboard HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [StaffDashboard](data-contracts.md#staffdashboard).

```json
{
  "publishedQuestions": 1,
  "draftQuestions": 1,
  "archivedQuestions": 1,
  "imports": 1,
  "importsNeedingInput": 1,
  "failedImports": 1
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e96"></a>
### 96. Audit ruang konten

**GET `/api/v1/staff/audit`**

Hanya entity_type CONTENT; tidak mengirim audit pengguna atau keuangan.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| offset | query | Tidak | integer (int32); minimum=0; default=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100; default=10 |

#### Contoh request

```http
GET /api/v1/staff/audit HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseContentAudit](data-contracts.md#pageresponsecontentaudit).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "actorId": "00000000-0000-4000-8000-000000000090",
      "action": "USER_STATUS_CHANGED",
      "entityId": "00000000-0000-4000-8000-000000000090",
      "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
      "requestId": "example-request-id",
      "occurredAt": "2026-11-20T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Admin platform

<a id="e97"></a>
### 97. Detail akun untuk dukungan

**GET `/api/v1/admin/users/{id}`**

Wajib query reason; akses detail dicatat. Profil/target dan hitungan sesi/order tidak menyertakan hash password, token atau identitas rahasia provider.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| reason | query | Ya | string; minLength=0; maxLength=500 |

#### Contoh request

```http
GET /api/v1/admin/users/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [UserDetail](data-contracts.md#userdetail).

```json
{
  "account": {
    "id": "00000000-0000-4000-8000-000000000001",
    "email": "petugas@example.com",
    "displayName": "Petugas Contoh",
    "userType": "INTERNAL",
    "status": "ACTIVE",
    "roles": [
      "QUESTION_STAFF"
    ],
    "createdAt": "2026-11-20T07:00:00Z",
    "updatedAt": "2026-11-20T07:00:00Z"
  },
  "profile": {
    "schoolName": "Contoh",
    "schoolGrade": "Contoh",
    "targetKind": "Contoh",
    "institution": "Contoh",
    "program": "Contoh",
    "targetScore": 1
  },
  "attemptCount": 1,
  "orderCount": 1
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e98"></a>
### 98. Riwayat sesi untuk dukungan

**GET `/api/v1/admin/users/{id}/attempts`**

Wajib query reason; daftar ringkasan sesi pengguna, tanpa isi soal/jawaban. Akses dicatat.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |
| reason | query | Ya | string; minLength=0; maxLength=500 |

#### Contoh request

```http
GET /api/v1/admin/users/00000000-0000-4000-8000-000000000006/attempts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseUserAttempt](data-contracts.md#pageresponseuserattempt).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "title": "Tryout contoh",
      "mode": "TRYOUT",
      "status": "ACTIVE",
      "terminalReason": "SUBMITTED",
      "startedAt": "2026-11-20T07:00:00Z",
      "finalizedAt": "2026-11-20T07:00:00Z",
      "score": 1
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e99"></a>
### 99. Hierarki kategori lengkap

**GET `/api/v1/admin/taxonomy`**

Kategori, jenis ujian, subtes dan topik, termasuk nonaktif. Admin melihat metadata, bukan isi/kunci soal.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/admin/taxonomy HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [TaxonomyTree](data-contracts.md#taxonomytree).

```json
{
  "categories": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "parentId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "active": true
    }
  ],
  "examTypes": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "parentId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "active": true
    }
  ],
  "subtests": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "parentId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "active": true
    }
  ],
  "topics": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "parentId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "active": true
    }
  ]
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e100"></a>
### 100. Daftar langganan dan grant

**GET `/api/v1/admin/subscriptions`**

Filter userId/status/periode; grant menyertakan sumber order dan waktu revoke. Tidak menyediakan pemberian Premium tanpa pembayaran terverifikasi.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/subscriptions HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseAdminSubscriptionResponse](data-contracts.md#pageresponseadminsubscriptionresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "userId": "00000000-0000-4000-8000-000000000090",
      "startsAt": "2026-11-20T07:00:00Z",
      "endsAt": "2026-11-20T07:00:00Z",
      "status": "ACTIVE",
      "grants": [
        {
          "id": "00000000-0000-4000-8000-000000000090",
          "orderId": "00000000-0000-4000-8000-000000000090",
          "startsAt": "2026-11-20T07:00:00Z",
          "endsAt": "2026-11-20T07:00:00Z",
          "revokedAt": "2026-11-20T07:00:00Z"
        }
      ]
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e101"></a>
### 101. Matriks peran

**GET `/api/v1/admin/roles`**

CUSTOMER, QUESTION_STAFF dan PLATFORM_ADMIN beserta izin operasional. Admin tidak otomatis memiliki akses kunci/PDF.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/admin/roles HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [RoleDefinition](data-contracts.md#roledefinition).

```json
[
  {
    "code": "EXAMPLE",
    "name": "Nama contoh",
    "permissions": [
      "OWN_PROFILE"
    ]
  }
]
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e102"></a>
### 102. Detail revisi harga

**GET `/api/v1/admin/plans/{id}`**

Harga/manfaat/periode dari ID revisi tertentu.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/plans/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PlanResponse](data-contracts.md#planresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "familyCode": "PREMIUM_1_MONTH",
  "revision": 1,
  "name": "Nama contoh",
  "months": 1,
  "amountMinor": 1,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  },
  "active": true
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e103"></a>
### 103. Daftar transaksi

**GET `/api/v1/admin/orders`**

Filter status, userId, pencarian UUID/email/referensi provider dan periode created_at. Menampilkan snapshot order, bukan harga paket terbaru.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/orders HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseOrderResponse](data-contracts.md#pageresponseorderresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "userId": "00000000-0000-4000-8000-000000000090",
      "userEmail": "pengguna@example.com",
      "planId": "00000000-0000-4000-8000-000000000090",
      "planCode": "Contoh",
      "months": 1,
      "amountMinor": 1,
      "currency": "IDR",
      "status": "ACTIVE",
      "provider": "EXAMPLE_PROVIDER",
      "providerOrderId": "example-order-001",
      "createdAt": "2026-11-20T07:00:00Z",
      "expiresAt": "2026-11-20T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e104"></a>
### 104. Detail transaksi

**GET `/api/v1/admin/orders/{id}`**

Order, metadata event pembayaran tersensor, dan refund requests. Tidak mengirim payload provider, rekening atau kredensial.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/orders/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [OrderDetail](data-contracts.md#orderdetail).

```json
{
  "order": {
    "id": "00000000-0000-4000-8000-000000000090",
    "userId": "00000000-0000-4000-8000-000000000090",
    "userEmail": "pengguna@example.com",
    "planId": "00000000-0000-4000-8000-000000000090",
    "planCode": "Contoh",
    "months": 1,
    "amountMinor": 1,
    "currency": "IDR",
    "status": "ACTIVE",
    "provider": "EXAMPLE_PROVIDER",
    "providerOrderId": "example-order-001",
    "createdAt": "2026-11-20T07:00:00Z",
    "expiresAt": "2026-11-20T07:00:00Z"
  },
  "events": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "provider": "EXAMPLE_PROVIDER",
      "providerEventId": "example-event-001",
      "amountMinor": 1,
      "verified": true,
      "signatureStatus": "VERIFIED",
      "receivedAt": "2026-11-20T07:00:00Z"
    }
  ],
  "refunds": [
    {
      "id": "00000000-0000-4000-8000-000000000080",
      "orderId": "00000000-0000-4000-8000-000000000081",
      "amountMinor": 10000,
      "currency": "IDR",
      "status": "PENDING_PROVIDER",
      "createdAt": "2026-11-20T07:00:00Z",
      "completedAt": null
    }
  ]
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e105"></a>
### 105. Daftar job tersensor

**GET `/api/v1/admin/jobs`**

Metadata antrean/attempt/error code dan lease; tanpa payload, seed atau path storage. Status/jenis/UUID dan periode bisa difilter.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/jobs HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseJobResponse](data-contracts.md#pageresponsejobresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000082",
      "type": "IMPORT_PDF",
      "status": "FAILED",
      "attempts": 5,
      "maxAttempts": 5,
      "runAfter": "2026-11-20T07:00:00Z",
      "leaseUntil": null,
      "errorCode": "EXTRACTION_FAILED",
      "createdAt": "2026-11-20T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e106"></a>
### 106. Ringkasan operasional

**GET `/api/v1/admin/dashboard`**

Jumlah akun ACTIVE saat dibaca, akun baru/sesi selesai dalam [from,to), pool, impor, job, metadata storage dan gross/refund/net per mata uang. Gross memakai created_at order PAID/REFUNDED; refund memakai completed_at SUCCEEDED. Bukan laporan settlement gateway; tidak mencampur mata uang.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |

#### Contoh request

```http
GET /api/v1/admin/dashboard HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [Dashboard](data-contracts.md#dashboard).

```json
{
  "generatedAt": "2026-11-20T07:00:00Z",
  "from": "2026-11-20T07:00:00Z",
  "to": "2026-11-20T07:00:00Z",
  "activeAccounts": 1,
  "newAccounts": 1,
  "completedSessions": 1,
  "publishedQuestions": 1,
  "failedJobs": 1,
  "pendingImports": 1,
  "storedFiles": 1,
  "storedBytes": 1,
  "revenue": [
    {
      "currency": "IDR",
      "paidGrossMinor": 50000,
      "refundedMinor": 0,
      "netMinor": 50000,
      "pendingOrders": 1
    }
  ],
  "paymentProviderConfigured": false
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e107"></a>
### 107. Detail blueprint dan versinya

**GET `/api/v1/admin/blueprints/{id}`**

Semua versi dan section; ready bersifat stok global, bukan jaminan pool personal setelah pengecualian hari yang sama.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/blueprints/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [BlueprintDetail](data-contracts.md#blueprintdetail).

```json
{
  "blueprint": {
    "id": "00000000-0000-4000-8000-000000000002",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "code": "TRYOUT_UTBK_01",
    "title": "Tryout UTBK 01",
    "status": "ACTIVE",
    "activeVersionId": "00000000-0000-4000-8000-000000000003",
    "packageNumber": 1,
    "editionYear": 2027,
    "description": "Paket latihan UTBK edisi 2027",
    "revision": 0
  },
  "versions": [
    {
      "id": "00000000-0000-4000-8000-000000000003",
      "version": 1,
      "status": "ACTIVE",
      "durationSeconds": 5400,
      "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
      "sections": [
        {
          "id": "00000000-0000-4000-8000-000000000023",
          "position": 1,
          "subtestId": "00000000-0000-4000-8000-000000000004",
          "subtestName": "Penalaran Numerik",
          "questionCount": 3,
          "topicId": "00000000-0000-4000-8000-000000000005",
          "sourceYear": null,
          "available": 12,
          "questionSetIds": [
            "00000000-0000-4000-8000-000000000100"
          ],
          "difficultyQuotas": [
            {
              "difficulty": "EASY",
              "count": 1
            },
            {
              "difficulty": "MEDIUM",
              "count": 2
            }
          ],
          "repeatPolicy": "UNSEEN_TODAY",
          "sources": [
            {
              "id": "00000000-0000-4000-8000-000000000100",
              "code": "UTBK_2025_A",
              "title": "Sumber UTBK 2025 paket A",
              "sourceYear": 2025,
              "status": "ACTIVE",
              "usageScope": "BOTH"
            }
          ]
        }
      ],
      "ready": true,
      "scoringPolicy": {
        "id": "00000000-0000-4000-8000-000000000070",
        "code": "BINARY_100",
        "version": 1,
        "method": "BINARY",
        "scale": 100,
        "rules": {
          "correctPoints": 1,
          "wrongPoints": 0,
          "emptyPoints": 0
        },
        "status": "ACTIVE",
        "deletable": false,
        "usage": {
          "blueprintVersions": 1,
          "assessmentVersions": 0,
          "scoreRuns": 0,
          "leaderboardCohorts": 0,
          "total": 1
        }
      }
    }
  ]
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e108"></a>
### 108. Cek kebutuhan pool

**GET `/api/v1/admin/blueprints/{id}/versions/{versionId}/readiness`**

Stok soal terbit/nonarsip, scope aktif dan opsi/kunci/bobot diperiksa. Tidak mengirim isi soal atau kunci.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| versionId | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/blueprints/00000000-0000-4000-8000-000000000006/versions/00000000-0000-4000-8000-000000000003/readiness HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [BlueprintVersion](data-contracts.md#blueprintversion).

```json
{
  "id": "00000000-0000-4000-8000-000000000003",
  "version": 1,
  "status": "ACTIVE",
  "durationSeconds": 5400,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "sections": [
    {
      "id": "00000000-0000-4000-8000-000000000023",
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Numerik",
      "questionCount": 3,
      "topicId": "00000000-0000-4000-8000-000000000005",
      "sourceYear": null,
      "available": 12,
      "questionSetIds": [
        "00000000-0000-4000-8000-000000000100"
      ],
      "difficultyQuotas": [
        {
          "difficulty": "EASY",
          "count": 1
        },
        {
          "difficulty": "MEDIUM",
          "count": 2
        }
      ],
      "repeatPolicy": "UNSEEN_TODAY",
      "sources": [
        {
          "id": "00000000-0000-4000-8000-000000000100",
          "code": "UTBK_2025_A",
          "title": "Sumber UTBK 2025 paket A",
          "sourceYear": 2025,
          "status": "ACTIVE",
          "usageScope": "BOTH"
        }
      ]
    }
  ],
  "ready": true,
  "scoringPolicy": {
    "id": "00000000-0000-4000-8000-000000000070",
    "code": "BINARY_100",
    "version": 1,
    "method": "BINARY",
    "scale": 100,
    "rules": {
      "correctPoints": 1,
      "wrongPoints": 0,
      "emptyPoints": 0
    },
    "status": "ACTIVE",
    "deletable": false,
    "usage": {
      "blueprintVersions": 1,
      "assessmentVersions": 0,
      "scoreRuns": 0,
      "leaderboardCohorts": 0,
      "total": 1
    }
  }
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e109"></a>
### 109. Audit operasional

**GET `/api/v1/admin/audit`**

Pagination append-only pada aplikasi; status memfilter entity_type, userId memfilter actor, search memfilter action/UUID objek/requestId, from/to membatasi occurred_at. Tidak ada endpoint edit/hapus audit.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| userId | query | Tidak | string (uuid); — |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/audit HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseAuditResponse](data-contracts.md#pageresponseauditresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "actorId": "00000000-0000-4000-8000-000000000090",
      "action": "USER_STATUS_CHANGED",
      "entityType": "USER",
      "entityId": "00000000-0000-4000-8000-000000000090",
      "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
      "requestId": "example-request-id",
      "occurredAt": "2026-11-20T07:00:00Z",
      "before": {},
      "after": {}
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Mutasi memerlukan CSRF dari cookie session yang sama. Respons list baru memakai {items,total,offset,limit}; list legacy tetap kompatibel.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Sumber soal dan Excel

<a id="e110"></a>
### 110. Daftar sumber soal

**GET `/api/v1/staff/question-sets`**

Filter examTypeId, sourceYear, status, search, offset dan limit 1..100 (default 20). publishedCount menghitung master dengan versi terbit yang memenuhi kelengkapan pool, bukan jumlah seluruh revisi. Mendukung filter usageScope=PRACTICE|TRYOUT|BOTH.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| examTypeId | query | Tidak | string (uuid); — |
| sourceYear | query | Tidak | integer (int32); minimum=1900; maximum=2200 |
| status | query | Tidak | string; pattern=ACTIVE\|ARCHIVED |
| search | query | Tidak | string; minLength=0; maxLength=120 |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |
| usageScope | query | Tidak | string; pattern=PRACTICE\|TRYOUT\|BOTH |

#### Contoh request

```http
GET /api/v1/staff/question-sets HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseQuestionSource](data-contracts.md#pageresponsequestionsource).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000100",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "code": "UTBK_2025_A",
      "sourceYear": 2025,
      "title": "Sumber UTBK 2025 paket A",
      "status": "ACTIVE",
      "questionCount": 100,
      "publishedCount": 80,
      "usageScope": "BOTH",
      "revision": 0,
      "publishedToStudents": false,
      "practiceQuestionCount": 40
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e111"></a>
### 111. Buat sumber soal

**POST `/api/v1/staff/question-sets`**

Identitas jenis ujian, kode dan tahun immutable. Upload koreksi menggunakan source ID yang sama. Kode global unik; tidak membuat tabel baru per tahun/sheet. usageScope=PRACTICE|TRYOUT|BOTH wajib eksplisit; immutable. Master hasil save mewarisi scope. Membership harus memiliki scope sama persis, tidak dapat melewati pemisahan lewat sumber lain.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/question-sets HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [SourceRequest](data-contracts.md#sourcerequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "UTBK_2025_A",
  "sourceYear": 2025,
  "title": "Sumber UTBK 2025 paket A",
  "reason": "Review sumber dan unggahan soal contoh",
  "usageScope": "BOTH"
}
```

#### Response

Schema: [QuestionSource](data-contracts.md#questionsource).

```json
{
  "id": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "UTBK_2025_A",
  "sourceYear": 2025,
  "title": "Sumber UTBK 2025 paket A",
  "status": "ACTIVE",
  "questionCount": 100,
  "publishedCount": 80,
  "usageScope": "BOTH",
  "revision": 0,
  "publishedToStudents": false,
  "practiceQuestionCount": 40
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e112"></a>
### 112. Detail sumber soal

**GET `/api/v1/staff/question-sets/{id}`**

Metadata sumber dan stok. sourceYear adalah tahun sumber, berbeda dari edisi katalog tryout.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [QuestionSource](data-contracts.md#questionsource).

```json
{
  "id": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "UTBK_2025_A",
  "sourceYear": 2025,
  "title": "Sumber UTBK 2025 paket A",
  "status": "ACTIVE",
  "questionCount": 100,
  "publishedCount": 80,
  "usageScope": "BOTH",
  "revision": 0,
  "publishedToStudents": false,
  "practiceQuestionCount": 40
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e113"></a>
### 113. Arsip atau aktifkan sumber

**PATCH `/api/v1/staff/question-sets/{id}/status`**

Arsip menghentikan pemilihan dari blueprint yang menunjuk sumber tersebut. Tidak mengubah master soal atau snapshot sesi lama.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000006/status HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [SourceStatus](data-contracts.md#sourcestatus). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "status": "ARCHIVED",
  "reason": "Review sumber dan unggahan soal contoh"
}
```

#### Response

Schema: [QuestionSource](data-contracts.md#questionsource).

```json
{
  "id": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "UTBK_2025_A",
  "sourceYear": 2025,
  "title": "Sumber UTBK 2025 paket A",
  "status": "ACTIVE",
  "questionCount": 100,
  "publishedCount": 80,
  "usageScope": "BOTH",
  "revision": 0,
  "publishedToStudents": false,
  "practiceQuestionCount": 40
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e114"></a>
### 114. Anggota sumber soal

**GET `/api/v1/staff/question-sets/{id}/items`**

Daftar master, kode asal, subtes, versi terbaru/difficulty/status dan flag arsip. Versi terbaru dapat DRAFT sementara versi PUBLISHED sebelumnya masih tersedia di pool.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| offset | query | Tidak | integer (int32); default=0 |
| limit | query | Tidak | integer (int32); default=20 |

#### Contoh request

```http
GET /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000006/items HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseSourceItem](data-contracts.md#pageresponsesourceitem).

```json
{
  "items": [
    {
      "questionId": "00000000-0000-4000-8000-000000000007",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "sourceItemCode": "PU_Q001",
      "latestVersionId": "00000000-0000-4000-8000-000000000008",
      "status": "PUBLISHED",
      "difficulty": "MEDIUM",
      "archived": false
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e115"></a>
### 115. Hubungkan master yang sudah ada

**POST `/api/v1/staff/question-sets/{id}/items`**

Relasi many-to-many tanpa menggandakan isi soal. Subtes master wajib sesuai exam type sumber. Kode asal unik per sumber/subtes; pasangan master yang sama dengan kode sama idempoten. Kode yang sudah dipakai tidak dapat diganti.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000006/items HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [LinkSourceQuestion](data-contracts.md#linksourcequestion). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "questionId": "00000000-0000-4000-8000-000000000007",
  "sourceItemCode": "PU_Q001",
  "reason": "Review sumber dan unggahan soal contoh"
}
```

#### Response

Schema: [QuestionSource](data-contracts.md#questionsource).

```json
{
  "id": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "UTBK_2025_A",
  "sourceYear": 2025,
  "title": "Sumber UTBK 2025 paket A",
  "status": "ACTIVE",
  "questionCount": 100,
  "publishedCount": 80,
  "usageScope": "BOTH",
  "revision": 0,
  "publishedToStudents": false,
  "practiceQuestionCount": 40
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e116"></a>
### 116. Pemetaan sheet template

**GET `/api/v1/staff/question-sets/{id}/template-mapping`**

Array sheetName dan subtestId aktif untuk metadata upload. Nama berasal dari kode subtes, dibatasi 31 karakter; benturan nama ditolak.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000006/template-mapping HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [SheetMapping](data-contracts.md#sheetmapping).

```json
[
  {
    "sheetName": "NUMERIK",
    "subtestId": "00000000-0000-4000-8000-000000000004"
  }
]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e117"></a>
### 117. Unduh template XLSX

**GET `/api/v1/staff/question-sets/{id}/template`**

Workbook berisi header, pilihan difficulty/kunci dan sheet untuk subtes aktif. Isi teks sesuai panduan. Hapus sheet kosong dan pemetaannya jika hanya mengunggah sebagian subtes.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000006/template HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 200 OK
Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet
Cache-Control: no-store

[binary file]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e118"></a>
### 118. Upload Excel per sheet

**POST `/api/v1/staff/workbook-imports`**

Upload multipart file + metadata JSON. Alur utama: examTypeId, templateVersionId, sourceYear, sourceTitle, usageScope. Backend membuat/memakai sumber sesuai identitas dan memetakan sheet otomatis. Nama dan urutan wajib sesuai template. Untuk revisi, questionSetId opsional dengan metadata yang sama; sheets tidak boleh dikirim bersama templateVersionId. Kontrak legacy questionSetId+sheets masih tersedia. XLSX dan XLSM asli diterima; VBA tidak dijalankan, formula tidak dievaluasi. PNG/JPEG anchored disimpan privat, ditautkan ke baris/STEM/OPTION/EXPLANATION. Gambar/opsi tidak ditebak dari isi gambar. Kunci A atau daftar eksplisit B, C, D dibaca sebagai SINGLE_CHOICE atau MULTIPLE_CHOICE. Matriks benar-salah belum didukung dan tetap invalid. Untuk template V3, Nama Paket, Tahun, dan Dipakai Untuk di sheet INFO_PAKET harus sama dengan metadata.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 202**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/workbook-imports HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: multipart/form-data; boundary=example-boundary

--example-boundary
Content-Disposition: form-data; name="metadata"
Content-Type: application/json

{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "templateVersionId": "00000000-0000-4000-8000-000000000120",
  "sourceYear": 2026,
  "sourceTitle": "UTBK 2026 Paket A",
  "usageScope": "PRACTICE"
}
--example-boundary
Content-Disposition: form-data; name="file"; filename="questions.xlsx"
Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet

[binary file]
--example-boundary--
```

Key `file` berisi binary XLSX dan `metadata` mengikuti [WorkbookMetadata](data-contracts.md#workbookmetadata). Gunakan file picker Postman agar boundary dibentuk otomatis.

#### Response

Schema: [WorkbookImport](data-contracts.md#workbookimport).

```json
{
  "id": "00000000-0000-4000-8000-000000000101",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "fileId": "00000000-0000-4000-8000-000000000021",
  "inputFormat": "XLSX",
  "status": "READY",
  "candidateCount": 2,
  "validCount": 2,
  "invalidCount": 0,
  "errorCode": null,
  "jobStatus": "SUCCEEDED",
  "createdAt": "2026-11-21T07:00:00Z",
  "sheets": [
    {
      "id": "00000000-0000-4000-8000-000000000102",
      "sheetName": "NUMERIK",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "sheetIndex": 0,
      "status": "READY",
      "candidateCount": 2,
      "invalidCount": 0
    }
  ],
  "templateVersionId": "00000000-0000-4000-8000-000000000120",
  "errorDetail": null,
  "submittedReleaseId": null,
  "originalName": "soal-utbk.xlsx",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  }
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_UPLOAD_METADATA / AMBIGUOUS_UPLOAD / SOURCE_METADATA_MISMATCH.
- 400 IMAGE_FORMAT / INVALID_IMAGE / IMAGE_ANCHOR_INVALID / ORPHAN_IMAGE.
- 409 INVALID_CONTENT_SCOPE.
- 413 FILE_TOO_LARGE.
- 400 TEMPLATE_METADATA_MISMATCH / TEMPLATE_SCOPE_REQUIRED / TEMPLATE_SCOPE_MISMATCH.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e119"></a>
### 119. Daftar impor Excel

**GET `/api/v1/staff/workbook-imports`**

Filter questionSetId/status dan pagination offset/limit. Tidak menyertakan isi/kunci soal. Riwayat legacy tetap tersedia dan mengecualikan tempat sampah; FE terbaru memakai /staff/upload-history untuk metadata/permissions terpadu.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| questionSetId | query | Tidak | string (uuid); — |
| status | query | Tidak | string; pattern=QUEUED\|READY\|NEEDS_INPUT\|FAILED |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/staff/workbook-imports HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseWorkbookImport](data-contracts.md#pageresponseworkbookimport).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000101",
      "questionSetId": "00000000-0000-4000-8000-000000000100",
      "fileId": "00000000-0000-4000-8000-000000000021",
      "inputFormat": "XLSX",
      "status": "READY",
      "candidateCount": 2,
      "validCount": 2,
      "invalidCount": 0,
      "errorCode": null,
      "jobStatus": "SUCCEEDED",
      "createdAt": "2026-11-21T07:00:00Z",
      "sheets": [
        {
          "id": "00000000-0000-4000-8000-000000000102",
          "sheetName": "NUMERIK",
          "subtestId": "00000000-0000-4000-8000-000000000004",
          "sheetIndex": 0,
          "status": "READY",
          "candidateCount": 2,
          "invalidCount": 0
        }
      ],
      "templateVersionId": "00000000-0000-4000-8000-000000000120",
      "errorDetail": null,
      "submittedReleaseId": null,
      "originalName": "soal-utbk.xlsx",
      "uploader": {
        "id": "00000000-0000-4000-8000-000000000001",
        "displayName": "Tim Konten"
      }
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e120"></a>
### 120. Detail hasil impor Excel

**GET `/api/v1/staff/workbook-imports/{id}`**

Status batch/job, hitungan valid-invalid, dan status tiap sheet. READY berarti siap direview/disimpan, bukan otomatis published. errorDetail menjelaskan sheet atau sel penyebab file gagal dibaca. submittedReleaseId terisi setelah paket dikirim ke admin.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [WorkbookImport](data-contracts.md#workbookimport).

```json
{
  "id": "00000000-0000-4000-8000-000000000101",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "fileId": "00000000-0000-4000-8000-000000000021",
  "inputFormat": "XLSX",
  "status": "READY",
  "candidateCount": 2,
  "validCount": 2,
  "invalidCount": 0,
  "errorCode": null,
  "jobStatus": "SUCCEEDED",
  "createdAt": "2026-11-21T07:00:00Z",
  "sheets": [
    {
      "id": "00000000-0000-4000-8000-000000000102",
      "sheetName": "NUMERIK",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "sheetIndex": 0,
      "status": "READY",
      "candidateCount": 2,
      "invalidCount": 0
    }
  ],
  "templateVersionId": "00000000-0000-4000-8000-000000000120",
  "errorDetail": null,
  "submittedReleaseId": null,
  "originalName": "soal-utbk.xlsx",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  }
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e121"></a>
### 121. Preview kandidat Excel

**GET `/api/v1/staff/workbook-imports/{id}/candidates`**

Filter sheetId opsional, pagination 1..100. sourceRow mulai 2; sourceItemCode adalah identitas stabil pada sumber/subtes. expectedVersionId dibekukan saat ekstraksi; resolvedVersionId merekam hasil simpan. Filter sheetId, validationStatus=VALID|INVALID dan saveStatus=SAVED|UNSAVED dapat digabung. total mengikuti semua filter; summary mengikuti batch/sheet sebelum filter status. Query invalid menghasilkan 400. validationIssues berisi penjelasan berbahasa Indonesia untuk setiap kode di validationErrors.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| sheetId | query | Tidak | string (uuid); — |
| validationStatus | query | Tidak | string; pattern=VALID\|INVALID |
| saveStatus | query | Tidak | string; pattern=SAVED\|UNSAVED |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/candidates HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [CandidatePage](data-contracts.md#candidatepage).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000103",
      "sheetId": "00000000-0000-4000-8000-000000000102",
      "sheetName": "NUMERIK",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "sourceRow": 2,
      "sourceItemCode": "PU_Q001",
      "topicId": null,
      "difficulty": "MEDIUM",
      "extractedContent": {
        "stemText": "Berapa hasil 2 + 3?",
        "options": [
          {
            "code": "A",
            "text": "4",
            "correct": false,
            "weight": 0
          },
          {
            "code": "B",
            "text": "5",
            "correct": true,
            "weight": 1
          }
        ],
        "explanation": "Dua ditambah tiga sama dengan lima.",
        "shuffleAllowed": false,
        "images": [],
        "answerType": "SINGLE_CHOICE",
        "answerPayload": null,
        "passage": null
      },
      "draftContent": null,
      "validationErrors": [],
      "expectedVersionId": null,
      "resolvedQuestionId": null,
      "resolvedVersionId": null,
      "validationIssues": []
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20,
  "summary": {
    "validCount": 1,
    "invalidCount": 0,
    "savedCount": 0,
    "unsavedCount": 1
  }
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e122"></a>
### 122. Koreksi kandidat Excel

**PATCH `/api/v1/staff/workbook-imports/{id}/candidates/{candidateId}`**

Memperbaiki kode/topik/difficulty/konten sebelum simpan. Topik harus aktif dan sesuai subtes sheet. Kandidat tersimpan tidak dapat diedit. Mengubah konten saja tidak memperbarui expectedVersionId untuk melewati konflik.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| candidateId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/candidates/00000000-0000-4000-8000-000000000022 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [CandidateCorrection](data-contracts.md#candidatecorrection). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "sourceItemCode": "PU_Q001",
  "topicId": null,
  "difficulty": "MEDIUM",
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

#### Response

Schema: [ExcelCandidate](data-contracts.md#excelcandidate).

```json
{
  "id": "00000000-0000-4000-8000-000000000103",
  "sheetId": "00000000-0000-4000-8000-000000000102",
  "sheetName": "NUMERIK",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "sourceRow": 2,
  "sourceItemCode": "PU_Q001",
  "topicId": null,
  "difficulty": "MEDIUM",
  "extractedContent": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  },
  "draftContent": null,
  "validationErrors": [],
  "expectedVersionId": null,
  "resolvedQuestionId": null,
  "resolvedVersionId": null,
  "validationIssues": []
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e123"></a>
### 123. Simpan kandidat Excel terpilih

**POST `/api/v1/staff/workbook-imports/{id}/save`**

Maksimal 100 ID unik satu batch, semua atau rollback. Kode baru membuat master/DRAFT; perubahan pada soal terbit membuat revisi DRAFT. Konten sama termasuk bobot numerik yang setara menggunakan versi sama. Revisi hanya memakai baseline PUBLISHED yang immutable; jika master masih DRAFT saat ekstraksi, selesaikan draft lalu unggah ulang. Replay kandidat mengembalikan resolvedVersionId yang sama, bukan revisi terbaru. Tidak otomatis publish.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/save HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [SaveWorkbookCandidates](data-contracts.md#saveworkbookcandidates). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "candidateIds": [
    "00000000-0000-4000-8000-000000000103"
  ],
  "reason": "Review sumber dan unggahan soal contoh"
}
```

#### Response

Schema: array dari [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000007",
    "versionId": "00000000-0000-4000-8000-000000000008",
    "code": "Q-00000000-0000-4000-8000-000000000007",
    "version": 1,
    "status": "DRAFT",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "sourceYear": 2026,
    "sourceTitle": "Contoh PDF PastiSiap",
    "sourcePage": 1,
    "content": {
      "stemText": "Berapa hasil 2 + 3?",
      "options": [
        {
          "code": "A",
          "text": "4",
          "correct": false,
          "weight": 0
        },
        {
          "code": "B",
          "text": "5",
          "correct": true,
          "weight": 1
        }
      ],
      "explanation": "Dua ditambah tiga sama dengan lima.",
      "shuffleAllowed": false,
      "images": [],
      "answerType": "SINGLE_CHOICE",
      "answerPayload": null,
      "passage": null
    }
  }
]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e124"></a>
### 124. Daftar sumber untuk komposisi

**GET `/api/v1/admin/question-sets`**

Admin membaca metadata/stok sumber untuk menyusun blueprint; tidak mendapat akses file, kandidat atau kunci soal. Mendukung filter usageScope=PRACTICE|TRYOUT|BOTH.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| examTypeId | query | Tidak | string (uuid); — |
| sourceYear | query | Tidak | integer (int32); minimum=1900; maximum=2200 |
| status | query | Tidak | string; pattern=ACTIVE\|ARCHIVED |
| search | query | Tidak | string; minLength=0; maxLength=120 |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |
| usageScope | query | Tidak | string; pattern=PRACTICE\|TRYOUT\|BOTH |

#### Contoh request

```http
GET /api/v1/admin/question-sets HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseQuestionSource](data-contracts.md#pageresponsequestionsource).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000100",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "code": "UTBK_2025_A",
      "sourceYear": 2025,
      "title": "Sumber UTBK 2025 paket A",
      "status": "ACTIVE",
      "questionCount": 100,
      "publishedCount": 80,
      "usageScope": "BOTH",
      "revision": 0,
      "publishedToStudents": false,
      "practiceQuestionCount": 40
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e125"></a>
### 125. Detail metadata sumber untuk admin

**GET `/api/v1/admin/question-sets/{id}`**

Metadata jenis ujian/tahun dan hitungan soal, tanpa konten/kunci.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/question-sets/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [QuestionSource](data-contracts.md#questionsource).

```json
{
  "id": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "UTBK_2025_A",
  "sourceYear": 2025,
  "title": "Sumber UTBK 2025 paket A",
  "status": "ACTIVE",
  "questionCount": 100,
  "publishedCount": 80,
  "usageScope": "BOTH",
  "revision": 0,
  "publishedToStudents": false,
  "practiceQuestionCount": 40
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 VALIDATION_FAILED.
- 409 INVALID_CONTENT_SCOPE / CANDIDATE_STALE / SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Revisi publikasi dan antrean petugas

<a id="e126"></a>
### 126. Status publikasi dan revision

**GET `/api/v1/staff/questions/{id}/publication`**

Status master terpisah dari status konten versi. publishedVersionId dapat null untuk master yang belum terbit. affectedBlueprintCount menghitung paket aktif yang sesuai subtes, tujuan, topic/year dan sumber; bukan jumlah paket yang pasti kekurangan stok.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/publication HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PublicationState](data-contracts.md#publicationstate).

```json
{
  "questionId": "00000000-0000-4000-8000-000000000007",
  "publishedVersionId": "00000000-0000-4000-8000-000000000008",
  "publicationStatus": "UNPUBLISHED",
  "revision": 2,
  "usageScope": "TRYOUT",
  "affectedBlueprintCount": 1
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 VALIDATION_FAILED.
- 403 ACCESS_DENIED.
- 409 PUBLICATION_STALE / UPLOAD_AGAIN_REQUIRED / JOB_NOT_RETRYABLE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e127"></a>
### 127. Tarik publikasi soal

**POST `/api/v1/staff/questions/{id}/unpublish`**

Wajib versi publikasi/revisi terbaru dan alasan. Menarik seluruh versi master dari pool baru, tanpa fallback versi lama. Snapshot dan scoring sesi lama tetap. Konflik stale 409 PUBLICATION_STALE.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/unpublish HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PublicationRequest](data-contracts.md#publicationrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedPublishedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 1,
  "reason": "Tarik soal untuk review kunci jawaban"
}
```

#### Response

Schema: [PublicationState](data-contracts.md#publicationstate).

```json
{
  "questionId": "00000000-0000-4000-8000-000000000007",
  "publishedVersionId": "00000000-0000-4000-8000-000000000008",
  "publicationStatus": "UNPUBLISHED",
  "revision": 2,
  "usageScope": "TRYOUT",
  "affectedBlueprintCount": 1
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED.
- 403 ACCESS_DENIED.
- 409 PUBLICATION_STALE / UPLOAD_AGAIN_REQUIRED / JOB_NOT_RETRYABLE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e128"></a>
### 128. Terbitkan kembali soal yang ditarik

**POST `/api/v1/staff/questions/{id}/republish`**

Wajib membaca publication lagi setelah unpublish. Pemeriksaan versi/revisi dan alasan; clear penarikan dan publish versi terkini atomik. Normal publish menolak master ditarik dengan QUESTION_WITHDRAWN.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/republish HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PublicationRequest](data-contracts.md#publicationrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedPublishedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 1,
  "reason": "Tarik soal untuk review kunci jawaban"
}
```

#### Response

Schema: [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 1,
  "status": "DRAFT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourcePage": 1,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED.
- 403 ACCESS_DENIED.
- 409 PUBLICATION_STALE / UPLOAD_AGAIN_REQUIRED / JOB_NOT_RETRYABLE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e129"></a>
### 129. Antrean perlu tindakan

**GET `/api/v1/staff/action-queue`**

Filter actionCode=IMPORT_FAILED|CANDIDATE_INVALID|CANDIDATE_UNSAVED|DRAFT_REVIEW; offset>=0, limit1..100. Satu entri per impor dengan prioritas gagal lalu invalid lalu unsaved, ditambah draft master terbaru. Urutan updatedAt,resourceId,itemType stabil.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| actionCode | query | Tidak | string; pattern=IMPORT_FAILED\|CANDIDATE_INVALID\|CANDIDATE_UNSAVED\|DRAFT_REVIEW |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/staff/action-queue HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseActionItem](data-contracts.md#pageresponseactionitem).

```json
{
  "items": [
    {
      "itemType": "IMPORT",
      "resourceId": "00000000-0000-4000-8000-000000000101",
      "title": "Sumber UTBK 2025 paket A",
      "actionCode": "CANDIDATE_UNSAVED",
      "status": "READY",
      "createdAt": "2026-11-22T01:00:00Z",
      "updatedAt": "2026-11-22T01:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 VALIDATION_FAILED.
- 403 ACCESS_DENIED.
- 409 PUBLICATION_STALE / UPLOAD_AGAIN_REQUIRED / JOB_NOT_RETRYABLE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e130"></a>
### 130. Retry workbook gagal sementara

**POST `/api/v1/staff/workbook-imports/{id}/retry`**

Hanya FAILED dengan WORKBOOK_EXTRACTION_FAILED dan tanpa kandidat review; memakai job lama. Invalid/unsupported file atau kandidat existing menghasilkan 409; upload ulang file yang diperbaiki. Retry berulang saat queued/berjalan ditolak tanpa job ganda. Aturan sama berlaku melalui endpoint retry legacy.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/retry HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [MutationReason](data-contracts.md#mutationreason). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [WorkbookImport](data-contracts.md#workbookimport).

```json
{
  "id": "00000000-0000-4000-8000-000000000101",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "fileId": "00000000-0000-4000-8000-000000000021",
  "inputFormat": "XLSX",
  "status": "READY",
  "candidateCount": 2,
  "validCount": 2,
  "invalidCount": 0,
  "errorCode": null,
  "jobStatus": "SUCCEEDED",
  "createdAt": "2026-11-21T07:00:00Z",
  "sheets": [
    {
      "id": "00000000-0000-4000-8000-000000000102",
      "sheetName": "NUMERIK",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "sheetIndex": 0,
      "status": "READY",
      "candidateCount": 2,
      "invalidCount": 0
    }
  ],
  "templateVersionId": "00000000-0000-4000-8000-000000000120",
  "errorDetail": null,
  "submittedReleaseId": null,
  "originalName": "soal-utbk.xlsx",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  }
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_FAILED.
- 403 ACCESS_DENIED.
- 409 PUBLICATION_STALE / UPLOAD_AGAIN_REQUIRED / JOB_NOT_RETRYABLE.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Template otomatis dan gambar soal

<a id="e131"></a>
### 131. Template resmi per jenis ujian

**GET `/api/v1/staff/workbook-templates`**

Query examTypeId wajib. Versi pertama dibekukan dari kode subtes aktif, urutan kode alfabetis. Perubahan taxonomy tidak mengubah versi yang sudah terbit. Daftar diurutkan versi terbaru.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| examTypeId | query | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/workbook-templates HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [TemplateVersion](data-contracts.md#templateversion).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000120",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "version": 1,
    "status": "PUBLISHED",
    "headers": [
      "question_code",
      "topic_id",
      "question_text",
      "option_a",
      "option_b",
      "option_c",
      "option_d",
      "option_e",
      "correct_answer",
      "explanation",
      "difficulty",
      "shuffle_allowed",
      "weight_a",
      "weight_b",
      "weight_c",
      "weight_d",
      "weight_e",
      "question_image",
      "explanation_image"
    ],
    "sheets": [
      {
        "position": 0,
        "sheetName": "NUMERIK",
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Numerik"
      }
    ],
    "schemaVersion": 1
  }
]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e132"></a>
### 132. Detail template terversi

**GET `/api/v1/staff/workbook-templates/{id}`**

Nama, posisi sheet, header dan subtes ditetapkan backend. Versi terbit immutable.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/workbook-templates/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [TemplateVersion](data-contracts.md#templateversion).

```json
{
  "id": "00000000-0000-4000-8000-000000000120",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "version": 1,
  "status": "PUBLISHED",
  "headers": [
    "question_code",
    "topic_id",
    "question_text",
    "option_a",
    "option_b",
    "option_c",
    "option_d",
    "option_e",
    "correct_answer",
    "explanation",
    "difficulty",
    "shuffle_allowed",
    "weight_a",
    "weight_b",
    "weight_c",
    "weight_d",
    "weight_e",
    "question_image",
    "explanation_image"
  ],
  "sheets": [
    {
      "position": 0,
      "sheetName": "NUMERIK",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Numerik"
    }
  ],
  "schemaVersion": 1
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e133"></a>
### 133. Unduh template resmi

**GET `/api/v1/staff/workbook-templates/{id}/download`**

File XLSX dengan sheet/urutan/header resmi. Dapat diisi dengan teks dan gambar PNG/JPEG yang ditempel pada sel di baris soal.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| sourceYear | query | Tidak | integer (int32); minimum=1900; maximum=2200 |
| sourceTitle | query | Tidak | string; minLength=0; maxLength=180 |
| usageScope | query | Tidak | string; pattern=PRACTICE\|TRYOUT\|BOTH |

#### Contoh request

```http
GET /api/v1/staff/workbook-templates/00000000-0000-4000-8000-000000000006/download HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 200 OK
Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet
Cache-Control: no-store

[binary file]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e134"></a>
### 134. Gambar kandidat dan master privat

**GET `/api/v1/staff/assets/{id}`**

ID adalah fileId pada QuestionContent.images. Hanya raster PNG/JPEG privat purpose QUESTION_ASSET. File sumber atau ID tidak dikenal tidak dapat dibaca melalui endpoint ini. Gambar pembahasan pada sesi siswa hanya dapat dibaca setelah score_run tersedia; kepemilikan attempt selalu diperiksa.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/assets/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 200 OK
Content-Type: image/png
Cache-Control: no-store

[binary file]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e135"></a>
### 135. Baca ulang kunci Excel lama

**POST `/api/v1/staff/workbook-imports/{id}/refresh-answer-keys`**

Membaca file asli kembali untuk memperbarui kunci eksplisit dan answerType pada kandidat yang belum diedit/disimpan. Mempertahankan teks dan referensi gambar. Tidak menerbitkan master. Hanya READY/NEEDS_INPUT dengan sumber aktif. Aman diulang.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/refresh-answer-keys HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [MutationReason](data-contracts.md#mutationreason). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [KeyRefreshReport](data-contracts.md#keyrefreshreport).

```json
{
  "batchId": "00000000-0000-4000-8000-000000000101",
  "updated": 50,
  "unchanged": 110,
  "skippedSaved": 0,
  "skippedEdited": 0
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 IMPORT_NOT_REVIEWABLE.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Tempat sampah unggahan

<a id="e136"></a>
### 136. Riwayat unggahan terpadu dan tempat sampah

**GET `/api/v1/staff/upload-history`**

Daftar PDF/Excel tanpa request metadata per kartu. Filter format=PDF|EXCEL, status, trashed=false (default) atau true, offset>=0 dan limit1..100. Menyertakan nama file/sumber, pengunggah, revision, jumlah master berbeda dan permissions sesuai caller. Izin bersifat petunjuk; mutasi selalu memeriksa ulang. Nama akun tidak tersedia memakai fallback. Tidak berisi kunci soal.

Akses: **Session + role QUESTION_STAFF atau PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| format | query | Tidak | string; pattern=PDF\|EXCEL |
| status | query | Tidak | string; pattern=QUEUED\|READY\|NEEDS_INPUT\|FAILED |
| trashed | query | Tidak | boolean; — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |
| search | query | Tidak | string; minLength=0; maxLength=180 |
| examTypeId | query | Tidak | string (uuid); — |
| stage | query | Tidak | string; pattern=CORRECTION\|READY\|DRAFT\|PUBLISHED |

#### Contoh request

```http
GET /api/v1/staff/upload-history HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseUploadHistoryItem](data-contracts.md#pageresponseuploadhistoryitem).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000020",
      "inputFormat": "XLSM",
      "originalName": "SNBT_TO9.xlsm",
      "sourceTitle": "SNBT TO9",
      "createdAt": "2026-11-22T01:00:00Z",
      "uploader": {
        "id": "00000000-0000-4000-8000-000000000001",
        "displayName": "Tim Konten"
      },
      "status": "READY",
      "jobStatus": "SUCCEEDED",
      "candidateCount": 160,
      "validCount": 116,
      "invalidCount": 44,
      "savedQuestionCount": 12,
      "revision": 3,
      "deletedAt": null,
      "permissions": {
        "canDelete": true,
        "deleteBlockedReason": null,
        "canRestore": false,
        "restoreBlockedReason": "NOT_IN_TRASH"
      },
      "invalidUnsavedCount": 44,
      "validUnsavedCount": 104,
      "draftCount": 2,
      "publishedCount": 10,
      "poolEligibleCount": 10,
      "snapshotToken": "example-snapshot-token"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e137"></a>
### 137. Buang unggahan PDF

**POST `/api/v1/staff/imports/{id}/trash`**

Soft delete riwayat dan tutup akses kandidat/file sumber. V16 mengeluarkan semua master terkait dari pool sesi baru (tryout, latihan dan katalog). Master, provenance, gambar, sumber koleksi dan snapshot sesi lama tetap tersimpan. Hanya batch READY/NEEDS_INPUT/FAILED dengan job SUCCEEDED/FAILED.

Akses: **Session + role QUESTION_STAFF atau PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/imports/00000000-0000-4000-8000-000000000020/trash HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [UploadMutation](data-contracts.md#uploadmutation). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedRevision": 3,
  "reason": "Bersihkan unggahan testing yang sudah diperiksa"
}
```

#### Response

Schema: [UploadHistoryItem](data-contracts.md#uploadhistoryitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "inputFormat": "XLSM",
  "originalName": "SNBT_TO9.xlsm",
  "sourceTitle": "SNBT TO9",
  "createdAt": "2026-11-22T01:00:00Z",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  },
  "status": "READY",
  "jobStatus": "SUCCEEDED",
  "candidateCount": 160,
  "validCount": 116,
  "invalidCount": 44,
  "savedQuestionCount": 12,
  "revision": 4,
  "deletedAt": "2026-11-22T02:00:00Z",
  "permissions": {
    "canDelete": false,
    "deleteBlockedReason": "ALREADY_TRASHED",
    "canRestore": true,
    "restoreBlockedReason": null
  },
  "invalidUnsavedCount": 44,
  "validUnsavedCount": 104,
  "draftCount": 2,
  "publishedCount": 10,
  "poolEligibleCount": 10,
  "snapshotToken": "example-snapshot-token"
}
```

- Pengunggah dapat mengubah unggahan sendiri; PLATFORM_ADMIN dapat mengubah semua. Admin memperoleh akses hanya ke riwayat dan aksi ini, bukan seluruh endpoint kunci staff.
- Session, CSRF, alasan wajib dan expectedRevision diperlukan. Revision bertambah saat status, kandidat, penyimpanan atau trash berubah. Aksi diulang dengan revision lama ditolak.
- Tidak ada purge fisik atau batas restore otomatis pada implementasi ini. Worker/lease dikunci tanpa menunggu; transaksi bersamaan ditolak IMPORT_BUSY.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 403 NOT_UPLOAD_OWNER.
- 404 NOT_FOUND (termasuk format endpoint salah).
- 409 IMPORT_BUSY / IMPORT_STALE / ACTIVE_UPLOAD_EXISTS / ALREADY_TRASHED / NOT_IN_TRASH.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e138"></a>
### 138. Pulihkan unggahan PDF

**POST `/api/v1/staff/imports/{id}/restore`**

Pulihkan unggahan dan kandidat; soal terbit kembali layak untuk sesi baru jika tidak diarsipkan/ditarik dan tidak terkait unggahan lain di trash. Menolak jika file identik sudah diunggah ulang dalam scope/pengunggah yang sama. Tidak membuat ulang master atau menjalankan worker.

Akses: **Session + role QUESTION_STAFF atau PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/imports/00000000-0000-4000-8000-000000000020/restore HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [UploadMutation](data-contracts.md#uploadmutation). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedRevision": 3,
  "reason": "Bersihkan unggahan testing yang sudah diperiksa"
}
```

#### Response

Schema: [UploadHistoryItem](data-contracts.md#uploadhistoryitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "inputFormat": "XLSM",
  "originalName": "SNBT_TO9.xlsm",
  "sourceTitle": "SNBT TO9",
  "createdAt": "2026-11-22T01:00:00Z",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  },
  "status": "READY",
  "jobStatus": "SUCCEEDED",
  "candidateCount": 160,
  "validCount": 116,
  "invalidCount": 44,
  "savedQuestionCount": 12,
  "revision": 5,
  "deletedAt": null,
  "permissions": {
    "canDelete": true,
    "deleteBlockedReason": null,
    "canRestore": false,
    "restoreBlockedReason": "NOT_IN_TRASH"
  },
  "invalidUnsavedCount": 44,
  "validUnsavedCount": 104,
  "draftCount": 2,
  "publishedCount": 10,
  "poolEligibleCount": 10,
  "snapshotToken": "example-snapshot-token"
}
```

- Pengunggah dapat mengubah unggahan sendiri; PLATFORM_ADMIN dapat mengubah semua. Admin memperoleh akses hanya ke riwayat dan aksi ini, bukan seluruh endpoint kunci staff.
- Session, CSRF, alasan wajib dan expectedRevision diperlukan. Revision bertambah saat status, kandidat, penyimpanan atau trash berubah. Aksi diulang dengan revision lama ditolak.
- Tidak ada purge fisik atau batas restore otomatis pada implementasi ini. Worker/lease dikunci tanpa menunggu; transaksi bersamaan ditolak IMPORT_BUSY.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 403 NOT_UPLOAD_OWNER.
- 404 NOT_FOUND (termasuk format endpoint salah).
- 409 IMPORT_BUSY / IMPORT_STALE / ACTIVE_UPLOAD_EXISTS / ALREADY_TRASHED / NOT_IN_TRASH.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e139"></a>
### 139. Buang unggahan Excel

**POST `/api/v1/staff/workbook-imports/{id}/trash`**

Soft delete riwayat dan tutup akses kandidat/file sumber. V16 mengeluarkan semua master terkait dari pool sesi baru (tryout, latihan dan katalog). Master, provenance, gambar, sumber koleksi dan snapshot sesi lama tetap tersimpan. Hanya batch READY/NEEDS_INPUT/FAILED dengan job SUCCEEDED/FAILED.

Akses: **Session + role QUESTION_STAFF atau PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/trash HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [UploadMutation](data-contracts.md#uploadmutation). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedRevision": 3,
  "reason": "Bersihkan unggahan testing yang sudah diperiksa"
}
```

#### Response

Schema: [UploadHistoryItem](data-contracts.md#uploadhistoryitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "inputFormat": "XLSM",
  "originalName": "SNBT_TO9.xlsm",
  "sourceTitle": "SNBT TO9",
  "createdAt": "2026-11-22T01:00:00Z",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  },
  "status": "READY",
  "jobStatus": "SUCCEEDED",
  "candidateCount": 160,
  "validCount": 116,
  "invalidCount": 44,
  "savedQuestionCount": 12,
  "revision": 4,
  "deletedAt": "2026-11-22T02:00:00Z",
  "permissions": {
    "canDelete": false,
    "deleteBlockedReason": "ALREADY_TRASHED",
    "canRestore": true,
    "restoreBlockedReason": null
  },
  "invalidUnsavedCount": 44,
  "validUnsavedCount": 104,
  "draftCount": 2,
  "publishedCount": 10,
  "poolEligibleCount": 10,
  "snapshotToken": "example-snapshot-token"
}
```

- Pengunggah dapat mengubah unggahan sendiri; PLATFORM_ADMIN dapat mengubah semua. Admin memperoleh akses hanya ke riwayat dan aksi ini, bukan seluruh endpoint kunci staff.
- Session, CSRF, alasan wajib dan expectedRevision diperlukan. Revision bertambah saat status, kandidat, penyimpanan atau trash berubah. Aksi diulang dengan revision lama ditolak.
- Tidak ada purge fisik atau batas restore otomatis pada implementasi ini. Worker/lease dikunci tanpa menunggu; transaksi bersamaan ditolak IMPORT_BUSY.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 403 NOT_UPLOAD_OWNER.
- 404 NOT_FOUND (termasuk format endpoint salah).
- 409 IMPORT_BUSY / IMPORT_STALE / ACTIVE_UPLOAD_EXISTS / ALREADY_TRASHED / NOT_IN_TRASH.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e140"></a>
### 140. Pulihkan unggahan Excel

**POST `/api/v1/staff/workbook-imports/{id}/restore`**

Pulihkan unggahan dan kandidat; soal terbit kembali layak untuk sesi baru jika tidak diarsipkan/ditarik dan tidak terkait unggahan lain di trash. Menolak jika file identik sudah diunggah ulang dalam scope/pengunggah yang sama. Tidak membuat ulang master atau menjalankan worker.

Akses: **Session + role QUESTION_STAFF atau PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/restore HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [UploadMutation](data-contracts.md#uploadmutation). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedRevision": 3,
  "reason": "Bersihkan unggahan testing yang sudah diperiksa"
}
```

#### Response

Schema: [UploadHistoryItem](data-contracts.md#uploadhistoryitem).

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "inputFormat": "XLSM",
  "originalName": "SNBT_TO9.xlsm",
  "sourceTitle": "SNBT TO9",
  "createdAt": "2026-11-22T01:00:00Z",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  },
  "status": "READY",
  "jobStatus": "SUCCEEDED",
  "candidateCount": 160,
  "validCount": 116,
  "invalidCount": 44,
  "savedQuestionCount": 12,
  "revision": 5,
  "deletedAt": null,
  "permissions": {
    "canDelete": true,
    "deleteBlockedReason": null,
    "canRestore": false,
    "restoreBlockedReason": "NOT_IN_TRASH"
  },
  "invalidUnsavedCount": 44,
  "validUnsavedCount": 104,
  "draftCount": 2,
  "publishedCount": 10,
  "poolEligibleCount": 10,
  "snapshotToken": "example-snapshot-token"
}
```

- Pengunggah dapat mengubah unggahan sendiri; PLATFORM_ADMIN dapat mengubah semua. Admin memperoleh akses hanya ke riwayat dan aksi ini, bukan seluruh endpoint kunci staff.
- Session, CSRF, alasan wajib dan expectedRevision diperlukan. Revision bertambah saat status, kandidat, penyimpanan atau trash berubah. Aksi diulang dengan revision lama ditolak.
- Tidak ada purge fisik atau batas restore otomatis pada implementasi ini. Worker/lease dikunci tanpa menunggu; transaksi bersamaan ditolak IMPORT_BUSY.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 403 NOT_UPLOAD_OWNER.
- 404 NOT_FOUND (termasuk format endpoint salah).
- 409 IMPORT_BUSY / IMPORT_STALE / ACTIVE_UPLOAD_EXISTS / ALREADY_TRASHED / NOT_IN_TRASH.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Belajar berdasarkan sumber soal

<a id="e141"></a>
### 141. Katalog sumber soal terbit

**GET `/api/v1/catalog/question-sets`**

Menampilkan sumber soal aktif yang mempunyai soal terbit untuk mode TRYOUT atau PRACTICE. Filter opsional: category, examTypeId, sourceYear dan search; offset default 0, limit default 12 maksimal 100.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| mode | query | Ya | string; pattern=TRYOUT\|PRACTICE |
| category | query | Tidak | string; minLength=0; maxLength=80 |
| examTypeId | query | Tidak | string (uuid); — |
| sourceYear | query | Tidak | integer (int32); minimum=1900; maximum=2200 |
| search | query | Tidak | string; minLength=0; maxLength=120 |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/catalog/question-sets HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseSourceCard](data-contracts.md#pageresponsesourcecard).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000026",
      "title": "Sumber UTBK 2025 Paket A",
      "sourceYear": 2025,
      "category": "UTBK",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "SNBT",
      "usageScope": "BOTH",
      "questionCount": 120
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 12
}
```

- items kosong adalah hasil valid; backend tidak membuat data dummy.
- TRYOUT menerima sumber berscope TRYOUT/BOTH, sedangkan PRACTICE menerima PRACTICE/BOTH. questionCount hanya menghitung soal terbit yang masih layak dipakai.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e142"></a>
### 142. Detail sumber dan subtes

**GET `/api/v1/catalog/question-sets/{id}`**

Membaca stok soal terbit per subtes untuk satu sumber dan mode. Response tidak berisi kunci jawaban, konten soal atau file workbook sumber.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| mode | query | Ya | string; pattern=TRYOUT\|PRACTICE |

#### Contoh request

```http
GET /api/v1/catalog/question-sets/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [SourceDetail](data-contracts.md#sourcedetail).

```json
{
  "source": {
    "id": "00000000-0000-4000-8000-000000000026",
    "title": "Sumber UTBK 2025 Paket A",
    "sourceYear": 2025,
    "category": "UTBK",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "examType": "SNBT",
    "usageScope": "BOTH",
    "questionCount": 120
  },
  "mode": "PRACTICE",
  "secondsPerQuestion": 120,
  "maxPracticeQuestionCount": 50,
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "code": "PU",
      "name": "Penalaran Umum",
      "questionCount": 30
    }
  ]
}
```

- secondsPerQuestion saat ini 120. maxPracticeQuestionCount dibatasi 50 dan stok sumber.
- Mode harus sesuai usageScope sumber; sumber arsip atau tanpa stok terbit tidak tersedia untuk sesi baru.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 INVALID_FILTER.
- 404 SOURCE_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e143"></a>
### 143. Mulai sesi dari sumber soal

**POST `/api/v1/question-sets/{id}/attempts`**

Membuat sesi TRYOUT dari seluruh soal terbit pada sumber atau PRACTICE dari satu subtes, dengan idempotency dan aturan sesi aktif yang sama seperti flow belajar lain.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/question-sets/00000000-0000-4000-8000-000000000006/attempts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [StartSourceRequest](data-contracts.md#startsourcerequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "mode": "PRACTICE",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "questionCount": 10
}
```

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "TRYOUT",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": {
    "violationCount": 0,
    "maximumViolations": 3
  }
}
```

- TRYOUT tidak menerima subtestId/questionCount. PRACTICE memerlukan subtestId; questionCount opsional 1–50 dan default min(10, stok).
- TRYOUT memakai 120 detik per soal dan kuota harian. PRACTICE tidak memakai kuota tryout dan memakai RECYCLE_OLDEST.
- Sumber parsial merupakan latihan berbentuk tryout, bukan simulasi ujian resmi lengkap.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_SOURCE_REQUEST.
- 409 IDEMPOTENCY_CONFLICT.
- 409 DAILY_QUOTA_EXHAUSTED.
- 409 POOL_NOT_READY.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Kesiapan katalog admin

<a id="e144"></a>
### 144. Preview kesiapan komposisi

**POST `/api/v1/admin/blueprints/{id}/preview-readiness`**

Memvalidasi komposisi blueprint yang belum disimpan dan menghitung stok global, kekurangan, alasan, metadata policy serta sumber per subtes. Operasi read-only dan tidak membuat versi blueprint.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/blueprints/00000000-0000-4000-8000-000000000006/preview-readiness HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PreviewRequest](data-contracts.md#previewrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "durationSeconds": 600,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "questionCount": 2,
      "questionSetIds": [
        "00000000-0000-4000-8000-000000000026"
      ],
      "difficultyQuotas": [],
      "repeatPolicy": "RECYCLE_OLDEST",
      "topicId": null,
      "sourceYear": null
    }
  ]
}
```

#### Response

Schema: [CompositionPreview](data-contracts.md#compositionpreview).

```json
{
  "blueprintId": "00000000-0000-4000-8000-000000000002",
  "durationSeconds": 600,
  "scoringPolicy": {
    "id": "00000000-0000-4000-8000-000000000070",
    "code": "BINARY_100",
    "version": 1,
    "method": "BINARY",
    "scale": 100,
    "rules": {
      "correctPoints": 1,
      "wrongPoints": 0,
      "emptyPoints": 0
    },
    "status": "ACTIVE",
    "deletable": false,
    "usage": {
      "blueprintVersions": 1,
      "assessmentVersions": 0,
      "scoreRuns": 0,
      "leaderboardCohorts": 0,
      "total": 1
    }
  },
  "ready": true,
  "validationIssues": [],
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum",
      "questionCount": 2,
      "available": 30,
      "shortage": 0,
      "reasons": [],
      "sources": [
        {
          "id": "00000000-0000-4000-8000-000000000026",
          "code": "UTBK_2025_A",
          "title": "Sumber UTBK 2025 Paket A",
          "sourceYear": 2025,
          "status": "ACTIVE",
          "usageScope": "BOTH"
        }
      ],
      "requestedDifficultyTotal": 2,
      "difficultyQuotasValid": true,
      "difficultyReadiness": [
        {
          "difficulty": "EASY",
          "requested": 1,
          "available": 12,
          "shortage": 0
        },
        {
          "difficulty": "MEDIUM",
          "requested": 1,
          "available": 10,
          "shortage": 0
        },
        {
          "difficulty": "HARD",
          "requested": 0,
          "available": 8,
          "shortage": 0
        }
      ]
    }
  ]
}
```

- ready hanya menggambarkan konfigurasi dan stok global; repeat policy, exposure personal dan kuota pengguna tetap diperiksa saat start.
- difficultyQuotas kosong memakai pool tanpa pembagian difficulty. Jika diisi, jumlah alokasi harus sama dengan questionCount.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_DIFFICULTY_ALLOCATION.
- 404 BLUEPRINT_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e145"></a>
### 145. Diagnosa visibilitas blueprint

**GET `/api/v1/admin/blueprints/{id}/visibility`**

Menjelaskan apakah blueprint tampil di katalog dan apakah pool global siap, disertai alasan root serta shortage/reason per section.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/blueprints/00000000-0000-4000-8000-000000000006/visibility HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [BlueprintVisibility](data-contracts.md#blueprintvisibility).

```json
{
  "blueprintId": "00000000-0000-4000-8000-000000000002",
  "activeVersionId": "00000000-0000-4000-8000-000000000003",
  "revision": 4,
  "visibleInCatalog": true,
  "globalPoolReady": true,
  "personallyChecked": false,
  "reasons": [],
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum",
      "questionCount": 2,
      "available": 30,
      "shortage": 0,
      "reasons": [],
      "sources": [
        {
          "id": "00000000-0000-4000-8000-000000000026",
          "code": "UTBK_2025_A",
          "title": "Sumber UTBK 2025 Paket A",
          "sourceYear": 2025,
          "status": "ACTIVE",
          "usageScope": "BOTH"
        }
      ],
      "requestedDifficultyTotal": 2,
      "difficultyQuotasValid": true,
      "difficultyReadiness": [
        {
          "difficulty": "EASY",
          "requested": 1,
          "available": 12,
          "shortage": 0
        },
        {
          "difficulty": "MEDIUM",
          "requested": 1,
          "available": 10,
          "shortage": 0
        },
        {
          "difficulty": "HARD",
          "requested": 0,
          "available": 8,
          "shortage": 0
        }
      ]
    }
  ]
}
```

- visibleInCatalog mengikuti status blueprint, versi aktif dan taxonomy aktif. globalPoolReady dilaporkan terpisah.
- personallyChecked selalu false karena endpoint admin tidak mengevaluasi exposure atau kuota satu siswa.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 BLUEPRINT_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e146"></a>
### 146. Preview dampak sumber soal

**GET `/api/v1/admin/question-sets/{id}/availability`**

Menampilkan status/revision sumber, jumlah soal terbit, visibilitas practice, jumlah tryout aktif yang mereferensikan sumber, warning stabil dan waktu kalkulasi.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/question-sets/00000000-0000-4000-8000-000000000006/availability HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [QuestionSourceAvailability](data-contracts.md#questionsourceavailability).

```json
{
  "source": {
    "id": "00000000-0000-4000-8000-000000000026",
    "status": "ACTIVE",
    "revision": 3,
    "usageScope": "BOTH",
    "publishedCount": 120,
    "publishedToStudents": true,
    "practiceConfigured": true,
    "practiceSections": [
      {
        "subtestId": "00000000-0000-4000-8000-000000000003",
        "code": "TWK",
        "name": "Tes Wawasan Kebangsaan",
        "availableCount": 100,
        "questionCount": 15
      }
    ]
  },
  "visibleInPracticeCatalog": true,
  "referencingActiveTryoutCount": 1,
  "warnings": [
    "AFFECTS_PRACTICE_CATALOG",
    "AFFECTS_ACTIVE_TRYOUTS"
  ],
  "calculatedAt": "2026-11-22T07:00:00Z"
}
```

- Response ini adalah token baca sebelum perubahan status. Gunakan source.revision sebagai expectedRevision pada mutasi.
- Tidak membuka file workbook, isi soal atau kunci jawaban kepada admin.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 SOURCE_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e147"></a>
### 147. Ubah status sumber dengan revision check

**PATCH `/api/v1/admin/question-sets/{id}/status`**

Mengaktifkan atau mengarsipkan sumber secara atomik dengan optimistic revision dan audit alasan. Perubahan hanya memengaruhi sesi baru.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/question-sets/00000000-0000-4000-8000-000000000006/status HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [QuestionSourceStatusRequest](data-contracts.md#questionsourcestatusrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "status": "ARCHIVED",
  "expectedRevision": 3,
  "reason": "Menghentikan sumber selama peninjauan materi"
}
```

#### Response

Schema: [QuestionSourceAvailability](data-contracts.md#questionsourceavailability).

```json
{
  "source": {
    "id": "00000000-0000-4000-8000-000000000026",
    "status": "ACTIVE",
    "revision": 3,
    "usageScope": "BOTH",
    "publishedCount": 120,
    "publishedToStudents": true,
    "practiceConfigured": true,
    "practiceSections": [
      {
        "subtestId": "00000000-0000-4000-8000-000000000003",
        "code": "TWK",
        "name": "Tes Wawasan Kebangsaan",
        "availableCount": 100,
        "questionCount": 15
      }
    ]
  },
  "visibleInPracticeCatalog": true,
  "referencingActiveTryoutCount": 1,
  "warnings": [
    "AFFECTS_PRACTICE_CATALOG",
    "AFFECTS_ACTIVE_TRYOUTS"
  ],
  "calculatedAt": "2026-11-22T07:00:00Z"
}
```

- Reload availability setelah konflik revision sebelum mencoba kembali.
- Attempt yang sudah dibuat mempertahankan snapshot soal dan tetap dapat diselesaikan. Arsip menghentikan pemilihan baru dari katalog practice dan blueprint yang mereferensikan sumber.
- Arsip juga mencabut publikasi ke siswa. Setelah diaktifkan kembali, sumber harus diterbitkan ulang lewat endpoint publication.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 SOURCE_STATUS_STALE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e148"></a>
### 148. Terbitkan atau tarik sumber dari siswa

**PATCH `/api/v1/admin/question-sets/{id}/publication`**

Menentukan apakah sumber tampil di katalog latihan dan pool latihan topik siswa. Menyetujui release tidak menerbitkan sumber; sumber baru selalu mulai sebagai belum terbit.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/question-sets/00000000-0000-4000-8000-000000000006/publication HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [QuestionSourcePublicationRequest](data-contracts.md#questionsourcepublicationrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "published": true,
  "practiceSections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000003",
      "questionCount": 15
    }
  ],
  "expectedRevision": 3,
  "reason": "Materi sudah diperiksa dan siap untuk siswa"
}
```

#### Response

Schema: [QuestionSourceAvailability](data-contracts.md#questionsourceavailability).

```json
{
  "source": {
    "id": "00000000-0000-4000-8000-000000000026",
    "status": "ACTIVE",
    "revision": 3,
    "usageScope": "BOTH",
    "publishedCount": 120,
    "publishedToStudents": true,
    "practiceConfigured": true,
    "practiceSections": [
      {
        "subtestId": "00000000-0000-4000-8000-000000000003",
        "code": "TWK",
        "name": "Tes Wawasan Kebangsaan",
        "availableCount": 100,
        "questionCount": 15
      }
    ]
  },
  "visibleInPracticeCatalog": true,
  "referencingActiveTryoutCount": 1,
  "warnings": [
    "AFFECTS_PRACTICE_CATALOG",
    "AFFECTS_ACTIVE_TRYOUTS"
  ],
  "calculatedAt": "2026-11-22T07:00:00Z"
}
```

- practiceSections mengatur jumlah soal terbanyak per sesi latihan untuk tiap subtes, total 1–50. Angka 0 atau subtes yang tidak dikirim berarti tidak ikut.
- practiceSections boleh dikosongkan: pengaturan tersimpan dipakai lagi, atau dibagi rata maksimal 50 jika belum pernah diatur. Kirim lagi dengan published=true untuk mengubah jumlah pada sumber yang sudah terbit.
- Gunakan source.revision dari availability sebagai expectedRevision. Perubahan dicatat di audit.
- Tidak memengaruhi paket tryout: soal yang disetujui tetap bisa disusun admin menjadi paket, dan paket tampil setelah diterbitkan.
- Release baru pada sumber yang sudah terbit langsung dipakai siswa setelah admin menyetujuinya.
- Sesi yang sudah berjalan tetap bisa diselesaikan setelah sumber ditarik.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_PRACTICE_SECTIONS.
- 409 SOURCE_STATUS_STALE.
- 409 SOURCE_NOT_APPROVED.
- 409 SOURCE_ARCHIVED.
- 409 PRACTICE_STOCK_CHANGED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Review dan publikasi staff

<a id="e149"></a>
### 149. Ringkasan tahap koleksi unggahan

**GET `/api/v1/staff/uploads/{id}/summary`**

Mengembalikan satu snapshot konsisten jumlah kandidat invalid/valid yang belum disimpan, draft, published dan soal yang layak masuk pool.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/uploads/00000000-0000-4000-8000-000000000006/summary HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [CollectionSummary](data-contracts.md#collectionsummary).

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "originalName": "SNBT_TO9.xlsx",
  "sourceTitle": "SNBT TO9",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  },
  "createdAt": "2026-11-22T01:00:00Z",
  "revision": 3,
  "snapshotToken": "upload:3:summary",
  "invalidUnsavedCount": 4,
  "validUnsavedCount": 12,
  "draftCount": 8,
  "publishedCount": 96,
  "poolEligibleCount": 92
}
```

- revision adalah revision import untuk aksi trash/restore, bukan revision satu soal. snapshotToken mengidentifikasi snapshot ringkasan yang dibaca.
- Endpoint hanya untuk QUESTION_STAFF; PLATFORM_ADMIN tidak memperoleh akses isi workflow review melalui role admin saja.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 UPLOAD_NOT_FOUND.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e150"></a>
### 150. Publikasi setelah review ketat

**POST `/api/v1/staff/questions/{id}/publish-reviewed`**

Menerbitkan versi draft yang sudah diperiksa dengan expectedVersionId, expectedRevision dan alasan wajib dalam satu operasi atomik.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/questions/00000000-0000-4000-8000-000000000007/publish-reviewed HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PublishReviewedRequest](data-contracts.md#publishreviewedrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 2,
  "reason": "Isi, kunci dan pembahasan telah diperiksa"
}
```

#### Response

Schema: [StaffQuestionResponse](data-contracts.md#staffquestionresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 1,
  "status": "DRAFT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourcePage": 1,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

- Replay persis tidak menggandakan audit review. Token berbeda atau draft yang berubah ditolak agar pemeriksaan lama tidak menerbitkan konten baru.
- Validasi publish tetap memeriksa struktur soal, kunci, pembahasan dan aturan tipe jawaban.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 REVISION_CONFLICT.
- 409 VERSION_MISMATCH.
- 409 INVALID_PUBLICATION.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Template soal V3

<a id="e151"></a>
### 151. Unduh file perbaikan

**GET `/api/v1/staff/workbook-imports/{id}/correction-file`**

Salinan file Excel yang diunggah. Sel bermasalah berwarna merah dan alasannya ada di kolom Catatan Sistem. File ini bisa diperbaiki lalu diunggah lagi.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/correction-file HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 200 OK
Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet
Cache-Control: no-store

[binary file]
```

- File XLSM dikembalikan sebagai XLSM.
- Koreksi yang dibuat lewat web tidak ikut ditulis ke file ini.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 NOT_FOUND.
- 409 NO_INVALID_ROWS.
- 409 TEMPLATE_V3_REQUIRED.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e152"></a>
### 152. Kirim paket ke admin

**POST `/api/v1/staff/workbook-imports/{id}/submit`**

Menyimpan, menerbitkan, dan mengirim semua soal ke antrean persetujuan admin dalam satu transaksi. Hanya untuk unggahan V3 yang semua barisnya valid.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/workbook-imports/00000000-0000-4000-8000-000000000006/submit HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [MutationReason](data-contracts.md#mutationreason). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

#### Response

Schema: [ReleaseSummary](data-contracts.md#releasesummary).

```json
{
  "id": "00000000-0000-4000-8000-000000000130",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "sourceYear": 2027,
  "releaseNumber": 1,
  "status": "SUBMITTED",
  "usageScope": "BOTH",
  "revision": 1,
  "requestedCount": 110,
  "itemCount": 110,
  "excludedCount": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "submittedBy": "00000000-0000-4000-8000-000000000001",
  "approvedBy": null,
  "rejectedBy": null,
  "supersededBy": null,
  "decisionReason": null,
  "createdAt": "2026-12-28T07:00:00Z",
  "submittedAt": "2026-12-28T07:00:00Z",
  "approvedAt": null,
  "rejectedAt": null,
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

- Permintaan ulang mengembalikan release yang sama. Release baru hanya dibuat jika release sebelumnya ditolak admin.
- Release memuat semua soal terbit pada sumber yang sama, karena persetujuan menggantikan release sebelumnya.
- Admin memutuskan lewat /api/v1/admin/question-set-releases/{id}/approve atau /reject.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 404 NOT_FOUND.
- 409 WORKBOOK_NOT_READY.
- 409 TEMPLATE_V3_REQUIRED.
- 409 CANDIDATE_STALE.
- 409 QUESTION_WITHDRAWN.
- 409 SOURCE_ARCHIVED.
- 410 IMPORT_TRASHED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Poin dan kuota

<a id="e153"></a>
### 153. Saldo dan riwayat poin

**GET `/api/v1/users/current/points`**

Membaca saldo poin dan 20 mutasi terakhir milik akun.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/points HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PointsAccount](data-contracts.md#pointsaccount).

```json
{
  "balance": 125,
  "updatedAt": "2026-12-28T07:00:00Z",
  "recentEntries": [
    {
      "id": "00000000-0000-4000-8000-000000000160",
      "eventType": "TRYOUT_COMPLETED",
      "sourceId": "00000000-0000-4000-8000-000000000006",
      "delta": 25,
      "occurredAt": "2026-12-28T07:00:00Z"
    }
  ]
}
```

- Akun yang belum punya poin mendapat balance 0, updatedAt null, dan daftar kosong.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e154"></a>
### 154. Produk penukaran poin

**GET `/api/v1/quota-products`**

Daftar tambahan kuota yang bisa ditukar dengan poin, dari harga termurah.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/quota-products HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [QuotaProduct](data-contracts.md#quotaproduct).

```json
[
  {
    "code": "TRYOUT_PLUS_1",
    "mode": "TRYOUT",
    "quotaAmount": 1,
    "pointsCost": 100,
    "validityDays": 30
  }
]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e155"></a>
### 155. Tukar poin dengan kuota

**POST `/api/v1/points/redemptions`**

Memotong poin dan memberikan tambahan kuota dalam satu transaksi.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/points/redemptions HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [RedemptionRequest](data-contracts.md#redemptionrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "productCode": "TRYOUT_PLUS_1"
}
```

#### Response

Schema: [RedemptionResponse](data-contracts.md#redemptionresponse).

```json
{
  "ledgerId": "00000000-0000-4000-8000-000000000161",
  "productCode": "TRYOUT_PLUS_1",
  "pointsSpent": 100,
  "balance": 25,
  "quotaGrantId": "00000000-0000-4000-8000-000000000162",
  "mode": "TRYOUT",
  "grantedCount": 1,
  "expiresAt": "2027-01-27T07:00:00Z"
}
```

- Pakai key baru untuk setiap penukaran. Key yang pernah dipakai mengembalikan penukaran lama, walaupun productCode berbeda.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 404 QUOTA_PRODUCT_NOT_FOUND.
- 409 INSUFFICIENT_POINTS.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e156"></a>
### 156. Riwayat target belajar

**GET `/api/v1/admin/engagement/goals`**

Semua versi target belajar per tingkat keanggotaan.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/admin/engagement/goals HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [GoalConfiguration](data-contracts.md#goalconfiguration).

```json
[
  {
    "membershipTier": "FREE",
    "dailyTargetQuestions": 20,
    "dailyTargetMinutes": 20,
    "weeklyTargetSessions": 5,
    "version": 2,
    "active": true
  }
]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e157"></a>
### 157. Atur target belajar

**POST `/api/v1/admin/engagement/goals`**

Membuat versi target baru dan menonaktifkan versi aktif pada tingkat yang sama.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/engagement/goals HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [GoalConfigurationRequest](data-contracts.md#goalconfigurationrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "membershipTier": "FREE",
  "dailyTargetQuestions": 20,
  "dailyTargetMinutes": 20,
  "weeklyTargetSessions": 5,
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

#### Response

Schema: [GoalConfiguration](data-contracts.md#goalconfiguration).

```json
{
  "membershipTier": "FREE",
  "dailyTargetQuestions": 20,
  "dailyTargetMinutes": 20,
  "weeklyTargetSessions": 5,
  "version": 2,
  "active": true
}
```

- dailyTargetMinutes null memakai 20 menit.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e158"></a>
### 158. Koreksi saldo poin

**POST `/api/v1/admin/engagement/points/adjustments`**

Menambah atau mengurangi poin satu siswa.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/engagement/points/adjustments HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [PointsAdjustmentRequest](data-contracts.md#pointsadjustmentrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "userId": "00000000-0000-4000-8000-000000000001",
  "delta": 25,
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

#### Response

Schema: [PointsAccount](data-contracts.md#pointsaccount).

```json
{
  "balance": 125,
  "updatedAt": "2026-12-28T07:00:00Z",
  "recentEntries": [
    {
      "id": "00000000-0000-4000-8000-000000000160",
      "eventType": "TRYOUT_COMPLETED",
      "sourceId": "00000000-0000-4000-8000-000000000006",
      "delta": 25,
      "occurredAt": "2026-12-28T07:00:00Z"
    }
  ]
}
```

- delta tidak boleh 0 dan saldo akhir tidak boleh negatif.
- Key yang pernah dipakai untuk siswa yang sama tidak mengubah saldo lagi.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 400 INVALID_POINTS_DELTA.
- 409 INSUFFICIENT_POINTS.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Event leaderboard

<a id="e159"></a>
### 159. Daftar event

**POST `/api/v1/leaderboards/cohorts/{cohortId}/registrations`**

Mendaftarkan akun ke event atau tantangan mingguan yang sedang dibuka.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/leaderboards/cohorts/00000000-0000-4000-8000-000000000061/registrations HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [Registration](data-contracts.md#registration).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "userId": "00000000-0000-4000-8000-000000000001",
  "status": "REGISTERED",
  "attemptId": null,
  "registeredAt": "2027-01-02T00:00:00Z"
}
```

- Mendaftar otomatis menyalakan persetujuan tampil di leaderboard. Beri tahu siswa sebelum mengirim.
- Pengulangan mengembalikan pendaftaran yang sama.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 409 EVENT_REGISTRATION_CLOSED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e160"></a>
### 160. Status pendaftaran event

**GET `/api/v1/leaderboards/cohorts/{cohortId}/registration`**

Membaca pendaftaran milik akun.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/leaderboards/cohorts/00000000-0000-4000-8000-000000000061/registration HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [Registration](data-contracts.md#registration).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "userId": "00000000-0000-4000-8000-000000000001",
  "status": "REGISTERED",
  "attemptId": null,
  "registeredAt": "2027-01-02T00:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 EVENT_REGISTRATION_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e161"></a>
### 161. Mulai sesi event

**POST `/api/v1/leaderboards/cohorts/{cohortId}/attempts`**

Memulai satu-satunya sesi event dengan form yang sudah ditentukan.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/leaderboards/cohorts/00000000-0000-4000-8000-000000000061/attempts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
```

Body request: **tidak ada**.

#### Response

Schema: [EventAttempt](data-contracts.md#eventattempt).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "status": "IN_PROGRESS",
  "startedAt": "2027-01-05T02:00:00Z",
  "deadlineAt": "2027-01-05T03:30:00Z",
  "formId": "00000000-0000-4000-8000-000000000062"
}
```

- Jika sesi sudah ada, sesi itu dikembalikan. Jawaban dan penyelesaian memakai endpoint attempt biasa.
- deadlineAt tidak melewati akhir event. Hasil ditahan dengan 409 RESULT_EMBARGOED sampai admin mengumumkan peringkat.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 409 EVENT_ATTEMPT_CLOSED.
- 409 EVENT_REGISTRATION_REQUIRED.
- 409 ACTIVE_ATTEMPT_EXISTS.
- 409 EVENT_FORM_EMPTY.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e162"></a>
### 162. Buat event

**POST `/api/v1/admin/leaderboards`**

Membuat event DRAFT dengan satu form tetap untuk semua peserta.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/leaderboards HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [CreateEventRequest](data-contracts.md#createeventrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "code": "EVENT_UTBK_2027_01",
  "title": "Event UTBK Januari",
  "formId": "00000000-0000-4000-8000-000000000062",
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "registrationStart": "2027-01-01T00:00:00Z",
  "registrationEnd": "2027-01-05T00:00:00Z",
  "attemptStart": "2027-01-05T01:00:00Z",
  "attemptEnd": "2027-01-07T00:00:00Z",
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

#### Response

Schema: [RankingBuild](data-contracts.md#rankingbuild).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "DRAFT",
  "participantCount": 0,
  "rankedCount": 0,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

- Aturan waktu: registrationStart < registrationEnd <= attemptEnd <= publicationAt, dan attemptStart < attemptEnd.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_EVENT_WINDOWS.
- 409 EVENT_FORM_POLICY_MISMATCH.
- 409 DATA_CONFLICT.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e163"></a>
### 163. Buat tantangan mingguan

**POST `/api/v1/admin/leaderboards/weekly-challenges`**

Membuat tantangan DRAFT dari form set BALANCED_VARIANTS. Setiap peserta mendapat satu varian tetap.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/leaderboards/weekly-challenges HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [CreateWeeklyChallengeRequest](data-contracts.md#createweeklychallengerequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "code": "WEEKLY_2027_W01",
  "title": "Tantangan minggu ke-1",
  "formSetId": "00000000-0000-4000-8000-000000000155",
  "registrationStart": "2027-01-01T00:00:00Z",
  "registrationEnd": "2027-01-05T00:00:00Z",
  "attemptStart": "2027-01-05T01:00:00Z",
  "attemptEnd": "2027-01-07T00:00:00Z",
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

#### Response

Schema: [RankingBuild](data-contracts.md#rankingbuild).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "DRAFT",
  "participantCount": 0,
  "rankedCount": 0,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

- Aturan waktu: registrationStart < registrationEnd <= attemptEnd <= publicationAt, dan attemptStart < attemptEnd.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_EVENT_WINDOWS.
- 409 CHALLENGE_FORM_SET_INVALID.
- 409 DATA_CONFLICT.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e164"></a>
### 164. Buka event

**POST `/api/v1/admin/leaderboards/{cohortId}/open`**

Mengubah event DRAFT menjadi OPEN selama pendaftaran belum berakhir.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/leaderboards/00000000-0000-4000-8000-000000000061/open HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [RankingBuild](data-contracts.md#rankingbuild).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "OPEN",
  "participantCount": 0,
  "rankedCount": 0,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 409 EVENT_CANNOT_OPEN.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e165"></a>
### 165. Tutup event

**POST `/api/v1/admin/leaderboards/{cohortId}/close`**

Menutup event setelah attemptEnd lewat.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/leaderboards/00000000-0000-4000-8000-000000000061/close HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [RankingBuild](data-contracts.md#rankingbuild).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "CLOSED",
  "participantCount": 50,
  "rankedCount": 0,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 409 EVENT_CANNOT_CLOSE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e166"></a>
### 166. Hitung peringkat

**POST `/api/v1/admin/leaderboards/{cohortId}/recalculate`**

Menghitung ulang peringkat event CLOSED atau REVIEWING dan menyiapkan pemeriksaan integritas.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/leaderboards/00000000-0000-4000-8000-000000000061/recalculate HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [RankingBuild](data-contracts.md#rankingbuild).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "REVIEWING",
  "participantCount": 50,
  "rankedCount": 48,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

- Urutan: skor, jumlah benar, durasi tersingkat, lalu waktu selesai paling awal.
- Sesi yang ditutup karena pelanggaran masuk pemeriksaan PENDING dan tidak ikut peringkat.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 409 EVENT_NOT_READY_FOR_RANKING.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e167"></a>
### 167. Loloskan peserta

**POST `/api/v1/admin/leaderboards/{cohortId}/participants/{userId}/approve`**

Menyetujui hasil pemeriksaan integritas peserta.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| userId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/leaderboards/00000000-0000-4000-8000-000000000061/participants/00000000-0000-4000-8000-000000000001/approve HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [AdminDecision](data-contracts.md#admindecision). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

#### Response

Schema: [RankingBuild](data-contracts.md#rankingbuild).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "REVIEWING",
  "participantCount": 50,
  "rankedCount": 48,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

- Jalankan recalculate setelah keputusan agar peringkat ikut berubah.
- Sesi dengan terminalReason INTEGRITY_VIOLATION tetap tidak masuk peringkat.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 404 INTEGRITY_REVIEW_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e168"></a>
### 168. Diskualifikasi peserta

**POST `/api/v1/admin/leaderboards/{cohortId}/participants/{userId}/disqualify`**

Mendiskualifikasi peserta dengan alasan.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| userId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/leaderboards/00000000-0000-4000-8000-000000000061/participants/00000000-0000-4000-8000-000000000001/disqualify HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [AdminDecision](data-contracts.md#admindecision). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

#### Response

Schema: [RankingBuild](data-contracts.md#rankingbuild).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "REVIEWING",
  "participantCount": 50,
  "rankedCount": 48,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

- Jalankan recalculate setelah keputusan agar peringkat ikut berubah.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 404 INTEGRITY_REVIEW_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e169"></a>
### 169. Umumkan peringkat

**POST `/api/v1/admin/leaderboards/{cohortId}/publish`**

Mengumumkan peringkat REVIEWING setelah publicationAt lewat.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/leaderboards/00000000-0000-4000-8000-000000000061/publish HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [RankingBuild](data-contracts.md#rankingbuild).

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "PUBLISHED",
  "participantCount": 50,
  "rankedCount": 48,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 409 INTEGRITY_REVIEW_PENDING.
- 409 EVENT_NOT_READY_TO_PUBLISH.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e170"></a>
### 170. Simpan pembanding peringkat

**POST `/api/v1/admin/engagement/leaderboards/{cohortId}/snapshots`**

Menyimpan peringkat hari ini (WIB) sebagai pembanding naik atau turunnya peringkat.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| cohortId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/engagement/leaderboards/00000000-0000-4000-8000-000000000061/snapshots HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [SnapshotResponse](data-contracts.md#snapshotresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000163",
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "comparisonPeriod": "2026-12-28",
  "comparisonAt": "2026-12-28T07:00:00Z",
  "entries": 50
}
```

- Satu snapshot per kelompok per hari. Pengulangan mengembalikan snapshot yang sama.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Analitik

<a id="e171"></a>
### 171. Catat kunjungan

**POST `/api/v1/visitor-events`**

Mencatat satu kejadian pengunjung untuk analitik. Bisa dipanggil sebelum login.

Akses: **Publik**. Sukses utama: **HTTP 202**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/visitor-events HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [VisitorEventRequest](data-contracts.md#visitoreventrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "clientEventId": "00000000-0000-4000-8000-000000000164",
  "visitorId": "visitor-contoh",
  "source": "instagram",
  "type": "ACCESS",
  "path": "/paket",
  "orderId": null,
  "occurredAt": "2026-12-28T07:00:00Z"
}
```

#### Response

Schema: [VisitorEventAccepted](data-contracts.md#visitoreventaccepted).

```json
{
  "id": "00000000-0000-4000-8000-000000000165",
  "replayed": false,
  "occurredAt": "2026-12-28T07:00:00Z"
}
```

- clientEventId yang sama tidak dicatat dua kali. visitorId disimpan sebagai hash.
- occurredAt boleh dari 7 hari lalu sampai 5 menit ke depan. Jika null, waktu server yang dipakai.
- orderId harus milik akun yang sedang login.
- Batasnya 120 permintaan per menit per IP dan body 16 KB.

#### Error/kondisi yang perlu ditangani

- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_EVENT_TIME.
- 400 INVALID_ORDER_REFERENCE.
- 413 PAYLOAD_TOO_LARGE.
- 429 RATE_LIMITED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e172"></a>
### 172. Ringkasan bisnis

**GET `/api/v1/admin/analytics/overview`**

Pendaftaran, order, dan pendapatan per hari atau minggu, dari from sampai sebelum to.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| from | query | Ya | string (date-time); — |
| to | query | Ya | string (date-time); — |
| granularity | query | Tidak | string; pattern=DAY\|WEEK |
| timezone | query | Tidak | string; minLength=0; maxLength=80 |

#### Contoh request

```http
GET /api/v1/admin/analytics/overview?from=2026-12-01T00:00:00Z&to=2027-01-01T00:00:00Z HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [AnalyticsOverview](data-contracts.md#analyticsoverview).

```json
{
  "generatedAt": "2026-12-28T07:00:00Z",
  "from": "2026-12-01T00:00:00Z",
  "to": "2027-01-01T00:00:00Z",
  "timezone": "Asia/Jakarta",
  "series": [
    {
      "period": "2026-12-28",
      "registrations": 12,
      "ordersCreated": 6,
      "ordersPaid": 4,
      "revenue": [
        {
          "currency": "IDR",
          "amountMinor": 156000,
          "currencyExponent": 0
        }
      ]
    }
  ],
  "funnel": {
    "registeredUsers": 12,
    "ordersCreated": 6,
    "ordersPaid": 4
  },
  "amountDistribution": [
    {
      "currency": "IDR",
      "amountMinor": 39000,
      "currencyExponent": 0,
      "paidOrders": 4
    }
  ]
}
```

- Rentang maksimal 400 hari. granularity: DAY atau WEEK. Periode tanpa data tidak dikirim.
- Order lunas dan pendapatan dihitung dari updated_at order berstatus PAID.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_PERIOD.
- 400 PERIOD_TOO_LARGE.
- 400 INVALID_TIMEZONE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e173"></a>
### 173. Ringkasan pengunjung

**GET `/api/v1/admin/visitor-analytics/summary`**

Jumlah kunjungan dan konversi, total serta per sumber.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| from | query | Ya | string (date-time); — |
| to | query | Ya | string (date-time); — |
| timezone | query | Tidak | string; minLength=0; maxLength=80 |
| source | query | Tidak | string; pattern=[A-Za-z0-9._:-]{1,80} |

#### Contoh request

```http
GET /api/v1/admin/visitor-analytics/summary?from=2026-12-01T00:00:00Z&to=2027-01-01T00:00:00Z HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [VisitorSummary](data-contracts.md#visitorsummary).

```json
{
  "generatedAt": "2026-12-28T07:00:00Z",
  "from": "2026-12-01T00:00:00Z",
  "to": "2027-01-01T00:00:00Z",
  "timezone": "Asia/Jakarta",
  "totals": {
    "accessEvents": 120,
    "uniqueVisitors": 80,
    "registrations": 12,
    "checkouts": 6,
    "paidOrders": 4,
    "examSessions": 20,
    "uniqueExamParticipants": 10
  },
  "revenue": [
    {
      "currency": "IDR",
      "amountMinor": 156000,
      "currencyExponent": 0
    }
  ],
  "sources": [
    {
      "source": "instagram",
      "accessEvents": 120,
      "uniqueVisitors": 80,
      "registrations": 12,
      "checkouts": 6,
      "paidOrders": 4,
      "examSessions": 20,
      "uniqueExamParticipants": 10
    }
  ]
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_PERIOD.
- 400 PERIOD_TOO_LARGE.
- 400 INVALID_TIMEZONE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e174"></a>
### 174. Daftar kejadian pengunjung

**GET `/api/v1/admin/visitor-analytics/events`**

Kejadian terbaru dengan filter sumber, jenis, dan pencarian.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| source | query | Tidak | string; pattern=[A-Za-z0-9._:-]{1,80} |
| type | query | Tidak | string; pattern=ACCESS\|REGISTRATION\|CHECKOUT\|EXAM_SESSION |
| from | query | Ya | string (date-time); — |
| to | query | Ya | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/visitor-analytics/events?from=2026-12-01T00:00:00Z&to=2027-01-01T00:00:00Z HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseVisitorEventItem](data-contracts.md#pageresponsevisitoreventitem).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000165",
      "visitorId": "0123456789abcdef",
      "occurredAt": "2026-12-28T07:00:00Z",
      "source": "instagram",
      "type": "ACCESS",
      "path": "/paket"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- visitorId pada respons adalah 16 karakter awal hash, bukan ID asli dari browser.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_PERIOD.
- 400 PERIOD_TOO_LARGE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e175"></a>
### 175. Analisis pengguna

**GET `/api/v1/admin/user-analysis`**

Daftar pengguna dengan ringkasan langganan, belajar, aktivitas terakhir, dan order.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=180 |
| status | query | Tidak | string; minLength=0; maxLength=32 |
| role | query | Tidak | string; pattern=CUSTOMER\|QUESTION_STAFF\|PLATFORM_ADMIN |
| subscriptionStatus | query | Tidak | string; minLength=0; maxLength=32 |
| from | query | Tidak | string (date-time); — |
| to | query | Tidak | string (date-time); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/user-analysis HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseUserAnalysisItem](data-contracts.md#pageresponseuseranalysisitem).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000001",
      "email": "siswa@example.com",
      "displayName": "Nama Siswa",
      "userType": "SISWA",
      "status": "ACTIVE",
      "roles": [
        "CUSTOMER"
      ],
      "emailVerifiedAt": null,
      "createdAt": "2026-12-01T00:00:00Z",
      "updatedAt": "2026-12-28T07:00:00Z",
      "activeSubscription": {
        "status": "ACTIVE",
        "planCode": "PREMIUM_MONTH_R1",
        "planName": "Premium 1 bulan",
        "startsAt": "2026-12-01T00:00:00Z",
        "endsAt": "2027-01-01T00:00:00Z"
      },
      "learning": {
        "totalAttempts": 10,
        "completedAttempts": 8,
        "averageScore": 75,
        "attemptsLastSevenDays": 3
      },
      "lastActivity": {
        "occurredAt": "2026-12-28T07:00:00Z",
        "type": "ATTEMPT",
        "title": "Tryout UTBK Contoh"
      },
      "orders": [
        {
          "currency": "IDR",
          "totalMinor": 39000,
          "totalOrders": 1,
          "paidOrders": 1,
          "pendingOrders": 0,
          "currencyExponent": 0
        }
      ]
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- from dan to opsional, memfilter tanggal pembuatan akun. Respons berisi data pribadi, jadi jangan disalin ke log.
- orders.totalMinor menjumlahkan semua order, termasuk yang belum lunas.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 INVALID_PERIOD.
- 400 PERIOD_TOO_LARGE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Admin platform

<a id="e176"></a>
### 176. Hapus skema penilaian

**DELETE `/api/v1/admin/scoring-policies/{id}`**

Menghapus skema penilaian yang belum pernah dipakai.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 204**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
DELETE /api/v1/admin/scoring-policies/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PolicyDeleteRequest](data-contracts.md#policydeleterequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

#### Response

HTTP 204, **body kosong**.

- reason wajib walaupun body ditandai opsional di OpenAPI.
- Periksa deletable dan usage pada daftar skema sebelum menghapus.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 VALIDATION_ERROR jika reason kosong.
- 404 SCORING_POLICY_NOT_FOUND.
- 409 SCORING_POLICY_IN_USE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e177"></a>
### 177. Ubah metadata paket

**PATCH `/api/v1/admin/blueprints/{id}/metadata`**

Mengganti nomor paket, tahun edisi, dan deskripsi tanpa mengubah komposisi soal.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/blueprints/00000000-0000-4000-8000-000000000006/metadata HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [BlueprintMetadataRequest](data-contracts.md#blueprintmetadatarequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "packageNumber": 1,
  "editionYear": 2027,
  "description": "Paket latihan UTBK edisi 2027",
  "expectedRevision": 0,
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

#### Response

Schema: [BlueprintResponse](data-contracts.md#blueprintresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000002",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "TRYOUT_UTBK_01",
  "title": "Tryout UTBK 01",
  "status": "ACTIVE",
  "activeVersionId": "00000000-0000-4000-8000-000000000003",
  "packageNumber": 1,
  "editionYear": 2027,
  "description": "Paket latihan UTBK edisi 2027",
  "revision": 0
}
```

- Ketiga field diganti sekaligus. Field yang tidak dikirim menjadi null.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 REVISION_CONFLICT.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Checkout dan pembayaran

<a id="e178"></a>
### 178. Daftar metode pembayaran

**GET `/api/v1/payment-methods`**

Mengembalikan semua metode yang dikenal backend. enabled menunjukkan apakah metode itu diizinkan konfigurasi server.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/payment-methods HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PaymentMethodsResponse](data-contracts.md#paymentmethodsresponse).

```json
{
  "selectionEnabled": true,
  "items": [
    {
      "code": "QRIS",
      "displayName": "QRIS",
      "category": "QR_CODE",
      "enabled": true,
      "paymentFlow": "CORE_API"
    }
  ]
}
```

- Jika selectionEnabled=false, siswa memilih metode di halaman Snap Midtrans dan paymentMethod pada checkout diabaikan.
- paymentFlow=CORE_API berarti instruksi bayar tampil di aplikasi. SNAP_REDIRECT berarti siswa diarahkan ke redirectUrl.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e179"></a>
### 179. Buat checkout paket

**POST `/api/v1/checkout-sessions`**

Membuat order dari harga paket di server lalu meminta transaksi ke Midtrans. Voucher opsional memotong harga dan memesan kuotanya.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/checkout-sessions HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [CheckoutRequest](data-contracts.md#checkoutrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "planId": "00000000-0000-4000-8000-000000000060",
  "paymentMethod": "QRIS",
  "voucherCode": "HEMAT10"
}
```

#### Response

Schema: [CheckoutSession](data-contracts.md#checkoutsession).

```json
{
  "id": "00000000-0000-4000-8000-000000000140",
  "status": "PENDING",
  "planId": "00000000-0000-4000-8000-000000000060",
  "planCode": "PREMIUM_MONTH_R1",
  "planName": "Premium 1 bulan",
  "planMonths": 1,
  "paymentMethod": "QRIS",
  "paymentFlow": "CORE_API",
  "amountMinor": 29000,
  "currency": "IDR",
  "provider": "MIDTRANS",
  "providerReference": "00000000-0000-4000-8000-000000000140",
  "snapToken": null,
  "redirectUrl": null,
  "expiresAt": "2026-12-29T07:00:00Z",
  "presentation": {
    "type": "QR_CODE",
    "imageUrl": "/api/v1/checkout-sessions/00000000-0000-4000-8000-000000000140/qr",
    "downloadUrl": "/api/v1/checkout-sessions/00000000-0000-4000-8000-000000000140/qr?download=true",
    "instructions": []
  },
  "createdAt": "2026-12-28T07:00:00Z",
  "voucher": {
    "code": "HEMAT10",
    "originalAmountMinor": 39000,
    "discountMinor": 10000
  }
}
```

- Untuk mencoba ulang setelah timeout atau CHECKOUT_IN_PROGRESS, kirim Idempotency-Key dan body yang sama agar order tidak ganda.
- Order dibuat dengan batas 24 jam. Setelah transaksi dibuat, expiresAt mengikuti hasil dari penyedia pembayaran.
- presentation hanya terisi pada CORE_API. snapToken dan redirectUrl hanya terisi pada SNAP_REDIRECT.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 400 PAYMENT_METHOD_REQUIRED.
- 400 INVALID_VOUCHER_CODE.
- 404 PLAN_NOT_FOUND.
- 409 IDEMPOTENCY_CONFLICT.
- 409 CHECKOUT_IN_PROGRESS.
- 409 VOUCHER_QUOTA_EXHAUSTED.
- 409 VOUCHER_ACCOUNT_LIMIT_REACHED.
- 422 PAYMENT_METHOD_NOT_AVAILABLE.
- 422 PLAN_NOT_PAYABLE.
- 422 VOUCHER_NOT_AVAILABLE.
- 422 VOUCHER_DISCOUNT_INVALID.
- 502 PAYMENT_PROVIDER_ERROR.
- 503 PAYMENT_PROVIDER_NOT_CONFIGURED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e180"></a>
### 180. Baca checkout sendiri

**GET `/api/v1/checkout-sessions/{id}`**

Membaca order milik akun beserta instruksi bayar yang tersimpan.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/checkout-sessions/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [CheckoutSession](data-contracts.md#checkoutsession).

```json
{
  "id": "00000000-0000-4000-8000-000000000140",
  "status": "PENDING",
  "planId": "00000000-0000-4000-8000-000000000060",
  "planCode": "PREMIUM_MONTH_R1",
  "planName": "Premium 1 bulan",
  "planMonths": 1,
  "paymentMethod": "QRIS",
  "paymentFlow": "CORE_API",
  "amountMinor": 29000,
  "currency": "IDR",
  "provider": "MIDTRANS",
  "providerReference": "00000000-0000-4000-8000-000000000140",
  "snapToken": null,
  "redirectUrl": null,
  "expiresAt": "2026-12-29T07:00:00Z",
  "presentation": {
    "type": "QR_CODE",
    "imageUrl": "/api/v1/checkout-sessions/00000000-0000-4000-8000-000000000140/qr",
    "downloadUrl": "/api/v1/checkout-sessions/00000000-0000-4000-8000-000000000140/qr?download=true",
    "instructions": []
  },
  "createdAt": "2026-12-28T07:00:00Z",
  "voucher": {
    "code": "HEMAT10",
    "originalAmountMinor": 39000,
    "discountMinor": 10000
  }
}
```

- Hanya membaca database, tidak menanyakan status ke Midtrans.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 ORDER_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e181"></a>
### 181. Gambar QR pembayaran

**GET `/api/v1/checkout-sessions/{id}/qr`**

Meneruskan gambar QR dari Midtrans untuk order Core API yang masih PENDING dan belum kedaluwarsa.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| download | query | Tidak | boolean; default=false |

#### Contoh request

```http
GET /api/v1/checkout-sessions/00000000-0000-4000-8000-000000000006/qr HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

```http
HTTP/1.1 200 OK
Content-Type: image/png
Cache-Control: no-store

[binary file]
```

- Tambahkan ?download=true agar browser menyimpannya sebagai payment-qr.png.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 ORDER_NOT_FOUND.
- 502 PAYMENT_PROVIDER_ERROR.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e182"></a>
### 182. Status pembayaran

**GET `/api/v1/payments/{id}`**

Membaca status order milik akun. accessGrant berisi masa akses setelah pembayaran diterima.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/payments/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PaymentStatus](data-contracts.md#paymentstatus).

```json
{
  "id": "00000000-0000-4000-8000-000000000140",
  "status": "PAID",
  "provider": "MIDTRANS",
  "providerReference": "00000000-0000-4000-8000-000000000140",
  "amountMinor": 29000,
  "currency": "IDR",
  "updatedAt": "2026-12-28T07:00:00Z",
  "accessGrant": {
    "startsAt": "2026-12-28T07:00:00Z",
    "endsAt": "2027-01-28T07:00:00Z"
  }
}
```

- id adalah ID order dari checkout.
- Status dari alur checkout: PENDING, PAID, EXPIRED, CANCELLED, atau FAILED.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 ORDER_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e183"></a>
### 183. Perbarui status pembayaran

**POST `/api/v1/payments/{id}/refresh`**

Menanyakan status terbaru ke Midtrans untuk order PENDING, lalu mengembalikan status yang tersimpan.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/payments/00000000-0000-4000-8000-000000000006/refresh HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [PaymentStatus](data-contracts.md#paymentstatus).

```json
{
  "id": "00000000-0000-4000-8000-000000000140",
  "status": "PAID",
  "provider": "MIDTRANS",
  "providerReference": "00000000-0000-4000-8000-000000000140",
  "amountMinor": 29000,
  "currency": "IDR",
  "updatedAt": "2026-12-28T07:00:00Z",
  "accessGrant": {
    "startsAt": "2026-12-28T07:00:00Z",
    "endsAt": "2027-01-28T07:00:00Z"
  }
}
```

- Dalam 5 detik setelah pengecekan terakhir, status tersimpan dikembalikan tanpa menghubungi Midtrans.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 ORDER_NOT_FOUND.
- 502 PAYMENT_PROVIDER_ERROR.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e184"></a>
### 184. Notifikasi Midtrans

**POST `/api/v1/payments/webhooks/midtrans`**

Dipanggil server Midtrans. Backend memeriksa signature, lalu mengambil status langsung dari Midtrans sebelum mengubah order.

Akses: **Publik**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
POST /api/v1/payments/webhooks/midtrans HTTP/1.1
Host: localhost:8080
Content-Type: application/json
```

Body: [MidtransNotification](data-contracts.md#midtransnotification). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "order_id": "00000000-0000-4000-8000-000000000140",
  "transaction_id": "example-transaction-001",
  "transaction_status": "settlement",
  "status_code": "200",
  "gross_amount": "29000.00",
  "signature_key": "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000",
  "fraud_status": "accept"
}
```

#### Response

Schema: [WebhookResponse](data-contracts.md#webhookresponse).

```json
{
  "accepted": true,
  "verified": true,
  "orderStatus": "PAID"
}
```

- Bukan untuk frontend. Tidak memakai session atau CSRF; keasliannya diperiksa dari signature_key.
- Signature salah atau order tidak dikenal tetap dijawab 200 dengan accepted=false dan verified=false.
- Notifikasi berulang tidak menggandakan akses. Batasnya 120 permintaan per menit per IP dan body 16 KB.

#### Error/kondisi yang perlu ditangani

- 400 pada validasi/deserialisasi.
- 413 PAYLOAD_TOO_LARGE.
- 429 RATE_LIMITED.
- 502 PAYMENT_STATUS_UNAVAILABLE.
- 502 PAYMENT_PROVIDER_ERROR.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Admin voucher

<a id="e185"></a>
### 185. Daftar voucher

**GET `/api/v1/admin/vouchers`**

Daftar voucher beserta kuota yang sedang dipesan, sudah dipakai, dan masih tersedia.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |
| includeArchived | query | Tidak | boolean; — |

#### Contoh request

```http
GET /api/v1/admin/vouchers HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseVoucherResponse](data-contracts.md#pageresponsevoucherresponse).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000141",
      "code": "HEMAT10",
      "planId": "00000000-0000-4000-8000-000000000060",
      "discountMinor": 10000,
      "startsAt": "2026-12-28T07:00:00Z",
      "endsAt": "2027-01-31T16:59:59Z",
      "totalQuota": 100,
      "perAccountLimit": 1,
      "active": true,
      "archivedAt": null,
      "reserved": 1,
      "used": 4,
      "available": 95,
      "showToStudents": true,
      "showBanner": true,
      "showPopup": true,
      "repeatAfterDays": 3
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Voucher arsip hanya tampil jika includeArchived=true.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e186"></a>
### 186. Detail voucher

**GET `/api/v1/admin/vouchers/{id}`**

Membaca satu voucher, termasuk yang sudah diarsipkan.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/vouchers/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [VoucherResponse](data-contracts.md#voucherresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000141",
  "code": "HEMAT10",
  "planId": "00000000-0000-4000-8000-000000000060",
  "discountMinor": 10000,
  "startsAt": "2026-12-28T07:00:00Z",
  "endsAt": "2027-01-31T16:59:59Z",
  "totalQuota": 100,
  "perAccountLimit": 1,
  "active": true,
  "archivedAt": null,
  "reserved": 1,
  "used": 4,
  "available": 95,
  "showToStudents": true,
  "showBanner": true,
  "showPopup": true,
  "repeatAfterDays": 3
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 VOUCHER_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e187"></a>
### 187. Buat voucher

**POST `/api/v1/admin/vouchers`**

Membuat voucher potongan nominal untuk satu versi paket. Aksi dicatat di audit.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/vouchers HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [CreateVoucherRequest](data-contracts.md#createvoucherrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "code": "HEMAT10",
  "planId": "00000000-0000-4000-8000-000000000060",
  "discountMinor": 10000,
  "startsAt": "2026-12-28T07:00:00Z",
  "endsAt": "2027-01-31T16:59:59Z",
  "totalQuota": 100,
  "perAccountLimit": 1,
  "active": true,
  "showToStudents": true,
  "showBanner": true,
  "showPopup": true,
  "repeatAfterDays": 3,
  "reason": "Promo akhir tahun yang sudah disetujui"
}
```

#### Response

Schema: [VoucherResponse](data-contracts.md#voucherresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000141",
  "code": "HEMAT10",
  "planId": "00000000-0000-4000-8000-000000000060",
  "discountMinor": 10000,
  "startsAt": "2026-12-28T07:00:00Z",
  "endsAt": "2027-01-31T16:59:59Z",
  "totalQuota": 100,
  "perAccountLimit": 1,
  "active": true,
  "archivedAt": null,
  "reserved": 0,
  "used": 0,
  "available": 100,
  "showToStudents": true,
  "showBanner": true,
  "showPopup": true,
  "repeatAfterDays": 3
}
```

- Kode disimpan huruf besar, 2-40 karakter: huruf, angka, tanda hubung, atau garis bawah.
- Potongan harus menyisakan nominal yang tetap dibayar.
- showToStudents=true memerlukan showBanner atau showPopup.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_VOUCHER_CODE.
- 409 VOUCHER_CODE_EXISTS.
- 422 INVALID_VOUCHER_PERIOD.
- 422 INVALID_VOUCHER_QUOTA.
- 422 VOUCHER_PLAN_INVALID.
- 422 VOUCHER_DISCOUNT_INVALID.
- 422 INVALID_VOUCHER_DISPLAY.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e188"></a>
### 188. Ubah voucher

**PATCH `/api/v1/admin/vouchers/{id}`**

Mengubah sebagian aturan voucher. Field yang tidak dikirim atau null tetap memakai nilai lama. Kode tidak bisa diubah.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PATCH /api/v1/admin/vouchers/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [UpdateVoucherRequest](data-contracts.md#updatevoucherrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "totalQuota": 150,
  "active": false,
  "repeatAfterDays": null,
  "reason": "Promo akhir tahun yang sudah disetujui"
}
```

#### Response

Schema: [VoucherResponse](data-contracts.md#voucherresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000141",
  "code": "HEMAT10",
  "planId": "00000000-0000-4000-8000-000000000060",
  "discountMinor": 10000,
  "startsAt": "2026-12-28T07:00:00Z",
  "endsAt": "2027-01-31T16:59:59Z",
  "totalQuota": 150,
  "perAccountLimit": 1,
  "active": false,
  "archivedAt": null,
  "reserved": 1,
  "used": 4,
  "available": 145,
  "showToStudents": true,
  "showBanner": true,
  "showPopup": true,
  "repeatAfterDays": null
}
```

- repeatAfterDays: kirim null untuk menampilkan popup sekali saja. Tidak mengirim field berarti nilai lama dipakai.
- showToStudents=true memerlukan showBanner atau showPopup.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 404 VOUCHER_NOT_FOUND.
- 409 VOUCHER_ARCHIVED.
- 422 INVALID_VOUCHER_PERIOD.
- 422 INVALID_VOUCHER_QUOTA.
- 422 VOUCHER_PLAN_INVALID.
- 422 VOUCHER_DISCOUNT_INVALID.
- 422 INVALID_VOUCHER_DISPLAY.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e189"></a>
### 189. Arsipkan voucher

**DELETE `/api/v1/admin/vouchers/{id}`**

Mengarsipkan voucher tanpa menghapus riwayat pemakaiannya.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 204**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
DELETE /api/v1/admin/vouchers/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

HTTP 204, **body kosong**.

- Pengulangan tetap menghasilkan 204.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 VOUCHER_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Asesmen awal siswa

<a id="e190"></a>
### 190. Status asesmen terakhir

**GET `/api/v1/users/current/initial-assessment`**

Membaca asesmen yang cocok dengan kategori target di profil siswa.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/initial-assessment HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [AssessmentStatus](data-contracts.md#assessmentstatus).

```json
{
  "trackId": "00000000-0000-4000-8000-000000000152",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "status": "COMPLETED",
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "completedAt": "2026-12-28T07:00:00Z",
  "result": {
    "score": 75,
    "strengths": [
      "Penalaran Umum"
    ],
    "improvements": [
      "Penalaran Matematika"
    ]
  },
  "availability": {
    "ready": true,
    "questionCount": 12,
    "durationSeconds": 900,
    "versionId": "00000000-0000-4000-8000-000000000151",
    "reasonCode": null,
    "sections": [
      {
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Umum",
        "questionCount": 12
      }
    ]
  },
  "available": [
    {
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "category": "UTBK",
      "examType": "UTBK-SNBT (7 Subtes)",
      "questionCount": 12,
      "durationSeconds": 900
    }
  ]
}
```

- status: NOT_STARTED, IN_PROGRESS, atau COMPLETED. IN_PROGRESS juga dipakai selama penilaian. result hanya terisi saat COMPLETED.
- strengths berisi subtes dengan akurasi minimal 70 persen. Sisanya masuk improvements.
- availability menunjukkan apakah asesmen bisa dimulai. reasonCode: NO_ACTIVE_VERSION, EXAM_TYPE_REQUIRED, INVALID_QUESTION_COUNT, atau INVALID_SCORING_POLICY.
- Soal dan availability.sections diurutkan per subtes.
- available berisi asesmen aktif untuk kategori target siswa, atau semua yang aktif jika target belum dipilih.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e191"></a>
### 191. Status asesmen per jenis ujian

**GET `/api/v1/users/current/initial-assessments/{examTypeId}`**

Membaca asesmen terbaru milik akun untuk satu jenis ujian.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| examTypeId | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/users/current/initial-assessments/00000000-0000-4000-8000-000000000025 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [AssessmentStatus](data-contracts.md#assessmentstatus).

```json
{
  "trackId": "00000000-0000-4000-8000-000000000152",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "status": "COMPLETED",
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "completedAt": "2026-12-28T07:00:00Z",
  "result": {
    "score": 75,
    "strengths": [
      "Penalaran Umum"
    ],
    "improvements": [
      "Penalaran Matematika"
    ]
  },
  "availability": {
    "ready": true,
    "questionCount": 12,
    "durationSeconds": 900,
    "versionId": "00000000-0000-4000-8000-000000000151",
    "reasonCode": null,
    "sections": [
      {
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Umum",
        "questionCount": 12
      }
    ]
  },
  "available": [
    {
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "category": "UTBK",
      "examType": "UTBK-SNBT (7 Subtes)",
      "questionCount": 12,
      "durationSeconds": 900
    }
  ]
}
```

- status: NOT_STARTED, IN_PROGRESS, atau COMPLETED. IN_PROGRESS juga dipakai selama penilaian. result hanya terisi saat COMPLETED.
- Jenis ujian yang belum dikerjakan menghasilkan NOT_STARTED, bukan 404.
- availability menunjukkan apakah asesmen bisa dimulai. reasonCode: NO_ACTIVE_VERSION, EXAM_TYPE_REQUIRED, INVALID_QUESTION_COUNT, atau INVALID_SCORING_POLICY.
- Soal dan availability.sections diurutkan per subtes.
- available berisi asesmen aktif untuk kategori target siswa, atau semua yang aktif jika target belum dipilih.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e192"></a>
### 192. Mulai asesmen tanpa memilih jenis ujian

**POST `/api/v1/initial-assessments/attempts`**

Memulai asesmen aktif yang cocok dengan kategori target di profil siswa.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/initial-assessments/attempts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
```

Body request: **tidak ada**.

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "ASSESSMENT",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": null
}
```

- Jika available berisi lebih dari satu jenis ujian, pakai endpoint dengan examTypeId.
- Kategori target yang belum punya asesmen aktif menghasilkan 409 ASSESSMENT_NOT_READY.
- Asesmen yang sedang berjalan selalu dilanjutkan, walau target sudah diganti.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 ASSESSMENT_EXAM_TYPE_REQUIRED.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 409 IDEMPOTENCY_CONFLICT.
- 409 ASSESSMENT_NOT_READY.
- 409 ASSESSMENT_ALREADY_COMPLETED.
- 409 ACTIVE_ATTEMPT_EXISTS.
- 409 ACTIVE_ASSESSMENT_EXISTS.
- 409 POOL_NOT_READY.
- 409 UNSUPPORTED_SCORING_POLICY.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e193"></a>
### 193. Mulai asesmen per jenis ujian

**POST `/api/v1/initial-assessments/{examTypeId}/attempts`**

Membuat sesi 12 soal tetap, atau melanjutkan sesi asesmen yang masih berjalan.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| examTypeId | path | Ya | string (uuid); — |
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/initial-assessments/00000000-0000-4000-8000-000000000025/attempts HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
```

Body request: **tidak ada**.

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "ASSESSMENT",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": null
}
```

- Setiap jenis ujian hanya bisa diselesaikan sekali. Sesi belajar lain harus diselesaikan dahulu.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 409 IDEMPOTENCY_CONFLICT.
- 409 ASSESSMENT_NOT_READY.
- 409 ASSESSMENT_ALREADY_COMPLETED.
- 409 ACTIVE_ATTEMPT_EXISTS.
- 409 ACTIVE_ASSESSMENT_EXISTS.
- 409 POOL_NOT_READY.
- 409 UNSUPPORTED_SCORING_POLICY.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e194"></a>
### 194. Sesi asesmen

**GET `/api/v1/initial-assessments/attempts/{id}`**

Membaca navigasi dan batas waktu sesi asesmen milik akun.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/initial-assessments/attempts/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "ASSESSMENT",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": null
}
```

- Isi soal dibaca lewat /api/v1/users/current/attempts/{attemptId}/questions/{position}.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 ASSESSMENT_ATTEMPT_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e195"></a>
### 195. Simpan jawaban asesmen

**PUT `/api/v1/initial-assessments/attempts/{id}/answers/{position}`**

Menyimpan satu jawaban dengan pemeriksaan revisi.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| position | path | Ya | integer (int32); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PUT /api/v1/initial-assessments/attempts/00000000-0000-4000-8000-000000000006/answers/1 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [AnswerRequest](data-contracts.md#answerrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "selectedOptionId": "00000000-0000-4000-8000-000000000012",
  "flagged": false,
  "expectedRevision": 0
}
```

#### Response

Schema: [AnswerResponse](data-contracts.md#answerresponse).

```json
{
  "position": 1,
  "selectedOptionId": "00000000-0000-4000-8000-000000000012",
  "flagged": false,
  "revision": 1,
  "receivedAt": "2026-11-19T07:01:00Z",
  "selectedOptionIds": [
    "00000000-0000-4000-8000-000000000012"
  ],
  "response": null
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_OPTION / INVALID_SELECTION / INVALID_RESPONSE / AMBIGUOUS_SELECTION.
- 404 ASSESSMENT_ATTEMPT_NOT_FOUND.
- 409 REVISION_CONFLICT.
- 409 ATTEMPT_CLOSED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e196"></a>
### 196. Selesaikan asesmen

**POST `/api/v1/initial-assessments/attempts/{id}/finalize`**

Menutup sesi dan mengirimnya ke antrean penilaian.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/initial-assessments/attempts/00000000-0000-4000-8000-000000000006/finalize HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
```

Body request: **tidak ada**.

#### Response

Schema: [SessionResponse](data-contracts.md#sessionresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "ASSESSMENT",
  "status": "FINALIZING",
  "terminalReason": "SUBMITTED",
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": null
}
```

- Tidak ada body dan tidak ada pilihan abandon.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 ASSESSMENT_ATTEMPT_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e197"></a>
### 197. Hasil asesmen

**GET `/api/v1/initial-assessments/attempts/{id}/result`**

Membaca status penilaian dan skor sesi asesmen.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/initial-assessments/attempts/00000000-0000-4000-8000-000000000006/result HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [ResultResponse](data-contracts.md#resultresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "status": "COMPLETED",
  "terminalReason": "SUBMITTED",
  "method": "BINARY",
  "policyVersion": "DEMO_BINARY:1",
  "totalScore": 33.3333,
  "details": {
    "label": "Indeks latihan PastiSiap; bukan skor resmi",
    "correct": 1,
    "wrong": 0,
    "empty": 2
  },
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "correct": 1,
      "wrong": 0,
      "empty": 2,
      "points": 1,
      "maxPoints": 3,
      "accuracy": 33.3333
    }
  ],
  "finalizedAt": "2026-11-19T07:05:00Z",
  "processing": {
    "state": "READY",
    "poll": false,
    "retryAfterSeconds": 0,
    "errorCode": null
  }
}
```

- Ulangi hanya selama processing.poll=true dan ikuti retryAfterSeconds.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 404 ASSESSMENT_ATTEMPT_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Pengelolaan asesmen awal

<a id="e198"></a>
### 198. Daftar versi asesmen

**GET `/api/v1/staff/initial-assessments`**

Semua versi asesmen beserta 12 soalnya, nomor versi terbesar dahulu.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/staff/initial-assessments HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [AssessmentVersion](data-contracts.md#assessmentversion).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000151",
    "trackId": "00000000-0000-4000-8000-000000000152",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "examTypeCode": "SNBT",
    "version": 1,
    "title": "Asesmen awal SNBT",
    "durationSeconds": 1800,
    "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
    "status": "ACTIVE",
    "revision": 1,
    "publishedAt": "2026-12-28T07:00:00Z",
    "questions": [
      {
        "questionId": "00000000-0000-4000-8000-000000000220",
        "questionVersionId": "00000000-0000-4000-8000-000000000200",
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000221",
        "questionVersionId": "00000000-0000-4000-8000-000000000201",
        "position": 2,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000222",
        "questionVersionId": "00000000-0000-4000-8000-000000000202",
        "position": 3,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000223",
        "questionVersionId": "00000000-0000-4000-8000-000000000203",
        "position": 4,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000224",
        "questionVersionId": "00000000-0000-4000-8000-000000000204",
        "position": 5,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000225",
        "questionVersionId": "00000000-0000-4000-8000-000000000205",
        "position": 6,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000226",
        "questionVersionId": "00000000-0000-4000-8000-000000000206",
        "position": 7,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000227",
        "questionVersionId": "00000000-0000-4000-8000-000000000207",
        "position": 8,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000228",
        "questionVersionId": "00000000-0000-4000-8000-000000000208",
        "position": 9,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000229",
        "questionVersionId": "00000000-0000-4000-8000-000000000209",
        "position": 10,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000230",
        "questionVersionId": "00000000-0000-4000-8000-000000000210",
        "position": 11,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000231",
        "questionVersionId": "00000000-0000-4000-8000-000000000211",
        "position": 12,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      }
    ]
  }
]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e199"></a>
### 199. Cari soal untuk asesmen

**GET `/api/v1/staff/initial-assessments/question-options`**

Mencari soal dari rilis yang sudah disetujui berdasarkan kode, teks soal, jenis ujian, atau subtes.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| search | query | Tidak | string; minLength=0; maxLength=120 |
| examTypeId | query | Tidak | string (uuid); — |
| subtestId | query | Tidak | string (uuid); — |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/staff/initial-assessments/question-options HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseAssessmentQuestionCandidate](data-contracts.md#pageresponseassessmentquestioncandidate).

```json
{
  "items": [
    {
      "questionId": "00000000-0000-4000-8000-000000000220",
      "questionVersionId": "00000000-0000-4000-8000-000000000200",
      "code": "Q-EXAMPLE",
      "stemText": "Berapa hasil 2 + 3?",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "SNBT",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtest": "Penalaran Umum",
      "difficulty": "EASY",
      "sourceYear": 2026
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

- Kirim questionVersionId dari hasil ini saat membuat asesmen.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e200"></a>
### 200. Detail versi asesmen

**GET `/api/v1/staff/initial-assessments/{id}`**

Membaca satu versi asesmen.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/initial-assessments/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [AssessmentVersion](data-contracts.md#assessmentversion).

```json
{
  "id": "00000000-0000-4000-8000-000000000151",
  "trackId": "00000000-0000-4000-8000-000000000152",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examTypeCode": "SNBT",
  "version": 1,
  "title": "Asesmen awal SNBT",
  "durationSeconds": 1800,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "status": "ACTIVE",
  "revision": 1,
  "publishedAt": "2026-12-28T07:00:00Z",
  "questions": [
    {
      "questionId": "00000000-0000-4000-8000-000000000220",
      "questionVersionId": "00000000-0000-4000-8000-000000000200",
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000221",
      "questionVersionId": "00000000-0000-4000-8000-000000000201",
      "position": 2,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000222",
      "questionVersionId": "00000000-0000-4000-8000-000000000202",
      "position": 3,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000223",
      "questionVersionId": "00000000-0000-4000-8000-000000000203",
      "position": 4,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000224",
      "questionVersionId": "00000000-0000-4000-8000-000000000204",
      "position": 5,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000225",
      "questionVersionId": "00000000-0000-4000-8000-000000000205",
      "position": 6,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000226",
      "questionVersionId": "00000000-0000-4000-8000-000000000206",
      "position": 7,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000227",
      "questionVersionId": "00000000-0000-4000-8000-000000000207",
      "position": 8,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000228",
      "questionVersionId": "00000000-0000-4000-8000-000000000208",
      "position": 9,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000229",
      "questionVersionId": "00000000-0000-4000-8000-000000000209",
      "position": 10,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000230",
      "questionVersionId": "00000000-0000-4000-8000-000000000210",
      "position": 11,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000231",
      "questionVersionId": "00000000-0000-4000-8000-000000000211",
      "position": 12,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    }
  ]
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e201"></a>
### 201. Buat draft asesmen

**POST `/api/v1/staff/initial-assessments`**

Membuat versi DRAFT dari tepat 12 soal berbeda dalam satu jenis ujian.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/initial-assessments HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [AssessmentAdminRequest](data-contracts.md#assessmentadminrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "title": "Asesmen awal SNBT",
  "durationSeconds": 1800,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "questionVersionIds": [
    "00000000-0000-4000-8000-000000000200",
    "00000000-0000-4000-8000-000000000201",
    "00000000-0000-4000-8000-000000000202",
    "00000000-0000-4000-8000-000000000203",
    "00000000-0000-4000-8000-000000000204",
    "00000000-0000-4000-8000-000000000205",
    "00000000-0000-4000-8000-000000000206",
    "00000000-0000-4000-8000-000000000207",
    "00000000-0000-4000-8000-000000000208",
    "00000000-0000-4000-8000-000000000209",
    "00000000-0000-4000-8000-000000000210",
    "00000000-0000-4000-8000-000000000211"
  ],
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

#### Response

Schema: [AssessmentVersion](data-contracts.md#assessmentversion).

```json
{
  "id": "00000000-0000-4000-8000-000000000151",
  "trackId": "00000000-0000-4000-8000-000000000152",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examTypeCode": "SNBT",
  "version": 1,
  "title": "Asesmen awal SNBT",
  "durationSeconds": 1800,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "status": "DRAFT",
  "revision": 0,
  "publishedAt": null,
  "questions": [
    {
      "questionId": "00000000-0000-4000-8000-000000000220",
      "questionVersionId": "00000000-0000-4000-8000-000000000200",
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000221",
      "questionVersionId": "00000000-0000-4000-8000-000000000201",
      "position": 2,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000222",
      "questionVersionId": "00000000-0000-4000-8000-000000000202",
      "position": 3,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000223",
      "questionVersionId": "00000000-0000-4000-8000-000000000203",
      "position": 4,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000224",
      "questionVersionId": "00000000-0000-4000-8000-000000000204",
      "position": 5,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000225",
      "questionVersionId": "00000000-0000-4000-8000-000000000205",
      "position": 6,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000226",
      "questionVersionId": "00000000-0000-4000-8000-000000000206",
      "position": 7,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000227",
      "questionVersionId": "00000000-0000-4000-8000-000000000207",
      "position": 8,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000228",
      "questionVersionId": "00000000-0000-4000-8000-000000000208",
      "position": 9,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000229",
      "questionVersionId": "00000000-0000-4000-8000-000000000209",
      "position": 10,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000230",
      "questionVersionId": "00000000-0000-4000-8000-000000000210",
      "position": 11,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000231",
      "questionVersionId": "00000000-0000-4000-8000-000000000211",
      "position": 12,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    }
  ]
}
```

- Urutan questionVersionIds menjadi urutan soal.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 ASSESSMENT_QUESTIONS_INVALID.
- 409 ASSESSMENT_SCOPE_INVALID.
- 409 ASSESSMENT_POLICY_INVALID.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e202"></a>
### 202. Terbitkan asesmen

**POST `/api/v1/staff/initial-assessments/{id}/publish`**

Mengaktifkan versi ini dan mengarsipkan versi aktif sebelumnya untuk jenis ujian yang sama.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/initial-assessments/00000000-0000-4000-8000-000000000006/publish HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [AssessmentPublishRequest](data-contracts.md#assessmentpublishrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedRevision": 0,
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

#### Response

Schema: [AssessmentVersion](data-contracts.md#assessmentversion).

```json
{
  "id": "00000000-0000-4000-8000-000000000151",
  "trackId": "00000000-0000-4000-8000-000000000152",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examTypeCode": "SNBT",
  "version": 1,
  "title": "Asesmen awal SNBT",
  "durationSeconds": 1800,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "status": "ACTIVE",
  "revision": 1,
  "publishedAt": "2026-12-28T07:00:00Z",
  "questions": [
    {
      "questionId": "00000000-0000-4000-8000-000000000220",
      "questionVersionId": "00000000-0000-4000-8000-000000000200",
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000221",
      "questionVersionId": "00000000-0000-4000-8000-000000000201",
      "position": 2,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000222",
      "questionVersionId": "00000000-0000-4000-8000-000000000202",
      "position": 3,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000223",
      "questionVersionId": "00000000-0000-4000-8000-000000000203",
      "position": 4,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000224",
      "questionVersionId": "00000000-0000-4000-8000-000000000204",
      "position": 5,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000225",
      "questionVersionId": "00000000-0000-4000-8000-000000000205",
      "position": 6,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000226",
      "questionVersionId": "00000000-0000-4000-8000-000000000206",
      "position": 7,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000227",
      "questionVersionId": "00000000-0000-4000-8000-000000000207",
      "position": 8,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000228",
      "questionVersionId": "00000000-0000-4000-8000-000000000208",
      "position": 9,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000229",
      "questionVersionId": "00000000-0000-4000-8000-000000000209",
      "position": 10,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000230",
      "questionVersionId": "00000000-0000-4000-8000-000000000210",
      "position": 11,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000231",
      "questionVersionId": "00000000-0000-4000-8000-000000000211",
      "position": 12,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    }
  ]
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 REVISION_CONFLICT.
- 409 ASSESSMENT_QUESTIONS_INVALID.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e203"></a>
### 203. Daftar versi asesmen untuk admin

**GET `/api/v1/admin/initial-assessments`**

Daftar baca saja untuk admin.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/admin/initial-assessments HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [AssessmentVersion](data-contracts.md#assessmentversion).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000151",
    "trackId": "00000000-0000-4000-8000-000000000152",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "examTypeCode": "SNBT",
    "version": 1,
    "title": "Asesmen awal SNBT",
    "durationSeconds": 1800,
    "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
    "status": "ACTIVE",
    "revision": 1,
    "publishedAt": "2026-12-28T07:00:00Z",
    "questions": [
      {
        "questionId": "00000000-0000-4000-8000-000000000220",
        "questionVersionId": "00000000-0000-4000-8000-000000000200",
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000221",
        "questionVersionId": "00000000-0000-4000-8000-000000000201",
        "position": 2,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000222",
        "questionVersionId": "00000000-0000-4000-8000-000000000202",
        "position": 3,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000223",
        "questionVersionId": "00000000-0000-4000-8000-000000000203",
        "position": 4,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000224",
        "questionVersionId": "00000000-0000-4000-8000-000000000204",
        "position": 5,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000225",
        "questionVersionId": "00000000-0000-4000-8000-000000000205",
        "position": 6,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000226",
        "questionVersionId": "00000000-0000-4000-8000-000000000206",
        "position": 7,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000227",
        "questionVersionId": "00000000-0000-4000-8000-000000000207",
        "position": 8,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000228",
        "questionVersionId": "00000000-0000-4000-8000-000000000208",
        "position": 9,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000229",
        "questionVersionId": "00000000-0000-4000-8000-000000000209",
        "position": 10,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000230",
        "questionVersionId": "00000000-0000-4000-8000-000000000210",
        "position": 11,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      },
      {
        "questionId": "00000000-0000-4000-8000-000000000231",
        "questionVersionId": "00000000-0000-4000-8000-000000000211",
        "position": 12,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "subtestName": "Penalaran Umum"
      }
    ]
  }
]
```

- Pembuatan dan penerbitan dilakukan QUESTION_STAFF.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e204"></a>
### 204. Detail asesmen untuk admin

**GET `/api/v1/admin/initial-assessments/{id}`**

Detail baca saja untuk admin.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/initial-assessments/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [AssessmentVersion](data-contracts.md#assessmentversion).

```json
{
  "id": "00000000-0000-4000-8000-000000000151",
  "trackId": "00000000-0000-4000-8000-000000000152",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examTypeCode": "SNBT",
  "version": 1,
  "title": "Asesmen awal SNBT",
  "durationSeconds": 1800,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "status": "ACTIVE",
  "revision": 1,
  "publishedAt": "2026-12-28T07:00:00Z",
  "questions": [
    {
      "questionId": "00000000-0000-4000-8000-000000000220",
      "questionVersionId": "00000000-0000-4000-8000-000000000200",
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000221",
      "questionVersionId": "00000000-0000-4000-8000-000000000201",
      "position": 2,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000222",
      "questionVersionId": "00000000-0000-4000-8000-000000000202",
      "position": 3,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000223",
      "questionVersionId": "00000000-0000-4000-8000-000000000203",
      "position": 4,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000224",
      "questionVersionId": "00000000-0000-4000-8000-000000000204",
      "position": 5,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000225",
      "questionVersionId": "00000000-0000-4000-8000-000000000205",
      "position": 6,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000226",
      "questionVersionId": "00000000-0000-4000-8000-000000000206",
      "position": 7,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000227",
      "questionVersionId": "00000000-0000-4000-8000-000000000207",
      "position": 8,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000228",
      "questionVersionId": "00000000-0000-4000-8000-000000000208",
      "position": 9,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000229",
      "questionVersionId": "00000000-0000-4000-8000-000000000209",
      "position": 10,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000230",
      "questionVersionId": "00000000-0000-4000-8000-000000000210",
      "position": 11,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000231",
      "questionVersionId": "00000000-0000-4000-8000-000000000211",
      "position": 12,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    }
  ]
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Rilis sumber soal

<a id="e205"></a>
### 205. Pratinjau isi rilis

**POST `/api/v1/staff/question-sets/{questionSetId}/releases/preview`**

Menghitung soal yang memenuhi syarat dan yang terlewat tanpa menyimpan rilis.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| questionSetId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000100/releases/preview HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [ReleaseSelectionRequest](data-contracts.md#releaseselectionrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "questionIds": [
    "00000000-0000-4000-8000-000000000007"
  ]
}
```

#### Response

Schema: [ReleasePreview](data-contracts.md#releasepreview).

```json
{
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "usageScope": "BOTH",
  "requestedCount": 1,
  "eligibleCount": 1,
  "excludedCount": 0,
  "breakdown": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum",
      "questionCount": 1
    }
  ]
}
```

- questionIds kosong berarti semua soal terbit pada sumber. Maksimal 2000 ID.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 DUPLICATE_QUESTION.
- 409 SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e206"></a>
### 206. Buat draft rilis

**POST `/api/v1/staff/question-sets/{questionSetId}/releases`**

Membekukan daftar versi soal terbit menjadi rilis DRAFT dengan nomor berikutnya.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| questionSetId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000100/releases HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [CreateReleaseRequest](data-contracts.md#createreleaserequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "questionIds": [
    "00000000-0000-4000-8000-000000000007"
  ],
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

#### Response

Schema: [ReleaseSummary](data-contracts.md#releasesummary).

```json
{
  "id": "00000000-0000-4000-8000-000000000130",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "sourceYear": 2027,
  "releaseNumber": 1,
  "status": "DRAFT",
  "usageScope": "BOTH",
  "revision": 0,
  "requestedCount": 110,
  "itemCount": 110,
  "excludedCount": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "submittedBy": null,
  "approvedBy": null,
  "rejectedBy": null,
  "supersededBy": null,
  "decisionReason": null,
  "createdAt": "2026-12-28T07:00:00Z",
  "submittedAt": null,
  "approvedAt": null,
  "rejectedAt": null,
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

- questionIds kosong berarti semua soal terbit pada sumber. Maksimal 2000 ID.
- Jika ID dipilih satu per satu, semuanya harus memenuhi syarat.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 DUPLICATE_QUESTION.
- 409 SOURCE_ARCHIVED.
- 409 RELEASE_EMPTY.
- 409 RELEASE_SELECTION_INVALID.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e207"></a>
### 207. Daftar rilis satu sumber

**GET `/api/v1/staff/question-sets/{questionSetId}/releases`**

Riwayat rilis satu sumber, nomor terbaru dahulu. Bisa difilter dengan status.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| questionSetId | path | Ya | string (uuid); — |
| status | query | Tidak | string; pattern=DRAFT\|SUBMITTED\|APPROVED\|REJECTED\|SUPERSEDED |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000100/releases HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseReleaseSummary](data-contracts.md#pageresponsereleasesummary).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000130",
      "questionSetId": "00000000-0000-4000-8000-000000000100",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "sourceCode": "CPNS_2027_PAKET_A",
      "sourceTitle": "CPNS Paket A",
      "sourceYear": 2027,
      "releaseNumber": 1,
      "status": "SUBMITTED",
      "usageScope": "BOTH",
      "revision": 1,
      "requestedCount": 110,
      "itemCount": 110,
      "excludedCount": 0,
      "createdBy": "00000000-0000-4000-8000-000000000001",
      "submittedBy": "00000000-0000-4000-8000-000000000001",
      "approvedBy": null,
      "rejectedBy": null,
      "supersededBy": null,
      "decisionReason": null,
      "createdAt": "2026-12-28T07:00:00Z",
      "submittedAt": "2026-12-28T07:00:00Z",
      "approvedAt": null,
      "rejectedAt": null,
      "updatedAt": "2026-12-28T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e208"></a>
### 208. Detail rilis

**GET `/api/v1/staff/question-sets/{questionSetId}/releases/{releaseId}`**

Membaca status dan revisi rilis. Rilis dari sumber lain menghasilkan 404.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| questionSetId | path | Ya | string (uuid); — |
| releaseId | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000100/releases/00000000-0000-4000-8000-000000000130 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [ReleaseSummary](data-contracts.md#releasesummary).

```json
{
  "id": "00000000-0000-4000-8000-000000000130",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "sourceYear": 2027,
  "releaseNumber": 1,
  "status": "SUBMITTED",
  "usageScope": "BOTH",
  "revision": 1,
  "requestedCount": 110,
  "itemCount": 110,
  "excludedCount": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "submittedBy": "00000000-0000-4000-8000-000000000001",
  "approvedBy": null,
  "rejectedBy": null,
  "supersededBy": null,
  "decisionReason": null,
  "createdAt": "2026-12-28T07:00:00Z",
  "submittedAt": "2026-12-28T07:00:00Z",
  "approvedAt": null,
  "rejectedAt": null,
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e209"></a>
### 209. Isi rilis

**GET `/api/v1/staff/question-sets/{questionSetId}/releases/{releaseId}/items`**

Daftar versi soal yang dibekukan dalam rilis.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| questionSetId | path | Ya | string (uuid); — |
| releaseId | path | Ya | string (uuid); — |
| offset | query | Tidak | integer (int32); default=0 |
| limit | query | Tidak | integer (int32); default=20 |

#### Contoh request

```http
GET /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000100/releases/00000000-0000-4000-8000-000000000130/items HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseReleaseItem](data-contracts.md#pageresponsereleaseitem).

```json
{
  "items": [
    {
      "position": 1,
      "questionId": "00000000-0000-4000-8000-000000000007",
      "questionVersionId": "00000000-0000-4000-8000-000000000008",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "topicId": null,
      "sourceItemCode": "PU-001",
      "difficulty": "EASY",
      "answerType": "SINGLE_CHOICE"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e210"></a>
### 210. Kirim rilis ke admin

**POST `/api/v1/staff/question-sets/{questionSetId}/releases/{releaseId}/submit`**

Mengirim rilis DRAFT ke antrean persetujuan admin.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| questionSetId | path | Ya | string (uuid); — |
| releaseId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/question-sets/00000000-0000-4000-8000-000000000100/releases/00000000-0000-4000-8000-000000000130/submit HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [ReleaseDecisionRequest](data-contracts.md#releasedecisionrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedRevision": 1,
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

#### Response

Schema: [ReleaseSummary](data-contracts.md#releasesummary).

```json
{
  "id": "00000000-0000-4000-8000-000000000130",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "sourceYear": 2027,
  "releaseNumber": 1,
  "status": "SUBMITTED",
  "usageScope": "BOTH",
  "revision": 1,
  "requestedCount": 110,
  "itemCount": 110,
  "excludedCount": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "submittedBy": "00000000-0000-4000-8000-000000000001",
  "approvedBy": null,
  "rejectedBy": null,
  "supersededBy": null,
  "decisionReason": null,
  "createdAt": "2026-12-28T07:00:00Z",
  "submittedAt": "2026-12-28T07:00:00Z",
  "approvedAt": null,
  "rejectedAt": null,
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

- Isi expectedRevision dengan revision terakhir yang dibaca.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 RELEASE_SOURCE_MISMATCH.
- 409 RELEASE_NOT_DRAFT.
- 409 REVISION_CONFLICT.
- 409 RELEASE_EMPTY.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e211"></a>
### 211. Antrean persetujuan rilis

**GET `/api/v1/admin/question-set-releases`**

Daftar rilis dari semua sumber. Tanpa filter status, hanya SUBMITTED yang tampil.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| status | query | Tidak | string; pattern=DRAFT\|SUBMITTED\|APPROVED\|REJECTED\|SUPERSEDED |
| offset | query | Tidak | integer (int32); minimum=0 |
| limit | query | Tidak | integer (int32); minimum=1; maximum=100 |

#### Contoh request

```http
GET /api/v1/admin/question-set-releases HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseReleaseSummary](data-contracts.md#pageresponsereleasesummary).

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000130",
      "questionSetId": "00000000-0000-4000-8000-000000000100",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "sourceCode": "CPNS_2027_PAKET_A",
      "sourceTitle": "CPNS Paket A",
      "sourceYear": 2027,
      "releaseNumber": 1,
      "status": "SUBMITTED",
      "usageScope": "BOTH",
      "revision": 1,
      "requestedCount": 110,
      "itemCount": 110,
      "excludedCount": 0,
      "createdBy": "00000000-0000-4000-8000-000000000001",
      "submittedBy": "00000000-0000-4000-8000-000000000001",
      "approvedBy": null,
      "rejectedBy": null,
      "supersededBy": null,
      "decisionReason": null,
      "createdAt": "2026-12-28T07:00:00Z",
      "submittedAt": "2026-12-28T07:00:00Z",
      "approvedAt": null,
      "rejectedAt": null,
      "updatedAt": "2026-12-28T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e212"></a>
### 212. Detail rilis untuk admin

**GET `/api/v1/admin/question-set-releases/{id}`**

Membaca satu rilis dari sumber mana pun.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/admin/question-set-releases/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [ReleaseSummary](data-contracts.md#releasesummary).

```json
{
  "id": "00000000-0000-4000-8000-000000000130",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "sourceYear": 2027,
  "releaseNumber": 1,
  "status": "SUBMITTED",
  "usageScope": "BOTH",
  "revision": 1,
  "requestedCount": 110,
  "itemCount": 110,
  "excludedCount": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "submittedBy": "00000000-0000-4000-8000-000000000001",
  "approvedBy": null,
  "rejectedBy": null,
  "supersededBy": null,
  "decisionReason": null,
  "createdAt": "2026-12-28T07:00:00Z",
  "submittedAt": "2026-12-28T07:00:00Z",
  "approvedAt": null,
  "rejectedAt": null,
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e213"></a>
### 213. Isi rilis untuk admin

**GET `/api/v1/admin/question-set-releases/{id}/items`**

Daftar metadata soal dalam rilis, tanpa isi dan kunci.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| offset | query | Tidak | integer (int32); default=0 |
| limit | query | Tidak | integer (int32); default=20 |

#### Contoh request

```http
GET /api/v1/admin/question-set-releases/00000000-0000-4000-8000-000000000006/items HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PageResponseReleaseItem](data-contracts.md#pageresponsereleaseitem).

```json
{
  "items": [
    {
      "position": 1,
      "questionId": "00000000-0000-4000-8000-000000000007",
      "questionVersionId": "00000000-0000-4000-8000-000000000008",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "topicId": null,
      "sourceItemCode": "PU-001",
      "difficulty": "EASY",
      "answerType": "SINGLE_CHOICE"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 INVALID_FILTER.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e214"></a>
### 214. Setujui rilis

**POST `/api/v1/admin/question-set-releases/{id}/approve`**

Menyetujui rilis SUBMITTED. Rilis APPROVED sebelumnya pada sumber dan usageScope yang sama menjadi SUPERSEDED.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/question-set-releases/00000000-0000-4000-8000-000000000006/approve HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [ReleaseDecisionRequest](data-contracts.md#releasedecisionrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedRevision": 1,
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

#### Response

Schema: [ReleaseSummary](data-contracts.md#releasesummary).

```json
{
  "id": "00000000-0000-4000-8000-000000000130",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "sourceYear": 2027,
  "releaseNumber": 1,
  "status": "APPROVED",
  "usageScope": "BOTH",
  "revision": 2,
  "requestedCount": 110,
  "itemCount": 110,
  "excludedCount": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "submittedBy": "00000000-0000-4000-8000-000000000001",
  "approvedBy": "00000000-0000-4000-8000-000000000001",
  "rejectedBy": null,
  "supersededBy": null,
  "decisionReason": "Isi, kunci, dan komposisi sudah diperiksa",
  "createdAt": "2026-12-28T07:00:00Z",
  "submittedAt": "2026-12-28T07:00:00Z",
  "approvedAt": "2026-12-28T07:00:00Z",
  "rejectedAt": null,
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

- Isi expectedRevision dengan revision terakhir yang dibaca.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 RELEASE_NOT_SUBMITTED.
- 409 REVISION_CONFLICT.
- 409 SOURCE_ARCHIVED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e215"></a>
### 215. Tolak rilis

**POST `/api/v1/admin/question-set-releases/{id}/reject`**

Menolak rilis SUBMITTED dengan alasan.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/admin/question-set-releases/00000000-0000-4000-8000-000000000006/reject HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [ReleaseDecisionRequest](data-contracts.md#releasedecisionrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "expectedRevision": 1,
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

#### Response

Schema: [ReleaseSummary](data-contracts.md#releasesummary).

```json
{
  "id": "00000000-0000-4000-8000-000000000130",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "sourceYear": 2027,
  "releaseNumber": 1,
  "status": "REJECTED",
  "usageScope": "BOTH",
  "revision": 2,
  "requestedCount": 110,
  "itemCount": 110,
  "excludedCount": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "submittedBy": "00000000-0000-4000-8000-000000000001",
  "approvedBy": null,
  "rejectedBy": "00000000-0000-4000-8000-000000000001",
  "supersededBy": null,
  "decisionReason": "Isi, kunci, dan komposisi sudah diperiksa",
  "createdAt": "2026-12-28T07:00:00Z",
  "submittedAt": "2026-12-28T07:00:00Z",
  "approvedAt": null,
  "rejectedAt": "2026-12-28T07:00:00Z",
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

- Isi expectedRevision dengan revision terakhir yang dibaca.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 409 RELEASE_NOT_SUBMITTED.
- 409 REVISION_CONFLICT.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e216"></a>
### 216. Terbitkan banyak soal

**POST `/api/v1/staff/questions/bulk-publish`**

Menerbitkan beberapa draft yang sudah diperiksa dalam satu transaksi. Satu item gagal membatalkan semuanya.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/questions/bulk-publish HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [BulkPublishRequest](data-contracts.md#bulkpublishrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "items": [
    {
      "questionId": "00000000-0000-4000-8000-000000000007",
      "expectedVersionId": "00000000-0000-4000-8000-000000000008",
      "expectedRevision": 2
    }
  ],
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

#### Response

Schema: [BulkPublishResponse](data-contracts.md#bulkpublishresponse).

```json
{
  "operationId": "00000000-0000-4000-8000-000000000153",
  "replayed": false,
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000007",
      "versionId": "00000000-0000-4000-8000-000000000008",
      "code": "Q-00000000-0000-4000-8000-000000000007",
      "version": 1,
      "status": "PUBLISHED",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "topicId": "00000000-0000-4000-8000-000000000005",
      "sourceYear": 2026,
      "sourceTitle": "Contoh PDF PastiSiap",
      "sourcePage": 1,
      "content": {
        "stemText": "Berapa hasil 2 + 3?",
        "options": [
          {
            "code": "A",
            "text": "4",
            "correct": false,
            "weight": 0
          },
          {
            "code": "B",
            "text": "5",
            "correct": true,
            "weight": 1
          }
        ],
        "explanation": "Dua ditambah tiga sama dengan lima.",
        "shuffleAllowed": false,
        "images": [],
        "answerType": "SINGLE_CHOICE",
        "answerPayload": null,
        "passage": null
      }
    }
  ]
}
```

- Key dan body yang sama mengembalikan operasi lama dengan replayed=true.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 400 DUPLICATE_QUESTION.
- 409 IDEMPOTENCY_CONFLICT.
- 409 REVISION_CONFLICT.
- 409 QUESTION_INCOMPLETE.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Form tryout

<a id="e217"></a>
### 217. Buat form set

**POST `/api/v1/staff/blueprints/{blueprintId}/versions/{versionId}/form-sets`**

Membuat dan langsung menerbitkan form berisi soal tetap dari rilis yang disetujui.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 201**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| blueprintId | path | Ya | string (uuid); — |
| versionId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/staff/blueprints/00000000-0000-4000-8000-000000000002/versions/00000000-0000-4000-8000-000000000003/form-sets HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [GenerateFormSetRequest](data-contracts.md#generateformsetrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "deliveryMode": "BALANCED_VARIANTS",
  "variantCount": 2,
  "generationSeed": "tantangan-2026-w53",
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

#### Response

Schema: [FormSetResponse](data-contracts.md#formsetresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000155",
  "blueprintId": "00000000-0000-4000-8000-000000000002",
  "blueprintVersionId": "00000000-0000-4000-8000-000000000003",
  "deliveryMode": "BALANCED_VARIANTS",
  "variantCount": 2,
  "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
  "generationSeed": "tantangan-2026-w53",
  "status": "PUBLISHED",
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "createdAt": "2026-12-28T07:00:00Z",
  "publishedAt": "2026-12-28T07:00:00Z",
  "forms": [
    {
      "id": "00000000-0000-4000-8000-000000000154",
      "variantNumber": 1,
      "label": "FS-00000000-V1",
      "status": "PUBLISHED",
      "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "items": [
        {
          "position": 1,
          "sectionId": "00000000-0000-4000-8000-000000000023",
          "questionId": "00000000-0000-4000-8000-000000000007",
          "questionVersionId": "00000000-0000-4000-8000-000000000008",
          "difficulty": "EASY",
          "answerType": "SINGLE_CHOICE"
        }
      ]
    },
    {
      "id": "00000000-0000-4000-8000-000000000156",
      "variantNumber": 2,
      "label": "FS-00000000-V2",
      "status": "PUBLISHED",
      "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "items": [
        {
          "position": 1,
          "sectionId": "00000000-0000-4000-8000-000000000023",
          "questionId": "00000000-0000-4000-8000-000000000157",
          "questionVersionId": "00000000-0000-4000-8000-000000000158",
          "difficulty": "EASY",
          "answerType": "SINGLE_CHOICE"
        }
      ]
    }
  ]
}
```

- FIXED_FORM harus 1 varian. BALANCED_VARIANTS 2-20 varian.
- generationSeed yang sama pada versi blueprint yang sama mengembalikan form set lama.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 INVALID_VARIANT_COUNT.
- 409 BLUEPRINT_NOT_GENERATABLE.
- 409 FORM_SET_NOT_READY.
- 409 VARIANTS_NOT_DISTINCT.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e218"></a>
### 218. Daftar form set

**GET `/api/v1/staff/blueprint-versions/{versionId}/form-sets`**

Form set milik satu versi blueprint.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| versionId | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/blueprint-versions/00000000-0000-4000-8000-000000000003/form-sets HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: array dari [FormSetResponse](data-contracts.md#formsetresponse).

```json
[
  {
    "id": "00000000-0000-4000-8000-000000000155",
    "blueprintId": "00000000-0000-4000-8000-000000000002",
    "blueprintVersionId": "00000000-0000-4000-8000-000000000003",
    "deliveryMode": "BALANCED_VARIANTS",
    "variantCount": 2,
    "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
    "generationSeed": "tantangan-2026-w53",
    "status": "PUBLISHED",
    "createdBy": "00000000-0000-4000-8000-000000000001",
    "createdAt": "2026-12-28T07:00:00Z",
    "publishedAt": "2026-12-28T07:00:00Z",
    "forms": [
      {
        "id": "00000000-0000-4000-8000-000000000154",
        "variantNumber": 1,
        "label": "FS-00000000-V1",
        "status": "PUBLISHED",
        "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "items": [
          {
            "position": 1,
            "sectionId": "00000000-0000-4000-8000-000000000023",
            "questionId": "00000000-0000-4000-8000-000000000007",
            "questionVersionId": "00000000-0000-4000-8000-000000000008",
            "difficulty": "EASY",
            "answerType": "SINGLE_CHOICE"
          }
        ]
      },
      {
        "id": "00000000-0000-4000-8000-000000000156",
        "variantNumber": 2,
        "label": "FS-00000000-V2",
        "status": "PUBLISHED",
        "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "items": [
          {
            "position": 1,
            "sectionId": "00000000-0000-4000-8000-000000000023",
            "questionId": "00000000-0000-4000-8000-000000000157",
            "questionVersionId": "00000000-0000-4000-8000-000000000158",
            "difficulty": "EASY",
            "answerType": "SINGLE_CHOICE"
          }
        ]
      }
    ]
  }
]
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e219"></a>
### 219. Detail form set

**GET `/api/v1/staff/form-sets/{id}`**

Membaca form set beserta susunan soal tiap varian.

Akses: **Session + role QUESTION_STAFF**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |

#### Contoh request

```http
GET /api/v1/staff/form-sets/00000000-0000-4000-8000-000000000006 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [FormSetResponse](data-contracts.md#formsetresponse).

```json
{
  "id": "00000000-0000-4000-8000-000000000155",
  "blueprintId": "00000000-0000-4000-8000-000000000002",
  "blueprintVersionId": "00000000-0000-4000-8000-000000000003",
  "deliveryMode": "BALANCED_VARIANTS",
  "variantCount": 2,
  "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
  "generationSeed": "tantangan-2026-w53",
  "status": "PUBLISHED",
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "createdAt": "2026-12-28T07:00:00Z",
  "publishedAt": "2026-12-28T07:00:00Z",
  "forms": [
    {
      "id": "00000000-0000-4000-8000-000000000154",
      "variantNumber": 1,
      "label": "FS-00000000-V1",
      "status": "PUBLISHED",
      "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "items": [
        {
          "position": 1,
          "sectionId": "00000000-0000-4000-8000-000000000023",
          "questionId": "00000000-0000-4000-8000-000000000007",
          "questionVersionId": "00000000-0000-4000-8000-000000000008",
          "difficulty": "EASY",
          "answerType": "SINGLE_CHOICE"
        }
      ]
    },
    {
      "id": "00000000-0000-4000-8000-000000000156",
      "variantNumber": 2,
      "label": "FS-00000000-V2",
      "status": "PUBLISHED",
      "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "items": [
        {
          "position": 1,
          "sectionId": "00000000-0000-4000-8000-000000000023",
          "questionId": "00000000-0000-4000-8000-000000000157",
          "questionVersionId": "00000000-0000-4000-8000-000000000158",
          "difficulty": "EASY",
          "answerType": "SINGLE_CHOICE"
        }
      ]
    }
  ]
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Pemantauan sesi tryout

<a id="e220"></a>
### 220. Catat pelanggaran sesi tryout

**POST `/api/v1/users/current/attempts/{id}/integrity-events`**

Mencatat siswa keluar dari tab atau layar penuh. Sesi ditutup otomatis setelah pelanggaran melewati batas server.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| id | path | Ya | string (uuid); — |
| Idempotency-Key | header | Ya | string; minLength=8; maxLength=128; pattern=^[A-Za-z0-9._:-]{8,128}$ |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
POST /api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006/integrity-events HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Idempotency-Key: example-start-001
Content-Type: application/json
```

Body: [IntegrityEventRequest](data-contracts.md#integrityeventrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "eventId": "00000000-0000-4000-8000-000000000150",
  "type": "TAB_HIDDEN",
  "occurredAt": "2026-12-28T07:00:00Z"
}
```

#### Response

Schema: [IntegrityEventResponse](data-contracts.md#integrityeventresponse).

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "violationCount": 1,
  "maximumViolations": 3,
  "autoFinalized": false
}
```

- Hanya untuk sesi TRYOUT. Batas bawaan 3; pelanggaran berikutnya menutup sesi dengan terminalReason INTEGRITY_VIOLATION.
- Kirim ulang dengan eventId, body, dan key yang sama agar tidak dihitung dua kali.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 400 IDEMPOTENCY_KEY_REQUIRED.
- 409 IDEMPOTENCY_CONFLICT.
- 409 INTEGRITY_NOT_APPLICABLE.
- 409 ATTEMPT_CLOSED.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Latihan per kategori

<a id="e221"></a>
### 221. Kategori latihan campuran

**GET `/api/v1/practice/categories`**

Kategori ujian aktif beserta batas soal per sesi, stok, daftar subtes, dan nilai latihan terakhir milik akun.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/practice/categories HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PracticeCategoriesResponse](data-contracts.md#practicecategoriesresponse).

```json
{
  "items": [
    {
      "category": "UTBK",
      "maxQuestionCount": 40,
      "secondsPerQuestion": 120,
      "questionCount": 120,
      "subtests": [
        {
          "subtestId": "00000000-0000-4000-8000-000000000004",
          "name": "Penalaran Umum",
          "examTypeId": "00000000-0000-4000-8000-000000000025",
          "examType": "SNBT",
          "questionCount": 120,
          "maxQuestionCount": 50
        }
      ],
      "latestScore": {
        "attemptId": "00000000-0000-4000-8000-000000000006",
        "score": 80,
        "completedAt": "2026-12-30T08:15:00Z"
      }
    }
  ]
}
```

- Hanya menghitung sumber yang diterbitkan admin dan subtes yang ikut latihan menurut pemetaan admin.
- maxQuestionCount adalah angka terkecil antara batas admin per jenis ujian dan stok. Nilai 0 berarti belum bisa dimulai.
- Untuk SEKOLAH, siswa memilih satu mapel. Pakai maxQuestionCount pada subtes, dan kelompokkan dengan examTypeId karena nama mapel berulang antarjenjang.
- Selain SEKOLAH, jika satu kategori punya beberapa jenis ujian, yang dipakai adalah jenis dengan stok terbanyak.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e222"></a>
### 222. Batas soal latihan per jenis ujian

**GET `/api/v1/admin/practice-limits`**

Daftar jenis ujian aktif dan batas soal per sesi latihan campuran. Tanpa pengaturan, batasnya 50.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/admin/practice-limits HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [PracticeLimitsResponse](data-contracts.md#practicelimitsresponse).

```json
{
  "items": [
    {
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "category": "UTBK",
      "examType": "SNBT",
      "maxQuestionCount": 40
    }
  ]
}
```

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e223"></a>
### 223. Ubah batas soal latihan

**PUT `/api/v1/admin/practice-limits/{examTypeId}`**

Mengatur batas 10 sampai 50 soal untuk satu jenis ujian. Aksi dicatat di audit.

Akses: **Session + role PLATFORM_ADMIN**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| examTypeId | path | Ya | string (uuid); — |
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PUT /api/v1/admin/practice-limits/00000000-0000-4000-8000-000000000025 HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [PracticeLimitRequest](data-contracts.md#practicelimitrequest). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "maxQuestionCount": 40,
  "reason": "Menyesuaikan panjang sesi latihan"
}
```

#### Response

Schema: [PracticeLimit](data-contracts.md#practicelimit).

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "category": "UTBK",
  "examType": "SNBT",
  "maxQuestionCount": 40
}
```

- Berlaku untuk latihan campuran yang baru dimulai. Latihan per topik dan per sumber soal tidak berubah.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- Gunakan UUID/position yang valid. Resource tidak tersedia/tidak dimiliki memberi 404; pemetaan error konversi parameter masih perlu diseragamkan.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 404 EXAM_TYPE_NOT_FOUND.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Checkout dan pembayaran

<a id="e224"></a>
### 224. Voucher yang ditampilkan ke siswa

**GET `/api/v1/users/current/voucher-offers`**

Voucher yang dipilih admin untuk ditampilkan dan masih bisa dipakai akun ini, dari potongan terbesar.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/voucher-offers HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [VoucherOffersResponse](data-contracts.md#voucheroffersresponse).

```json
{
  "items": [
    {
      "code": "HEMAT10",
      "discountMinor": 10000,
      "endsAt": "2027-01-31T16:59:59Z",
      "showBanner": true,
      "showPopup": true,
      "repeatAfterDays": 3,
      "plan": {
        "id": "00000000-0000-4000-8000-000000000060",
        "name": "Premium 1 bulan",
        "months": 1,
        "amountMinor": 39000,
        "currency": "IDR"
      }
    }
  ]
}
```

- items kosong untuk akun Premium, atau jika kuota maupun batas per akun sudah habis.
- repeatAfterDays=null berarti popup cukup tampil sekali.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.


## Skor coba 5 soal

<a id="e225"></a>
### 225. Baca skor coba 5 soal

**GET `/api/v1/users/current/trial-result`**

Mengembalikan skor yang tersimpan untuk akun ini.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Contoh request

```http
GET /api/v1/users/current/trial-result HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
```

Body request: **tidak ada**.

#### Response

Schema: [TrialResult](data-contracts.md#trialresult).

```json
{
  "category": "CPNS",
  "completedAt": "2026-12-30T08:15:00Z",
  "items": [
    {
      "topic": "TWK",
      "correct": true
    },
    {
      "topic": "TIU",
      "correct": false
    },
    {
      "topic": "TIU",
      "correct": true
    },
    {
      "topic": "TKP",
      "correct": false
    },
    {
      "topic": "TKP",
      "correct": true
    }
  ]
}
```

- Akun tanpa skor mendapat 204 tanpa body.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

<a id="e226"></a>
### 226. Simpan skor coba 5 soal

**PUT `/api/v1/users/current/trial-result`**

Menyimpan skor yang dikerjakan sebelum mendaftar. Satu hasil per akun.

Akses: **Session + role CUSTOMER**. Sukses utama: **HTTP 200**.

#### Parameter dan header

| Nama | Letak | Wajib | Tipe / batas |
|---|---|---|---|
| X-CSRF-TOKEN | header | Ya | string; — |

#### Contoh request

```http
PUT /api/v1/users/current/trial-result HTTP/1.1
Host: localhost:8080
Cookie: JSESSIONID=example-session
X-CSRF-TOKEN: example-csrf-token
Content-Type: application/json
```

Body: [TrialResult](data-contracts.md#trialresult). Wajib/validasi setiap key ada pada kamus DTO.

```json
{
  "category": "CPNS",
  "completedAt": "2026-12-30T08:15:00Z",
  "items": [
    {
      "topic": "TWK",
      "correct": true
    },
    {
      "topic": "TIU",
      "correct": false
    },
    {
      "topic": "TIU",
      "correct": true
    },
    {
      "topic": "TKP",
      "correct": false
    },
    {
      "topic": "TKP",
      "correct": true
    }
  ]
}
```

#### Response

Schema: [TrialResult](data-contracts.md#trialresult).

```json
{
  "category": "CPNS",
  "completedAt": "2026-12-30T08:15:00Z",
  "items": [
    {
      "topic": "TWK",
      "correct": true
    },
    {
      "topic": "TIU",
      "correct": false
    },
    {
      "topic": "TIU",
      "correct": true
    },
    {
      "topic": "TKP",
      "correct": false
    },
    {
      "topic": "TKP",
      "correct": true
    }
  ]
}
```

- Hasil pertama yang dipakai. Jika sudah ada, respons berisi hasil yang tersimpan, bukan yang baru dikirim.
- completedAt harus dalam 7 hari terakhir. items tepat 5.
- Skor dihitung di browser, jadi tidak dipakai untuk poin, peringkat, riwayat, asesmen, atau kuota.

#### Error/kondisi yang perlu ditangani

- 401 tanpa session login atau sesi dicabut; 403 bila role/CSRF menolak.
- 400 pada validasi/deserialisasi, 403 CSRF_INVALID bila token/cookie tidak cocok.
- 500 INTERNAL_ERROR untuk kegagalan tak terduga; cocokkan requestId dengan log.

## Sumber dan pemeliharaan

Dokumen dibangkitkan oleh [generate-reference.mjs](generate-reference.mjs) dari runtime snapshot serta catatan yang direview terhadap source. Contoh response sintetis tidak membuktikan endpoint sudah mempunyai data produksi. Lihat roadmap untuk fitur parsial.
