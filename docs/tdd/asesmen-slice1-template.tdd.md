# Eksekusi asesmen opsi 1 — slice 1: template inspirasi-SAHAJA

Tanggal: 26 Nov 2026. Disetujui: pemilik via Pororo (opsi 1).
Aturan: tanpa commit/push; kode dulu, perangkat belakangan (POCO jcode).

## Status: GREEN (3/3) + suite penuh 562/562, 0 gagal

## Vonis dieksekusi (asesmen butir 1)

Prompt template mendikte spesies Latin + lampu eksak ke model —
pelanggaran frontal direktif "template = inspirasi visual SAJA".

## RED (TemplateInspirasiTest, ditulis dulu)

3 butir: tanpa 10 nama Latin, tanpa 5 frasa lampu eksak, jiwa visual
+ steril bertahan. RED terverifikasi: 2/3 gagal sebelum rewrite.

## GREEN

| # | Butir | Hasil |
|---|-------|-------|
| 1 | prompt tanpa nama latin spesies | PASS |
| 2 | prompt tanpa dikte lampu eksak | PASS |
| 3 | jiwa visual + steril tiap gaya | PASS |

## Perubahan

- `ai/render/RenderStyleTemplate.kt`: 8 prompt ditulis ulang —
  mood + geometri + cahaya dipertahankan verbatim; klausa spesies/
  kultivar/lampu diganti istilah generik (tree, hedge, grass,
  garden light). Palet `paletTanamanIds` TAK berubah (tetap saran
  chip awal + gate anti-halusinasi — peran jujur, bukan pakem).
- `assets/render_templates.json`: 8 prompt disinkron IDENTIK
  (diwajibkan AiRenderFoundationTest:181).
- Jumlah: pra-render tetap area-based dari palet saran (user
  konfirmasi); pasca-kunci dari AI + gabung hitungan-ganda.
  Tak ada jalur jumlah yang diubah di slice ini.

## Regresi

Suite penuh hijau termasuk AiRenderFoundationTest (non-blank,
photorealistic, preserve, palet valid, mirror identik).
