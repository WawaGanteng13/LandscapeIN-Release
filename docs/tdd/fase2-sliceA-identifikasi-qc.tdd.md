# TDD Evidence — Fase 2 slice A: identifikasi pasca-render + gerbang foto

- **Sumber plan**: /plan v2 — audit menemukan `RenderCatalogGate` pra-render sudah solid, `analyzeYardPhoto` ternyata rule-based hardcoded (bukan panggilan AI); yang hilang = identifikasi spesies pasca-render + QC foto pra-generate.
- **User journey**: Sebagai pengguna, tanaman hasil generate dikenali ke katalog (bukan karangan); foto jelek ditolak sebelum memakai kuota render.

## Task report

- `IdentifikasiCocok.cocokkan(namaAi, confidence, katalog)`: ambang 0.6, cocok token vs nama umum+latin, null bila tak dikenal. 4/4 PASS.
- `FotoCheck.nilai(mean, varians, ketajaman)`: tolak gelap/datar/buram; ambang GELAP 25, VARIANS 100, TAJAM 20. 5/5 PASS.
- Full suite: 317/317, 0 failures (308 + 9 baru).

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Nama umum/latin cocok ke katalog | IdentifikasiCocokTest (2) | PASS |
| 2 | Keyakinan < 0.6 atau asing = null | IdentifikasiCocokTest (2) | PASS |
| 3 | Foto normal lolos; gelap/datar/buram ditolak beralasan | FotoCheckTest (5) | PASS |
| 4 | Tidak ada regresi | full suite 317 | PASS |

## Gap sadar

Pengukuran statistik dari Bitmap (Android-only), panggilan vision Gemini (network), dialog SETUJU-2 + harga, UI coret area = slice B.
