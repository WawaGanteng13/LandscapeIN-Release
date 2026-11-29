# TDD Reset Chat saat Ganti Proyek (bugfix-chat)

Tanggal: 2026-11-26
Pelaksana: worker bugfix-chat (dispatch ganti-proyek, root lead di `pilihProyekAktif`).
Batasan: tanpa commit/push, tanpa POCO/adb, tanpa ubah kode di luar jalur reset chat.
Kuota 0 (murni JVM + Robolectric sdk 34, bitmap sintetis 4x4).

## Temuan (akar terkonfirmasi lead)

`LandscapeViewModel.pilihProyekAktif` me-reset `proyekAktifId` + `placedElements` +
`selectedElementId`, TAPI tidak menyentuh state chat: bubble render inline
(`statusRenderInline`/`templateHasilInline`/`renderInlineDisetujui`/`nomorDesainInline`/
`galatRenderInline`), approval lama (`renderDisetujui`), turns render (`riwayatRender`),
kartu SETUJU-2 (`identifikasi`/`identifikasiDikecualikan`/`tampilkanDialogSetuju2`),
dan kunci kebutuhan (`identifikasiTerkunci`). `buatProyekBaru` memanggil fungsi yang
sama sehingga kena juga. Hasil: riwayat chat proyek lama terbawa ke proyek baru.

Catatan skop (tidak diperluas): `riwayatRender` di UiState adalah in-memory murni
dan file T3 (`history.json` + PNG) bersifat global, bukan per proyek. Turns per
proyek di Room (`ChatTurnEntity` + `ChatTurnDao`) sudah ada skemanya tetapi belum
dihidrasi ke UiState, jadi "memuat turns proyek baru" = mulai dari kosong yang
bersih. Hidrasi turns per proyek adalah pekerjaan lanjutan di luar akar ini.

## RED

`ProjectSwitchTest` + 2 uji baru (5 total):

- `ganti_proyek_mengosongkan_bubble_dan_approval_inline`: tandai sukses + setuju +
  catat turn, lalu `pilihProyekAktif("prj-baru")`: status inline idle, disetujui
  false, nomor 0, template/galat null, turns kosong, approval lama false.
- `ganti_proyek_membersihkan_identifikasi_dan_kebutuhan`: terima + konfirmasi
  identifikasi, lalu ganti proyek: daftar/corentang/kunci/dialog bersih.

Hasil RED: 2 gagal tepat di titik reset yang belum ada
(`ComparisonFailure` status inline, `AssertionError` identifikasi). 3 uji lama hijau.

## GREEN (implementasi, hanya jalur reset)

1. `LandscapeViewModel.resetChatUntukProyek()`: cabut `SS_APPROVED`, panggil
   `resetRenderInline()` yang sudah ada, nol-kan `renderDisetujui`, `riwayatRender`,
   `identifikasi`, `identifikasiDikecualikan`, `identifikasiTerkunci`,
   `identifikasiBerjalan`, `tampilkanDialogSetuju2`; hapus file T3; `persistSession()`.
2. `pilihProyekAktif` memanggil `resetChatUntukProyek()` di baris pertama sehingga
   kedua cabang (in-memory tanpa repo + Room via korutin) dan `buatProyekBaru` /
   `hapusProyek` (yang mendelegasikan ke fungsi ini) tercakup.

## Hasil uji

- `ProjectSwitchTest`: 5/5 PASS (XML Gradle).
- Tetangga: `TabNavigasiTest` hijau, `ChatTerpaduTest` hijau.
- Suite penuh `./gradlew :app:testDebugUnitTest`: BUILD SUCCESSFUL, 88 suite,
  semua `failures="0" errors="0"` (XML Gradle di
  `app/build/test-results/testDebugUnitTest/`).
- Tanpa commit/push (batasan tugas). Tanpa POCO: verifikasi sentuh ganti proyek di
  perangkat + kill-restore antar proyek = TERBUKA, antre slot lead.
