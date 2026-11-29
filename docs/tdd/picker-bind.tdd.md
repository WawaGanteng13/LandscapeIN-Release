# TDD Picker-Bind: URI Picker -> Pratinjau Komposer (bugfix-chat)

Tanggal: 2026-11-26
Pelaksana: worker bugfix-picker-bind.
Batasan: tanpa commit/push, tanpa POCO/adb (fisik menumpang antrean), tanpa ubah kode di luar jalur picker-bind.
Kuota 0 (murni JVM + Robolectric sdk 34, penyalin palsu).

## Audit 3 hipotesis

- (a) URI picker tanpa persistable permission: TERBUKTI. `PickVisualMedia` dipakai di `MainActivity` (foto lahan + referensi) tanpa satu pun `takePersistableUriPermission` di seluruh main (grep nol). Izin baca picker bersifat sementara: URI mentah di `customImageUri`/`referensiUri` selamat di snapshot + `SavedStateHandle`, tapi `openInputStream` gagal pasca restart/kill-app. Gejala cocok: pratinjau kosong + backend balas "Foto lahan tidak terbaca".
- (b) Snapshot-restore menimpa URI segar: GUGUR sebagai penimpa. `restoreChatSession` hanya jalan di `init` dan menulis nilai yang baru saja `persistSession` tulis saat pick. Tidak ada penimpa basi dalam sesi.
- (c) Gating tandaiAktif/kartu basi: GUGUR sebagai akar. `tandaiAktif=false` awal justru menampilkan foto di bubble user (`ChatStudioScreen` 361); gating hanya memindahkan foto ke editor tandai, bukan menghilangkannya.

## RED

`PickerBindTest` 3 uji (baru, kompilasi gagal dulu = API belum ada):

- `pasang_foto_menyimpan_salinan_milik_aplikasi`: `selectBackground` + penyalin palsu wajib isi `fotoLahanPath`.
- `relaunch_dengan_uri_mentah_basi_tetap_bisa_render`: VM baru dari snapshot (penyalin null, URI basi) tetap `bisaRender()` via salinan.
- `tanpa_penyalin_perilaku_lama_tetap_jalan`: tanpa penyalin, jalur lama via `customImageUri` tetap hijau.

## GREEN (hanya jalur picker-bind)

- `LandscapeUiState.fotoLahanPath: String?` (default null, kompatibel).
- `LandscapeViewModel(penyalinFoto: ((String, Uri) -> String?)? = null)`: `selectBackground("custom", uri)` menyalin ke path milik aplikasi (id proyek aktif, fallback demo), simpan ke state + snapshot (save/restore otomatis). Foto baru menimpa, tipe non-custom membersihkan.
- `bisaRender()` = URI mentah ATAU salinan ada.
- `ChatSessionSnapshot.fotoPath` + JSON `FileSessionStore` (kunci `fotoPath`, default null).
- `LandscapeViewModelFactory`: `penyalinFoto` produksi = `FotoProyekStore.salin(appContext, proyekAktif, uri)?.workingPath`, gagal = null.
- `ChatStudioScreen`: `fotoTerpasang` menghitung salinan; pratinjau tetap tampil walau URI mentah basi.

## Hasil uji

- `PickerBindTest`: 3/3 PASS.
- Tetangga: `SessionRestoreTest` 3/3, `KillAppRestoreTest` 3/3, `RenderPersistTest` 3/3, `ChatTerpaduTest` 5/5, `ProjectSwitchTest` 9/9, `PersistenceTest` 7/7 hijau.
- Suite penuh `./gradlew :app:testDebugUnitTest --offline`: BUILD SUCCESSFUL, 89 suite / 559 uji, failures=0 errors=0 (XML Gradle).
- Tanpa commit/push (batasan tugas). Tanpa POCO/adb: verifikasi fisik pratinjau + render pasca restart MENUMPANG antrean yang sudah ada, tidak pakai slot sendiri.
