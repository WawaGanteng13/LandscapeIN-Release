# TDD Lane 4 — Kontrak Quotation + Gerbang Revisi + SETUJU-2 Tunggal

Tanggal: 2026-12-15
Pelaksana: worker lane-4 (basis `main` @ f0497e7 pasca-merge PR 1-3)
Batasan: tanpa commit ke main; kerja di branch `lane-4-quotation-contract`.
Kuota: 0 render AI (murni JVM + Robolectric, mock backend).

## Kontrak

1. SATU agregator penawaran: `ui/quotation/QuotationCalculator.hitung()`
   murni JVM — `grandTotal = plant + labor + soil + drainage + zone`;
   PPN 11%, materai, DP 30%, dan termin diturunkan dari grandTotal lewat
   `computeProposalCommercials`/`computeTerminSchedule` yang sudah ada.
   Formula lama dipertahankan persis: `unit = (priceIdr*margin).toLong()`,
   tarif tanam 45000/35000/25000 x margin, `effectiveArea = max(2f, area)`,
   `days = max(1, round(effectiveArea/10)+1)`, pending dihitung-nol,
   tentatif dihitung penuh. Repository hanya mengelompokkan (termasuk
   perkalian area GROUND_COVER + rantai lookup
   katalog→placedFallback→plantFallbackLookup), agregasi pindah ke kalkulator.
2. SATU panel UI: `ui/quotation/QuotationPanel` dipakai sheet + embedded;
   shell lama hanya jadi bingkai (tag + tombol hijau dipertahankan),
   total ganda dihapus. Presisi kanvas 2 desimal (`formatLuasDuaDesimal`,
   Locale.US) hanya di panel + header host; `ZonaTanam.barisTeks` (1 desimal,
   jalur PDF) dan pin green `FullE2e` ("Luas area: 10.0 m2") tak tersentuh.
3. SEMUA revisi/tap-edit lewat `RenderCatalogGate`: `validasiIds` +
   `renderLanjutanTervalidasi` + `renderGantiTervalidasi` (id asing diblokir
   pra-backend, passthrough kosong diizinkan), dibungkus kuota
   `renderLanjutanTervalidasiKuota`/`renderGantiTervalidasiKuota` (kuota dulu,
   lalu katalog, catat hanya bila sukses). 7 situs: 3 ChatStudioScreen
   (revisi, tap-edit perintah, tap-edit ganti), 2 MainActivity (GantiAi,
   GantiPrompt), 1 AiSiteAnalysisDialog (emptyList), 1 PelukisBertahap
   (per-tahap, ids dari plantId zona). Tentatif-AI di-upsert dulu di tiap
   call-site bila belum dikenal (`getPlantById == null`).
4. SATU SETUJU-2: `ui/approval/SetujuDuaStateMachine` (reducer murni:
   Alihkan/UbahJumlah 1..99/GantiSpesies/AturLuas/Setuju/BukaKembali;
   `jumlahUntuk` klaster-aware via `IsiKlaster.hitungJumlah`; `estimasi`,
   `hargaPending`, `petaJumlah`, `petaTerkunci`) + `SetujuDuaHost`
   (DIALOG/KARTU di atas `SetujuDuaPanel` bersama: baris, coret, stepper,
   ganti+kandidat, estimasi; tag `setuju2_*` disatukan). ViewModel mendelegasi
   via `keSetujuDuaState`/`terapkanSetujuDuaState` (bendera dialog/terkunci
   tak tersentuh). Composable lama (`SetujuDuaDialog`, `KartuSetujuDua`)
   TIDAK dihapus/diubah (pin green tetap hijau); 2 call-site produksi
   (MainActivity dialog, ChatStudioScreen kartu) pindah ke host.
5. Helper kuota `auth/KuotaRenderHelper.izinDanCatatRender` diekstrak dari
   `ChatStudioScreen.izinDanCatat` (perilaku identik) agar dialog ganti
   MainActivity memakai gerbang yang sama tanpa duplikasi. Versi lokal
   `AiSiteAnalysisDialog.izinDanCatat` dipertahankan (punya efek samping
   state sisa/tier untuk dialog upgrade).

## RED

Lima file uji ditulis dulu tanpa kode produksi:
`PricingMatrixTest`, `QuotationSyncTest`, `RenderGateRevisiTest`,
`SetujuDuaStateMachineTest`, `SetujuDuaHostTest`.
Verifikasi RED: kompilasi uji GAGAL — `Unresolved reference`
(QuotationCalculator, QuotationPanel, validasiIds/renderLanjutanTervalidasi/
renderGantiTervalidasi, SetujuDuaState/SetujuDuaEvent/SetujuDuaStateMachine,
SetujuDuaHost/SetujuDuaMode) + satu helper uji `zonaBiaya` kurang argumen
`catatan` (diperbaiki di sisi uji). Tidak ada produksi yang diubah sebelum
titik ini.

## GREEN

Kode produksi baru/diubah:
1. `ui/quotation/QuotationCalculator.kt` (baru) + `PlantModels.QuotationSummary.zoneTotal`
   + `SnsNurseryRepository.calculateQuotation(zoneItems = ...)` mendelegasi agregasi.
2. `ui/quotation/QuotationPanel.kt` (baru); `QuotationSheetView` + embedded
   `MainActivity.QuotationSummaryViewEmbedded` memakai panel (total ganda dihapus).
3. `ai/render/RenderCatalogGate.kt` (+ validasiIds, 2 wrapper) +
   `auth/RenderQuotaGate.kt` (+ 2 wrapper kuota) + 7 situs call-site.
4. `ui/approval/SetujuDuaStateMachine.kt` + `SetujuDuaHost.kt` (baru);
   VM + 2 call-site produksi didelegasikan; composable lama utuh.
5. `LandscapeViewModel.recalculateQuotation` memakai `rabZonaItems()`;
   tambah/hapus/ubah zona memicu hitung ulang.

## Hasil uji

- Targeted lane-4: 24/24 hijau (PricingMatrix 6, QuotationSync 2,
  RenderGateRevisi 7, SetujuDuaStateMachine 6, SetujuDuaHost 3).
- Full suite (`./gradlew :app:testDebugUnitTest`, Windows): 736/737 hijau;
  satu-satunya gagal CUJ6 (`SEND` vs `VIEW` — paritas lane-2/lane-3,
  Windows-only, jalur ProposalPdfActions/WhatsappHelper tak tersentuh lane-4).
- CUJ2 (dulu OOM ±22 mnt pada `performScrollToNode`): hijau 2,6 dtk setelah
  root `QuotationPanel` diratakan dari `Column(weight) > LazyColumn(weight)`
  menjadi satu `LazyColumn` (header total = item pertama). Diagnosis A/B:
  sheet statis lane-4 OOM vs sheet statis lane-3 hijau; komposisi statis
  terbukti settle (marker setContent/pompa/assert), putaran idle hanya di
  scroll — konsisten dengan forensik `runUntilIdle` + `requestLayoutIfNeeded`.
- Tanpa commit/push ke main. Tanpa render AI (kuota 0).
