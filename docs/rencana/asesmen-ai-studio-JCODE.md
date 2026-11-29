# Asesmen Warisan AI Studio — JCODE (keamanan/arsitektur/perangkat)

Tanggal: 2026-11-25. Pelaksana: jcode. Sifat: ANALISIS read-only,
TANPA ubah kode, tanpa commit/push, kuota 0.
Konteks: template = inspirasi visual SAJA; kanvas = cermin render.

Legenda vonis: PERTAHANKAN (pakai apa adanya) / ADAPTASI (ubah bentuk,
lanjutkan fungsi) / BUANG (hapus, ganti baru). Estimasi: S (<1 hari),
M (1-3 hari), L (>3 hari, lintas sesi).

## M1 — Kunci Gemini di APK

FAKTA: `BuildConfig.GEMINI_API_KEY` dibaca di
`ui/LandscapeViewModel.kt:1525` (fallback "" = mock lokal).
`app/build.gradle.kts:4-10,41-45` injeksi dari `local.properties`
(gitignored) — warisan AI Studio sudah disesuaikan tim: bukan hardcode
di repo. Risiko demo: RENDAH (debug keystore, APK tidak publik).
Risiko rilis: TINGGI bila kunci dev ikut AAB (decompile baca BuildConfig).
VONIS: ADAPTASI — rilis wajib via proxy/Firebase AI Logic (kunci di
Secret Manager, sudah live `landscapein-proxy`). Estimasi: S (cutover
doc + hapus jalur direct-call; eksekusi Desember).

## M2 — DataStore plaintext

FAKTA: `data/prefs/UserPrefsRepository.kt` = DataStore Preferences
polos; tidak ada EncryptedPreferences/MasterKey/Tink di repo (grep nihil).
Risiko demo: RENDAH. Risiko rilis: SEDANG (nomor WA CS + preferensi
bukan PII sensitif; token auth bila masuk harus dienkripsi).
VONIS: PERTAHANKAN untuk preferensi; ADAPTASI bila menyimpan token
(EncryptedPreferences khusus auth). Estimasi: S.

## M3 — sessionStore produksi (no-op)

FAKTA: sebelum D10, `LandscapeViewModelFactory` tak suntik sessionStore
→ `restoreChatSession()` return awal; file `render/history.json` ada tapi
kanvas terkunci (temuan POCO 23 Nov). Kini: `FileSessionStore`
(`session/chat_session.json`) disuntik + restore gate diperluas;
KillAppRestoreTest 3/3 + fisik POCO LULUS.
VONIS: ADAPTASI (sudah dikerjakan D10 — pertahankan pola ini).
Estimasi: selesai.

## M4 — remember ephemeral

FAKTA: `MainActivity.kt` masih punya remember lokal non-kritis:
`showRoleDropdown`, `chatPromptInput`, `referensiUri`, `fotoBuruk`,
`parallaxHidup`, `arSiap`. Kritis SUDAH di-hoist: keinginanChat,
templateTerpilihId, kameraAktif (T2), polygon (U5), approval (SS_APPROVED).
Risiko: bubble hilang/tab reset untuk state non-kritis; D10 menutup
bagian kritis (chat_session.json + PNG + history).
VONIS: PERTAHANKAN (sisa ephemeral = pola Compose normal).
Estimasi: —.

## M5 — single DEMO_PROJECT_ID hardcode

FAKTA: `SeedData.DEMO_PROJECT_ID = "project-demo-001"`; demo dilindungi
dari hapus (`hapusProyek` menolak). Folder proyek kini: tabel
`chat_turns`, kolom tenantId/syncStatus, drawer + ganti/baru/hapus.
VONIS: ADAPTASI (sudah dikerjakan — demo jadi jangkar, bukan satu-satunya).
Estimasi: selesai (JVM 518/518; visual BUTUH-SLOT).

## M6 — tanpa drawer/turns

FAKTA: sebelum folder proyek: tak ada drawer (`ModalNavigationDrawer`
grep nihil) dan tak ada riwayat turns. Kini: `DrawerProyek`
+ `ChatTurnEntity` (skema Gemini: turn/session/parent) + migrasi v2.
VONIS: ADAPTASI (sudah dikerjakan). Estimasi: selesai (JVM; fisik slot).

## M7 — CameraX vs intent

FAKTA: `ui/camera/` = LapisanKamera (CameraX) + CameraCaptureScreen +
permission wrapper; menu Foto Chat membuka Photo Picker (bukan intent
kamera mentah). D9 fisik 3/3 back picker→Chat PASS.
VONIS: PERTAHANKAN (CameraX + picker = pola benar, izin minimal).
Estimasi: —.

## M8 — proguard/minify off

FAKTA: salah kaprah di spec — `app/build.gradle.kts:77-82`:
release SUDAH `isMinifyEnabled = true` + `isShrinkResources = true` +
proguard-rules (Room/Moshi/ARCore/CameraX/UiState); debug off
(sebagaimana mestinya). KOREKSI: bukan warisan-bermasalah.
VONIS: PERTAHANKAN. Estimasi: — (pastikan mapping.txt tersimpan saat rilis).

## M9 — tanpa backup rules

FAKTA: salah kaprah di spec — `res/xml/backup_rules.xml` +
`data_extraction_rules.xml` ADA (DataStore, render/, session/, Room;
WAL/SHM/journal dikecualikan) dan manifest merujuk keduanya
(`allowBackup=true` + rules).
VONIS: PERTAHANKAN. Estimasi: — (uji restore sungguhan sekali sebelum rilis: S).

## M10 — AAB/signing warisan studio

FAKTA: `build.gradle.kts:54-74`: signing release dari env/upload-keystore
di luar repo; debug pakai debug.keystore repo. Pola env dipertahankan.
VONIS: PERTAHANKAN (jangan commit keystore/password).
Estimasi: —.

## M11 — mock backend

FAKTA: `ai/render/MockAiRenderBackend.kt` + `RenderBackendFactory`
(mock bila tanpa kunci). Tidak ditemukan header `x-goog-api-key` di
`app/src/main` (grep nihil) — direct-call OkHttp bukan pola aktif.
VONIS: PERTAHANKAN mock untuk JVM/offline; ADAPTASI produksi ke proxy
(sedang berjalan). Estimasi: S.

## M12 — photo picker vs izin luas

FAKTA: manifest hanya INTERNET + CAMERA + WRITE (maxSdk28); picker =
tanpa izin media luas. `FotoProyekStore` salin ke filesDir (dual-res).
VONIS: PERTAHANKAN (picker + salinan lokal = pola benar).
Estimasi: —.

## M13 — google-services.json di repo

FAKTA: `app/google-services.json` ADA di repo (690 byte, 19 Nov) —
terbaca di disk tapi status git belum diverifikasi sesi ini.
Risiko: file ini berisi client_id publik (bukan rahasia) tapi pola
benar = gitignored + pasang saat rilis.
VONIS: ADAPTASI (keluarkan dari repo, pasang via CI/secrets; kunci API
tetap di Secret Manager). Estimasi: S.

## 3 vonis utama

1. Kunci rilis = proxy (BUANG direct-call dari AAB) — S, Desember.
2. google-services.json keluar repo + token auth terenkripsi (ADAPTASI) — S.
3. Sisanya PERTAHANKAN (minify, backup rules, CameraX/picker, mock JVM).
   D10 + folder proyek = ADAPTASI selesai (JVM hijau; fisik parsial lulus).

Estimasi total sisa: S (2-3 hari kerja, Desember, tanpa ubah demo).
