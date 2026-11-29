# Evidence Bank Aset UI — batch-1 (10 aset)

Tanggal: 25 Nov 2026. Model: gemini-2.5-flash-image (REST langsung).
Kunci: local.properties (gitignored) — tak pernah dilog/dicetak/commit.
Kuota: 10 render gambar terpakai dari MAKS 12 (regen 0).
Palet: `ui/theme/Color.kt` (forest #1B4D3E, emerald #2D6A4F, sage
#52B788, krem #F6F1E7, terakota #BC6C25, emas #E6AF2E).
Format: JPEG 80, 1024x1024 (diunduh native lalu konversi lokal).

## Cara generate (bisa diulang)

Skrip sekali-pakai `tools/gen-ui-assets.ps1` (BUKAN bagian APK):
baca kunci saat jalan → POST generateContent (TEXT+IMAGE) →
decode inlineData → JPEG80 ≤1024px → catat
`tools/ui-assets-kuota.log` (nama + waktu + model, tanpa kunci).
Gaya bersama: flat vector, ruang kosong lega, tanpa teks/huruf/angka,
tanpa watermark, tanpa wajah/orang, tanpa fotorealisme.

## Daftar + verifikasi visual manual (tiap file dibuka)

| # | File | Slot | Cek |
|---|------|------|-----|
| 1 | empty-chat.jpg | empty-state chat | PASS: bubble + seedling, steril |
| 2 | empty-canvas.jpg | empty-state kanvas | PASS: easel + grid + trowel, steril |
| 3 | empty-project.jpg | empty-state proyek | PASS: folder + sprig, steril |
| 4 | empty-rab.jpg | empty-state RAB | PASS: kwitansi kosong + pot, steril |
| 5 | header-drawer.jpg | header drawer | PASS: bedeng + greenhouse, steril; 1:1 (crop tengah saat pakai) |
| 6 | header-inspirasi.jpg | header inspirasi | PASS: kartu kosong + monstera, steril; 1:1 (crop tengah saat pakai) |
| 7 | style-minimalis.jpg | thumbnail minimalis | PASS: pagoda + hedge + lampu, steril |
| 8 | style-tropis.jpg | thumbnail tropis | PASS: palem + kamboja, steril |
| 9 | style-zen.jpg | thumbnail zen | PASS: kerikil + batu + bambu, steril |
| 10 | style-kering.jpg | thumbnail kering | PASS: koral + pohon + pijakan, steril |

Steril = tanpa teks/huruf/angka, tanpa watermark, tanpa wajah.
Regen: 0 (semua lolos percobaan pertama).

## Catatan alat

- Pilot: konversi JPEG sempat gagal (handle file terkunci —
  perbaiki urutan dispose di skrip); file pilot tetap selamat dan
  terverifikasi sebagai JPEG 41KB.
- Model mengembalikan 1:1 walau diminta banner 16:9 — kedua header
  dicatat crop-tengah di manifest; batch-2 boleh minta ulang lanskap
  bila crop tak cukup.

## Manifest

`app/src/main/assets/ui/ui-assets.json` (nama, slot, prompt, model,
timestamp, ukuran, kuota). Batch-2 (tugas lanjutan): onboarding,
vertikal, balkon, rooftop, latar adaptif per gaya.

## Bukan bagian task ini

Pemasangan ke UI app (Fase 2, nol risiko demo — aset menganggur aman).
Tanpa commit/push.
