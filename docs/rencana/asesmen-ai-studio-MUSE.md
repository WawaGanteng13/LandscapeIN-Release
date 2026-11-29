# Asesmen Warisan AI Studio — Domain AI/Render/Prompt/Identifikasi/Kanvas (muse)

Tanggal: 24 Nov 2026. Sifat: ANALISIS SAJA, tanpa ubah kode.
Patokan: 10 butir tujuan (`05-knowledge/keputusan/2026-11-22-...-tujuan-utama-dan-otorisasi-rombak.md`)
+ masukan Gemini vault (`2026-11-23-gemini-fidelitas-render-kanvas.md`,
`2026-11-23-gemini-systeminstruction-mask-code.md`,
`2026-11-23-gemini-chat-canvas-history.md`).
Direktif pemilik: template = inspirasi visual SAJA (bukan pakem instruksi);
kanvas = cermin render; prompt dari foto + intent.

Legenda vonis: PERTAHANKAN (sesuai tujuan, biarkan) / ADAPTASI (ubah bentuk,
ganti perilaku) / BUANG (hapus). Estimasi: S (<=0,5 hari) / M (0,5-2 hari) /
L (>2 hari). Estimasi = kerja kode + TDD, tanpa validasi live.

## Tabel asesmen

### 1. Template sebagai pakem prompt (spesies didikte template)

- FAKTA: `ai/render/RenderStyleTemplate.kt:46-128` — 8 prompt Inggris panjang
  menyebut spesies Latin eksak (mis. Terminalia mantaly, Arachis pintoi).
  `ai/render/GeminiImageBackend.kt:446-455` `rakitPrompt` menaruh prompt
  template DULUAN, catatan user ditempel belakangan (dibatasi 500 char).
  `ui/ai/PreRenderQuantities.kt:44` jumlah pra-render diambil dari palet
  template (`paletTanamanIds`), bukan dari foto/intent.
- Lawan tujuan: butir 2 (input foto + prompt + tandai) dan 3 (presisi sesuai
  keinginan); direktif template = inspirasi SAJA dilanggar — template kini
  pakem instruksi + pakem jumlah.
- Vonis: ADAPTASI. Turunkan template jadi gaya visual: hapus klausa spesies
  dari 8 prompt (sisakan mood/geometri/cahaya), jumlah pra-render dari
  identifikasi terkunci (sudah ada jalurnya). M (8 prompt + rewire jumlah + TDD).

### 2. Fallback template diam-diam

- FAKTA: `ui/ai/AiSiteAnalysisDialog.kt:282`
  `templateTerpilihId ... templates.first().id` (default tanpa label);
  `ui/ai/PreRenderQuantities.kt:45` `?: ALL.first()` (id asing = gaya
  pertama, diam-diam). BUKAN gate-kirim (itu sudah jujur, lihat butir 4).
- Lawan tujuan: butir 3 (presisi) — user bisa dirender dengan gaya yang tak
  pernah dipilihnya, tanpa tahu.
- Vonis: BUANG. Rute semua default lewat `IkutReferensi` (belum-pilih =
  minta pilih, bukan comot pertama). S.

### 3. Foto contoh bawaan sebagai fallback tampilan

- FAKTA: `R.drawable.yard_modern_front` dipakai sebagai fallback di
  `ui/ai/RenderDuluFlow.kt:74`, `ui/canvas/LandscapeCanvasView.kt:144`,
  `ui/community/CommunityGalleryView.kt:209`. Keluhan user terverifikasi:
  "tiba-tiba ada foto lahan seseorang".
- Lawan tujuan: butir 2 (foto user sendiri) — foto orang lain merusak
  kepercayaan + geometri (kanvas dikalibrasi ke foto asing).
- Vonis: BUANG dari jalur produksi; pertahankan HANYA sebagai fixture tes
  mock (Lintasan A memakainya jujur). Ganti empty-state jujur ("pasang foto
  lahan dulu"). S (3 titik + empty-state + TDD).

### 4. Gate kirim + default gaya "(otomatis)"

- FAKTA: `ui/ai/IkutReferensi.kt:36-54` — template eksplisit menang,
  referensi tanpa template = ikut-referensi, keduanya kosong = belum-pilih
  (default hanya di id-efektif, tak ditulis ke state, chip "(otomatis)"
  terlihat di `ui/chat/ChatStudioScreen.kt:189`).
- Selaras tujuan: butir 2/3 — jujur, teruji (GayaDefaultTest/UiTest).
- Vonis: PERTAHANKAN. Tanpa estimasi.

### 5. Mock backend

- FAKTA: `ai/render/MockAiRenderBackend.kt` — placeholder berlabel jujur
  "(mock - bukan hasil AI)", kuota + latensi tiruan, titik injeksi tes.
  TODO rilis di header: hapus dari build rilis (belum dieksekusi).
- Seluruh TDD + Lintasan A berdiri di atasnya; label jujur selaras butir 3.
- Vonis: PERTAHANKAN untuk dev/tes; eksekusi TODO strip-rilis saat
  Rilis build-config (tugas terpisah task_2c781bbe5d39). Tanpa estimasi
  di ronde ini.

### 6. Sprite-swap berlabel "in-painting"

- FAKTA: `ui/canvas/LandscapeCanvasView.kt:511-514` testTag
  `in_painting_swap_button` — nama warisan; alurnya kini membuka dialog
  Ganti-AI (`MainActivity` → `mintaGantiAi`) dan inpainting beneran
  (`renderGanti` + komposit) sudah ada. Label user ("Ganti") jujur.
- Lawan tujuan: butir 4/5 secara NAMA saja (kode menyesatkan pembaca;
  user sudah benar).
- Vonis: ADAPTASI. Ganti nama testTag + contentDescription jadi
  ganti-ai (tanpa ubah perilaku). S (rename + sesuaikan tes).

### 7. addPlantToCanvas acak-tengah

- FAKTA: `ui/LandscapeViewModel.kt:735-748` — posisi awal acak ±5% di
  sekitar (0.45, 0.60). Jalur identifikasi-apply TIDAK memakai ini
  (memakai `PenempatanBbox.tempatkan` + `IsiKlaster.ubin`, deterministik,
  `LandscapeViewModel.kt:1542-1552`); acak hanya untuk tambah-manual
  katalog + perintah NL.
- Selaras tujuan: butir 4 (cermin render) dijamin jalur F1; jitter manual
  mencegah susun-beku dan tak merusak presisi render.
- Vonis: PERTAHANKAN (dokumentasikan: manual-add saja). Tanpa estimasi.

### 8. renderLanjutan full-image tanpa mask

- FAKTA: `ai/render/GeminiImageBackend.kt:173-222` — revisi mengirim seluruh
  gambar + instruksi teks, tanpa mask; klausa "keep every other pixel
  identical" hanya janji prompt. `KompositRevisi.gabung` bermask ADA tapi
  pemanggil bermask hanya Ganti-AI/F3-UI; revisi chat tak memakainya.
- Lawan tujuan: butir 3 (presisi) + blueprint Gemini §3 (compositing sisi
  app wajib) + §4 (delta-edit dari render disetujui — base sudah benar,
  mask belum).
- Vonis: ADAPTASI. Rute revisi lewat mask bila zona/tandai tersedia
  (reuse `MaskZona` + `KompositRevisi`); tanpa mask = perilaku kini +
  peringatan jujur "revisi seluruh gambar". M.

### 9. Model hardcoded tanpa health-check (knowledge cutoff)

- FAKTA: `ai/IdentifikasiVision.kt:19` `MODEL_IDENTIFIKASI = "gemini-3.8-flash"`;
  `ai/render/GeminiImageBackend.kt:665` `MODEL_GEMINI_IMAGE = "gemini-2.5-flash-image"`.
  Riwayat terverifikasi: 2.0-flash mati (404) mematikan identifikasi 2x
  tanpa pesan jelas sebelum T1; 2.5-teks ditolak untuk kunci baru.
  Tak ada cek versi/fallback model di kode.
- Lawan tujuan: butir 3/6 (presisi + kenali) — model mati = fitur mati diam-diam.
- Vonis: ADAPTASI. Pusatkan konstanta + health-check saat start (panggil
  murah `models/get`, cache harian) + pesan jujur "model X mati, hubungi
  admin" + fallback model sekunder terdaftar. M.

### 10. Kunci API di BuildConfig (local.properties)

- FAKTA: `app/build.gradle.kts:4-11,40-43` kunci dev dari `local.properties`
  (gitignored) → `BuildConfig.GEMINI_API_KEY`; dibaca di
  `ai/render/RenderBackendFactory.kt:37` dan `ui/LandscapeViewModel.kt:1513`.
  Proxy Cloud Function SUDAH terdeploy (standalone, tanpa cutover).
- Lawan tujuan: butir 10 (model MITRA — satu kunci dev tak bisa dipakai
  multi-tenant; kunci di APK bisa diekstrak) — bukan masalah demo/beta.
- Vonis: ADAPTASI. Beta: pertahankan (cukup + jujur via mock). Pra-rilis:
  cutover proxy (factory → endpoint proxy + kunci per-mitra server-side).
  M (cutover + kunci-per-mitra + TDD; proxy-nya sudah ada).

### 11. Skema JSON + systemInstruction tersebar

- FAKTA: skema SUDAH ada untuk teks: `SKEMA_SPESIES`
  (`IdentifikasiVision.kt:25`), `SKEMA_DETEKSI` (`DeteksiVision.kt:31`),
  `SKEMA_ESTIMASI` (`EstimasiTanam.kt:26`), dipakai dengan fallback
  defensif. YANG HILANG: `systemInstruction` tunggal (§1 vault —
  kosakata exact-string, anti-slop, kunci cahaya) — klausa tersebar di
  `rakitPrompt`/`rakitPromptRevisi`/`rakitPromptGanti`/prompt tahap;
  panggilan gambar tak bisa pakai response_schema (keterbatasan API,
  bukan bug).
- Lawan tujuan: butir 3/6 — drift prompt antar-jalur menggerus presisi
  dan konsistensi kosakata katalog.
- Vonis: ADAPTASI. Adopsi §1 sebagai konstanta `systemInstruction`
  tunggal + audit tiap prompt menghapus duplikat. S-M (sebut S+:
  0,5-1 hari).

## 3 temuan terbesar

1. Template = pakem (butir 1): prompt template mendikte spesies + jumlah —
   pelanggaran paling frontal atas direktif pemilik. ADAPTASI M.
2. Revisi tanpa mask (butir 8): satu-satunya jalur gambar utama yang belum
   ikut §3 — sumber drift visual antar-revisi. ADAPTASI M.
3. Kunci tunggal + model tanpa health-check (butir 9+10): rapuh operasional
   + memblokir model mitra (butir 10). ADAPTASI M+M.

## Total estimasi

- S: butir 2, 3, 6 (3 × ≤0,5 hari) = ±1 hari.
- S+: butir 11 = ±0,5-1 hari.
- M: butir 1, 8, 9, 10 (4 × 0,5-2 hari) = ±2-8 hari, tengah ±4 hari.
- TOTAL TENGAH: ±6 hari-dev kode + TDD, tanpa validasi live.
- PERTAHANKAN (tanpa kerja): butir 4, 5, 7.

## Bukan bagian ronde ini

Eksekusi menunggu sintesis konsorsium + approval pemilik (spec). Live
validation, cutover proxy, dan Rilis build-config adalah tugas terpisah
yang sudah antre.
