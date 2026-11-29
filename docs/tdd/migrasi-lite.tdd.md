# TDD Migrasi Lite — 2.5-flash-image -> 3.1-flash-lite-image

Tanggal: 25 Nov 2026. Model teks (3.8-flash) TAK tersentuh.
Prompt/systemInstruction TAK diubah (hanya ID model).

## Status: GREEN app+proxy, live parsial-jujur (proxy PASS, app TERTUNDA)

## RED

- App `MigrasiLiteTest`: `MODEL_GEMINI_IMAGE == lite` GAGAL sebelum
  ganti (1/2 merah); teks-utuh hijau.
- Proxy `test-model.js`: MODEL_IMAGE + tanpa-sisa-2.5 GAGAL sebelum
  ganti (exit 1).

## GREEN

| # | Butir | Hasil |
|---|-------|-------|
| 1 | app MODEL_GEMINI_IMAGE = lite 3.1 | PASS |
| 2 | app teks identifikasi tetap 3.8 | PASS |
| 3 | proxy MODEL_IMAGE lite + teks utuh + tanpa sisa | PASS (3/3) |
| 4 | proxy regresi sync 71/71 | PASS |
| 5 | suite app 536/536 hijau | PASS |

## Deploy proxy

- Redeploy gen2 nodejs22 asia-southeast2 (entry proxy, allUsers,
  env GCP_PROJECT+LOG_EXECUTION_ID dipertahankan): ACTIVE,
  updateTime 2026-11-25T13:20:27Z. Tanpa ubah logika.

## Live (MAKS 2, terpakai 1)

1. Proxy curl /v1/render (foto non-kritis ob-foto.jpg): HTTP 200,
   `model=gemini-3.1-flash-lite-image`, gambar 1024 wajar
   (geometri dipertahankan). PASS, kuota 1 gambar.
2. App via emulator: TERTUNDA-BLOKIR (0 render, tanpa bakar kuota).
   Kronologi jujur: AVD boot OK; attach picker macet (loop dialog cloud-media); kamera emulator tak
   menjepret (swiftshader, tanpa frame);
   1x ANR saat kirim tanpa log render (lingkungan, bukan kode —
   backend IO di Dispatchers.IO terverifikasi). POCO online tapi
   jcode AKTIF (file berubah + daemon stop) → tak disentuh.
   Bentuk REST app == proxy (builder sama, suite hijau) + live proxy
   PASS ⇒ risiko model rendah; bukti app-fisik ikut gladi/POCO slot.

## File

- `ai/render/GeminiImageBackend.kt:702` (konstanta + komentar).
- `landscapein-proxy/index.js:18` + `test-model.js` (baru).
- `MigrasiLiteTest.kt` (baru). Prompt F1/T1/deteksi: nol sentuh.
