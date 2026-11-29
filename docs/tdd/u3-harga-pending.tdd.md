# Evidence U3 pending-state (REVISI lead 26 Nov, 2026-11-26)

Revisi atas U3 spec lama: harga cache BUKAN final. Bila harga kosong
tampilkan status menunggu update harga (pola needsAdminQuote).
Goal path tidak diblokir: Setuju/RAB/penawaran tetap jalan dengan
penanda pending. Jalur update via update-admin yang ada
(`updateInternalPrice`, `updateSourcingRequestStatus`).
Harga katalog menunggu update pemilik.

## Perubahan

- `ui/chat/KartuSetujuDua.kt`
  - Param baru: `hargaPending: Boolean = false`.
  - Per baris: kosong/eksternal (needsAdminQuote atau priceIdr <= 0)
    tampil "Menunggu harga admin — Stok N". Ada harga tampil
    "Rp X (menunggu konfirmasi admin) — Stok N". Tidak ada harga
    yang diklaim final.
  - Header: pending tampil "Estimasi menunggu harga admin",
    bukan angka final. Tombol Setuju tetap aktif.
- `ui/LandscapeViewModel.kt`
  - Baru: `adaHargaPending()`: true bila ada baris tersertakan
    yang needsAdminQuote atau priceIdr <= 0 (coretan diperhitungkan).
- `ui/ai/SetujuDuaDialog.kt`
  - Param `hargaPending` yang sama: baris pending + header
    "Estimasi menunggu harga admin" (angka diganti em-dash).
- `ui/chat/ChatStudioScreen.kt`: param penerus `hargaPendingIdentifikasi`.
- `MainActivity.kt`: wiring `adaHargaPending()` ke kartu dan dialog.
- Tes: `KartuSetujuDuaHargaTest.kt` ditulis ulang (3 uji pending-state),
  `IdentifikasiEditTest` tambah 1 uji `adaHargaPending`.

## Hasil

- KartuSetujuDuaHargaTest: 3/3, tambah uji VM adaHargaPending: 1/1
  (dalam IdentifikasiEditTest 6/6). Full suite akhir: 566/566 hijau.
- U3 spec lama (harga cache final) dibatalkan oleh revisi ini;
  run spec-lama gagal 1 asersi (format ribuan: koma vs titik) sebelum
  revisi, yang justru diselesaikan revisi pending-state. Catatan jujur:
  file log run RED (u3_test.log) ikut terhapus saat bersih-bersih log
  sementara; hasil XML run tersebut sudah ditimpa run hijau berikutnya.
- Tanpa commit/push. POCO tidak disentuh.
- Validasi susulan: 3 em-dash di string UI baru diganti koma/hyphen
  sesuai DESIGN_SYSTEM; rerun KartuSetujuDuaHargaTest + SetujuDuaUiTest
  + KartuSetujuDuaTest 9/9 hijau.
