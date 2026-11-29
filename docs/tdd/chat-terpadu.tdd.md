# TDD Chat Terpadu Opsi A (render inline + kartu SETUJU-2 inline)

Tanggal: 2026-11-25. Pelaksana: jcode (dispatch chat-terpadu, Opsi A pemilik).
Batasan: tanpa commit/push. Kuota 0 (JVM + fixture, JANGAN render AI).
JANGAN ubah logika identifikasi/kanvas/persistensi (pakai yang ada).

## Inventarisasi chat-vs-layar

- Render inline: ADA (`ChatBubbleHasil` + panel kebutuhan + tahap zona di
  Tab 0). Status render + persetujuan + template + nomor = remember
  LOKAL `ChatStudioScreen.kt:141-151` (11 remember; hilang saat pindah
  tab — temuan spec, diperbaiki ronde ini).
- Coret di foto: ADA (AreaTanamEditor di komposer + editor pratinjau,
  vektor 0-1000 + MaskRasterizer downstream F1/F3).
- SETUJU-2: dialog `SetujuDuaDialog` (AlertDialog) + panel kebutuhan inline
  hidup berdampingan di UiState yang sama (identifikasi/dikecualikan).
- Jendela terpisah: `AiSiteAnalysisDialog` MASIH dipakai (stepper langkah 3
  + tombol analisis + retry + Main 1027) → BUKAN jendela mati, dipertahankan.
  `DialogFotoBuruk`, `DialogTahapZona` dipakai. Tidak ada yang dihapus
  ronde ini (regresi hijau diutamakan).

## RED

`ChatTerpaduTest` (4 uji): status inline awal idle; sukses catat template
+ nomor; setuju + gagal tertahan; process-death via SavedStateHandle pulih
(status tahan pindah tab/rotasi; force-stop penuh mengulang render —
riwayat + gate D10 tetap pulih via berkas).

`KartuSetujuDuaTest` (3 uji): ringkas + Setuju; bentang + coret indeks;
disetujui → tombol Lihat 2.5D.

## GREEN

1. UiState: statusRenderInline/templateHasilInline/renderInlineDisetujui/
   nomorDesainInline/galatRenderInline + kunci SS_INLINE_* + restore.
2. ViewModel: tandaiRenderInlineSukses/Gagal, setujuiRenderInline,
   batalkanRenderInline.
3. `KartuSetujuDua` composable (expandable, satu UiState dengan dialog).
4. ChatStudioScreen: kartu mount saat identifikasi ada; persetujuan +
   nomor desain hoist dari remember lokal ke prop UiState (lihat bawah).

## Hoist persetujuan (anti-hilang pindah tab)

- `disetujuiLokal`/`nomorDesain` remember → prop
  `disetujuiInline`/`nomorDesainInline` + callback
  onSetujuiInline/onBatalInline; Main teruskan ke ViewModel.
- Dialog SetujuDua dipertahankan sebagai fallback (satu UiState);
  migrasi penuh (hapus dialog) menunggu slot verifikasi sentuh.

## Hasil uji

- `ChatTerpaduTest`: 4/4 PASS; `KartuSetujuDuaTest`: 3/3 PASS (XML).
- Suite penuh final: 547/547 hijau, 0 failures, 0 errors, 88 suite (XML).
- Verifikasi sentuh POCO: MENYUSUL slot (kirim→render-inline→tandai→
  kartu→kanvas + kill-restore tengah alur).
- Kuota 0. Tanpa commit/push.
