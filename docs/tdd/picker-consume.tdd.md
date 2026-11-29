# TDD Picker-Consume: Display + Bitmap Render Utamakan Salinan (bugfix-chat)

Tanggal: 2026-11-26
Pelaksana: worker bugfix-picker-consume.
Batasan: tanpa commit/push, tanpa POCO/adb, tanpa ubah kode di luar jalur konsumsi foto.
Kuota 0 (murni JVM + Robolectric sdk 34; bitmap sintetis bila perlu).

## Celah (syarat tutup picker-bind)

`fotoLahanPath` sudah dipersist + dipakai gating, TAPI belum dipakai konsumsi:
(1) model tampil `fotoLahanUri` masih customImageUri mentah (basi pasca restart
-> AsyncImage gagal -> pratinjau tetap kosong); (2) sumber bitmap render tak
membaca `keFile(fotoLahanPath)`.

## RED

`PickerConsumeTest` 4 uji (kompilasi gagal dulu = API belum ada):

- `salinan_didahulukan_dari_uri_basi`: resolve murni utamakan `file://salinan/`.
- `tanpa_salinan_fallback_ke_uri_mentah`: tanpa berkas -> URI mentah sesi berjalan.
- `tanpa_foto_fallback_ke_mock`: tanpa foto -> mock per backgroundType.
- `render_memakai_string_salinan_bila_ada`: `fotoLahanUntukRender()` mentah vs
  `bacaSalinanAda=true` -> string `file://salinan/`.

Hasil RED: `Unresolved reference FotoLahanResolve` + `fotoLahanUntukRender`
(Gradle compileDebugUnitTestKotlin FAILED, sesuai TDD).

## GREEN (hanya jalur konsumsi foto)

- `FotoLahanResolve.pilihUriTampil(...)` murni: salinan > mentah > mock.
- `LandscapeViewModel.fotoLahanUntukRender(bacaSalinanAda)`: salinan bila ada,
  fallback mentah/mock. Dipakai fallback tahap-zona + ganti-AI.
- `ChatStudioScreen`: `fotoLahanUri` = `Uri.fromFile(keFile(fotoLahanPath))`
  bila berkas ada; komposer tandai menerima `fotoLahanUri` resolve.
- `AiSiteAnalysisDialog`: render dialog utamakan berkas salinan.
- `LandscapeCanvasView`: model kanvas utamakan berkas salinan.
- `ProposalExportDialog`: bitmap Sebelum utamakan berkas salinan.
- `RenderBackendFactory.pilihBackend(context)`: `muatGambar` baca `file://`
  langsung sebagai berkas (tahan URI basi), `content://` tetap Resolver.
- `MainActivity`: gate error/empty-state menghitung `fotoLahanPath`.

## Hasil uji

- `PickerConsumeTest`: 4/4 PASS.
- Suite penuh `./gradlew :app:testDebugUnitTest --offline`: BUILD SUCCESSFUL, 90 suite / 563 uji, failures=0 errors=0 (agregat XML Gradle di `app/build/test-results/testDebugUnitTest/`).
- Tanpa commit/push (batasan tugas). Tanpa POCO/adb: verifikasi fisik pratinjau
  + render pasca restart MENUMPANG antrean yang sudah ada, tanpa slot sendiri.
