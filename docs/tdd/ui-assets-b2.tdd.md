# Evidence Bank Aset UI — batch-2 (12 aset)

Tanggal: 25 Nov 2026. Model: gemini-2.5-flash-image (REST langsung,
skrip `tools/gen-ui-assets.ps1` batch-1 reuse tanpa ubah).
Kunci: local.properties (gitignored) — tak pernah dilog/dicetak/commit.
Kuota batch-2: 12 render gambar dari MAKS 12 (regen 0 — semua lolos
percobaan pertama; tidak ada ruang regen tersisa).
Palet + gaya: sama batch-1 (flat vector, token Color.kt).
Format: JPEG 80, 1024x1024.

## Daftar + verifikasi visual manual (tiap file dibuka)

Onboarding (3):

| # | File | Slot | Cek |
|---|------|------|-----|
| 1 | ob-foto.jpg | slide 1: foto | PASS: HP tripod + bedeng, steril |
| 2 | ob-chat.jpg | slide 2: chat | PASS: bubble + seedling + wand, steril |
| 3 | ob-wujud.jpg | slide 3: wujud | PASS: split tanah/garden, steril |

Thumbnail gaya (3):

| # | File | Slot | Cek |
|---|------|------|-----|
| 4 | style-vertikal.jpg | gaya vertikal | PASS: wall panel + pot, steril |
| 5 | style-balkon.jpg | gaya balkon | PASS: railing + lampu, steril |
| 6 | style-rooftop.jpg | gaya rooftop | PASS: teras + payung, steril |

Latar adaptif (6, varian lebar BUKAN duplikat thumb):

| # | File | Slot | Cek |
|---|------|------|-----|
| 7 | latar-minimalis.jpg | latar minimalis | PASS: varian pohon+hedge, tengah |
| 8 | latar-tropis.jpg | latar tropis | PASS: varian rumpun daun, tengah |
| 9 | latar-zen.jpg | latar zen | PASS: varian sungai+batu+bambu, tengah |
| 10 | latar-kering.jpg | latar kering | PASS: varian pohon+koral, tengah |
| 11 | latar-vertikal.jpg | latar vertikal | PASS: varian rumpun gantung+lampu, tengah |
| 12 | latar-balkon.jpg | latar balkon | PASS: varian lingkup balkon malam, tengah |

Steril = tanpa teks/huruf/angka, tanpa watermark, tanpa wajah.
Catatan: model tetap keluarkan 1:1 walau diminta 16:9 — semua latar
subjek-tengah dengan margin lega (aman crop). Regen 0.

## Manifest

`ui-assets.json` diperbarui: 22 aset, kuota 22/24 gabungan.
Batch-2 selesai penuh — tidak ada sisa batch.

## BUTUH-SLOT

Verifikasi visual di POCO (tampil nyata per slot) menyusul slot
perangkat (milik jcode). Tanpa commit/push.
