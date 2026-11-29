# TDD Evidence — Gerbang foto + orang (fotocheck-orang)

- **Sumber**: nama branch `fotocheck-orang` + prompt render menuntut `no people`
  di semua template (`RenderStyleTemplate`, `TanamanLuarPrompt`); gerbang
  `FotoCheck` sebelumnya hanya menolak gelap/datar/buram sehingga foto berisi
  orang lolos dan membakar kuota render yang pasti salah.
- **RED**: `FotoCheckOrangTest` (4 tes) gagal kompilasi: `ADA_ORANG` dan
  param `adaOrang` unresolved; `nilai`, `pesan`, `nilaiDariPiksel` belum
  mengenal orang.
- **Implementasi**:
  - `FotoCheck.Alasan.ADA_ORANG` + param `adaOrang = false` di `nilai` dan
    `nilaiDariPiksel` (default false = kompatibel pemanggil lama).
    Prioritas: gelap/datar/buram dulu, orang terakhir sebelum LAYAK.
  - `FotoCheck.pesan()`: "Ada orang di foto. Minta orang menjauh lalu ambil
    ulang foto lahan saja." Bahasa Indonesia, tanda hubung biasa.
  - `FotoCheck.adaWajah()`: `android.media.FaceDetector` on-device tanpa
    dependensi baru; bitmap dikecilkan ke sisi 320px; gagal aman
    (return false) agar foto valid tak terblokir.
  - `ukurDariBitmap()`: statistik 64px + deteksi wajah terpisah.
  - `MainActivity`: picker galeri (`yardPhotoPickerLauncher`) dirutekan lewat
    gerbang yang sama (decode bounded via `muatBitmapLahan` + ukur +
    `DialogFotoBuruk`); sebelumnya galeri langsung `selectBackground`.
  - `FotoCheckPesanTest` + `DialogFotoBurukTest`: garansi pesan/dialog orang.
- **GREEN**: 18/18 (Orang 4, Pesan 2, FotoCheck 5, Piksel 4, Dialog 3),
  0 gagal.

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Foto berisi orang ditolak sebagai ADA_ORANG | FotoCheckOrangTest | PASS |
| 2 | Cacat kualitas dilaporkan lebih dulu daripada orang | FotoCheckOrangTest | PASS |
| 3 | Tiap alasan termasuk orang punya pesan jujur | FotoCheckPesanTest | PASS |
| 4 | Dialog orang tampil + dua tombol aksi | DialogFotoBurukTest | PASS |
| 5 | Galeri non-kamera ikut gerbang (kode, bukan uji) | MainActivity picker | REVIEW |
| 6 | Tanpa regresi kualitas lama | FotoCheckTest + Piksel | PASS |

## Gap sadar

Uji galeri end-to-end butuh launcher Activity + URI nyata (emulator/POCO),
belum dilakukan. `FaceDetector` lawas hanya wajah frontal; orang membelakangi
atau jauh kecil bisa lolos dan tetap mengandalkan prompt `no people`.
Verifikasi visual dialog orang di emulator + foto lapangan berisi orang
(dengan dan tanpa wajah jelas) belum dilakukan saat tulis evidence.

Full suite `testDebugUnitTest`: 552 uji, 551 lulus, 1 gagal di
`FolderProyekHistoryTest.hapus proyek menghapus turns lewat cascade`
(`UncompletedCoroutinesError`, di luar jalur foto). Tes itu hijau saat jalan
sendiri baik dengan maupun tanpa perubahan lane ini, jadi flaky jadwal
coroutine, bukan regresi. Rerun penuh menjadi wewenang lane merge.
Perubahan lane ini dibiarkan uncommitted sesuai batas (tanpa commit/push).
