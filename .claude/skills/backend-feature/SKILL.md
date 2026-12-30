---
name: backend-feature
description: Pola menambah atau mengubah fitur backend PastiSiap, meliputi endpoint, service, repository JDBC, DTO, migrasi Flyway, dan test. Gunakan sebelum menulis kode Java atau SQL di repo ini.
---

# Menulis fitur backend

Ikuti bentuk fitur voucher di `src/main/java/com/pasti_bisa/backend/modules/commerce/`:

| Bagian | Contoh |
| --- | --- |
| Controller | `adapter/in/web/VoucherAdminController.java` |
| Service dan transaksi | `application/VoucherAdminService.java` |
| Port | `application/VoucherRepository.java` |
| DTO | `application/dto/VoucherDtos.java` |
| SQL | `adapter/out/persistence/JdbcVoucherRepository.java` |

## Kode Java

- Constructor injection dengan field `private final`. Waktu diambil dari `Clock` yang di-inject.
- DTO berupa `record` dengan validasi Jakarta. Controller memakai `@Valid` dan meneruskan ke service.
- `@Transactional` ada di service. Kunci baris (`FOR UPDATE`) sebelum memeriksa kuota, revisi, atau status.
- Panggilan jaringan (Midtrans, S3) tidak dilakukan sambil memegang transaksi database.
- SQL panjang memakai text block, satu klausa per baris. Daftar memakai `PageResponse` dengan `limit` dibatasi.
- Tulis satu pernyataan per baris dengan spasi di sekitar operator. Import eksplisit; `Dtos.*` dan anotasi web boleh wildcard.
- Sebagian file lama sangat padat. Rapikan hanya bagian yang sedang diubah, bukan seluruh file.

## Akses

- `/api/v1/admin/**` untuk `PLATFORM_ADMIN`, `/api/v1/staff/**` untuk `QUESTION_STAFF`.
- Endpoint siswa memeriksa kepemilikan data di query, bukan hanya role.
- Mutasi tetap mewajibkan CSRF. Untuk endpoint publik baru, pertimbangkan pembatasan di `PublicEndpointProtectionFilter`.

## Migrasi

- Cari nomor terakhir di `src/main/resources/db/migration`, lalu pakai nomor berikutnya. Periksa juga branch yang akan digabung karena nomor bisa bentrok.
- Utamakan perubahan yang menambah. Kolom `NOT NULL` pada tabel berisi butuh default atau backfill.
- Beri constraint dan index untuk aturan yang harus selalu benar.

## Selesai jika

1. Ada test untuk jalur berhasil, penolakan akses, dan error bisnis.
2. Kelas test baru terdaftar di `compose.verify.yaml`. Tanpa itu CI tidak menjalankannya.
3. Test lulus lewat skill `verify-backend`.
4. Dokumentasi API dan `.env.example` ikut diperbarui bila kontrak atau konfigurasi berubah.
