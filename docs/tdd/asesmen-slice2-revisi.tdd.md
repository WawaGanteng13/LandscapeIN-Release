# Eksekusi asesmen opsi 1 — slice 2: revisi-mask jalur chat

Tanggal: 26 Nov 2026. Kuota 0. Perangkat belakangan (POCO jcode).

## Status: GREEN (4/4) + suite penuh 562/562, 0 gagal

## Vonis dieksekusi (asesmen butir 8)

`renderLanjutan` full-image tanpa mask; janji "pixel identical" hanya
prompt. Komposit bermask ada tapi revisi chat tak memakainya.

## RED (RevisiMaskTest, ditulis dulu)

4 butir: rencana bawa mask tandai; tanpa polygon = null +
peringatan; komposit luar-mask identik; mask pakai dilasi zona.
RED terverifikasi: kompilasi gagal `Unresolved rencanakanBermask`
(sebelum implementasi) — sekaligus menjelaskan 1 run suite gagal
di tengah slice 1 (RED tertulis sebelum GREEN, jujur).

## GREEN

| # | Butir | Hasil |
|---|-------|-------|
| 1 | rencana bermask bawa mask tandai | PASS |
| 2 | tanpa polygon: null + peringatan "seluruh gambar" | PASS |
| 3 | komposit: dalam revisi, luar identik dasar | PASS |
| 4 | mask revisi pakai dilasi zona §3 | PASS |

## Perubahan

- `ai/render/RevisiDelta.kt`: `Rencana.mask: Bitmap?` (default null,
  kompatibel); `PERINGATAN_TANPA_MASK`; `rencanakanBermask()` (mask
  via MaskZona + dilasi MaskGanti; <3 titik = null).
- `ui/chat/ChatStudioScreen.kt`: `jalankanRevisi` pakai
  rencanakanBermask(polygonAreaTanam); Sukses + mask → komposit
  feather-8 sebelum tampil + catat; tanpa mask → teruskan lama +
  teks peringatan (tag `chat_revisi_tanpa_mask`); peringatan
  dibersihkan saat render baru. Tanpa ubah backend/API.
- Reuse penuh: MaskZona, MaskGanti.dilasiUntukLebar,
  KompositRevisi.gabung. Tanpa duplikasi.

## Regresi

Suite penuh hijau (termasuk KonsistensiRevisiTest + F3UiTest).
