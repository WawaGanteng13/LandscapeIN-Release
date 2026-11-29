# TDD Evidence — 0.5d Stepper Jujur + 0.5e Back ke Chat

- **Sumber plan**: /plan v2 — temuan E2E Muse #4 (stepper centang padahal belum ada foto) dan #5 (Back dari kanvas keluar aplikasi).
- **User journey**: Sebagai pengguna, centang stepper mencerminkan kenyataan; tombol Back dari kanvas membawa saya kembali ke chat tanpa kehilangan persetujuan/desain.

## Task report

- 0.5d: `WorkflowStepperBar(tahapSelesai)` — predikat dari state (`tahapSelesai()` di VM: 1=ada foto, 2=render disetujui, 3=desain berpenawaran); default `false` menjaga kompatibilitas.
- 0.5e: `BackHandler` ganda (AR → keluar mode AR; kanvas → `mintaTampilkanChatUlang()`); flag di-reset oleh setuju ulang, foto baru, dan kedua cabang `terapkanHasilRenderKeKanvas`.
- Validasi: `TahapSelesaiTest` 5/5 + `ChatUlangBackTest` 3/3 (satu kegagalan tengah jalan = bug flag tak di-reset → diperbaiki → hijau); full suite 306/306, 0 failures.

## Garansi

| # | Jaminan | Test / perintah | Tipe | Hasil |
|---|---------|-----------------|------|-------|
| 1 | Tanpa foto tak ada tahap selesai | `TahapSelesaiTest.tanpa foto...` | unit | PASS |
| 2 | Foto → hanya tahap 1 selesai; custom tanpa URI bukan selesai | 2 uji | unit | PASS |
| 3 | Setuju render → tahap 2; +tanaman → tahap 3 | 2 uji | unit | PASS |
| 4 | Back kanvas → chat, persetujuan + desain utuh | `ChatUlangBackTest.buka kanvas...` | unit | PASS |
| 5 | Setuju ulang & foto baru me-reset flag | 2 uji | unit | PASS |
| 6 | Tidak ada regresi | full `testDebugUnitTest` (306) | unit | PASS |

## Gap sadar

BackHandler dan klik stepper adalah wiring Compose (tidak diuji unit); verifikasi via E2E HP + review. Flag `tampilkanChatUlang` adalah mekanisme transisi menuju tab permanen Fase 1.
