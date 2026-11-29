# TDD Evidence — merge malam 27 Nov: 5 lane ke integrasi `merge/malam-27nov`

- **Basis**: `main` @ `ee8712f` (CI: debug.keystore + gradlew +x + SDK bawaan runner).
- **HEAD integrasi**: `8a47eae3a2e4c20f76cde67ebdab653328f1e3f3` (branch `merge/malam-27nov`, worktree `D:/OrcaMain/LandscapeIN/integrasi-malam`).
- **Perintah task**: STOP worker dulu (dilakukan koordinator; worker ini hanya merge), merge ke branch integrasi berbasis main HEAD tanpa ubah ref main langsung, full suite hijau + evidence, build DEBUG APK tanpa install, tanpa push origin, komit merge hanya di branch integrasi.
- **Dikecualikan ronde 2**: prompt-label (gagal gate), live-retry (scope belum gate), tandai-inline (belum selesai), tenant-cutover (belum ada kode).

## Temuan lapangan (penting, jujur)

- Hanya **2 dari 5 lane punya commit**: `bugfix-chat` (4 commit di atas main) dan `asesmen-main` (`7c28d03`, 1 commit). Tiga lane lain (`ui-ux-lane`, `fotocheck-orang`, `rab-default`) tip-nya masih sama dengan main — kerja nyata masih **uncommitted di worktree masing-masing**.
- Karena batas "tanpa commit ke branch lane" justru melarang menormalkan lane dulu, isi uncommitted itu saya bawa ke integrasi via `git diff HEAD` (file tracked) + `git apply --3way --index`, lalu file baru disalin eksplisit dan dikomit di branch integrasi. Patch helper dihapus setelah dipakai (`patch-ui-ux-lane.diff`, `patch-fotocheck-tracked.diff`), bukan bagian hasil.
- Daftar uncommitted yang sengaja **TIDAK** dibawa (bukan bagian lane, sesuai batas): worktree bugfix-chat punya `AreaTanamOverlay.kt` + `ChatStudioScreen.kt` termodifikasi, `TandaiInlineTest.kt`, folder `bukti-fisik-bugfix/`, `tools/overlay*.py` — itu sisa kerja tandai-inline yang dikecualikan, jadi tetap di worktree asal.
- Daftar isi tiap worktree lane tersimpan di `%TEMP%\inv-{bugfix-chat,ui-ux,fotocheck,rab}.txt` mesin ini sebagai jejak audit (bukan artefak repo).

## Urutan merge (5/5 masuk, 0 konflik, 0 marker)

| # | Lane | Cara | Isi | Konflik |
|---|------|------|-----|---------|
| 1 | `WawaGanteng13/bugfix-chat` | `merge --no-ff` commit `144f5fa` | 20 file: reset chat + tetangga per proyek, picker bind/consume, foto lahan tahan restart + 4 tdd | tidak ada |
| 2 | `WawaGanteng13/ui-ux-lane` | tip = main, jadi `diff HEAD` + `apply --3way --index` + salin file baru, komit `928b070` | 7 file tracked (MainActivity, LandscapeViewModel, SetujuDuaDialog, CanvasControlsBar, ChatStudioScreen, KartuSetujuDua, WorkflowStepperBar) + 6 uji baru (IdentifikasiEdit, KartuSetujuDuaEdit, KartuSetujuDuaHarga, LabelAr, StepperVisibilitas, ui/components/TahapStudio) + 5 tdd u1-u5 | tidak ada (dry-run `--check --3way` bersih) |
| 3 | `WawaGanteng13/fotocheck-orang` | tip = main, jadi `diff HEAD` + `apply --3way --index` + `FotoCheckOrangTest.kt` dari staged (`git show :path`), komit `b83f99c` | MainActivity, FotoCheck, DialogFotoBurukTest, FotoCheckPesanTest, FotoCheckOrangTest (baru), tdd fotocheck-orang | tidak ada |
| 4 | `WawaGanteng13/rab-default` | tip = main, murni file baru disalin, komit `3a63b0c` | `RabDefault.kt` + `RabDefaultTest` + tdd rab-default | tidak ada (tanpa file bersama) |
| 5 | `WawaGanteng13/asesmen-main` | `merge --no-ff` commit `7c28d03` | 16 file: template inspirasi-SAHAJA, revisi bermask, ModelSehat + 3 uji + 3 tdd slice | tidak ada (auto-merge ort: MainActivity, LandscapeViewModel, ChatStudioScreen) |

- Pasca-merge: `git status --short` bersih, `grep "<<<<<<<"` di `app/` dan `docs/` kosong (exit 1 = tidak ada marker).
- Urutan terbukti di `git log --oneline`: `8a47eae` (5) `<- 3a63b0c` (4) `<- b83f99c` (3) `<- 928b070` (2) `<- 222067b` (1).

## Verifikasi: full suite HIJAU

- Perintah: `gradlew.bat testDebugUnitTest --console=plain` di worktree integrasi (rerun; run pertama gagal parsing `&&` di cmd.exe, bukan kegagalan kode).
- Hasil: `BUILD SUCCESSFUL in 6m 49s`, exit 0. Log: `%TEMP%\merge-malam-tests.log`.
- XML: `app/build/test-results/testDebugUnitTest/TEST-*.xml` = **101 file**, semua `failures="0" errors="0" skipped="0"`. Total tes: **610** (jumlah atribut `tests` per suite via PowerShell, terverifikasi). Tidak ada failure/error/skipped sama sekali.
- Rincian suite baru dari lane (semua hijau di gabungan): FotoCheckOrangTest 4, RabDefaultTest 8, IdentifikasiEditTest 6, KartuSetujuDuaEditTest 2, KartuSetujuDuaHargaTest 3, LabelArTest 2, StepperVisibilitasTest 2, TahapStudioTest 4, ModelSehatTest 8, RevisiMaskTest 4, TemplateInspirasiTest 3, ChatKirimTap/Picker/ProjectSwitch (bugfix-chat) 5+3+4+9.
- Sesuai batas: tanpa POCO/adb, tanpa render AI, tanpa push origin, tanpa commit ke branch lane, tanpa ubah ref main (fast-forward main diserahkan ke lead/pemilik setelah hijau).

## Build DEBUG — SUKSES

- Perintah: `gradlew.bat assembleDebug --console=plain` di worktree integrasi, tanpa install.
- Hasil: `BUILD SUCCESSFUL in 2m 41s`, exit 0. Log: `%TEMP%\merge-malam-build.log`.
- Artefak: `D:/OrcaMain/LandscapeIN/integrasi-malam/app/build/outputs/apk/debug/app-debug.apk` (81.693.346 byte, 27 Nov 2026 11:03). HEAD saat build = HEAD evidence (`01c1ee5`), status bersih.

## Apa TERBUKA

1. Fast-forward `main` ke HEAD integrasi oleh lead/pemilik (di luar wewenang worker ini).
2. Normalisasi lane: komit uncommitted work ke `ui-ux-lane`, `fotocheck-orang`, `rab-default` oleh pemilik lane (worker ini dilarang commit ke lane).
3. Sisa uncommitted bugfix-chat (AreaTanamOverlay, TandaiInlineTest, bukti-fisik-bugfix, tools/overlay*.py) milik tandai-inline — tetap di worktree asal, bukan bagian merge ini.
4. Ronde 2 (prompt-label, live-retry, tandai-inline, tenant-cutover) di luar task ini.
5. Uji fisik POCO slot terpisah (dilarang di task ini).
