# TDD Evidence — SETUJU-2 state machine (ViewModel)

- **Sumber**: /plan v2 slice B — dialog konfirmasi identifikasi: daftar + estimasi, coret yang salah, setuju → peta jumlah.
- **RED**: unresolved `terimaIdentifikasi`/`tampilkanDialogSetuju2`/`alihkanSertakan`/`konfirmasiIdentifikasi`/`estimasiIdentifikasi`.
- **Implementasi**: state `identifikasi` + `tampilkanDialogSetuju2` + `identifikasiDikecualikan`; kosong = dialog tak dibuka + pesan jujur; coret = toggle indeks; estimasi = sum harga tersertakan; konfirmasi = peta id→jumlah + tutup dialog.
- **GREEN**: `SetujuDuaDialogTest` 4/4; full suite 332/332, 0 gagal.

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Terima daftar → dialog terbuka | SetujuDuaDialogTest | PASS |
| 2 | Daftar kosong → dialog tidak terbuka | SetujuDuaDialogTest | PASS |
| 3 | Coret mengeluarkan dari hitungan+total | SetujuDuaDialogTest | PASS |
| 4 | Setuju → tutup dialog + peta jumlah benar | SetujuDuaDialogTest | PASS |
| 5 | Tidak ada regresi | full suite 332 | PASS |

## Gap sadar

UI dialog Compose + pemicu identifikasi sungguhan (butuh API key + foto) + wiring hasil ke kanvas = follow-up (butuh keputusan alur + E2E).
