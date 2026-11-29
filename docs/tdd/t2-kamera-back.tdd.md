# TDD T2 Fix: Kamera-Back Sumber-Tunggal

- **RED**: tes wiring gagal (kompilasi + perilaku di kode belah-dua).
- **GREEN**: 2/2 tes wiring + 3/3 tes flag; full suite 395/395, 0 gagal.

## Akar (investigasi task_d5ff28f36c5a)

Layar kamera dirender `showCameraScreen` lokal (MainActivity),
tapi BackHandler di-enable `uiState.kameraAktif`.
`kembaliDariKamera()` tak menyentuh flag lokal: Back#1 ditelan
tanpa efek visual, Back#2 tak ada handler aktif -> HOME.
Deterministik, cocok FAIL 3x di POCO.

## Kontrak

1. Satu flag `kameraAktif` menggerakkan render DAN back.
2. Back saat kamera aktif memanggil kembali + menutup layar.
3. Tanpa flag, tak ada konten kamera.
4. Remember lokal dihapus; semua situs buka/tutup via ViewModel.
5. Tes ViewModel lama tetap hijau.

## Hasil uji

| # | Perilaku | Tes | Status |
|---|----------|-----|--------|
| 1 | Back menutup + kembali | KameraBackUiTest.back saat kamera aktif... | PASS |
| 2 | Tanpa flag tanpa konten | ...tanpa flag kamera tidak ada konten | PASS |
| 3 | Flag + kembali JVM | KameraKembaliTest (3) | PASS |
| 4 | Tidak ada regresi | full suite 395 | PASS |

## Catatan

- Tes back memakai createComposeRule + dispatcher eksplisit (tanpa
  Activity: ARCore NPE di Robolectric bila boot MainActivity utuh;
  bayangan ShadowArCoreApk disediakan untuk kebutuhan itu).
- Verifikasi fisik di POCO/emulator menyusul slot (POCO milik T3).
- Selama kerja: kode paralel T3 (RenderHistoryFile) mendarat tanpa
  `override` dan mematahkan kompilasi; diperbaiki 3 kata kunci
  mekanis agar build jalan (milik agen T3, dicatat transparan).
