# PastiSiap Backend

Modular monolith Spring Boot 4 / Java 25 dengan PostgreSQL 17, Flyway, dan session cookie + CSRF.
Satu image menjalankan proses API dan worker (profil `worker`).
Dokumentasi: `docs/README.md`. Batas modul: `docs/backend/01-architecture.md`.

## Struktur kode

`src/main/java/com/pasti_bisa/backend/modules/<modul>/`

- `domain`: aturan bisnis. Tidak boleh memakai HTTP, JDBC, atau adapter.
- `application`: service, transaksi, interface repository (port), DTO di `dto/`.
- `adapter/in/web`, `adapter/in/worker`: controller dan scheduler. Tipis, tanpa logika bisnis atau SQL.
- `adapter/out/*`: implementasi port (JDBC, storage, Midtrans, PDF, Excel).

Antar modul, hanya `application` atau `domain` modul lain yang boleh di-import, tidak pernah `adapter`-nya.
Contoh acuan untuk kode baru: fitur voucher di modul `commerce`.

## Aturan wajib

- Migrasi Flyway yang sudah ada tidak boleh diubah, dihapus, atau dinomori ulang. Perubahan skema selalu file `V<n+1>__*.sql` baru.
- SQL memakai named parameter. Yang boleh digabung sebagai string hanya konstanta atau nilai dari allowlist di kode.
- Error bisnis memakai `BusinessException(status, KODE, pesan)`.
- Mutasi admin memanggil `requireAdmin` dan mencatat audit dalam transaksi yang sama.
- Jangan menulis secret, data pengguna, atau payload pembayaran ke log, dokumentasi, maupun fixture.
- Jangan menampilkan isi `.env`. Untuk memeriksanya, tampilkan nama key saja.
- Variabel environment baru ditambahkan ke `.env.example`, `application.properties`, dan `compose*.yaml` yang memakainya.
- File sementara masuk ke `tmp/` atau `target/` (diabaikan Git).
- File generated di `docs/backend/` diubah lewat generatornya (lihat `docs/backend/05-operations.md`).

## Verifikasi

JDK lokal bisa lebih lama dari Java 25, jadi test dijalankan lewat Docker. Langkahnya ada di skill `verify-backend`.
Jangan pernah mengarahkan test ke database `compose.yaml`.

## Agent dan skill

- Skill `backend-feature`: menambah atau mengubah endpoint, service, atau migrasi.
- Skill `verify-backend`: compile dan test.
- Skill `repo-hygiene`: mencari kebocoran data dan file tak terpakai.
- Agent `backend-reviewer`: review perubahan sebelum commit atau PR.
- Agent `repo-hygiene-auditor`: audit kebersihan repo, hanya membaca.
