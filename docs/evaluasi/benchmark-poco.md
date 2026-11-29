# Benchmark Visual + E2E POCO — Template Penilaian

Tujuan: membuktikan hipotesis "Gemini cukup" secara empiris + verifikasi visual slice
identifikasi-terkunci dan gate-kirim default-otomatis pada perangkat nyata.

## 0. Info Sesi (diisi sebelum mulai)

- Perangkat: POCO (`4660c95e`, adb device, authorized)
- Tanggal: __________
- Penguji: __________ (user / muse)
- Kuota AI Studio awal: __________ (cek dasbor sebelum mulai)
- Build yang diuji: __________ (varian debug, tanpa commit baru sejak 370/370)

## 1. Lintasan A — Alur/UI dengan MOCK (tanpa kunci asli)

Tujuan: pastikan alur tidak macet di langkah pertama (regresi temuan gate bisu).

- [ ] Buka composer → gaya default otomatis aktif + chip terlihat
- [ ] Tulis intent (tanpa pilih gaya manual) → tombol Kirim AKTIF
- [ ] Kirim → render mock → dialog terima/coret muncul
- [ ] Setuju → panel kebutuhan + RAB + pesan WA terisi angka
- [ ] Lihat 2.5D → kanvas terbuka tanpa panggil AI ulang
- [ ] Render baru → kunci lama dibersihkan (tidak ada angka basi)

Lolos bila semua kotak tercentang.

## 2. Lintasan B1–B3 — E2E penuh dengan KUNCI ASLI (2–3 taman berbeda)

Satu lintasan = satu foto taman nyata + satu prompt keinginan. Beda gaya antar lintasan.

| # | Foto (deskripsi) | Prompt | Gaya |
|---|------------------|--------|------|
| B1 | | | |
| B2 | | | |
| B3 (opsional) | | | |

### Rubrik per lintasan (diisi penguji)

| # | Kriteria | Skor / Ya-Tidak | Catatan |
|---|----------|-----------------|---------|
| 1 | Render photorealistic & sesuai prompt (1–5) | | |
| 2 | SEMUA tanaman = spesies nyata, bukan slop (ya/tidak + daftar spesies) | | |
| 3 | Spesies cocok katalog/daerah & bisa diadakan (ya/tidak) | | |
| 4 | Jumlah kebutuhan tepat — cek silang manual (ya/tidak) | | |
| 5 | Hasil kosong/gagal → pesan jujur, panel pakai estimasi (ya/tidak) | | |
| 6 | RAB masuk akal (ya/tidak + catatan selisih) | | |
| 7 | Tanpa crash/error/anomali (ya/tidak) | | |
| 8 | Kuota terpakai lintasan ini (catat jumlah panggilan render + identifikasi) | | |

### Ambang lolos per lintasan

- Semua kriteria ya/tidak = **ya**, dan skor kriteria 1 ≥ **4**.
- Gagal → catat sebagai temuan asesmen (bukan langsung perbaiki; kumpulkan dulu).

## 3. Ringkasan sesi

- Lintasan lolos: ___ / ___
- Total panggilan API (kuota terpakai): __________
- Temuan untuk asesmen: __________
- Keputusan: lanjut kunci API / ada perbaikan dulu

## Aturan

- Kunci asli HANYA untuk lintasan B (maksimal 3). Selain itu selalu mock.
- Tanpa commit/push selama benchmark.
- Foto pengguna tidak diunggah ke mana pun selain alur aplikasi normal.
