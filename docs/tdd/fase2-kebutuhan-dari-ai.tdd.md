# TDD: Satu Sumber Kebenaran Kebutuhan dari Identifikasi AI

- **RED**: 13 tes baru gagal kompilasi (simbol belum ada).
- **GREEN**: 13/13 tes baru; full suite 359/359, 0 gagal.

## Kontrak

1. Dialog SETUJU-2 Setuju mengunci peta id ke jumlah ke `identifikasiTerkunci`.
2. Render baru (catat) membersihkan kunci; batal dialog mempertahankan kunci lama.
3. Panel kebutuhan + RAB + pesan WA memakai kunci bila ada, estimasi template bila tidak.
4. Tombol Setuju render memicu `identifikasiPascaSetuju` (AI, tanpa buka kanvas).
5. `identifikasiPascaSetuju` tanpa bitmap diam; hasil kosong beri pesan jujur; hasil basi dibuang.
6. Lihat 2.5D: kunci ada langsung terapkan tanpa AI; AI berjalan beri pesan tunggu; tanpa kunci jalur lama.
7. Dialog Setuju tidak pernah membuka kanvas; kanvas hanya via Lihat 2.5D.
8. Selama AI berjalan, panel menampilkan penanda dan tombol Lihat dikunci.

## Hasil uji

| # | Perilaku | Tes | Status |
|---|----------|-----|--------|
| 1 | Konfirmasi menyimpan kunci + tutup dialog | IdentifikasiTerkunciTest.konfirmasiMenyimpanKunci | PASS |
| 2 | Render baru membersihkan kunci | ...renderBaruMembersihkanKunci | PASS |
| 3 | Batal mempertahankan kunci lama | ...batalMempertahankanKunciLama | PASS |
| 4 | Pasca-setuju buka dialog tanpa kanvas | ...identifikasiPascaSetujuMembukaDialogTanpaKanvas | PASS |
| 5 | Hasil kosong beri pesan jujur | ...identifikasiPascaSetujuKosongBeriPesanJujur | PASS |
| 6 | Tanpa bitmap diam | ...identifikasiPascaSetujuTanpaBitmapDiam | PASS |
| 7 | Hasil basi dibuang | ...hasilBasiDibuangBilaRenderBaruMasuk | PASS |
| 8 | Bendera berjalan aktif saat AI dipanggil | ...benderaBerjalanAktifSelamaAiDipanggil | PASS |
| 9 | Kunci dipakai tanpa panggil AI | ...bukaKanvasDariChatPakaiKunciTanpaPanggilAi | PASS |
| 10 | Tanpa kunci jatuh ke template | ...bukaKanvasDariChatTanpaKunciJatuhKeTemplate | PASS |
| 11 | Berjalan beri pesan, kanvas tidak dibuka | ...bukaKanvasDariChatSaatBerjalanBeriPesan | PASS |
| 12 | Peta ke chip + jepit + lewati id asing | DariPetaTest.petaKeChipDenganNamaDanJepit | PASS |
| 13 | Peta kosong ke daftar kosong | DariPetaTest.petaKosongKeDaftarKosong | PASS |
| 14 | Tidak ada regresi | full suite 359 | PASS |

## Temuan selama kerja

- Alur chat tidak pernah mencatat render ke `riwayatRender`, sehingga
  `bukaKanvasDenganIdentifikasi` selalu jatuh ke jalur template dan dialog
  SETUJU-2 tidak pernah muncul di produksi. Wiring `onCatatRender` di
  ChatStudioScreen memperbaikinya: identifikasi AI kini benar-benar jalan.
- ChatStudioScreen keluar komposisi saat pindah tab, sehingga sinkronisasi
  balik kunci ke panel tidak akan terlihat. Pemicu identifikasi dipindah ke
  tombol Setuju render agar panel menampilkan angka AI selagi pengguna di chat.
