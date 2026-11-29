# TDD Sync Backup (offline-first, cloud cadangan, default mati)

Tanggal: 2026-11-25
Pelaksana: jcode (dispatch sync-backup, dep RAG lunas)
Batasan: tanpa commit/push. Kuota app 0; proxy tanpa deploy (node lokal).
JANGAN ganggu jalur demo (sync manual/off default).

## RED

`SyncBackupTest` (4 uji): validasi push, last-write-wins, saring foto,
status selaras Room. `SyncWorkerTest` (3 uji): default mati, debounce,
snapshot updatedAt terbaru. Proxy `test-sync.js` (71 cek): rate-limit,
validasi, konflik, batas foto, sintaks.

## GREEN

1. Proxy `index.js` + `/v1/sync/push|pull`: auth interim sama,
   rate-limit 60/menit/tenant (in-memory), koleksi `sync_<tenant>`,
   409 + snapshot server bila server lebih baru, 413 bila foto >2MB,
   counter tenant, log tanpa secret/isi.
2. App `KontrakSync.kt`: BATAS_FOTO 2MB, status 0/1/2, SnapshotProyek,
   fotoBolehSync, aMenang, validPush.
3. App `SyncWorker.kt`: default MATI, debounce 30 dtk, wifi-only opsional,
   bangunSnapshot (updatedAt = max proyek/turns), antrePush validasi,
   dorongSekarang (200/409/lain), tarikSekarang.

## Hasil uji

- Proxy: 71/71 cek lolos (`node test-sync.js`).
- `SyncBackupTest`: 4/4 PASS (JUnit polos, anti-flaky temp);
  `SyncWorkerTest`: 4/4 PASS incl. escape kutip (XML Gradle).
- Pengerasan validasi: `jsonAman` (escape kutip/backslash di rakitan JSON).
- Suite penuh final: 533/533 hijau, 0 failures, 0 errors, 84 suite (XML).
- Deploy + curl 2-3x + Firestore emulator: MENYUSUL slot (lapor terpisah).
- DEPLOY 25 Nov: `landscapein-proxy` gen2 asia-southeast2 revisi
  landscapein-proxy-00003-yul ACTIVE, URL
  https://asia-southeast2-landscapein-6bc96.cloudfunctions.net/landscapein-proxy
- curl 4 hit (kuota: 0 AI, 4 HTTP): health 200; push uji-sync-1 200;
  pull 200 round-trip cocok (Firestore tulis+baca jalan); foto 3MB 413
  ditolak sesuai kontrak. Doc uji `uji-sync-1` dibiarkan (tanda jelas).
  Counter kuota_mitra tak terbaca via CLI (tanpa endpoint baca) —
  dicatat sebagai sisa verifikasi opsional via console.
- Default: MATI sampai stabil. Foto >2MB: metadata + thumbnail saja.
- Kuota app 0. Tanpa commit/push.
