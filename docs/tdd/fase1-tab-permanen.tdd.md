# TDD Evidence — Fase 1 Tab Permanen + 0.5d/0.5e Final

- **Sumber plan**: /plan v2 — navigasi Tab-0 tiga-wajah + stepper bohong + Back keluar aplikasi (E2E Muse #4, #5).
- **User journey**: Sebagai pengguna, saya selalu tahu di tab mana saya berada; Kanvas terkunci sampai render disetujui; Back membawa saya ke Chat, bukan keluar aplikasi.

## Task report

- 0.5d stepper jujur: `WorkflowStepperBar(tahapSelesai)` + `VM.tahapSelesai()` (foto/render/desain). Default `false` menjaga kompatibilitas pemanggil lama.
- 0.5e awal (flag `tampilkanChatUlang` + BackHandler) dihapus sebagai transisi dan DIGANTI tab permanen — perilaku dipertahankan via `kembaliDariKanvas()`, bukti via `TabNavigasiTest` (file `ChatUlangBackTest` dihapus sadar, tercatat di sini).
- Fase 1: `tabAktif` di UiState + `TAB_CHAT..TAB_PENAWARAN` + `tabTersedia()` + `pilihTab()` (terkunci ditolak + pesan jujur); MainActivity 4 tab → 5 tab (Chat selalu tampil; Kanvas = AR/kanvas/placeholder-terkunci; Katalog/Inspirasi/Penawaran geser index); `onBukaKanvas`/catalog/penghitung otomatis pindah tab; Back AR → keluar AR, Back kanvas → tab Chat.
- 0.5a follow-up sebagian: `keinginanChat` + `templateTerpilihId` hoist penuh ke UiState; referensi foto tetap Uri lokal + cermin string + restore sekali saat buka.
- Validasi: `TabNavigasiTest` 5/5 + `TahapSelesaiTest` 5/5 GREEN; full suite 308/308, 0 failures (baseline 291 + 17 baru − 3 usang dihapus + penyesuaian).
- RED tercatat: unresolved `tabTersedia`/`TAB_*` (Fase 1); 2x syntax error MainActivity saat migrasi when-block (kurung berlebih, else-if vs else) — diperbaiki, BUKAN cacat desain.

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Kanvas terkunci pra-render; tab lain terbuka | TabNavigasiTest | PASS |
| 2 | Pilih tab terkunci ditolak, tetap di Chat | TabNavigasiTest | PASS |
| 3 | Setuju render → kanvas dibuka & bisa dipilih | TabNavigasiTest | PASS |
| 4 | Back kanvas → tab Chat, persetujuan utuh | TabNavigasiTest | PASS |
| 5 | Foto baru → kanvas terkunci lagi + kembali Chat | TabNavigasiTest | PASS |
| 6 | Stepper jujur per state nyata | TahapSelesaiTest (5) | PASS |
| 7 | Tidak ada regresi | full suite 308 | PASS |

## Gap sadar

BackHandler/stepper hanya teruji logikanya (unit), belum interaksi UI sungguhan — butuh E2E HP/emulator; wiring `referensiUri` lokal + cermin string perlu uji buka-tutup manual (foto picker permission).
