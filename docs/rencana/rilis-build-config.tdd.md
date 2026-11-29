# Rilis build-config — AAB + signing + minify + 16KB + backup + versioning

Tanggal: 25 Nov 2026. Kuota: 0. Tanpa ubah kode fitur — build/config/manifest saja.
Tanpa commit/push. Keystore di LUAR repo.

## Fakta awal (terverifikasi)

- targetSdk 36, INTERNET+CAMERA+WRITE(maxSdk28), tanpa READ_MEDIA: OK.
- Signing rilis warisan AI Studio: env-atau-`my-upload-key.jks` di root —
  berkas TIDAK ADA di repo (rilis tak bisa build tanpa env).
- Minify OFF, proguard-rules.pro = template kosong (tanpa keep).
- backup_rules.xml + data_extraction_rules.xml = sampel komentar semua.
- debug.keystore ADA di root repo (warisan AI Studio, debug saja).

## 1. AAB

- Perintah: `.\gradlew.bat :app:bundleDebug` (bukti lokal) /
  `:app:bundleRelease` (rilis bertanda, butuh env keystore).
- Hasil: `app-debug.aab` 61,7 MB BUILD SUCCESSFUL (10 mnt); APK rilis
  minified 44,1 MB (dari 76 MB) BUILD SUCCESSFUL. Tanpa upload.
- Tanpa upload ke mana pun (patuh spec).

## 2. Signing

- Upload-keystore BARU: `C:\Users\USER\.keystore\landscapein-upload.jks`
  (di luar repo; JKS; RSA 2048; validity 9125 hari; alias `upload`;
  fingerprint SHA-256: 08:80:96:41:0B:D2:4C:C7:79:46:B0:A3:E4:EA:4A:46:70:9F:50:CF:BA:75:4C:65:87:91:60:02:C6:CD:E8:5B).
- Kredensial: `C:\Users\USER\.keystore\upload-key.env` (di luar repo;
  path didokumentasikan, nilai TIDAK).
- Wiring `app/build.gradle.kts`: pola env dipertahankan; fallback
  default lama (`rootDir/my-upload-key.jks`) diganti `~/.keystore/...`
  (berkas lama tak pernah ada).
- PKCS12 ditolak keytool (password store/key beda tak didukung) —
  pertahankan JKS (valid untuk upload key).
- Verifikasi apksigner: `verify` lolos tanpa galat; penanda tangan
  CN=LandscapeIN Upload, SHA-256 cocok fingerprint keystore.

## 3. Minify

- `isMinifyEnabled = true` + `isShrinkResources = true` (rilis saja).
- `proguard-rules.pro`: keep Room (data.local), Moshi JsonClass +
  adapter, Retrofit, ARCore/SceneView/Filament, CameraX, UiState/
  snapshot/model, Parcelable/Serializable + atribut crash trace.
- Bukti: build rilis lolos R8 (lihat §2) + full suite hijau (tak
  terpengaruh — unit tes jalan di debug).
- Install debug-minified di perangkat: BUTUH-SLOT (jangan rebut POCO).

## 4. 16KB

- Status: BUTUH-EMULATOR (AVD tooling rusak: SDK XML mismatch —
  tercatat sejak T1; tak ada emulator 16KB tersedia).
- Langkah saat emulator ada: buat AVD 16KB (API 36+, system image
  `_16kb`), install AAB via bundletool/`adb install`, jalankan +
  cek log `page size` untuk .so (SQLite/Room, Filament/SceneView,
  Coil/Okio) + uji render PNG + Room CRUD.

## 5. Backup rules

- `backup_rules.xml` (API <31) + `data_extraction_rules.xml` (31+):
  include file `datastore/sns_settings.preferences_pb` (+`render/`,
  `session/`), database `sns_landscape.db`; exclude wal/shm/journal.
  Koreksi lint: domain `datastore` tak valid (pakai `file/...`) dan
  exclude external tanpa include ditolak (dihapus — tak ikut default).
  Cache (`renders`, `sns_site_captures`) tak ikut (default).
- Manifest sudah menunjuk keduanya (tak diubah).
- Uji kill-restore: milik jcode D10 — tak diduplikasi; aturan ini
  yang dipakai uji tersebut (koordinasi via evidence ini).

## 6. Versioning

- Skema (TANPA bump — menunggu arahan rilis):
  versionCode monoton = `YYMMDDNN` (tgl + urut 2-digit, mis. 25112501);
  versionName = `MAYOR.MINOR.PATCH` (mis. `1.0.0-beta.1`).
- Kini: 1 / "1.0" (tak diubah).

## 7. Suite + tree

- Full suite: 534/534 hijau, 0 gagal (`--rerun-tasks`).
- `git status` bersih dari *.jks/*.keystore baru: YA (keystore hanya
  di `C:\Users\USER\.keystore\`, luar repo; `debug.keystore` lama di
  root tak tersentuh).


## Verifikasi perangkat (25 Nov, kuota 0, tanpa render AI)

Emulator: AVD verif-36 (android-36 google_apis x86_64, RAM 2GB, dibuat MANUAL - avdmanager rusak: SDK XML v4 tak dikenal + bug already-exists palsu; dipindah ke D: karena C: sisa 5,4GB). Boot headless swiftshader OK; 2x ANR launcher/SystemUI (lambat boot pertama) ditutup via tap Wait - BUKAN dari app.

| # | Butir | Hasil |
|---|-------|-------|
| 1 | Install app-debug 76,7MB + buka | PASS |
| 2 | Smoke debug: sapaan + chip Minimalis (otomatis) + 5 tab (ax) | PASS |
| 3 | Install app-release minified 44,1MB + buka | PASS |
| 4 | Smoke rilis identik debug (R8 tak rusak UI) | PASS |
| 5 | Tanpa render AI selama smoke | PATUH (kuota 0) |
| 6 | Page size emulator | 4096 (image standar; BUKAN 16KB) |
| 7 | Uji jalan 16KB | BUTUH-EMULATOR-16KB (tak ada image 16KB terpasang; install+jalan normal di 4KB) |
| 8 | POCO | OFFLINE saat verifikasi (tak tersentuh; milik jcode) |

Temp dibersihkan (ui.xml perangkat + lokal); emulator dimatikan.
## Perintah rilis (dokumentasi)

```powershell
# 1. Muat kredensial (di luar repo)
Get-Content C:\Users\USER\.keystore\upload-key.env | ForEach-Object {
  $k,$v = $_ -split '=',2; Set-Item "env:$k" $v
}
# 2. AAB rilis bertanda
.\gradlew.bat :app:bundleRelease
# 3. Verifikasi
D:\Android\Sdk\build-tools\36.0.0\apksigner.bat verify --print-certs app\build\outputs\apk\release\*.apk
```
