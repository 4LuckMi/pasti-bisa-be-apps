# PastiSiap Backend

Backend modular monolith berbasis Spring Boot 4.1.4 dan Java 25, mengikuti PRD PastiSiap v2.0. Kontrak API dan aturan domain yang menjadi acuan ada di [PRD PastiSiap](https://skorin-flow-lab.annualgnome.chatgpt.site/).

Indeks seluruh dokumen tersedia di [docs/README.md](docs/README.md). Dokumentasi teknis utama tersedia di
[dokumentasi backend](docs/backend/README.md): arsitektur/flowchart,
ERD dan kamus database, status fitur/roadmap, serta setiap endpoint beserta request/response dan validasinya.
Tersedia juga [versi HTML offline](docs/backend/backend-documentation.html) dengan diagram yang sudah dirender.

## Status implementasi

Backend sudah mencakup login/register, katalog, lifecycle tryout/practice, penyimpanan jawaban, scoring asinkron,
bank soal terversi, serta upload PDF teks/scan dengan review kandidat. Riset, keputusan dan urutan implementasi
tersedia di [rencana arsitektur](docs/learning/learning-architecture-plan.md). Endpoint admin dan petugas tersedia. Pembayaran Premium memakai Midtrans Snap. Lihat [alur dan konfigurasi Midtrans](docs/backend/midtrans-payment-flow.md).

| Area | Status di repo saat ini |
|---|---|
| Runtime Java 25, Spring MVC, validasi, PostgreSQL | Setup tersedia |
| Migrasi Flyway dan schema PRD | V1–V43, termasuk taxonomy produk, object storage, revision sumber soal, dan rate-limit publik berbasis PostgreSQL |
| Clean architecture | `modules/<domain>/{domain,application,adapter}` dan `shared` |
| Health | `GET /api/v1/health` dan Actuator health |
| CSRF | `GET /api/v1/csrf` mengeluarkan token session untuk mutasi |
| Identity | Register/login password dan Google OAuth2/OIDC, profil dan target siswa, session logout dan CSRF; provisioning akun internal tersedia; login/register dilindungi rate-limit bersama; reset password belum tersedia |
| Katalog, tryout, practice | Detail dan kesiapan pool, start/resume idempoten, autosave revision, deadline, finalize, hasil/review |
| Bank soal dan PDF/OCR | Upload privat, worker PDFBox/Tesseract, review kandidat, draft, publish, versi baru, arsip |
| Excel per sheet | XLSX satu sumber/jenis/tahun; mapping subtes, staging, koreksi, versi stale guard, simpan draft dan publish terpisah |
| Generate dari sumber | questionSetIds, alokasi difficulty dan repeatPolicy per section; snapshot sesi tetap immutable |
| Scoring | BINARY/OPTION_WEIGHT; indeks latihan terversi, bukan skor resmi/IRT; leaderboard kompetisi tidak diisi dari sesi acak |
| Sumber soal siswa | Katalog sumber terbit, tryout seluruh subtes dan latihan per subtes tanpa kewajiban topik; tanpa fallback dummy |
| Akun dummy internal | Setup development eksplisit membuat admin dan petugas dengan password acak, role terpisah dan verifikasi login/akses |
| API dan worker terpisah | Compose menjalankan PostgreSQL, API dan worker job persisten dengan lease/retry |
| Admin | Pengguna/peran/status, taxonomy, paket/policy/blueprint terversi, readiness/publish, dashboard, audit dan retry job |
| Keuangan | Checkout Snap, webhook dan rekonsiliasi pembayaran, aktivasi Premium, daftar/detail order dan langganan, revoke dan kasus refund PENDING_PROVIDER |

Endpoint bisnis baru sebaiknya mengikuti kontrak prefix `/api/v1` dalam bagian “API & batas transaksi” PRD. Untuk menjaga integritas, attempt, kuota WIB, finalisasi, webhook payment, dan publikasi konten harus dibuat sebagai transaksi idempoten dengan constraint database. Jangan menganggap kolom/tabel yang sudah ada sebagai implementasi aturan bisnis tersebut.

## Tool dan dependency

- JDK 25 dan Maven Wrapper (`mvnw.cmd` disertakan).
- PostgreSQL 17 untuk database lokal; Flyway mengelola skema dari `src/main/resources/db/migration`.
- Flyway memakai `spring-boot-starter-flyway` dan modul PostgreSQL `flyway-database-postgresql`, agar integrasi auto-configuration Spring Boot 4 berjalan saat aplikasi startup.
- Docker Desktop/Compose opsional, memakai `compose.yaml` dan `Dockerfile`.
- Tesseract OCR dengan model bahasa Indonesia dan Inggris dipasang pada image backend. PDFBox membaca teks/render; worker menjalankan OCR pada halaman dengan teks minim, di luar thread request.
- springdoc-openapi 3.2.x dipakai untuk Spring Boot 4.1.x; PDFBox 3.0.8 dipakai untuk ekstraksi/render PDF.
- Apache POI 6.0.0 membaca XLSX dan membuat template; workbook dibatasi sebelum dimuat, tanpa evaluasi formula/macro/link eksternal.
- Upload source dan asset mendukung dual-provider `LOCAL`/RustFS S3-compatible. Konfigurasi, policy prefix, staged cutover, dan rollback dijelaskan pada [runbook RustFS](docs/backend/rustfs-object-storage.md).
- Spring Security memakai sesi server dan proteksi CSRF. Email/password dan Google OAuth tersedia. Registrasi publik selalu membuat user type `SISWA` dengan role `CUSTOMER`; admin dapat membuat akun internal SSO atau mengganti role akun existing. Bootstrap admin pertama dijelaskan pada [panduan operasional](docs/backend/05-operations.md#bootstrap-admin-pertama).
- CORS mengizinkan origin frontend eksplisit dari `CORS_ALLOWED_ORIGINS` (dipisahkan koma) dan mendukung session cookie. Client browser wajib memakai `credentials: "include"`; wildcard origin sengaja ditolak.
- Google OAuth2/OIDC tersedia sebagai pilihan selain email/password. Untuk frontend Next.js lokal, daftarkan `http://localhost:3000/api/google/callback` sebagai Authorized redirect URI dan gunakan nilai yang sama pada `OAUTH_REDIRECT_URI`. Callback frontend meneruskan code/state dan session cookie ke backend, lalu mengarahkan user ke `/dashboard`. `OAUTH_SUCCESS_REDIRECT` backend tetap `/` karena redirect akhir ditentukan callback frontend.
- Springdoc menyediakan Swagger UI pada `/swagger-ui.html` dan OpenAPI pada `/api-docs` untuk local. Di luar local aksesnya memerlukan PLATFORM_ADMIN; deployment mematikannya secara default dan production wajib mematikannya.

## Menjalankan dengan Docker Compose (cara termudah)

1. Pasang Docker Desktop dan pastikan Docker Engine berjalan.
2. Pada setup pertama, jika `.env` belum ada, salin konfigurasi contoh (pertahankan `.env` lama jika sudah berisi kredensial):

   ```powershell
   Copy-Item .env.example .env
   ```

3. Kosongkan `SPRING_PROFILES_ACTIVE` untuk login email/password, atau gunakan `oauth` jika Google SSO sudah dikonfigurasi. Seeder soal dummy hanya ada pada test; profil `demo` tidak menambah konten contoh pada aplikasi. V19 menghapus fixture lama yang tidak direferensikan dan menyembunyikan snapshot historis yang masih harus dipertahankan. Profil `oauth` memerlukan kedua kredensial Google.

4. Jalankan PostgreSQL, API dan worker:

   ```powershell
   docker compose up --build -d
   docker compose logs -f api worker
   ```

   Compose menunggu database sehat. Flyway menerapkan migration otomatis. Worker memproses scoring, deadline serta impor PDF/XLSX. Login ulang setelah API dibangun ulang karena session masih disimpan di memori.
5. Buka `http://localhost:8080/api/v1/health`. Swagger tersedia di `http://localhost:8080/swagger-ui.html`.
6. Hentikan layanan dengan:

   ```powershell
   docker compose down
   ```

Data PostgreSQL tersimpan di named volume `postgres_data`. Secara default file yang diunggah disimpan di folder `storage`; deployment dapat mengalihkan write baru ke RustFS sambil tetap membaca file lokal lama. `docker compose down` mempertahankan data tersebut.

Nilai `.env.example` hanya untuk development lokal. Jangan gunakan password contoh atau `COOKIE_SECURE=false` pada deployment HTTPS.

### Akun dummy admin dan petugas bank soal

Setelah Docker berjalan, jalankan dari root repository:

```powershell
.\scripts\setup-demo-accounts.ps1
```

Script membangun image terbaru, menjalankan backend, lalu membuat dua akun lokal dan menguji login serta batas aksesnya:

| Email | User type | Role |
|---|---|---|
| admin.demo@pastisiap.test | INTERNAL | PLATFORM_ADMIN |
| staff.demo@pastisiap.test | INTERNAL | QUESTION_STAFF |

Password acak disimpan di `target/demo-accounts.credentials.json`. Import collection
`postman/PastiSiap-Backend.postman_collection.json` dan environment privat
`target/PastiSiap-Demo-Accounts.postman_environment.json`, lalu gunakan folder **Local demo - admin and question staff login**.
Ambil CSRF sebelum login dan ambil ulang setelah login sebelum mutasi. Cookie session Postman dipakai otomatis.
Folder `target` diabaikan Git; jangan memindahkan environment berisi password ke folder dokumentasi/public Postman.

Setup ulang memakai password yang sama tanpa mengubah hash/role/status akun. Gunakan `-SkipBuild` bila image sudah terbaru.
Jika email sudah dipakai akun lain atau izin/password dummy berubah, setup berhenti tanpa memberi hak tambahan.
Profil biasa `demo` tidak membuat akun internal; provisioning ini hanya berjalan melalui tool `demo-accounts` yang eksplisit.

Backend saat ini memiliki **48 operasi API petugas**: dashboard/taxonomy, bank soal dan versi/draft/publish/arsip,
impor PDF dan Excel beserta review kandidat, sumber soal/tahun, template, riwayat/retry, audit dan kebutuhan stok.
Gambar PNG/JPEG pada soal, opsi dan pembahasan didukung dalam XLSX/XLSM. FE memakai template resmi dan mapping otomatis; jenis multi-jawaban/benar-salah belum didukung scoring.

### Build dan unduhan dependency

Perintah untuk membangun sekaligus menjalankan adalah `docker compose up --build`, bukan `docker compose build --up`.
Build pertama mengunduh image Maven/JDK 25 untuk kompilasi, image JRE 25 untuk runtime, library dan plugin Maven,
serta Tesseract dan model OCR bahasa Indonesia/Inggris. Compose juga mengunduh PostgreSQL jika image belum ada.
Maven mengompilasi kode dan membungkusnya menjadi JAR; sesudah container mulai, Flyway menerapkan migrasi database.

Dockerfile memakai cache Maven `/root/.m2` agar perubahan source tidak memerlukan unduhan ulang semua dependency.
Penggantian builder, penghapusan cache, atau perubahan dependency dapat memicu unduhan lagi. Build pertama setelah
penambahan cache ini mengisi cache baru. Langkah `dependency:go-offline` sudah dilepas sehingga build langsung
menjalankan `package`; `-ntp` mengurangi tampilan progres unduhan, sedangkan fase build tetap dicetak.

Setelah source berubah, jalankan:

```powershell
docker compose up --build -d
docker compose logs -f api worker
```

Untuk menjalankan image yang sudah dibangun tanpa perubahan source, cukup `docker compose up -d`.
Java 25 tersedia di container sehingga Java lokal tidak perlu diganti saat menjalankan lewat Compose.

Jika startup melaporkan bean `com.fasterxml.jackson.databind.ObjectMapper` tidak ditemukan, pastikan image sudah
dibangun ulang dari source terbaru. Spring Boot 4 memakai Jackson 3 (`tools.jackson.databind.json.JsonMapper`);
controller soal menggunakan mapper tersebut dan node JSON dari paket `tools.jackson.databind`.

## Menjalankan tanpa Docker

### Prasyarat

- JDK 25 (JDK, bukan JRE).
- PostgreSQL 17 dan database/user `pastisiap`.
- Tesseract dengan paket `ind` dan `eng` diperlukan pada mesin yang menjalankan worker OCR.

Atur koneksi database pada PowerShell untuk terminal saat ini:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/pastisiap"
$env:DB_USERNAME = "pastisiap"
$env:DB_PASSWORD = "password-lokal-anda"
$env:COOKIE_SECURE = "false"
```

Isi juga `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, dan `OAUTH_REDIRECT_URI` seperti konfigurasi OAuth lokal di atas. Jalankan aplikasi dari root repository:

```powershell
java -version
.\mvnw.cmd spring-boot:run
```

Untuk memproses job tanpa Compose, jalankan proses aplikasi kedua dengan profil `worker` dan koneksi database/storage yang sama:

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=worker
```

`java -version` harus menunjukkan 25. Jika `JAVA_HOME` atau `Path` masih mengarah ke Java 18, atur keduanya ke instalasi JDK 25 lalu buka terminal baru. Migrasi Flyway berjalan otomatis saat startup.

### Masa berlaku login

Session memakai idle timeout `SESSION_TIMEOUT=30m`: 30 menit tanpa request yang memakai session tersebut.
Request aktif memperbarui waktu aktivitas session. Ini berbeda dengan masa berlaku access token Google; login aplikasi
menggunakan cookie session. Nilai `SESSION_TIMEOUT` bisa diatur di `.env` (misalnya `30m` atau `1h`), lalu
terapkan dengan `docker compose up -d`. Mengubah timeout tidak membuat session lama bertahan melewati restart.

Saat ini session ada di memori API, sehingga restart/recreate container menghapus session dan pengguna harus login lagi.
Cookie browser dan Postman juga terpisah kecuali disinkronkan. `401` berarti belum terautentikasi, sedangkan
`403 CSRF_INVALID` berarti token CSRF tidak sesuai dan belum tentu berarti logout. Request `POST /auth/logout`
menghapus session segera; jalankan folder logout paling akhir saat mencoba collection. Persistence session lintas
restart belum dikonfigurasi; dapat memakai Spring Session JDBC/Redis bila menjadi kebutuhan produk.

## Endpoint yang tersedia sekarang

| Method | Path | Kegunaan |
|---|---|---|
| `GET` | `/api/v1/health` | Status aplikasi dan waktu UTC |
| `GET` | `/api/v1/csrf` | Token CSRF untuk client sebelum mengirim mutasi berbasis session |
| `POST` | `/api/v1/auth/register` | Membuat user SISWA, login otomatis, mengembalikan user tanpa data sensitif |
| `POST` | `/api/v1/auth/login` | Login email/password, session cookie, dan ringkasan user |
| `POST` | `/api/v1/auth/logout` | Logout session (wajib CSRF token) |
| `GET` | `/api/v1/users/current` | Profil akun yang sedang login |
| `GET` | `/api/v1/users/current/profile` | Profil siswa, sekolah/kelas, target, dan skor sasaran |
| `PATCH` | `/api/v1/users/current/profile` | Memperbarui profil dan target belajar siswa |
| `GET` | `/api/v1/tryouts?category=UTBK` | Katalog tryout, jumlah soal, dan ringkasan riwayat per paket |
| `GET` | `/api/v1/practice/topics?category=UTBK` | Daftar topik latihan dan jumlah soal terbit |
| `GET` | `/api/v1/practice/topics/{id}` | Detail topik, kesiapan stok, batas/default jumlah soal dan durasi per soal |
| `GET` | `/api/v1/users/current/tryout-quota` | Kuota tryout harian berdasarkan tanggal WIB |
| `GET` | `/api/v1/users/current/attempts` | Riwayat tryout/latihan; filter `mode`, `tryoutId` atau `topicId`, serta `offset`/`limit` |
| `POST` | `/api/v1/users/current/attempts/{attemptId}/integrity-events` | Mencatat perpindahan tab/keluar fullscreen tryout secara idempoten dan dapat memfinalisasi otomatis |
| `GET` | `/api/v1/users/current/subscription` | Status dan periode langganan siswa |
| `GET` | `/api/v1/leaderboard?category=UTBK` | Peringkat cohort aktif untuk siswa yang ikut leaderboard |
| `POST` | `/api/v1/leaderboards/cohorts/{id}/registrations` | Mendaftar event leaderboard resmi dan menyimpan persetujuan ranking |
| `POST` | `/api/v1/leaderboards/cohorts/{id}/attempts` | Memulai atau melanjutkan satu attempt kompetitif dari exam form tetap |
| `GET` | `/api/v1/users/current/attempts/{attemptId}/questions/{position}` | Isi soal dalam sesi milik siswa; kunci dan pembahasan hanya setelah sesi dinilai |
| `GET` | `/api/v1/users/current/attempts/{attemptId}/questions/{position}/assets/{assetId}` | Membaca asset privat soal setelah kepemilikan sesi diverifikasi |
| `GET` | `/oauth2/authorization/google` | Memulai login/registrasi Google OAuth2/OIDC |
| `GET` | `/login/oauth2/code/google` | Callback OAuth Google (ditangani Spring Security) |
| `GET` | `/actuator/health` | Health check deployment, detail komponen disembunyikan |
| `GET` | `/swagger-ui.html` | Swagger UI |
| `GET` | `/api-docs` | Spesifikasi OpenAPI |

Endpoint akun yang sedang login memakai prefix `/api/v1/users/current`. Identitas pengguna diambil dari
session login, sehingga frontend tidak perlu mengirim user ID. Gunakan prefix ini juga untuk profil,
kuota, subscription dan attempt; import ulang collection Postman setelah pembaruan endpoint.

Contoh:

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/health
```

Register/login biasa menerima JSON; contoh register: `{"email":"siswa@example.com","displayName":"Nama Siswa","password":"PasswordAman123!"}`. Login menerima `email` dan `password`. Keduanya mengembalikan `{ "user": { "id", "email", "displayName", "userType", "roles" } }` dan membuat session cookie. Password minimal 12 karakter. Untuk aplikasi frontend, arahkan browser ke `http://localhost:3000/api/google/start`; akun baru mendapat type `SISWA` dan role `CUSTOMER`, callback kembali ke frontend, lalu user diarahkan ke `/dashboard`. Endpoint mutasi tetap mengirim CSRF header dari `GET /api/v1/csrf`; endpoint logout memerlukan token dan cookie session.

Untuk request frontend langsung ke API, gunakan `credentials: "include"` pada pengambilan CSRF, login, dan seluruh request berikutnya. Setelah login, ambil ulang `GET /api/v1/csrf` dengan session yang sama dan kirim token memakai nilai `headerName` dari response. Development menggunakan `COOKIE_SAME_SITE=lax`; deployment frontend dan backend yang benar-benar berbeda site harus memakai HTTPS, `COOKIE_SAME_SITE=none`, dan `COOKIE_SECURE=true`.

Session `TRYOUT` membawa `integrity.violationCount` dan `integrity.maximumViolations`. Frontend mengirim event `TAB_HIDDEN` atau `FULLSCREEN_EXIT` dengan UUID yang sama pada body `eventId` dan header `Idempotency-Key`. Default mengizinkan tiga pelanggaran; pelanggaran keempat memfinalisasi sesi dengan `terminalReason=INTEGRITY_VIOLATION`. Batas dapat diatur melalui `TRYOUT_MAXIMUM_INTEGRITY_VIOLATIONS`.

Leaderboard resmi menggunakan event terdaftar, satu attempt per peserta, `exam_form` dan scoring policy yang sama, serta hasil yang diembargo sampai waktu publikasi. Admin membuat event, membukanya, menutup setelah jendela attempt selesai, menghitung ranking provisional, menyelesaikan review integritas, lalu mempublikasikan ranking final. Urutan ranking memakai skor, jumlah benar, durasi efektif, dan waktu finalisasi; user yang tidak mengikuti event tidak diberi skor nol.

Dashboard siswa mengembalikan `dailyStudyGoal` dengan target default 20 menit dan `weeklyGoal` dengan target lima sesi serta breakdown Senin-Minggu dalam WIB. Attempt abandoned tetap menyumbang durasi valid, tetapi hanya sesi `SUBMITTED`/`TIMED_OUT` yang memenuhi weekly challenge. Reward target harian dan mingguan hanya diberikan kepada user FREE melalui points ledger idempoten.

### Postman

Import [`postman/PastiSiap-Backend.postman_collection.json`](postman/PastiSiap-Backend.postman_collection.json) ke Postman. Collection memuat auth, profil, katalog, lifecycle tryout/practice dan bank soal/impor. Jalankan **Get CSRF Token** sebelum register/login, lalu katalog/topik untuk mengisi ID otomatis. Google SSO tetap dimulai melalui browser; cookie session harus tersedia di cookie jar Postman. Panduan urutan uji ada di [panduan learning API](docs/learning/learning-api.md).

## Struktur kode

```text
src/main/java/com/pasti_bisa/backend/
  modules/<domain>/
    domain/       # aturan dan model domain, tanpa ketergantungan framework
    application/  # use case dan port
    adapter/in/   # controller/consumer masuk
    adapter/out/  # database, filesystem, provider eksternal
  shared/         # konfigurasi lintas modul, security, error API
src/main/resources/
  db/migration/   # migrasi skema Flyway yang immutable
```

Modul yang dituju dari PRD: `identity`, `catalog-content`, `exam`, `assessment`, `commerce`, dan `operations`. Modul saling berkomunikasi lewat use case/port, bukan mengakses repository modul lain secara langsung.

### DTO dan akses database

Alur kode siswa sekarang: **Controller → Service → Repository interface → JDBC repository**.
Controller memvalidasi request DTO dan mengembalikan response DTO. Service menjalankan aturan aplikasi dan transaksi;
repository di `adapter/out/persistence` menyimpan SQL serta mapping baris database. SQL memakai parameter bernama
seperti `:email`, `:targetId`, dan `:category`, dengan UUID dikirim sebagai UUID. Tidak ada SQL di controller.

- `identity/application/dto`: `RegisterRequest`, `LoginRequest`, `AuthResponse`, `UserProfileResponse`, serta DTO profil/target.
- `exam/application/dto/StudentLearningDtos`: query kategori, response tryout, topik, kuota, riwayat, subscription, dan leaderboard.
- `exam/application/dto/AttemptQuestionDtos`: query milik sesi, response soal/opsi, dan projection database internal.
- Response JSON mempertahankan nama field sebelumnya. DTO Java memakai camelCase; `@JsonProperty` menjaga field lama
  seperti `question_count` dan `latest_score`. Record kredensial tidak mencetak password melalui `toString()`.
- `stem` dan `content` tetap `JsonNode` untuk konten soal yang terstruktur; metadata dan envelope response bertipe eksplisit.
- Penyimpanan file memakai port `QuestionAssetStorage`; pemeriksaan path filesystem berada di adapter storage lokal.

Refactor DTO tidak mengubah skema database dan tidak memerlukan migration baru.

## Skema database dan Flyway

Flyway menerapkan migration secara berurutan saat aplikasi mulai. `V1` membuat tabel inti, `V2` melengkapi domain PRD, `V3` menambahkan OAuth, `V4` menambahkan user type, `V5` melengkapi profil/target, `V6` menambahkan lifecycle konten/sesi, `V7` menambahkan revision pencabutan sesi/draft/harga serta ledger permintaan refund, `V8` menambahkan index read siswa, dan `V9` menambahkan arsitektur sumber soal serta impor Excel. Migration lama dipertahankan; V10 menambahkan usage scope, penarikan publikasi dan revision; perubahan selanjutnya memakai V11 atau berikutnya.

Dengan Docker Compose, jalankan atau bangun ulang API agar Flyway memproses migration yang ada di image:

```powershell
docker compose up --build -d
docker compose logs -f api
```

Cari log Flyway seperti `Successfully applied ... migration` atau `Successfully validated ...`. Jika lokasi folder migration tidak ditemukan, API sekarang berhenti saat startup agar masalah konfigurasi terlihat jelas. Memulai ulang API akan memeriksa migration lagi; versi yang sudah tercatat tidak dijalankan ulang.

Untuk memeriksa status migration di PostgreSQL, jalankan:

```powershell
docker compose exec postgres psql -U pastisiap -d pastisiap -c "SELECT installed_rank, version, description, success FROM flyway_schema_history ORDER BY installed_rank;"
```

Jika `flyway_schema_history` tidak ditemukan, Flyway belum berjalan pada database tersebut. Jika riwayat menyatakan V1 sukses tetapi tabel `app_user` tidak ada, pastikan API dan perintah `psql` mengarah ke database/schema yang sama; jangan hapus volume sebelum memeriksa datanya.

## Catatan konfigurasi

### Melacak request dan error API

Setiap request mendapat `X-Request-ID` dari server. Untuk error JSON, `requestId` dalam body sama dengan header
dan log. Log mencatat method, path tanpa query string, HTTP status, durasi, serta kode error. Response 4xx dicatat
sebagai WARN dan 5xx sebagai ERROR dengan stack trace penyebabnya. Error validasi, login, akses, dan CSRF juga
memakai format error API yang sama. Log tidak mencatat body, Authorization, cookie, token CSRF, atau query OAuth.

```powershell
docker compose logs -f api
docker compose logs --since 10m api | Select-String -SimpleMatch 'REQUEST_ID_DARI_RESPONSE' -Context 0,20
```

Contoh log: `requestId=... method=PATCH path=/api/v1/users/current/profile status=500 durationMs=46 code=INTERNAL_ERROR`.
Detail internal hanya ada di log server; response tetap berisi pesan umum. Pengecekan log dan CSRF dapat dijalankan
dengan `docker compose build --build-arg MAVEN_TEST_ARGS=-Dtest=ApiRequestLoggingTests api`.

- Timestamp disimpan dalam UTC. Kuota tryout harian harus dihitung eksplisit memakai zona `Asia/Jakarta`.
- Jangan mengaktifkan `ddl-auto=update`; perubahan database dibuat lewat migrasi Flyway baru.
- File upload harus disimpan di storage privat; jangan menyimpan PDF biner dalam PostgreSQL atau memasukkan rahasia ke payload job/log.
- Gunakan `COOKIE_SECURE=true` di balik HTTPS. Isi `CORS_ALLOWED_ORIGINS` hanya dengan origin frontend tepercaya; untuk frontend cross-site gunakan juga `COOKIE_SAME_SITE=none`.
- Midtrans Snap dapat diaktifkan melalui konfigurasi environment. Lihat [konfigurasi Sandbox dan Production](docs/backend/midtrans-payment-flow.md#konfigurasi-sandbox-dan-production). SMTP, backup off-host, Caddy, frontend React, serta alert produksi memerlukan konfigurasi deployment.

## Verifikasi learning API

Tes memakai PostgreSQL terpisah di memori sementara, Java 25 dan OCR sungguhan; tidak memakai database development:

```powershell
docker compose -p pastisiap-verify -f compose.verify.yaml up --build --abort-on-container-exit --exit-code-from verify
docker compose -p pastisiap-verify -f compose.verify.yaml down
```

Tes mencakup Flyway, fixture, start bersamaan/idempoten, kuota, revision, deadline, kepemilikan, versi immutable,
scoring, lease worker, upload/publish, PDF teks/scan dan pembatasan storage. Lihat [alur dan endpoint](docs/learning/learning-api.md).

Berikutnya: manajemen paket/blueprint dan akun internal, pengujian pembayaran di Sandbox, recovery session, deployment/backup,
serta uji kualitas parser dengan PDF nyata. Rumus, tabel, gambar dan layout kompleks tetap memerlukan review petugas.


### Upload Excel dengan mapping otomatis dan gambar

Halaman FE /staff/upload memakai template resmi dari GET /api/v1/staff/workbook-templates?examTypeId=...
Petugas mengisi jenis ujian, tahun, nama sumber, tujuan dan file. Backend membuat sumber dan mapping; tidak perlu isian sheet manual.
WorkbookMetadata memakai examTypeId, templateVersionId, sourceYear, sourceTitle dan usageScope. Untuk revisi sumber lama, questionSetId opsional dengan metadata yang cocok.
Nama/urutan sheet harus sesuai versi template; versi terbit tidak berubah mengikuti taxonomy. Legacy questionSetId+sheets masih diterima.
XLSX dan XLSM didukung; macro tidak dijalankan dan formula tidak dievaluasi. Tempel PNG/JPEG pada sel soal/opsi/pembahasan di baris soal yang sama.
Gambar disimpan di storage/assets dan direferensikan oleh ID, bukan base64 di database. Pembahasan gambar siswa baru tersedia setelah scoring.
Contoh asli pengguna diuji terpisah: 160 baris, 52 penempatan gambar dan 23 file gambar unik. 94 baris memakai format kunci multi-jawaban/benar-salah yang belum didukung; 44 di antaranya juga belum mempunyai opsi terstruktur. Baris tersebut ditahan untuk review, tidak otomatis dipublish.


### Template V3

Template V3 berisi PETUNJUK, INFO_PAKET, CONTOH, BACAAN, dan sheet soal. Kolom **Cek Otomatis** menandai kesalahan sebelum file diunggah, dan server memeriksa ulang semuanya.

| Jenis ujian | Sejak | Sheet soal | Soal per sheet |
| --- | --- | --- | --- |
| CPNS SKD | V44 | TWK, TIU, TKP | 300 |
| UTBK SNBT | V46 | PU, PPU, PBM, PK, LBI, LBE, PM | 200 |
| Kedinasan SKD | V49 | TWK, TIU, TKP | 300 |
| TKA SMA mapel wajib | V49 | BAHASA_INDONESIA, MATEMATIKA, BAHASA_INGGRIS | 200 |
| TKA SMA Pilihan MIPA | V50 | MATEMATIKA_LANJUT, FISIKA, KIMIA, BIOLOGI | 200 |
| TKA SMA Pilihan IPS | V50 | EKONOMI, GEOGRAFI, SOSIOLOGI, SEJARAH, ANTROPOLOGI, PPKN | 200 |
| TKA SMP | V50 | BAHASA_INDONESIA_SMP, MATEMATIKA_SMP | 200 |
| TKA SD | V50 | BAHASA_INDONESIA_SD, MATEMATIKA_SD | 200 |

Sheet yang belum ada soalnya boleh kosong. Sheet baru harus didaftarkan di `WorkbookSheetKind`, karena bentuk sheet menentukan kolom dan aturan isinya.

1. Petugas mengunduh template, mengisi soal, lalu mengunggahnya.
2. Jika ada baris ditolak, `GET /api/v1/staff/workbook-imports/{id}/correction-file` memberi Excel dengan sel merah dan kolom **Catatan Sistem**.
3. Jika semua baris valid, `POST /api/v1/staff/workbook-imports/{id}/submit` menyimpan, menerbitkan, dan mengirim paket ke antrean admin.
4. Admin menyetujui atau menolak release.

Nomor yang sama pada paket yang sama dianggap revisi soal lama. Pilihan jawaban tidak diacak karena pembahasan menyebut hurufnya. File V2 tetap diterima selama template V2 yang dipilih.

Di SNBT dan TKA, kolom **Tipe Soal** menentukan cara menulis kunci:

| Tipe Soal | Isi kolom Pilihan | Contoh kunci |
| --- | --- | --- |
| Pilihan Ganda | A sampai E | `D` |
| Pilihan Ganda Kompleks | 4 atau 5 pilihan | `A,C` |
| Benar/Salah | 2 sampai 5 pernyataan | `Benar,Salah,Benar` |
| Isian Angka (hanya SNBT) | kosong | `37,5` |

TKA SMP dan TKA SD memakai jumlah pilihan yang berbeda (`OptionRules`):

| Tipe Soal | SMP | SD |
| --- | --- | --- |
| Pilihan Ganda | tepat 4 (A sampai D) | tepat 4 (A sampai D) |
| Pilihan Ganda Kompleks | 4 atau 5 | 3 sampai 5 |

Angka memakai koma desimal. Titik ditolak karena bisa berarti ribuan. Semua tipe dinilai benar hanya jika seluruh jawabannya tepat.

Topik dan bentuk soal TKA mengikuti kerangka asesmen Pusmendik untuk [SMA](https://pusmendik.kemendikdasmen.go.id/tka/kerangka/sma/), [SMP](https://pusmendik.kemendikdasmen.go.id/tka/kerangka/smp/), dan [SD](https://pusmendik.kemendikdasmen.go.id/tka/kerangka/sd/). Jumlah pilihan diambil dari contoh soalnya. Mapel pilihan bahasa dan SMK belum punya template. Soal kategori dengan label lain, seperti Tepat/Tidak Tepat, ditulis ulang sebagai Benar/Salah.

### Standar SNBT tujuh sheet

Pilih jenis ujian **UTBK-SNBT (7 Subtes)** pada halaman upload. Migration V12 menyediakan template terbit yang dibekukan:
PU → PPU → PBM → PK → LBI → LBE → PM. Demo NUMERIK tetap merupakan jenis ujian terpisah.
Nama subtes mengikuti [Kerangka UTBK SNPMB](https://snpmb.id/fr/). Template untuk bank soal tidak memaksakan jumlah baris per sheet.
File contoh TO9 dibagi mengikuti blok materi sumber: 1–30 PU, 31–50 PPU, 51–70 PBM, 71–90 PK, 91–120 LBI, 121–140 LBE, 141–160 PM.
Nomor global dipertahankan sebagai question_code. Kolom legacy_score opsional mempertahankan NILAI asli; bobot jawaban tunggal juga dipetakan ke weight_a..weight_e.
Pada template V1, kunci multi-jawaban/benar-salah tetap literal dan ditandai review.
File keluaran pengguna berada di outputs yang diabaikan Git. Tidak ada soal pengguna yang dimasukkan ke migration atau fixture publik.

### Kunci Excel lebih dari satu

Isi `correct_answer` dengan `B, C, D` untuk multi-jawaban; satu huruf untuk pilihan tunggal. Review menandai seluruh kunci. Siswa memakai checkbox dan `selectedOptionIds`; BINARY hanya memberi nilai benar jika pilihan tepat sama dengan seluruh kunci. Untuk Benar/Salah, pakai template V2 atau V3. Untuk impor lama gunakan **Baca ulang kunci Excel** sebelum menyimpan draft; koreksi manual dan kandidat tersimpan dilewati.

### Hapus riwayat unggahan

Buka **Riwayat Unggahan → Hapus unggahan**, isi alasan dan konfirmasi. Unggahan bisa dipulihkan lewat **Tempat sampah**. Hanya pengunggah atau admin; proses worker harus selesai. Master dan hasil siswa tetap tersimpan. Ini soft delete; purge fisik belum tersedia. Kontrak lengkap ada di [operasional backend](docs/backend/05-operations.md#tempat-sampah-unggahan-v14).

## Server deployment

- Pushes to `pipeline/dev` publish the `pipeline-dev` image channel after CI
  passes. Use this channel for the first staging deployment before merging.
- Pushes to `development` publish the `development` channel after CI passes.
  Switch staging to this channel after the pilot deployment is verified.
- Pushes to `main` publish a candidate tagged `main-<commit SHA>`. Pushing a
  release tag such as `v1.2.0` publishes that tested candidate under the
  release tag. Production deployment is manual.

Install `compose.deploy.yaml`, `scripts/pull-deploy.sh`, and
`scripts/deploy.sh` together in the deployment directory. Use a protected
`.env` with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_NETWORK`,
`API_PROXY_ALIAS`, and the applicable variables from `.env.example`.
The API and worker share a persistent volume. Back it up with PostgreSQL.
Configure NPM to forward the API hostname to `http://<API_PROXY_ALIAS>:8080`
with TLS. The server account needs Docker Compose, Docker Buildx, jq, curl,
and GHCR read access for private images.

New security settings required by the current staging image:

```dotenv
DEPLOYMENT_ENV=staging
API_DOCS_ENABLED=false
PUBLIC_RATE_LIMIT_ENABLED=true
RATE_LIMIT_SALT=<random value, minimum 32 characters>
VISITOR_ANALYTICS_SALT=<different random value, minimum 32 characters>
VISITOR_RETENTION_DAYS=395
RETENTION_DELETE_BATCH_SIZE=5000
RETENTION_INTERVAL=PT6H
```

For the first staging startup only, set `INTERNAL_ACCESS_BOOTSTRAP_ENABLED=true`
and provide the four admin/staff email/password variables from `.env.example`.
After both accounts are verified, set it back to `false`. This bootstrap is
rejected in production and removes privileged roles from other accounts.

The unit files in `deploy/systemd/` run the staging pull every minute.
After validating this command and GHCR access, install them in
`/etc/systemd/system/` and enable `pastisiap-backend-staging.timer`.
Log in to GHCR as the service account (root by default). After merging,
set `DEPLOY_CHANNEL=development` in the staging directory’s
`deploy-channel.env` to switch channels.

```bash
bash /opt/stacks/pastisiap-backend-staging/pull-deploy.sh \
  /opt/stacks/pastisiap-backend-staging pipeline-dev \
  https://staging-be.pastisiap.my.id/actuator/health
```

For production, run the same script with the production deployment
directory, release tag, and HTTPS health URL. The script resolves the tag
to a digest, checks application health, and restores the previous image
on failure. Review Flyway migration compatibility before releasing.
