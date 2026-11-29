# Evidence U5 ubah-jumlah/ganti-spesies (2026-11-26)

## Lingkup U5

Tiap baris identifikasi di KartuSetujuDua bisa diubah jumlahnya
(1..99, dijepit) dan diganti spesiesnya dari katalog internal.
Jumlah manual dipakai saat konfirmasi (peta id Saham RAB).
Daftar identifikasi baru me-reset jumlah manual.

## Perubahan

- `ui/LandscapeViewModel.kt`
  - UiState baru: `identifikasiJumlah: Map<Int, Int>` (indeks Saham jumlah).
  - Baru: `jumlahIdentifikasi(i)`, `setJumlahIdentifikasi(i, j)`,
    `gantiSpesiesIdentifikasi(i, plant)`.
  - `konfirmasiIdentifikasi()`: jumlah manual menang bila ada, bila tidak
    hitungan klaster lama dipakai.
  - `terimaIdentifikasi()`: reset jumlah manual untuk daftar baru.
- `ui/chat/KartuSetujuDua.kt`
  - Param baru: `jumlah`, `onUbahJumlah`, `kandidatGanti`, `onGantiSpesies`
    (semua default kompatibel).
  - Tiap baris: tombol kurang/tambah + label jumlah + tombol Ganti
    (bila kandidat ada) + daftar kandidat (8 pertama) + Tutup.
- `ui/chat/ChatStudioScreen.kt`: 4 param penerus U5.
- `MainActivity.kt`: wiring jumlah/ganti dari VM + katalog internal.
- Tes baru: `IdentifikasiEditTest.kt` (5 uji: bawaan, ubah, jepit,
  ganti, pending), `KartuSetujuDuaEditTest.kt` (2 uji UI).

## Hasil

- IdentifikasiEditTest: 6/6 (tambah estimasi x jumlah),
  KartuSetujuDuaEditTest: 2/2. Full suite akhir: 566/566 hijau, 0 gagal
  (validasi susulan estimasi konsisten RAB).
- Tanpa blokir goal path: Setuju tetap aktif walau harga pending.
- Tanpa commit/push. POCO tidak disentuh.
- Batasan jujur: kontrol U5 hanya di kartu inline (chat terpadu Opsi A).
  Dialog SETUJU-2 legacy tidak punya kontrol jumlah/ganti; estimasi
  header kartu + dialog kini konsisten (harga x jumlah manual).
