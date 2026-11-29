# TDD F1-penempatan: Box Menjadi Elemen + Panel Engine

- **RED**: tes gagal kompilasi (simbol belum ada).
- **GREEN**: 8/8 tes baru; full suite 413/413, 0 gagal.

## Kontrak

1. Jangkar elemen = tengah box (sprite berjangkar tengah).
2. Skala = fraksi-lebar box lawan acuan kategori, dijepit 0.4-2.5.
3. Z = peringkat yMax menaik (yang bawah = depan).
4. Tanpa bbox = slot + z lama (regresi dijaga).
5. Kunci menghitung per-instansi = otoritas jumlah engine.
6. Panel memakai kunci (rantai existing, terverifikasi komposisi).

## Hasil uji

| # | Perilaku | Tes | Status |
|---|----------|-----|--------|
| 1 | Jangkar tengah box | PenempatanBboxTest | PASS |
| 2 | Skala fraksi vs acuan | ... | PASS |
| 3 | Jepit rentang slider | ... | PASS |
| 4 | Z peringkat yMax | ... | PASS |
| 5 | Tanpa bbox null | ... | PASS |
| 6 | Terapkan dari bbox | ... | PASS |
| 7 | Slot lama tanpa bbox | ... | PASS |
| 8 | Kunci per-instansi engine | ... | PASS |
| 9 | Tidak ada regresi | full suite 413 | PASS |

## Keputusan desain (asumsi, spec mailbox tak terlihat)

- Render segeometri foto lahan: fraksi box langsung jadi rasio kanvas.
- Lebar kanvas acuan 400dp; salah +-10% diterima (slider mengoreksi).
- Ukuran dasar per kategori dicerminkan dari kanvas (komentar penunjuk).
- Rank-z menggantikan z kategori HANYA untuk batch ber-bbox.
- Panel: NOL kode baru — rantai kunci→dariPeta→panel existing sudah
  meneruskan hitungan engine; dibuktikan tes kunci per-instansi.
- Edit ViewModel via skrip presisi berassertion (wilayah CRLF
  menolak find multi-baris); noise spasi ~3 baris.

## Kuota

- 0 API call (JVM murni). Tanpa POCO (milik T3).
