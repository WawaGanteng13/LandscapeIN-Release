# TDD Ganti-AI — inpainting mask + compositing (§3 blueprint)

Tanggal: 24 Nov 2026. Task: task_fffc700864c0. Kuota: 0 (JVM + fixture).
Acuan: `05-knowledge/2026-11-23-gemini-fidelitas-render-kanvas.md` §3
+ `05-knowledge/2026-11-23-gemini-systeminstruction-mask-code.md` §2-§3.

## Status: GREEN (11/11) + suite penuh 453/453, 0 gagal

## Konteks

Tombol Ganti hari ini = sprite-swap (`replaceElement`): gambar render
AI tidak berubah, hanya sprite kanvas. Ganti-AI membangun ganti-via-AI
beneran: mask area tanaman A → inpainting 3-gambar → komposit feather
di atas render terakhir yang disetujui.

## RED (GantiAiTest, ditulis dulu)

11 butir: kotak elemen invers-F1, jepit dilasi 15-30, raster mask
putih-di-hitam, perluasan dilasi, prompt locking, badan 3-inlineData,
mock kuota, komposit dalam/luar mask, dialog buka/batal, terap hasil
(elemen+RAB+history), dialog compose tampil + konfirmasi.

RED terverifikasi: kompilasi gagal `Unresolved reference 'GantiRequest'`,
`'MaskGanti'`, `'GantiAiDialog'` sebelum implementasi.

## GREEN

| # | Butir | Hasil |
|---|-------|-------|
| 1 | kotak elemen berpusat rasio, lebar invers F1 | PASS |
| 2 | dilasi 5% dijepit 15-30 | PASS |
| 3 | raster mask seukuran gambar, putih-dalam hitam-luar | PASS |
| 4 | dilasi memperluas putih | PASS |
| 5 | prompt kunci tetangga + jangkar mati + cahaya | PASS |
| 6 | badan ganti 3 inlineData + klausa locking | PASS |
| 7 | mock ganti kembali dasar + makan kuota | PASS |
| 8 | komposit: dalam = revisi, luar = identik dasar | PASS |
| 9 | minta/batal dialog | PASS |
| 10 | terap hasil: elemen + RAB naik + history + tutup | PASS |
| 11 | dialog compose: teks A/B + tombol Ganti via AI | PASS |

## Keputusan desain

- Mask = invers F1 (skala lawan acuan kategori, pusat di rasio
  elemen), bukan bbox tersimpan — elemen tak menyimpan bbox.
- Feather 6-10px di komposit (`KompositRevisi.gabung`, reuse arbeit
  konsistensi), bukan di mask — sesuai §3 (alpha compositing sisi app).
- `KUNCI_CAHAYA` = kalimat §5 verbatim, konstanta tunggal agar tahap
  bertahap nanti memakai kalimat persis sama.
- Prompt locking Inggris (meniru `rakitPromptRevisi`); label gambar
  "GAMBAR 1/2/3" sebagai part teks sebelum tiap inlineData.
- Referensi B = `realPhotoResId ?: drawableResId` katalog (crop tanpa
  teks/watermark dijamin kurasi aset, bukan kode).
- Fallback jujur di tiap titik gagal (tanpa base/referensi, Gagal,
  KuotaHabis) = sprite-swap lama — alur tak pernah buntu; bila backend
  mock, komposit = dasar (label mock tetap jujur).
- Turn history `templateId = "ganti-ai"`; `catatHasilRender` dipakai
  apa adanya (T3 tak disentuh).

## Koreksi asumsi tes (bukan kode)

Butir 10 sempat merah: tanaman fiktif `uji-*` tak masuk RAB karena
`calculateQuotation` memetakan `getPlantById` (tak dikenal = null =
skipped). Per kontrak kode yang benar, tes diperbaiki memakai dua
perdu internal katalog nyata (murah vs mahal) — kode produksi utuh.

## File

- Baru: `ai/render/MaskGanti.kt`, `ui/canvas/GantiAiDialog.kt`,
  `GantiAiTest.kt` (tes).
- Ubah: `ai/render/AiRenderBackend.kt` (GantiRequest + renderGanti
  default-tolak), `ai/render/GeminiImageBackend.kt` (override +
  rakitBadanGanti + TEMPLATE_GANTI), `ai/render/MockAiRenderBackend.kt`
  (override mock), `ui/LandscapeViewModel.kt` (GantiAiUiState +
  minta/batal/terapkan), `MainActivity.kt` (backendGanti + dialog +
  eksekusi + fallback).

## Validasi live (tertunda slot POCO)

Maks 2 render inpainting per spec — BELUM dipakai (kuota 0).
Perangkat milik jcode (D10); validasi fisik menyusul slot:
(1) ganti 1 perdu → luar mask piksel-identik, (2) rubrik §3.

## Staged-zones §5

Bukan bagian task ini (tugas terpisah, tidak dikerjakan).
