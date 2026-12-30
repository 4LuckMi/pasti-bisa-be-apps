---
name: repo-hygiene
description: Mencari secret atau data bocor, file tak terpakai, dan artefak lokal di repo backend PastiSiap, lalu membersihkannya dengan aman. Gunakan saat diminta merapikan repo, menghapus file tak terpakai, atau memeriksa kebocoran data.
---

# Kebersihan repository

## 1. Pindai

```bash
bash .claude/skills/repo-hygiene/scripts/scan-repo.sh
```

Script ini hanya membaca dan tidak pernah mencetak nilai secret. Exit code 1 berarti ada temuan bocor.
Hasilnya petunjuk, bukan keputusan: pola secret bisa meleset, dan file tanpa referensi belum tentu mati.

## 2. Pastikan sebelum menghapus

- Jalankan `git status --short -- <file>`. Jangan hapus file yang punya perubahan belum di-commit.
- Baca isinya. Dokumen yang pekerjaannya belum selesai masih dipakai.
- Cari nama file dan nama class-nya di seluruh repo, termasuk workflow, compose, dan script.
- Bean Spring (`@RestController`, `@Repository`, `@Component`) wajar tidak direferensikan langsung.

Jangan dihapus:

- `src/main/resources/db/migration/*`: checksum dan urutannya dipakai Flyway.
- `docs/backend/snapshot-schema.sql`, `docs/backend/*.mjs`, `docs/backend/diagrams/`, `postman/*.mjs`: generator dan hasilnya.
- `deploy/` dan `scripts/`: dipakai di server, bukan dari dalam repo.

File yang tidak di-track (`storage/`, `outputs/`, `tmp/`, dump database) tidak bisa dipulihkan dari Git. Sebutkan isi dan ukurannya, lalu tunggu persetujuan pengguna.

## 3. Bersihkan

- Hapus file bersama tautan yang menunjuk kepadanya.
- Tutup sumber masalahnya di `.gitignore`. `.dockerignore` memakai allowlist; tambahkan hanya file yang memang dibutuhkan image.
- Secret yang pernah ter-commit harus di-rotate. Menulis ulang riwayat Git butuh persetujuan pengguna karena berdampak ke seluruh tim.

## 4. Verifikasi

Jalankan ulang script, lalu `node docs/backend/validate-docs.mjs`. Jika kode Java berubah, lanjutkan dengan skill `verify-backend`.
