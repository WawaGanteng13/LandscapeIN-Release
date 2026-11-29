# TDD Follow-up Reset Tetangga Per-Proyek (bugfix-chat)

Tanggal: 2026-11-26
Pelaksana: worker bugfix-chat (follow-up lane sama, putusan lead).
Batasan: tanpa commit/push, tanpa POCO/adb, tanpa ubah kode di luar jalur reset chat.
Kuota 0 (murni JVM + Robolectric sdk 34, bitmap sintetis).

## Putusan skop (lead)

Semua state tetangga MASUK `resetChatUntukProyek`, bukan lane baru. Alasannya:
semuanya transien per-proyek dan tak boleh bocor ke proyek baru.
`recalculateQuotation` yang sudah ada mengisi ulang tampilan; tidak ada
logika hitung ganda di fungsi reset.

## RED per kelompok (satu uji baru tiap kelompok, gagal tepat di titik reset)

`ProjectSwitchTest` 5 -> 9 uji. Setiap uji baru RED dulu:

1. Composer draft `ganti_proyek_mengosongkan_draf_komposer`: isi
   keinginanChat/templateTerpilihId/referensiUri, ganti proyek, harap
   kosong/null. RED: `ComparisonFailure` baris keinginanChat.
2. Seleksi `ganti_proyek_membubarkan_seleksi_grup`: tambah 1 tanaman
   (perlu `setujuiRenderUntukUji` karena kanvas terkunci), mode grup on,
   ganti proyek, harap seleksi bubar + mode mati.
   RED: `AssertionError` selectedIds.
3. Quotation-display `ganti_proyek_membersihkan_tampilan_kuotasi`: tambah
   1 tanaman, `ensureProposalNumber` (korutin; uji tunggu 2 dtk lalu
   pastikan nomor terisi), lampirkan render, ganti proyek, harap nomor
   kosong + lampiran null, lalu `refreshQuotation` menghitung ulang.
   RED: `ComparisonFailure` baris proposalNumber.
4. Overlay `ganti_proyek_menutup_overlay_tahap_dan_ganti`: 1 zona TANAM +
   `mulaiTahapZona` + 1 tanaman + `mintaGantiAi`, pastikan kedua overlay
   non-null, ganti proyek, harap keduanya null.
   RED: `AssertionError` baris tahapZona.

## GREEN (hanya jalur reset)

`LandscapeViewModel.resetChatUntukProyek()` diperluas, tetap satu fungsi:

- Kelompok 1: `keinginanChat = ""`, `templateTerpilihId = null`,
  `referensiUri = null`.
- Kelompok 2: `selectedIds = emptySet()`, `selectedElementId = null`,
  `modeGrup = false`.
- Kelompok 3: `quotationSummary = null`, `proposalNumber = ""`,
  `renderLampiranUri = null`, lalu panggil `recalculateQuotation()` yang
  sudah ada (tanpa logika hitung baru) sebelum `persistSession()`.
- Kelompok 4: `tahapZona = null`, `gantiAi = null`.

`pilihProyekAktif` tidak diubah lagi: ia sudah memanggil reset di baris
pertama sehingga `buatProyekBaru`/`hapusProyek` yang mendelegasikan ikut
tercakup, termasuk cabang in-memory tanpa repo.

## Hasil uji

- `ProjectSwitchTest`: 9/9 PASS (XML Gradle).
- Tetangga langsung: `TabNavigasiTest` 5/5 hijau, `ChatTerpaduTest` 5/5
  hijau (rerun final dengan kode akhir).
- Suite penuh `./gradlew :app:testDebugUnitTest --offline`:
  BUILD SUCCESSFUL, 88 suite / 556 uji, failures=0 errors=0 (agregat XML
  Gradle di `app/build/test-results/testDebugUnitTest/`).
- Tanpa commit/push (batasan tugas). Tanpa POCO/adb: verifikasi fisik
  switch + kill-restore antar proyek MENUMPANG uji yang sudah antre —
  tidak dipakai slot sendiri.
