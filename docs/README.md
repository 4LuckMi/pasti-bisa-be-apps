# PastiSiap Backend Documentation

Dokumentasi dikelompokkan berdasarkan pembaca dan domain. Mulai dari bagian yang sesuai dengan pekerjaan
yang sedang dilakukan; jangan menggunakan file JSON generated sebagai pengganti penjelasan pada Markdown.

## Struktur

| Folder | Isi | Mulai dari |
| --- | --- | --- |
| `backend/` | Arsitektur, database, API reference, roadmap, dan operations utama | [Backend documentation](backend/README.md) |
| `learning/` | Alur katalog, tryout, latihan, bank soal, dan keputusan arsitektur learning | [Learning API](learning/learning-api.md) |
| `staff/` | Kontrak upload, review, draft, publish, dan lifecycle milik staff soal | [Staff upload and review](staff/staff-upload-review-adjustments.md) |
| `admin/` | Kontrak paket admin, analytics, visitor tracker, dan OpenAPI tambahan | [Admin catalog](admin/admin-catalog-adjustments.md) |
| `frontend/` | Rencana eksekusi atau handoff perubahan yang perlu diterapkan di frontend | [Blueprint composition plan](frontend/frontend-blueprint-composition-fix-plan.md) |
| `reference/` | Referensi generated atau catatan framework yang bukan kontrak produk | [Spring generated help](reference/spring-generated-help.md) |

## Dokumen Utama

1. [Backend overview](backend/README.md) untuk gambaran menyeluruh dan tautan ke seluruh referensi teknis.
2. [Architecture](backend/01-architecture.md) untuk boundary module dan alur request.
3. [Database](backend/02-database.md) dan [database dictionary](backend/database-dictionary.md) untuk schema.
4. [API reference](backend/03-api-reference.md) untuk kontrak endpoint runtime.
5. [Operations](backend/05-operations.md) untuk setup, role bootstrap, migration, dan troubleshooting.

## Dokumen Perubahan Khusus

- [Admin catalog adjustments](admin/admin-catalog-adjustments.md)
- [Admin analytics and visitor API](admin/admin-redesign-analytics-api.md)
- [Staff upload and review adjustments](staff/staff-upload-review-adjustments.md)
- [User redesign backend plan](frontend/user-redesign-backend-plan.md)
- [Frontend blueprint composition fix](frontend/frontend-blueprint-composition-fix-plan.md)
- [Kontrak dan implementasi payment gateway frontend](frontend/payment-gateway/README.md)
- [Dokumentasi HTML Payment Gateway](frontend/payment-gateway/index.html)
- [Log pekerjaan harian](work-log/README.md)
- [API pembayaran Midtrans untuk frontend](frontend/midtrans-payment-api.md)
- [Rencana pemilihan metode pembayaran Midtrans](frontend/midtrans-payment-method-selection-plan.md)
- [Checklist backend pemilihan metode pembayaran Midtrans](backend/midtrans-payment-method-backend-checklist.md)
- [Checklist backend Midtrans Core API Phase 2](backend/midtrans-core-api-phase-2-checklist.md)
- [Plan Midtrans Core API recovery dan Premium completion](backend/plans/midtrans-core-api-recovery-hardening-plan.html)
- [Checkpoint Midtrans Core API recovery dan Premium completion](backend/checkpoints/midtrans-core-api-recovery-hardening-checkpoint.html)

## File JSON

- `backend/openapi.json` dan `backend/openapi-runtime.json`: snapshot OpenAPI generated.
- `backend/endpoint-inventory.json`: inventory endpoint untuk generator dokumentasi dan Postman.
- `backend/api-examples.json`: contoh payload yang dipakai generator.
- `backend/database-schema.json`: representasi schema untuk dokumentasi.
- `backend/diagrams/manifest.json`: manifest diagram generated.
- `admin/admin-catalog-openapi.json`: kontrak tambahan khusus katalog admin V18.

JSON tersebut tetap berada dekat generator atau dokumen pemiliknya. Collection Postman tetap berada di
`postman/` karena merupakan artefak import tooling, bukan dokumen naratif.

## Aturan Pemeliharaan

- Tambahkan dokumen baru ke folder domain yang sesuai, bukan langsung ke root `docs/`.
- Pertahankan `README.md` root repository sebagai entry point proyek.
- Perbarui tautan relatif setelah memindahkan dokumen.
- Jangan mengedit snapshot generated secara manual apabila tersedia script generatornya.
- Status `READY`, `FOUNDATION`, atau `BLOCKED` harus mengikuti implementasi dan hasil verifikasi terakhir.
