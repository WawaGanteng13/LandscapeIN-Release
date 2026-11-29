# TDD Evidence — 0.5a Persistensi Sesi Chat

- **Sumber plan**: /plan v2 sesi 2026-11-19 (inline, tidak ada file .prd.md) — temuan E2E Muse #1: progres chat hilang saat aplikasi dibuka ulang.
- **User journey**: Sebagai pengguna, saya menutup aplikasi di tengah chat desain, membukanya lagi, dan melanjutkan dari titik terakhir (foto, keinginan, template, poligon, persetujuan render tetap ada).

## Task report

- 0.5a implementasi persistensi sesi chat.
  - Validasi: `./gradlew.bat :app:testDebugUnitTest` (full suite).
  - RED: kompilasi gagal hanya di API baru (`ui.session`, `ChatSessionSnapshot`, `SessionStore`, param `sessionStore`, field `keinginanChat/templateTerpilihId/referensiUri`) — bukti di build log `e: ... Unresolved reference`.
  - GREEN: `SessionRestoreTest` 3/3 PASS; full suite 294/294 PASS (baseline 291 + 3 baru), 0 failures.
  - Yang dijamin: restore utuh dari snapshot; setiap mutasi chat tersimpan otomatis; tanpa snapshot = default lama (tidak ada regresi perilaku).
  - Celah sadar: baru lapisan ViewModel + store interface; wiring `MainActivity` (pindah `remember` lokal ke UiState), implementasi file-JSON + salin foto ke penyimpanan internal, dan multi-proyek = follow-up eksplisit (belum dikerjakan).

## Garansi teruji

| # | Jaminan | Test / perintah | Tipe | Hasil |
|---|---------|-----------------|------|-------|
| 1 | Sesi chat pulih utuh setelah buka ulang (foto, keinginan, template, poligon, persetujuan, elemen, zona) | `SessionRestoreTest.sesi chat pulih utuh setelah buka ulang` | unit | PASS |
| 2 | Mutasi chat tersimpan otomatis ke store | `SessionRestoreTest.perubahan tersimpan otomatis ke store` | unit | PASS |
| 3 | Tanpa snapshot = default lama (kosong) | `SessionRestoreTest.tanpa snapshot tersimpan mulai dari default` | unit | PASS |
| 4 | Tidak ada regresi 291 test lama | `:app:testDebugUnitTest` full (294 total) | unit | PASS |

## Coverage dan gap

- Coverage per-file tidak diukur (proyek belum punya threshold coverage); suite JVM hijau penuh.
- Gap: persistensi file nyata, penyalinan foto, wiring UI MainActivity, multi-proyek — dicatat sebagai follow-up, bukan klaim selesai.

## Merge evidence

- RED: compile gagal (unresolved references API baru) — 2026-11-19.
- GREEN: 3/3 + 294/294 — 2026-11-19, tanpa commit (working tree; commit hanya atas perintah user).
