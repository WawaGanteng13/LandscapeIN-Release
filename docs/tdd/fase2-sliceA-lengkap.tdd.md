# TDD Evidence — Fase 2 slice A lengkap + slice B parser/builder

- **Sumber**: /plan v2 — identifikasi pasca-render + gerbang foto; audit menemukan RenderCatalogGate pra-render sudah solid, analyzeYardPhoto rule-based (bukan AI).
- **RED**: unresolved `IdentifikasiCocok`/`FotoCheck`/`IdentifikasiVision` (kompilasi gagal tepat di API baru); 1 kegagalan implementasi: KSP menolak `@JsonClass` di nested class private → jadi `internal`.

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Nama umum/latin cocok ke katalog; keyakinan < 0.6 atau asing = null | IdentifikasiCocokTest (4) | PASS |
| 2 | Foto normal lolos; gelap/datar/buram ditolak beralasan | FotoCheckTest (5) | PASS |
| 3 | Body request = contents[].parts[] text+inlineData | IdentifikasiVisionTest | PASS |
| 4 | Parse JSON valid / blok markdown / rusak-aman | IdentifikasiVisionTest (3) | PASS |
| 5 | Tidak ada regresi | full suite 321/321 | PASS |

## Gap sadar

Pengiriman HTTP vision (ikut pola `GeminiImageBackend`), `FotoCheck.ukurDariBitmap` (Android-only), dialog SETUJU-2 + UI coret, uji visual di emulator.
