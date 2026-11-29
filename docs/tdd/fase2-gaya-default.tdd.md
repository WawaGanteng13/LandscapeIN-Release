# TDD: Gaya Default Otomatis + Chip Terlihat

- **RED**: 11 tes baru gagal kompilasi (simbol belum ada).
- **GREEN**: 11/11 tes baru; full suite 370/370, 0 gagal.

## Kontrak

1. BelumPilih memakai id default (template pertama katalog) sebagai id efektif.
2. Template eksplisit menang atas default; ikut-referensi tak tersentuh default.
3. Tanpa default (katalog kosong) id efektif tetap null; gate lama jadi pengaman.
4. Hint BelumPilih menyebut "(otomatis)" bila nama default diberikan; tanpa
   nama default teks lama dipertahankan (layar Render lama).
5. Tombol kirim chat aktif dengan foto + keinginan + tanpa pilih gaya.
6. Request render memakai templateId default; pilih gaya lain menggantinya.
7. Label gaya menampilkan "Nama (otomatis)" + centang di item default.
8. Default tidak memanggil onPilihTemplate (tidak bocor ke state/sesi).
9. Gate lama tetap menolak keinginan pendek dan saat render berjalan.

## Hasil uji

| # | Perilaku | Tes | Status |
|---|----------|-----|--------|
| 1 | Eksplisit menang atas default | GayaDefaultTest.eksplisitMenangAtasDefault | PASS |
| 2 | Ikut-referensi tak tersentuh | ...ikutReferensiTakTersentuhDefault | PASS |
| 3 | Belum-pilih memakai default | ...belumPilihMemakaiDefault | PASS |
| 4 | Tanpa default tetap null | ...belumPilihTanpaDefaultTetapNull | PASS |
| 5 | Hint menyebut otomatis | ...hintDefaultMenyebutOtomatis | PASS |
| 6 | Kirim aktif tanpa pilih gaya | GayaDefaultUiTest.tombol kirim aktif tanpa pilih gaya | PASS |
| 7 | Kirim memakai id default | ...kirim memakai templateId default | PASS |
| 8 | Label otomatis + centang | ...label gaya menampilkan otomatis dan centang di item default | PASS |
| 9 | Pilih lain mengganti id | ...pilih gaya lain mengganti id terkirim | PASS |
| 10 | Default tak bocor ke state | ...default tidak memanggil onPilihTemplate | PASS |
| 11 | Keinginan pendek tetap ditolak | ...keinginan pendek tombol tetap mati | PASS |
| 12 | Tidak ada regresi | full suite 370 | PASS |

## Catatan desain

- Default diterapkan di level id-efektif chat, tidak ditulis ke
  `templateTerpilihId`, agar mode ikut-referensi tidak rusak (template
  eksplisit menang atas referensi di `tentukanMode`).
- Layar Render lama tidak diubah: hint lamanya dipertahankan lewat
  parameter default null.
