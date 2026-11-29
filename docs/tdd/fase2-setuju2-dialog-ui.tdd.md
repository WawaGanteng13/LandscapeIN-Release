# TDD Evidence — SETUJU-2 dialog UI + wiring MainActivity

- **Sumber**: handoff Claude sesi Tes Awal Chat; state machine sudah hijau (fase2-setuju2-state.tdd.md), UI dialog belum ada.
- **RED**: `SetujuDuaUiTest` (3 tes) gagal kompilasi `Unresolved reference 'SetujuDuaDialog'`; `batalkanDialogSetuju2` unresolved di `SetujuDuaDialogTest`.
- **Implementasi**: `ui/ai/SetujuDuaDialog.kt` (AlertDialog: judul + hitungan, baris nama + persen + harga + Switch coret, estimasi Rp, Setuju/Batal; tag `setuju2_*`); `ViewModel.batalkanDialogSetuju2()`; wiring MainActivity (tampil saat flag, Setuju = konfirmasi + terapkan ke kanvas, Batal = tutup).
- **GREEN**: `SetujuDuaUiTest` 3/3 + `SetujuDuaDialogTest` 5/5; full suite 339/339, 0 gagal.

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Dialog tampil daftar nama + estimasi | SetujuDuaUiTest | PASS |
| 2 | Coret memanggil alih dengan indeks benar | SetujuDuaUiTest | PASS |
| 3 | Setuju/Batal memanggil callback masing-masing | SetujuDuaUiTest | PASS |
| 4 | Batal menutup tanpa mengubah daftar | SetujuDuaDialogTest | PASS |
| 5 | Tidak ada regresi | full suite 339 | PASS |

## Gap sadar

Pemicu identifikasi sungguhan butuh GEMINI_API_KEY + foto (belum di-E2E); verifikasi visual dialog di emulator/POCO belum dilakukan.
