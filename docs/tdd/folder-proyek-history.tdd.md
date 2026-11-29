# TDD Folder Proyek + History (local-first, siap-cloud)

Tanggal: 2026-11-25
Pelaksana: jcode (dispatch folder-proyek, dep D10 lunas)
Batasan: tanpa commit/push. Kuota 0 (tanpa jaringan, bitmap sintetis).

## RED

`FolderProyekHistoryTest` (4 uji, Robolectric sdk 34): kolom cloud-ready
default aman; turns berurutan + branching parent; cascade hapus proyek;
skema turn (vektor, token, model, resolusi). Gagal kompilasi tepat di API
baru: `ChatTurnEntity`, `chatTurnDao`, `tenantId`, `syncStatus`.

`FotoProyekStoreTest` (3 uji): direktori aman, kecilkan tanpa upscale,
keFile anti-traversal. Murni JVM.

## GREEN (implementasi)

1. `ChatTurnEntity` (tabel `chat_turns`): turnId, sessionId, parentTurnId,
   projectId (FK cascade), role, timestamp; base/mask/rendered path
   relatif; vectorPathsJson (0-1000 + id spesies); plantsBomJson;
   spritesTransformJson; promptText; modelVersion; aspectRatio;
   promptTokens; candidatesTokens; syncStatus.
2. `ProjectEntity` + `tenantId` ("sns-pusat") + `syncStatus` (0=local).
3. `ChatTurnDao`: observeBySession, anakDari, terakhirProyek, insert, hapusSesi.
4. DB v2 + `MIGRASI_1_2` aditif (ALTER + CREATE TABLE + indeks),
   TANPA destructive fallback; `getInstance` pakai migrasi.
5. `UserPrefsRepository.activeProjectId` + setter (kosong = demo).
6. `FotoProyekStore`: salin dual-res (working 1280 JPEG85 + thumb 320
   WebP75) ke `filesDir/projects/{id}/`, path relatif; anti `..`;
   gagal = null (pesan jujur, jangan crash).
7. UI drawer ala Gemini mobile: MENYUSUL kompilasi hijau (butuh pola
   ModalNavigationDrawer + token design system yang aman).

## Hasil uji

- `FolderProyekHistoryTest`: 4/4 PASS; `FotoProyekStoreTest`: 3/3 PASS;
  `DrawerProyekUiTest`: 4/4 PASS; `ProjectSwitchTest`: 3/3 PASS (XML Gradle).
- Suite penuh final: 518/518 hijau, 0 failures, 0 errors, 80 suite
  (XML Gradle; termasuk drawer terpasang + ProjectSwitchTest).
- Tambahan: `ChatTurnDao.hitungSesi` (suspend count untuk badge/UI).
- Tambahan: `ProjectRepository.buatProyekBaru/hapusProyek`;
  `LandscapeViewModel` state daftar + aktif + drawer + operasi
  (demo dilindungi dari hapus); `DrawerProyek` composable + testTag.
- Verifikasi perangkat (drawer sentuh + kill-restore per proyek): BUTUH-SLOT POCO.
- Cloud (sync worker Firestore): DI LUAR SKOP (kolom siap, sync Desember).
- Kuota 0. Tanpa commit/push.
