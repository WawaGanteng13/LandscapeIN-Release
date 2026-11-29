# Eksekusi asesmen opsi 1 — slice 3: kunci + health-check model

Tanggal: 26 Nov 2026. Kuota 0 (models.get gratis; tes transport palsu).
Perangkat belakangan (POCO jcode).

## Status: GREEN (8/8) + suite penuh 562/562, 0 gagal

## Vonis dieksekusi (asesmen butir 9+10)

Model hardcoded tanpa health-check (2.0 mati mematikan fitur
diam-diam, terverifikasi T1); satu kunci dev tak layak multi-mitra.

## RED (ModelSehatTest, ditulis dulu)

8 butir: registry image/teks, cekModel hidup/mati/putus, cache
harian, fallback 404→sukses, 404-ganda gagal jujur, lapor mati
tulis pesan, lapor sehat diam. RED: kompilasi gagal
`Unresolved ModelSehat` + `modelTerakhirDipakai`.

## GREEN

| # | Butir | Hasil |
|---|-------|-------|
| 1 | registry image primer lite + cadangan | PASS |
| 2 | registry teks 3.8 tak tersentuh | PASS |
| 3 | cekModel 200/404/putus | PASS |
| 4 | cache harian hemat panggilan | PASS |
| 5 | 404 primer → fallback sukses + model tercatat | PASS |
| 6 | 404 ganda → Gagal sebut model | PASS |
| 7 | lapor mati tulis pesan sebut nama | PASS |
| 8 | lapor sehat diam | PASS |

## Perubahan

- `ai/ModelSehat.kt` (baru): MODELS_IMAGE (lite + 2.5 s.d. Mar 2027),
  MODELS_TEXT (3.8 saja — tanpa cadangan jujur), cekModel,
  cekSemua + cache 24 jam in-memory.
- `ai/render/GeminiImageBackend.kt`: `modelTerakhirDipakai`;
  404 → 1x fallback sekunder (semua 4 jalur render); URL ikut model
  aktif; `cekKesehatan()` GET riil (klien + kunci existing).
- `ui/LandscapeViewModel.kt`: `laporanModelMati()` (pesan jujur /
  diam bila sehat).
- `MainActivity.kt`: LaunchedEffect sekali per sesi (mock → skip).
- Kontrak diubah transparan: `404 tidak dicoba ulang` →
  `404 fallback sekali ke model cadangan` (perilaku lama = temuan
  asesmen yang sedang diperbaiki; disetujui opsi 1).
- Kunci per-mitra server-side: TETAP di proxy-cutover Desember
  (di luar slice kode-app ini); slice ini = health + fallback.

## Regresi

Suite penuh hijau.
