# TDD Konsistensi Revisi: Base Disetujui + Delta + Komposit

- **RED**: tes gagal kompilasi (simbol belum ada).
- **GREEN**: 8/8 tes baru; full suite 421/421, 0 gagal.

## Audit base-image (read-only, file:baris)

1. Chat revisi: `ChatStudioScreen.kt:241-250` — base = bitmap Sukses
   TERKINI, buta persetujuan (`disetujuiLokal` tak dibaca).
2. Revisi lama: `AiSiteAnalysisDialog.kt:335+552` — base = bitmap hasil
   terkini; alur lama TANPA konsep Setuju (dibiarkan).
3. Render-disetujui TAK terlacak di mana pun: `onCatatRender` mencatat
   SEMUA sukses; `disetujuiLokal` boolean tanpa referensi bitmap.
4. `submitNaturalLanguageCommand` (nama spec) TIDAK ADA; yang ada
   `processNaturalLanguageCommand` (GeminiLandscapeAssistant.kt:98,
   parser lokal perintah kanvas) + `submitNaturalLanguagePrompt`
   (ViewModel:1580, ops kanvas) — bukan revisi render.
5. Seed generatif TIDAK ADA di mana pun (hanya seed DB/template);
   "jangan gunakan seed" sudah patuh, tak ada yang dicabut.
6. Prompt revisi: `GeminiImageBackend.kt:376` preserve-background +
   geometri, TANPA klausa delta-only (ditambah slice ini).
7. Ganti elemen = tukar sprite katalog (ViewModel:856, tanpa AI);
   TAK ADA sumber mask hari ini (milik T5) — KompositRevisi adalah
   fondasi siap-pakai + titik cantol terdokumentasi.

## Kontrak

1. Revisi chat memakai bitmap TERAKHIR YANG DISETUJUI.
2. Tanpa approval = render ulang dari foto awal (perilaku lama).
3. Prompt revisi mengandung klausa delta-only.
4. Komposit: tanpa mask = revisi; mask penuh/kosong = ujung benar;
   feather 8px menghaluskan tepi; tone-shift terdeteksi.
5. Approval baru menimpa base lama; render baru membersihkan.

## Hasil uji

| # | Perilaku | Tes | Status |
|---|----------|-----|--------|
| 1 | Tanpa approval null | KonsistensiRevisiTest | PASS |
| 2 | Approval bawa base+instruksi | ... | PASS |
| 3 | Revisi kosong null | ... | PASS |
| 4 | Badan revisi klausa ONLY | ... | PASS |
| 5 | Tanpa mask = revisi | ... | PASS |
| 6 | Mask penuh/kosong | ... | PASS |
| 7 | Feather haluskan tepi | ... | PASS |
| 8 | Deteksi tone bergeser | ... | PASS |
| 9 | Tidak ada regresi | full suite 421 | PASS |

## Kuota

- 0 API call (JVM + fixture). Validasi live ikut B3/F1 terjadwal.
