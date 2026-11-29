# TDD Evidence — Fase 2 slice B pengiriman vision (opsi A)

- **Sumber**: /plan v2 + pilihan user "A" (di dalam `GeminiLandscapeAssistant`, konsisten).
- **RED**: unresolved `IdentifikasiVision`/`identifikasiTanaman`/KSP `@JsonClass` private (diperbaiki → `internal`); KSP codegen moshi jalan.
- **Implementasi**: `IdentifikasiVision.bangunBadan` (contents[].parts[] text+inlineData) + `parseRespons`/`parseDaftarTanaman` (JSON murni, pagar markdown, rusak-aman); `GeminiLandscapeAssistant.identifikasiTanaman(gambarBase64, mime, apiKey, model, httpPost)` — HTTP di-inject (default OkHttp 30 dtk + header x-goog-api-key, pola `GeminiImageBackend`), hasil dicocokkan katalog via `IdentifikasiCocok` (tak dikenal/keyakinan rendah dibuang, tak pernah karangan). Catatan kolaborasi: dua file sempat dipindah pihak lain dari `ui.ai` → `ai` tanpa ubah isi; package saya selaraskan (malah memperbaiki arah dependensi).

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Body berisi teks + inlineData mime+data | IdentifikasiVisionTest | PASS |
| 2 | Parse JSON valid / markdown / rusak-aman | IdentifikasiVisionTest (3) | PASS |
| 3 | Nama cocok ke katalog; respons rusak = [] | IdentifikasiVisionKirimTest | PASS |
| 4 | Keyakinan rendah disaring | IdentifikasiVisionKirimTest | PASS |
| 5 | Tidak ada regresi | full suite 324/324 | PASS |

## Gap sadar

Dialog SETUJU-2 UI, `FotoCheck.ukurDariBitmap`, UI coret, E2E emulator (butuh API key asli / mock terisi).
