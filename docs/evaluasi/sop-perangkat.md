# SOP Perangkat untuk Agen (POCO + Emulator)

Berlaku untuk semua agen konsorsium LandscapeIN. Tujuan: cepat, presisi, tanpa salah target.

## Perangkat

| Perangkat | ID | Untuk | Jangan untuk |
|---|---|---|---|
| POCO | `4660c95e` (23122PCD1G) | kamera asli, AR, E2E kunci-asli, visual final | regresi UI berulang (boros) |
| Emulator | AVD `LandscapeIN_API36` (API 36) | regresi UI, screenshot massal, foto uji via push | kamera asli, AR (tanpa ARCore), klaim visual final |

## Aturan targeting (ANTI SALAH TARGET — wajib)

- Perintah adb SELALU eksplisit: `adb -s 4660c95e ...`
- Bila 2 perangkat online, utamakan subcommand `orca emulator` (terikat sesi worktree, implisit benar) untuk tap/type/install/launch/permissions/ax/logcat.

## Hirarki baca (termurah dulu — dilarang loncat)

1. `orca emulator ax` → cari node + bounds. Untuk teks/state/label/tombol: cukup sampai sini + grep.
2. `uiautomator dump` hanya bila ax tak cukup.
3. Screenshot (`adb exec-out screencap`) HANYA untuk rubrik visual (fotorealistik, tanaman asli, layout, kanvas). DILARANG screenshot untuk baca teks.
4. Hapus file temp screenshot setelah dibaca. Jangan sisakan di repo/skills.

## Interaksi

- Koordinat dari bounds ax (normalisasi 0..1), JANGAN tebak. Verifikasi tiap aksi dengan ax ulang, bukan screenshot.
- Pre-grant permission (`emulator permissions` / `pm grant`) sebelum uji — jangan tunggu popup.
- Jangan `sleep` tetap; tunggu kondisi (idle/layout stabil). Timeout eksplisit bila perlu.
- Install: `install` + `launch` via emulator; `-r` bila reinstall; lewati install bila APK tidak berubah.

## Log & kuota

- logcat: sekali ambil (`-d`), filter PID/tag aplikasi. Jangan streaming.
- Kunci API asli: hitung tiap panggilan; catat di rubrik benchmark. Mock untuk alur.

## Pembagian kerja perangkat

- muse (eksekutor): POCO untuk B + AR; emulator untuk regresi UI.
- jcode (pemeriksa): verifikasi independen via ax/screenshot sendiri atas klaim muse.
- Moderator: spot-check visual independen sewaktu-waktu.
