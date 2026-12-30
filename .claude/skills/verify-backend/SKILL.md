---
name: verify-backend
description: Compile dan menjalankan test backend PastiSiap lewat Docker dengan database sekali pakai. Gunakan setelah mengubah kode Java, migrasi, pom.xml, atau konfigurasi, dan sebelum menyatakan pekerjaan selesai.
---

# Verifikasi backend

JDK lokal bisa lebih lama dari Java 25, jadi semuanya berjalan di Docker. Database `compose.yaml` tidak disentuh.

## Jalankan

Compile saja:

```bash
bash .claude/skills/verify-backend/scripts/run-tests.sh --compile
```

Test tertentu. Satu argumen adalah satu kelompok dengan database sendiri, dan semua kelompok berjalan paralel:

```bash
bash .claude/skills/verify-backend/scripts/run-tests.sh "MidtransCheckoutIntegrationTests,MidtransCoreApiIntegrationTests" "LearningIntegrationTests"
```

- `AdministrationIntegrationTests` dan `InternalAccessBootstrapIntegrationTests` harus masing-masing sendirian, karena keduanya butuh database kosong.
- Pecah test yang lambat ke beberapa kelompok. Batas bawaan 4 kelompok bersamaan; ubah dengan `MAX_PARALLEL`.
- Log lengkap ada di `target/verify-logs/`.

Rangkaian resmi yang dipakai CI, berurutan dan lebih lambat: `bash scripts/verify-ci.sh`.

## Pilih cakupan

- Perubahan di satu modul: test modul itu ditambah test yang memakai class yang diubah.
- Migrasi, security, `shared`, atau `pom.xml`: semua kelas test.
- `SnbtImportArtifactTests` dan `WorkbookSampleCompatibilityTests` butuh file contoh lewat environment variable, jadi wajar berstatus skipped.

## Laporkan

Sebutkan kelas yang dijalankan dan jumlah lulus, gagal, serta skipped. Jika ada yang gagal, periksa apakah kegagalan itu sudah ada sebelum perubahan. Jangan mengubah test hanya agar lulus.
