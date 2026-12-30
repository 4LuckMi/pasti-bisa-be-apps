# Menjalankan, menguji dan mengoperasikan backend

[Indeks dokumentasi](README.md) · [README utama](../../README.md) · [Postman](../../postman/PastiSiap-Backend.postman_collection.json)

## Docker Compose development

Java 25 ada pada container build/runtime. Laptop dengan Java 18 tetap dapat menjalankan stack melalui Docker.
Jika menjalankan Maven langsung di laptop, gunakan JDK 25 dan PostgreSQL yang dapat diakses.

Pada setup pertama, salin `.env.example` hanya bila `.env` belum ada. Jangan menimpa file yang sudah berisi
kredensial Google. Contoh konfigurasi nonrahasia:

```dotenv
SERVER_PORT=8080
SESSION_TIMEOUT=30m
SPRING_PROFILES_ACTIVE=demo
COOKIE_SECURE=false
```

Google SSO memerlukan GOOGLE_CLIENT_ID/GOOGLE_CLIENT_SECRET pada server dan profil `oauth` atau `oauth,demo`.
Untuk aplikasi Next.js lokal, gunakan `http://localhost:3000/api/google/callback` sebagai `OAUTH_REDIRECT_URI`
dan Authorized redirect URI pada Google. Mulai login dari `/api/google/start`; route frontend meneruskan
code/state dan cookie session ke backend lalu mengarahkan user ke `/dashboard`. `OAUTH_SUCCESS_REDIRECT`
backend tetap `/` pada flow proxy ini. Jangan mengarahkannya ke endpoint JSON seperti `/api/v1/users/current`.

```powershell
docker compose up --build -d
docker compose ps
docker compose logs -f api worker
```

API: `http://localhost:8080/api/v1/health`, Swagger: `http://localhost:8080/swagger-ui.html`,
OpenAPI: `http://localhost:8080/api-docs`. Worker diperlukan untuk scoring, expiry dan impor, bukan hanya API.

Untuk image yang sama tanpa source berubah: `docker compose up -d`.
Hentikan stack dengan `docker compose down`; named volume PostgreSQL dan bind mount storage tetap ada.
Jangan menghapus volume sebagai langkah umum memperbaiki migrasi.

Build pertama mengunduh image Java/Maven/PostgreSQL, library/plugin Maven, PDFBox serta Tesseract/model bahasa.
Perubahan source berikutnya memanfaatkan cache Maven dan layer image. Rebuild API juga membuat ulang proses
dan menghilangkan session yang masih disimpan di memori; frontend/Postman harus login ulang.

## Konfigurasi penting

| Variabel/properti | Default/use saat ini |
|---|---|
| DB_URL | URL JDBC; Compose memakai host service `postgres` |
| DB_NAME / DB_USERNAME / DB_PASSWORD | Konfigurasi database lokal; jangan ekspor nilai rahasia ke dokumentasi |
| SERVER_PORT | Host port default 8080 |
| SESSION_TIMEOUT | Idle timeout 30m |
| COOKIE_SECURE | false untuk HTTP lokal; true untuk deployment HTTPS |
| DEPLOYMENT_ENV | `local`, `test`, `staging`, atau `production`; wajib eksplisit pada deployment |
| API_DOCS_ENABLED | true pada local; default false pada compose deployment dan wajib false di production |
| SPRING_PROFILES_ACTIVE | `demo`, `oauth`, kombinasi `oauth,demo`; worker diatur Compose tersendiri |
| GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET | Hanya dibaca server pada profil oauth |
| OAUTH_REDIRECT_URI | Callback Google ke backend |
| OAUTH_SUCCESS_REDIRECT | Redirect setelah session terbentuk, default `/` |
| STORAGE_ROOT | `./storage` langsung di host, `/app/storage` pada Compose |
| MAX_UPLOAD_BYTES | Batas adapter file default 26214400 byte; Compose belum meneruskan override ini secara eksplisit |
| IMPORT_MAX_PAGES | Default 100; Compose belum meneruskan override ini secara eksplisit |
| WORKER_POLL_INTERVAL | Default PT2S; Compose belum meneruskan override ini secara eksplisit |
| PUBLIC_RATE_LIMIT_ENABLED / RATE_LIMIT_SALT | Rate-limit endpoint publik berbasis PostgreSQL; staging/production wajib salt acak minimal 32 karakter |
| VISITOR_ANALYTICS_SALT | Salt hash visitor; staging/production wajib berbeda dari default dan minimal 32 karakter |
| VISITOR_RETENTION_DAYS | Retensi analytics visitor, default 395 hari |
| RETENTION_DELETE_BATCH_SIZE / RETENTION_INTERVAL | Ukuran batch cleanup dan interval worker, default 5000 / PT6H |

Multipart HTTP juga mempunyai batas file 25MB dan request 26MB pada application.properties; mengubah batas
adapter saja tidak mengubah semua batas HTTP. OCR per halaman 20 detik, loop ekstraksi tiga menit dan render
12 juta piksel diimplementasikan dalam extractor. Lease 15 menit/retry delay 10 detik ditulis pada adapter queue.
`max_attempts` default 5 berasal dari kolom job; properti worker max-attempts yang ada belum dipakai saat insert/claim.

Worker diberi heap maksimum 512MB dan limit container 768MB. Performa serta kebutuhan memory PDF nyata
perlu diukur sebelum menaikkan throughput. Satu worker memproses satu job per tick; OCR panjang dapat menunda
scoring dan pemeriksaan expiry. Pemisahan antrean/kapasitas worker termasuk roadmap.

## Flyway

| Versi | Isi |
|---|---|
| V1 | Tabel inti akun, katalog, question/version, attempt, score, commerce, file, job/audit |
| V2 | Profil/target/topik/kandidat/asset/policy/form/subscription/leaderboard/token dan guard relasi |
| V3 | OAuth account, password boleh NULL untuk SSO |
| V4 | user_type default SISWA |
| V5 | Sekolah, kelas dan skor target |
| V6 | Mode/demo blueprint, idempotency hash/reason, metadata impor, lease token dan guard snapshot/answer/source |
| V7 | Revision sesi/draft, keluarga/revisi harga immutable, ledger permintaan refund dan index audit |
| V8 | Index read dashboard/riwayat siswa, versi soal terbit terbaru, dan periode cohort |
| V9 | Kumpulan sumber/N:M, staging Excel/sheet, guard lingkup dan versi stale, sumber section immutable, view/function pool |
| V10–V38 | Publikasi, template/gambar, commerce/analytics, Midtrans, release sumber soal, form ujian, assessment, dan tipe jawaban universal |
| V39 | Voucher checkout: kuota, reservasi, dan rincian diskon order |
| V40 | Seed taxonomy produk UTBK, CPNS, Kedinasan, dan Sekolah beserta subtes minimal |
| V41–V42 | Provider object storage pada file dan revision status kumpulan sumber soal |
| V43 | Window rate-limit publik bersama pada PostgreSQL |
| V44 | Template soal V3 CPNS SKD, topik SKD, penjelasan error unggahan, dan pengiriman paket ke admin |
| V45 | Peringkat tantangan mingguan menerima semua varian dari form set cohort |
| V46 | Template soal V3 UTBK SNBT, topik SNBT, dan penilaian Benar/Salah dari answer_key |
| V47 | Publikasi sumber soal ke siswa oleh admin, terpisah dari persetujuan release |
| V48 | Jumlah soal per sesi latihan untuk tiap subtes, diatur admin |
| V49 | Template soal V3 Kedinasan SKD dan TKA SMA mapel wajib beserta topiknya; kategori Sekolah tampil sebagai TKA |
| V50 | Jenis ujian, mapel, topik, dan template soal V3 untuk TKA SMP, TKA SD, TKA SMA Pilihan MIPA, dan TKA SMA Pilihan IPS |
| V51 | Pengaturan tampilan voucher ke siswa: banner, popup, dan jeda tampil |
| V52 | Batas soal latihan campuran per jenis ujian |
| V53 | Target siswa boleh disimpan tanpa instansi |
| V54 | Membersihkan titik penomoran di awal pilihan hasil impor lama; cadangkan database sebelum menjalankannya |
| V55 | Skor coba 5 soal per akun |
| V56 | Nilai SKD: bobot kunci TWK dan TIU menjadi 5, soal TKP wajib punya skor 1 sampai 5 untuk dipakai siswa, dan aturan nilai SKD_TRYOUT; cadangkan database sebelum menjalankannya |

Migrasi berjalan otomatis saat startup aplikasi. File migration harus berada dalam JAR image terbaru.

```powershell
docker compose exec postgres psql -U pastisiap -d pastisiap -c "SELECT version,description,success FROM flyway_schema_history ORDER BY installed_rank;"
```

Sesuaikan database/user sesuai konfigurasi. Error relation tidak ada memerlukan pengecekan database/schema,
startup Flyway dan versi image; jangan menjalankan repair/baseline/reset secara membabi buta.

## Data demo dan role petugas

Profil demo memuat 4 kategori/katalog, 48 soal aritmetika generik dan PDF contoh di
`storage/demo/sample-questions.pdf`. Fixture idempoten; menonaktifkan profil tidak menghapus data yang sudah masuk.
Profil biasa tidak membuat akun internal/password default. Register publik tetap SISWA+CUSTOMER.
Untuk akun dummy development terpisah, jalankan `scripts/setup-demo-accounts.ps1` dari root repository.
Tool eksplisit ini membuat `admin.demo@pastisiap.test` (INTERNAL/PLATFORM_ADMIN) dan
`staff.demo@pastisiap.test` (INTERNAL/QUESTION_STAFF), menggunakan password acak dari
`target/demo-accounts.credentials.json`. Environment Postman privat dan hasil uji login/role
ditulis ke `target/PastiSiap-Demo-Accounts.postman_environment.json` dan `target/demo-accounts-verification.json`.
File tersebut diabaikan Git; collection publik hanya berisi placeholder password.
Setup ulang idempoten dan menolak bentrok identitas atau perubahan password/role/status; tidak mempromosikan akun existing.
Service Compose `demo-accounts` hanya aktif melalui profile `demo-tools`, tanpa port HTTP, dan berhenti setelah seed.
Tidak ada perubahan migration/schema untuk fixture akun ini. Untuk deployment sebenarnya gunakan provisioning admin terkontrol di bawah.

Untuk uji petugas lokal, operator memilih akun existing dan menjalankan provisioning yang eksplisit:

```powershell
Get-Content docs/provision-question-staff.sql | docker compose exec -T postgres psql -U pastisiap -d pastisiap -v staff_email='petugas@example.com' -f -
```

Script tidak membuat akun atau memberi PLATFORM_ADMIN. Unique role mencegah duplikasi. Jika role sudah ada,
`ON CONFLICT DO NOTHING` dapat menghasilkan nol baris juga; verifikasi user_role sebelum menyimpulkan email salah.
Login ulang setelah perubahan role; session lama dicabut oleh revision DB. Setelah admin pertama tersedia,
gunakan API admin untuk role/status/pembuatan akun internal agar alasan dan pelakunya tercatat.

### Bootstrap admin dan petugas staging

Startup staging dapat membuat tepat satu PLATFORM_ADMIN dan satu QUESTION_STAFF secara idempoten. Simpan
password hanya pada secret environment deployment, bukan source code atau dokumentasi:

```dotenv
DEPLOYMENT_ENV=staging
INTERNAL_ACCESS_BOOTSTRAP_ENABLED=true
INTERNAL_ACCESS_ADMIN_EMAIL=admin.staging@example.com
INTERNAL_ACCESS_ADMIN_PASSWORD=<password acak kuat>
INTERNAL_ACCESS_STAFF_EMAIL=staff.staging@example.com
INTERNAL_ACCESS_STAFF_PASSWORD=<password acak kuat yang berbeda>
```

Bootstrap juga mencabut role PLATFORM_ADMIN/QUESTION_STAFF dari akun lain sehingga hasil akhirnya hanya dua
akun yang ditentukan. Setelah login dan batas akses keduanya terverifikasi, ubah
`INTERNAL_ACCESS_BOOTSTRAP_ENABLED=false` lalu deploy ulang. Fitur ini hanya diizinkan pada staging/test dan
startup production akan gagal bila bootstrap masih aktif.

Sebagai fallback manual untuk akun existing ACTIVE, operator dapat menjalankan:

```powershell
Get-Content docs/provision-platform-admin.sql | docker compose exec -T postgres psql -U pastisiap -d pastisiap -v admin_email='admin@example.com' -f -
```

Ganti email contoh dengan akun yang memang ditunjuk. Pastikan hasil INSERT mengembalikan ID yang dimaksud;
tanpa baris berarti akun tidak ditemukan/nonaktif atau role sudah ada. SQL bootstrap ini tidak memberikan
QUESTION_STAFF. Login ulang, lalu gunakan folder **Platform admin - complete APIs** pada Postman.
`managedUserId` harus dipilih eksplisit; collection tidak mengisinya dengan admin yang sedang login.

`POST /api/v1/admin/users` membuat INTERNAL dengan password NULL dan role internal yang dipilih. Akun tersebut
masuk melalui Google verified email yang sama; belum ada pengiriman undangan atau pembuatan password oleh admin.
Untuk akun password existing, gunakan `PUT /admin/users/{id}/roles`. User type dan role adalah konsep terpisah.

### Menjalankan endpoint internal

Saat ini ada **48 operasi petugas** yang dijaga role QUESTION_STAFF pada `/api/v1/staff/**`:

| Controller | Operasi | Cakupan |
|---|---:|---|
| ContentController | 14 | Taxonomy read, upload/status/sumber PDF, review kandidat, save, master/detail/versi/publish/arsip |
| QuestionBankController | 11 | Dashboard, filter bank soal, versi/detail, draft/revision, history/retry/bulk save, audit, stok pool |
| StaffRevisionController | 5 | Publikasi/read revision, unpublish, republish, antrean tindakan, retry workbook |
| WorkbookImportController | 14 | Sumber jenis/tahun dan item, status, mapping/template Excel, upload/list/status, review/koreksi/save kandidat |

Kontrak request/response tiap operasi tersedia pada [referensi API](03-api-reference.md) dan collection Postman.
Admin memerlukan PLATFORM_ADMIN dan tidak otomatis memperoleh QUESTION_STAFF. Akun demo memegang tepat satu role.
Rangkaian tes mencakup upload PDF/OCR dan Excel, review/save/publish, immutability, stok/generasi dan batas akses.
Tidak semua variasi file nyata sudah tercakup; rich asset dan essay tetap pada roadmap.

1. Dari repo backend jalankan `docker compose up --build -d`; V9 berjalan otomatis saat API mulai.
2. Import ulang collection Postman, login akun berizin lalu ambil CSRF dari session/cookie yang sama.
3. Petugas: taxonomy → upload/status/candidates → koreksi → save draft → GET draft/revision → edit/publish.
4. Admin: taxonomy → scoring policy → blueprint → versi → readiness → publish. Kirim active version terakhir
   sebagai expectedActiveVersionId; publikasi pertama mengirim null. Revisi harga memakai ID plan baru.
5. Reconcile menghasilkan 503 PAYMENT_PROVIDER_NOT_CONFIGURED. Refund request 202/PENDING_PROVIDER merupakan
   kasus operasional saja; tidak memindahkan uang. Jangan menganggap response tersebut sebagai refund sukses.

Tidak perlu dependency eksternal baru untuk endpoint ini. Session tetap memori API; restart meminta login ulang.

## Pengujian

```powershell
docker compose -p pastisiap-verify -f compose.verify.yaml up --build --abort-on-container-exit --exit-code-from verify
docker compose -p pastisiap-verify -f compose.verify.yaml down
```

Suite memakai database tmpfs terpisah dan Maven/JDK 25 + OCR asli. Tidak menyentuh akun/database development.
Suite dan cakupan tes dijelaskan di roadmap; hasil pengujian sebelumnya tidak berarti semua skenario produksi lulus.
Untuk perubahan dokumentasi/annotation, verifikasi tambahan memeriksa semua operasi runtime terdokumentasi,
semua contoh terhadap key DTO, referensi schema/link dan tidak adanya endpoint lama pada kontrak baru.

Urutan Postman: CSRF → register/login → profile/katalog/topik → start → soal → answer → finalize → poll result → review.
Jalankan logout terakhir. Set key start baru untuk sesi baru; gunakan key sama untuk retry request yang sama.
SSO Google harus diselesaikan lewat browser; Postman tidak menyelesaikan consent interaktif hanya dengan Send.

## Troubleshooting

| Gejala | Pemeriksaan |
|---|---|
| 401 setelah rebuild | Session di memori hilang; login ulang dan pastikan cookie jar benar |
| CSRF_INVALID | Ambil CSRF dengan cookie session yang sama; POST login/register juga dilindungi |
| 403 staff | Pastikan role QUESTION_STAFF, bukan hanya PLATFORM_ADMIN; login ulang |
| 409 pool/quota | Periksa kode error, tanggal WIB, stok terbit dan exposure pengguna |
| 409 revision | Fetch soal/navigator lagi dan gunakan revision terakhir |
| FINALIZING berkepanjangan | Periksa worker dan job; admin dapat retry job FAILED, bukan PROCESSING atau hasil yang sudah selesai |
| Batch QUEUED | Pastikan worker hidup dan storage mount sama |
| Batch FAILED | Periksa errorCode/jobId/log worker; PDF encrypted/limit/OCR atau format/header/sheet XLSX, serta file sumber tersedia |
| 500 | Cocokkan requestId response dengan log; jangan hanya membaca ringkasan startup |
| Image registry/DNS error | Periksa koneksi/DNS/proxy Docker; ini berbeda dari compile error kode |
| Docker read-only / no space / I/O error | Periksa ruang drive host tempat VHD Docker disimpan. Bebaskan ruang, lalu restart Docker secara terkontrol; pertahankan volume dan VHD data. |

```powershell
docker compose logs --since 10m api | Select-String -SimpleMatch 'REQUEST_ID' -Context 0,20
docker compose logs --since 10m worker | Select-String -SimpleMatch 'JOB_ID' -Context 0,20
```

Tidak semua WARNING startup berarti aplikasi berhenti. Acuan proses: status container, health dan exception
yang mengikuti request/job terkait. Log normal tidak mencetak payload password, cookie atau secret OAuth.

## Sebelum deployment produksi

Rate-limit publik, validasi deployment, security headers, scan image/SBOM, dan retensi analytics visitor sudah
tersedia. Pekerjaan yang masih perlu dibuat/diverifikasi: HTTPS dan reverse proxy, origin/CORS yang sesuai
frontend, session persistence lintas instance/restart, secret manager platform, monitoring/alert,
backup/restore PostgreSQL **dan** storage, orphan cleanup file, kualitas parser PDF nyata dan scanner/CDR.
Jangan menganggap bind mount storage lokal otomatis merupakan backup off-host.

### Alamat IP pengunjung di belakang proxy

Batas login (30 per 15 menit) dan pendaftaran (100 per jam) dihitung per IP pengunjung. Backend membacanya dari
header `X-Forwarded-For` lewat `server.forward-headers-strategy=native`, yang mengambil alamat publik paling kanan.

1. Proxy terdepan harus mengirim IP asli, misalnya di Nginx:
   `proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;`
2. `BACKEND_URL` pada frontend memakai alamat internal Docker. Jika memakai URL publik, IP server ikut tercatat
   sebagai pengunjung dan semua siswa berbagi satu batas.
3. Port backend tidak dibuka langsung ke internet, karena pengirim bisa menulis header itu sendiri.

Untuk memeriksanya, coba login atau daftar dari dua jaringan berbeda, lalu jalankan:

```sql
SELECT scope, count(DISTINCT subject_hash) FROM request_rate_limit GROUP BY scope;
```

Hasil 1 untuk `auth-login-ip` atau `auth-register-ip` berarti IP asli belum sampai ke backend.

## Memperbarui dokumentasi

1. Review controller, DTO, service, migrasi dan konfigurasi yang berubah.
2. Perbarui snapshot runtime `/api-docs` setelah rebuild, tanpa menyalin secret/session atau baris pengguna.
3. Perbarui catatan dan contoh di modul `docs/backend/*-reference.mjs` yang sesuai. Field baru pada DTO lama ditambahkan di `existing-dto-reference.mjs`. Jika ada migrasi baru, export ulang metadata skema dan jelaskan tabel baru di `table-purposes.mjs`.
4. Jalankan generator reference, `node postman/update-internal.mjs`, `node postman/update-student-experience.mjs`, `node postman/update-workbook.mjs`, `node postman/update-workbook-v3.mjs`, `node postman/update-new-modules.mjs`, `node postman/update-admin-catalog.mjs`, lalu `node docs/backend/validate-docs.mjs`. Jalankan `update-admin-catalog.mjs` paling akhir karena ia menambah aturan revisi pada folder admin.
5. Review hasil Markdown, diagram dan schema; update Postman bila kontrak berubah.

Generator tidak melakukan deployment, migrasi atau mutasi data pengguna; hanya membaca snapshot JSON lokal
dan menulis dokumen turunan pada folder ini.

### Membangun ulang HTML dan SVG

Ini tooling dokumentasi opsional, bukan dependency backend. Memerlukan Node.js 22.12+ dan Chrome/Edge.
Library dipasang pada folder sementara agar tidak menambah node_modules ke repo:

```powershell
$renderRoot = Join-Path $env:TEMP 'pastisiap-doc-renderer'
npm install --prefix $renderRoot --no-save --package-lock=false --ignore-scripts --no-audit --no-fund mermaid@12.3.0 marked@18.2.1 puppeteer-core@25.18.1
node docs/backend/build-html.mjs
```

Renderer memakai profil browser headless terpisah, memvalidasi 17 diagram dengan engine Mermaid,
menyimpan SVG dan menggabungkan seluruh bab menjadi HTML offline. Library renderer tidak diperlukan
untuk membaca hasil HTML. Lokasi package/browser alternatif dapat diberikan sebagai dua argumen script.

Argumen ketiga opsional menentukan direktori kerja renderer, misalnya ketika drive C penuh:

```powershell
$renderRoot = Join-Path $PWD 'target/documentation-runtime'
$renderScratch = Join-Path $PWD 'target/documentation-scratch'
$renderBrowser = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
node docs/backend/build-html.mjs $renderRoot $renderBrowser $renderScratch
```

Pasang library pada renderRoot jika belum tersedia. target/ diabaikan Git. Jika mount disk Docker tetap
macet setelah ruang tersedia, ikuti [panduan disk WSL Microsoft](https://learn.microsoft.com/en-us/windows/wsl/disk-space).
Penghentian seluruh WSL juga memutus distribusi Linux lain yang berjalan; simpan pekerjaan dan pastikan
persetujuan pemilik proses sebelum melakukannya. Reset/format/delete volume bukan langkah diagnosis awal.


## Revisi bank soal V10

1. Login petugas, ambil CSRF. Sumber Excel baru wajib usageScope=PRACTICE/TRYOUT/BOTH.
2. Upload XLSX, poll status, lalu review kandidat menggunakan sheetId, validationStatus dan saveStatus.
3. summary kandidat mengikuti batch/sheet; total mengikuti semua filter. Save tetap atomik, tidak otomatis publish.
4. Untuk menarik soal, GET /staff/questions/{id}/publication lalu POST /unpublish dengan expectedPublishedVersionId, expectedRevision dan reason.
5. Untuk menerbitkan kembali, baca publication terbaru lalu POST /republish dengan baseline tersebut. Normal /publish tidak dapat melewati penarikan.
6. Antrean GET /staff/action-queue mendukung actionCode dan pagination. Satu impor muncul sekali menurut prioritas gagal, invalid, kemudian belum disimpan; draft terbaru muncul terpisah.
7. POST /staff/workbook-imports/{id}/retry hanya untuk kegagalan ekstraksi sementara tanpa kandidat existing. File invalid/unsupported perlu upload ulang. Jalur retry lama memakai penjagaan yang sama.

Jalankan docker compose up --build -d untuk memakai kode dan migration terbaru. V10 dijalankan Flyway otomatis; tidak perlu menghapus volume.
Field usageScope pada endpoint PDF/manual opsional demi kompatibilitas, default BOTH. Klien baru harus mengirim tujuan eksplisit.
Tujuan master/sumber tidak dapat diubah setelah dibuat; klasifikasi ulang legacy BOTH dilakukan melalui sumber/master baru, bukan SQL massal.
affectedBlueprintCount adalah jumlah paket aktif yang cocok dengan lingkup/subtes/topic/year/sumber, bukan jumlah yang pasti gagal readiness.
Pada V11 format MCQ menerima XLSX/XLSM dan gambar PNG/JPEG anchored. VBA tidak dijalankan; OLE, rich in-cell image dan essay belum didukung. File asli diteruskan tanpa mengganti ekstensi.

Postman: folder Question staff - publication and action queue menambahkan GET state, unpublish, republish, retry dan filter kandidat.
Laporan tes lokal ada di target/staff-revision-tests-final.log. Tidak ada credential baru dalam collection publik.


## Template otomatis dan gambar V11

Alur utama: pilih jenis ujian → unduh template resmi → isi teks/gambar → upload → review → save draft → publish.
GET /staff/workbook-templates?examTypeId=... mengembalikan versi dan urutan sheet. GET /staff/workbook-templates/{id}/download mengunduh XLSX.
POST /staff/workbook-imports menerima file XLSX/XLSM dan metadata {examTypeId,templateVersionId,sourceYear,sourceTitle,usageScope}.
Untuk revisi, questionSetId boleh ditambahkan bila metadata sama; jangan kirim sheets bersama templateVersionId.
Identitas sumber otomatis memakai jenis, tahun, scope dan judul yang dipangkas spasinya; judul berbeda berarti sumber berbeda.
Mapping legacy questionSetId+sheets tetap tersedia untuk file lama; nama sheet yang tidak cocok tidak ditebak oleh alur template resmi.

Tempel PNG/JPEG sebagai gambar Excel biasa pada sel question_text/question_image, option_a sampai option_e, atau explanation/explanation_image.
Anchor harus pada baris data soal yang sama, bukan header atau baris kosong. Sel bisa berisi teks sekaligus gambar atau gambar saja.
Gambar identik dalam satu sheet memakai satu file privat dan beberapa referensi posisi. Maksimum 20 gambar per soal, 500 per workbook, 4 MiB dan 16 megapiksel per gambar; expanded workbook tetap maksimum 16 MiB.
VBA dipertahankan dalam file asli tetapi tidak dijalankan. Formula menjadi error review; OLE, ActiveX, external references, in-cell rich images, SVG dan format non-PNG/JPEG ditolak.
QuestionContent.images memuat fileId,target,optionCode,position. GET /staff/assets/{fileId} dipakai petugas untuk preview privat.
Respons soal sesi memuat images dengan assetId dan URL milik sesi; stem/option.content.assetIds tetap ada untuk kompatibilitas.
Gambar pembahasan tidak dikirim dan tidak dapat diunduh siswa sebelum scoring selesai. Asset dari attempt orang lain menghasilkan 404.

Pada verifikasi awal V11, contoh XLSM pengguna terbaca read-only: 160 baris, 52 penempatan, 23 gambar unik. Saat itu 94 baris perlu review. Setelah V13, 50 kunci multi-jawaban diterima, sehingga tersisa 44 baris benar-salah dengan opsi belum terstruktur. Tidak ada OCR/tebakan opsi atau kunci otomatis.
Tes eksternal dijalankan eksplisit dengan WORKBOOK_SAMPLE; suite standar tidak memerlukan file pribadi pengguna.
FE upload/review/sesi dan allowlist proxy telah diselaraskan. Postman memakai folder Question staff - automatic template upload and images.


## Standar SNBT V12

Jenis ujian UTBK-SNBT (7 Subtes), code SNBT di kategori UTBK, memiliki template tetap dengan urutan PU, PPU, PBM, PK, LBI, LBE, PM.
Template ini disediakan migration, bukan mengikuti urutan alfabet saat GET pertama; referensi subtes dan posisi dibekukan setelah PUBLISHED.
Daftar kandidat workbook juga diurutkan mengikuti sheet_index, kemudian nomor baris, bukan UUID acak sheet.
File contoh TO9 memakai 30/20/20/20/30/20/20 soal per sheet sesuai blok sumber. SourceItemCode mempertahankan nomor global 1–160.
legacy_score adalah kolom kompatibilitas opsional yang diterima parser untuk mempertahankan nilai asli. Jangan menambah sheet panduan ke file impor.
Source, teks, opsi, kunci, pembahasan, bobot dan hash 52 penempatan gambar sudah dibandingkan melalui tes file read-only.
Pada V12 terdapat 94 baris perlu review; V13 menambahkan dukungan kunci multi-jawaban eksplisit sehingga tersisa 44 baris benar-salah yang belum memiliki opsi terstruktur.

## V13: kunci dan jawaban jamak

Kunci Excel eksplisit seperti `B, C, D` dipetakan ke `MULTIPLE_CHOICE`; satu huruf menjadi `SINGLE_CHOICE`. Tidak menyimpulkan kunci dari pembahasan. Opsi tetap 2–5 kode A–E. Format matriks benar-salah belum didukung.

`question_version.answer_type` mengikuti versi konten. `answer_selection` menyimpan himpunan UUID opsi per `attempt_item`, dengan FK ke `answer` dan `question_option`. Trigger menjaga versi snapshot, batas satu opsi untuk single, dan menutup perubahan setelah sesi berakhir. Jawaban tunggal lama dibackfill; `selected_option_id` dipertahankan untuk kompatibilitas single.

API baca soal mengirim `answerType` dan `selectedOptionIds`. Autosave multi mengirim `selectedOptionIds`, `flagged`, `expectedRevision`; jangan mengirim legacy `selectedOptionId` bersamaan. Daftar kosong menghapus pilihan. BINARY memakai kecocokan himpunan penuh, tanpa nilai parsial; pool OPTION_WEIGHT mengecualikan multi-jawaban. Kunci dan gambar pembahasan tetap tertutup sampai hasil siap.

Petugas dapat memakai `POST /api/v1/staff/workbook-imports/{id}/refresh-answer-keys` dengan alasan untuk membaca ulang kunci file asli. Teks/gambar dipertahankan; kandidat yang diedit/disimpan dilewati, tidak otomatis publish. Tombol FE: **Baca ulang kunci Excel**.

Verifikasi file TO9: 160 kandidat, **116 valid dan 44 invalid** setelah 50 kunci multi dipulihkan. Kandidat PU pertama memiliki kunci B, C, D. 44 lainnya memerlukan dukungan matriks benar-salah/opsi terstruktur. Pengujian backend 56 lulus; frontend typecheck dan 81 tes lulus.

## Tempat sampah unggahan V14

Halaman **Riwayat Unggahan** menyediakan **Hapus unggahan**, **Tempat sampah**, dan **Pulihkan unggahan**. Nama file, sumber, tanggal WIB dan nama pengunggah berasal dari backend. FE memakai `GET /api/v1/staff/upload-history` dengan filter `format=PDF|EXCEL`, `status`, `trashed`, `offset`, `limit`; endpoint riwayat legacy tetap tersedia dan mengecualikan tempat sampah.

Mutasi PDF: `POST /api/v1/staff/imports/{id}/trash` atau `/restore`. Excel: `POST /api/v1/staff/workbook-imports/{id}/trash` atau `/restore`. Body `{expectedRevision,reason}` wajib, bersama session dan CSRF. Response `UploadHistoryItem` memuat revision/permissions terbaru. Petugas hanya unggahan sendiri; PLATFORM_ADMIN dapat mengubah semua melalui endpoint ini tanpa mendapat akses umum ke kunci/file staff.

Batch harus READY/NEEDS_INPUT/FAILED dan job SUCCEEDED/FAILED. QUEUED/PROCESSING/RETRY_WAIT, lease atau transaksi bersamaan ditolak 409 IMPORT_BUSY. Revision stale ditolak IMPORT_STALE. Pengulangan dengan revision lama juga ditolak. Pembacaan dan mutasi kandidat/file sumber batch terbuang menghasilkan 410 IMPORT_TRASHED, termasuk retry job lewat admin. Restore ditolak ACTIVE_UPLOAD_EXISTS bila file identik sudah diunggah ulang dalam lingkup yang sama.

`import_batch` menambah deleted_at, deleted_by, delete_reason dan revision. Trigger menambah revision pada perubahan batch; koreksi dan simpan kandidat juga memperbarui batch. Mutasi mengunci batch/job tanpa menunggu serta mencatat actor, alasan, waktu dan requestId dalam audit. Soft delete tidak mengubah status ekstraksi. Batch terbuang dikeluarkan dari daftar aktif, statistik impor dan antrean tindakan; master draft yang telah dibuat tetap dapat masuk antrean review master.

Master soal, seluruh versi, koleksi sumber, relasi provenance, gambar terpakai, blueprint, snapshot sesi, jawaban dan hasil tidak dihapus. Preview gambar staging terbuang ditutup kecuali file tersebut masih digunakan master. Upload ulang tidak memakai batch yang berada di tempat sampah.

**Batas implementasi:** belum ada purge fisik, penghapusan master, penjadwalan retensi, atau kedaluwarsa restore. Data masih tersimpan di database/storage sampai fitur purge berbasis pemeriksaan referensi dibuat. Usulan retensi 30 hari belum diaktifkan. Tidak ada pembersihan massal unggahan pengguna.
