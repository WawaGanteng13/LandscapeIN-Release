# Evidence U4 hierarki-nav ke goal (2026-11-26)

## Lingkup U4

Stepper tiga tahap (Foto, Rancang, Wujudkan) hanya tampil di tab
goal path (Chat, Kanvas, Penawaran). Di Katalog dan Inspirasi
disembunyikan agar tidak dobel dengan bottom bar 5 tab.

Goal path acuan: foto/upload+prompt+tandai, render AI, setuju,
identifikasi+hitung, kebutuhan/RAB, kanvas/AR, penawaran.

## Perubahan

- `ui/LandscapeViewModel.kt`
  - Baru: `stepperTerlihatUntukTab(tab)`: true untuk TAB_CHAT,
    TAB_KANVAS, TAB_PENAWARAN, false untuk lainnya.
- `MainActivity.kt`
  - `WorkflowStepperBar` dibungkus `if (stepperTerlihatUntukTab(tabAktif))`.
- Tes baru: `StepperVisibilitasTest.kt` (2 uji).

## Hasil

- StepperVisibilitasTest: 2/2 PASS. Full suite akhir: 566/566 hijau.
- Tanpa ubah perilaku tab, AR, harga, kartu. Tanpa commit/push.
  POCO tidak disentuh.

## Bukan bagian U4

- Bottom bar 5 tab tidak diubah (tetap semua tab tersedia).
- Isi tiap tab tidak diubah.
