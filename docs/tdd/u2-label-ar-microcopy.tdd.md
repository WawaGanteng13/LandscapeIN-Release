# Evidence U2 label-AR + microcopy-jujur (2026-11-26)

Keputusan lead: A = label AR ikut dikerjakan sekarang.

## Lingkup U2

Pintu AR bernama jelas ("Lihat AR", bukan "Pratinjau") dan gagal
dengan pesan jujur, bukan diam-diam.

## Perubahan

- `ui/canvas/CanvasControlsBar.kt`
  - Chip AR: "Pratinjau" menjadi "Lihat AR", "Pratinjau Aktif"
    menjadi "AR Aktif". testTag tidak berubah.
- `ui/LandscapeViewModel.kt`
  - `toggleArCameraMode()` ditolak bila render belum disetujui
    (kecuali sedang menutup mode AR): mode tidak berubah +
    pesan "Selesaikan render dan setujui dulu untuk buka AR."
  - Baru: `tolakArBitJujur()` untuk jalur yang tidak lewat toggle.
- `MainActivity.kt`
  - Aksi cepat 7 pra-render: dulu pindah tab diam-diam ke Chat,
    sekarang `tolakArBitJujur()` (pesan jujur, tab tidak pindah).
- Tes baru: `LabelArTest.kt` (2 uji).

## Hasil

- LabelArTest 2/2 PASS (baru, run fokus 26 Nov siang).
  TabNavigasiTest 5/5 PASS. BUILD SUCCESSFUL.

## Bukan bagian U2

- Overlay "Pratinjau kamera" di LandscapeCanvasView tidak diubah
  (itu status gambar, bukan tombol AR).
- ArPlacementScreen dan fallback ARCore tidak diubah (slice lain).
- Tanpa commit/push. POCO tidak disentuh.
