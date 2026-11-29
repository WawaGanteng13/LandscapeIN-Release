# TDD Grup+Rotasi — multi-select + aksi grup + kontrol rotasi UI

Tanggal: 24 Nov 2026. Task: task_ae6199721149. Kuota: 0 (JVM + Robolectric).
Konteks: gap D5 (grup multi-select hilang, tunggal saja) + D6 (kontrol
rotasi hilang — VM ada, UI tidak).

## Status: GREEN (12/12) + suite penuh 480/480, 0 gagal

RED terverifikasi: kompilasi gagal `Unresolved reference 'PanelGrup'`,
`'BarisPutar'`, `'selectedIds'`, `'toggleTambahSeleksi'` sebelum implementasi.

## GREEN

| # | Butir | Hasil |
|---|-------|-------|
| 1 | tap biasa seleksi-1 ganti lama | PASS |
| 2 | tambah seleksi kumpulkan, tunggal = pertama | PASS |
| 3 | tambah ulang keluarkan dari grup | PASS |
| 4 | bubar kosongkan semua | PASS |
| 5 | pindah grup delta sama + jepit per elemen | PASS |
| 6 | pindah grup lewati terkunci | PASS |
| 7 | hapus grup buang semua + RAB ikut | PASS |
| 8 | kunci grup kunci semua | PASS |
| 9 | rotasi jepit 0-360, RAB tetap | PASS |
| 10 | regresi satuan: hapus + kunci tunggal utuh | PASS |
| 11 | panel grup compose: jumlah + hapus + bubar + nudge | PASS |
| 12 | baris putar compose: derajat + slider tampil | PASS |

## Keputusan desain

- `selectedIds: Set<String>` sumber seleksi; `selectedElementId`
  dipertahankan = pertama (kompatibel: 9 pemakai lama utuh, T3 tak
  disentuh). Semua 7 titik tulis disinkronkan.
- Tap = ganti vs tambah diatur `modeGrup` (sakelar "Pilih banyak" di
  panel, bukan long-press — detector gestur kanvas kustom tak mendukung
  long-press tanpa bedah invasif; jujur dicatat).
- `pindahGrup` REUSE `updateElementPosition` per elemen (jepit +
  sirkulasi + kunci per elemen) — tanpa jalur gerak baru.
- Panel grup: jumlah + nudge 4-arah (0.02) + kunci + hapus + bubar.
  Seret-bersama via sentuh kanvas = lanjutan (butuh ubah detector).
- Rotasi: slider 0-360 di panel satuan → `updateElementRotation` yang
  ADA + jepit 0-360 di VM; RAB tak tersentuh (rotasi bukan input RAB).
- `kunciGrup` deterministik (set true semua), bukan toggle.

## Koreksi asumsi tes (bukan kode)

- Butir 5 sempat merah: posisi uji x=0.9 DITOLAK sirkulasi (tepi kanan
  x>=0.86 = zona larangan tangga/pintu) — kode benar menolak. Tes
  dipindah ke tepi kiri (jepit 0.05); kode produksi utuh.
- Butir 12: gestur geser slider tak stabil di Robolectric — kontrak
  nilai 0-360 dijamin butir VM 9; compose hanya pastikan tampil.

## File

- Baru: `ui/canvas/PanelGrup.kt` (PanelGrup + BarisPutar),
  `GrupRotasiTest.kt` (tes).
- Ubah: `ui/LandscapeViewModel.kt` (selectedIds + modeGrup +
  toggle/set/bubar/pindah/hapus/kunci + jepit rotasi),
  `ui/canvas/LandscapeCanvasView.kt` (tap mode-grup + panel grup +
  sakelar + baris putar), `MainActivity.kt` (6 callback grup).

## Verifikasi sentuh POCO (tertunda slot)

Alur tap/nudge/geser-slider butuh perangkat — milik jcode;
menyusul slot. Kuota 0.
