# TDD Hitungan Ganda — panel gabungan AI + estimasi berlabel

Tanggal: 25 Nov 2026. Laporan langsung pemilik: render Lite bagus,
tapi kebutuhan tanaman tak sesuai — 2 hitungan berbeda muncul;
hitungan ke-2 (pasca-render) juga kurang. Kuota 0.

## Status: GREEN (4/4) + suite penuh 547/547, 0 gagal

## Akar masalah (terverifikasi di kode)

Dua SUMBER angka berbeda menempati slot panel yang sama tanpa label:

1. Pra-render: `PreRenderQuantities.awal()` = palet template ×
   `area × densityPerSqm` (KEBUTUHAN luas).
2. Pasca-render: `dariPeta(identifikasiTerkunci)` = hitungan VISIBLE
   AI di render (1 per individu + rumus klaster) — MENGGANTIKAN
   chips user seluruhnya (`ChatStudioScreen.kebutuhanTampil`).

Akibat: angka berubah diam-diam setelah render; spesies user yang
tak dikenali AI HILANG dari panel (inilah "masih kurang").

## Perbaikan (arah disetujui pemilik: gabung + label)

- `PreRenderChip.sumber: SumberKebutuhan` (AI/ESTIMASI, default
  ESTIMASI — kompatibel konstruksi positional existing).
- `dariPeta()` menandai AI; `gabung()` baru: AI menang untuk cocok,
  chips user bertahan untuk tak-cocok.
- `kebutuhanTampil` memakai `gabung()`; baris ESTIMASI bersufiks
  "(estimasi)"; subtitle kartu RAB "gabungan AI + estimasi luas".
- RAB + WA ikut otomatis (sumber data sama). Kanvas tak berubah
  (otoritas visual F1 utuh).

## GREEN

| # | Butir | Hasil |
|---|-------|-------|
| 1 | gabung: AI menang untuk cocok | PASS |
| 2 | gabung: user bertahan + label estimasi | PASS |
| 3 | gabung: kunci kosong = chips utuh | PASS |
| 4 | dariPeta tandai AI | PASS |

Regresi: DariPetaTest + seluruh suite hijau (547/547).

## Gangguan terverifikasi (bukan kode ini)

- Blok KartuSetujuDua in-flight (viewModel tak ada) sempat merahkan
  build — pemilik blok (jcode) selesaikan wiring callback sendiri.
- Cache intermediates korup pasca-restart → `:app:clean` sembuh.
- 1x daemon stop eksternal saat suite (jcode aktif paralel).

## File

- Ubah: `ui/ai/PreRenderQuantities.kt` (enum + gabung + tandai),
  `ui/chat/ChatStudioScreen.kt` (gabung + subtitle),
  `ui/chat/ChatPanelKebutuhan.kt` (sufiks estimasi).
- Baru: `HitunganGandaTest.kt` (4 butir).
