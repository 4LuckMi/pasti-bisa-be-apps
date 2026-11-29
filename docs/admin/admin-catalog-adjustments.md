# Kontrak perubahan paket admin — V18

Implementasi tiga tahap dari audit ADMIN-BACKEND-NOTES: katalog kurasi, diagnosis/preview, serta concurrency
dan replay request. Semua path di bawah berawalan `/api/v1/admin`, membutuhkan session PLATFORM_ADMIN.
Semua POST/PATCH membutuhkan CSRF, termasuk POST preview yang tidak menulis database.

Kontrak OpenAPI tambahan berbasis source: [admin-catalog-openapi.json](admin-catalog-openapi.json).
Dokumen ini melengkapi snapshot runtime historis pada `docs/backend`; tidak mengklaim deployment telah diperbarui.

## Daftar dan metadata paket

`GET /blueprints` serta detail/mutasi paket hanya mengakses blueprint TRYOUT dengan
`source_question_set_id IS NULL`. Snapshot sesi dari sumber upload tidak menjadi paket kurasi admin;
detail/mutasi melalui endpoint ini untuk ID snapshot tersebut memberikan 404. Sesi/hasil siswa tetap utuh.

Field tambahan:

| Response | Field tambahan |
|---|---|
| BlueprintResponse | `revision` (BIGINT nonnegatif) |
| BlueprintVersion | `scoringPolicy`: PolicyResponse berisi id, code, version, method, scale, rules, status |
| BlueprintSection | `sources`: `{id,code,title,sourceYear,status,usageScope}[]` |

ID lama `scoringPolicyId` dan `questionSetIds` tetap tersedia. Metadata sumber/policy adalah keadaan master
saat dibaca, bukan salinan nama historis. Tidak ada isi atau kunci soal pada respons admin.

## Preview komposisi sebelum simpan

`POST /blueprints/{id}/preview-readiness` menerima:

```json
{
  "durationSeconds": 5400,
  "scoringPolicyId": "UUID policy aktif",
  "sections": [{
    "subtestId": "UUID subtes",
    "questionCount": 30,
    "questionSetIds": ["UUID sumber aktif untuk TRYOUT/BOTH"],
    "difficultyQuotas": [],
    "repeatPolicy": "RECYCLE_OLDEST"
  }]
}
```

Validasi scope, policy, satu section per subtes, sumber, topik/tahun dan distribusi kesulitan sama dengan
create version. Request tidak membuat blueprint version/section dan tidak mengubah status paket.
Reason tidak diwajibkan karena ini pembacaan. Daftar sumber kosong tetap berarti pool global.
Response: `{blueprintId,durationSeconds,scoringPolicy,ready,sections}`.
Setiap section: `{subtestId,subtestName,questionCount,available,shortage,reasons,sources}`.
`shortage=max(0,questionCount-available)`. Bila memakai difficultyQuotas, available menghitung stok yang dapat
dialokasikan terhadap kuota, bukan semua soal lintas difficulty. Soal withdraw/arsip/trash tidak ikut dihitung.

Preview dan readiness versi tersimpan memakai fungsi eligibility database yang sama. Hasil adalah stok umum
pada snapshot pembacaan; perubahan petugas berikutnya dapat mengubah stok. Publish dan start tetap memeriksa ulang.

## Diagnosis visibilitas

`GET /blueprints/{id}/visibility` mengembalikan:

```json
{
  "blueprintId": "UUID paket",
  "activeVersionId": null,
  "revision": 0,
  "visibleInCatalog": false,
  "globalPoolReady": false,
  "personallyChecked": false,
  "reasons": ["BLUEPRINT_NOT_ACTIVE", "NO_ACTIVE_VERSION"],
  "sections": []
}
```

- `visibleInCatalog`: memenuhi filter dasar katalog siswa tanpa filter tambahan category/search/ready.
  Paket dengan stok kurang masih dapat muncul pada katalog tanpa ready=true, tetapi tidak siap dimulai.
- `globalPoolReady`: stok section cukup dan policy aktif/didukung; terpisah dari status tampil paket.
- `personallyChecked`: selalu false. Riwayat, strict repeat policy, kuota dan sesi aktif akun tertentu belum diperiksa.
- Root reasons dapat memuat BLUEPRINT_NOT_ACTIVE, EXAM_TYPE_INACTIVE, CATEGORY_INACTIVE, NO_ACTIVE_VERSION,
  VERSION_NOT_ACTIVE, SCORING_POLICY_INACTIVE, UNSUPPORTED_SCORING_POLICY, NO_SECTIONS, POOL_NOT_READY.
- Section reasons: SUBTEST_INACTIVE, TOPIC_INACTIVE, SOURCE_INACTIVE, SOURCE_USAGE_MISMATCH, INSUFFICIENT_POOL.
  SOURCE_INACTIVE adalah diagnosis sumber terpilih; stok dari sumber aktif lain dapat tetap mencukupi.

Respons preview/visibility dibaca dalam satu transaksi REPEATABLE_READ. Hasil tidak menjamin stok tetap sama
hingga publish/start dan tidak melakukan fallback pengulangan secara otomatis.

## Perubahan status dengan token revisi

`PATCH /blueprints/{id}/status` sekarang **mewajibkan**:

```json
{
  "status": "ARCHIVED",
  "expectedRevision": 1,
  "reason": "Paket dihentikan sementara"
}
```

Ambil expectedRevision dari `blueprint.revision` pada detail terkini. 0 valid; field hilang/negatif mendapat
400. Backend mengunci master lalu membandingkan revisi secara atomik; stale mendapat 409 REVISION_CONFLICT.
Publish/perubahan status menaikkan revision lewat trigger database. Revision ini berbeda dari nomor versi komposisi.
Setelah sukses, simpan revision response terbaru. FE lama perlu mengirim field baru ini sebelum memakai mutasi status.
Publish versi tetap memakai expectedActiveVersionId, memvalidasi ulang stok dan tidak mengubah snapshot siswa lama.

## Idempotensi create paket dan versi

Endpoint existing `POST /blueprints` dan `POST /blueprints/{id}/versions` menerima header `Idempotency-Key`.
FE baru sebaiknya selalu mengirimnya dan menyimpan key yang sama ketika mengulang request karena timeout.
Untuk kompatibilitas, header belum diwajibkan: tanpa header, perilaku legacy tetap berjalan **tanpa replay protection**.

- Key 8–128 karakter `[A-Za-z0-9._:-]`; key tidak valid mendapat 400 INVALID_IDEMPOTENCY_KEY.
- Lingkup key per admin dan mencakup jenis operasi, target paket dan body yang sudah dibaca DTO.
- Key sama + operasi/target/body sama: response awal yang disimpan dikembalikan, HTTP 201, tanpa create/audit kedua.
- Key sama + isi/operasi/target berbeda: 409 IDEMPOTENCY_CONFLICT.
- Action, audit dan response replay tersimpan dalam transaksi yang sama. Kegagalan rollback dan key tidak terpakai.
- Request serentak dengan key sama diserialisasi melalui lock database. Record tetap bertahan setelah API restart.
- Response replay adalah snapshot response awal; lakukan GET detail lagi untuk revision/status paket terbaru sebelum mutasi berikutnya.
- Key baru dipakai untuk tindakan baru. Urutan array sections/sumber dan alasan termasuk identitas request.

## Integrasi FE dan penerapan

1. Tambahkan izin proxy untuk preview-readiness dan visibility; role admin saja tetap tidak memberi akses isi soal staff.
2. Preview memakai isi formulir saat ini. Hasil dibatalkan ketika formulir berubah; simpan versi tetap aksi eksplisit.
3. Tampilkan metadata policy/sumber dari detail. Bedakan hasil visibility dengan kesiapan akun tertentu.
4. Kirim expectedRevision untuk status; saat 409 muat ulang, jangan retry otomatis dengan token baru.
5. Kirim Idempotency-Key terpisah untuk create paket dan create versi. Pertahankan body/key saat retry.
6. Terapkan Flyway V18 dan restart API sebelum memakai kontrak baru. Tidak ada pembayaran, rename, jadwal, atau mode FIXED ditambahkan.

Postman: folder **Admin - catalog preview visibility and replay**. Pengujian API hidup/FE terintegrasi tetap
perlu dilakukan terpisah dari kompilasi, tes unit, dan pengujian SQL pada database disposable.
