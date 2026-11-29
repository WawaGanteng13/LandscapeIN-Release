# TDD Evidence — Fase 2 ukur Bitmap + statistik piksel

- **Sumber**: /plan v2 slice B — `FotoCheck.ukurDariBitmap` (Android tipis) + `nilaiDariPiksel` murni JVM.
- **RED**: unresolved `nilaiDariPiksel` (+ `DATA_TIDAK_VALID` ditambahkan jujur untuk input degenerat).
- **Implementasi**: luminansi Rec.601, varians, ketajaman = rerata Laplacian /10.2 (skala 0–100); wrapper kecilkan ke ≤64px + recycle.
- **GREEN**: `FotoCheckPikselTest` 4/4 (abu solid→datar, hitam→gelap, papan catur→layak, ukuran salah→aman); full suite 328/328, 0 gagal.

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Statistik benar per piksel | FotoCheckPikselTest (4) | PASS |
| 2 | Input degenerat tidak crash | FotoCheckPikselTest | PASS |
| 3 | Tidak ada regresi | full suite 328 | PASS |

## Gap sadar

Ambang ketajaman 20/100 belum kalibrasi foto lapangan nyata (butuh 20+ sampel); dialog SETUJU-2 + UI coret menunggu keputusan desain user.
