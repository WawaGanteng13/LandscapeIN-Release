# TDD Evidence — Fase 2 wiring: identifikasi saat buka kanvas + gerbang foto kamera

- **Sumber**: handoff Claude sesi Tes Awal Chat (item 3-4): `setujuiDanIdentifikasi` tanpa pemanggil main + `FotoCheck.ukurDariBitmap` tanpa wiring kamera.
- **RED**: `BukaKanvasIdentifikasiTest` (3 tes), `FotoCheckPesanTest` (2 tes), `DialogFotoBurukTest` (2 tes) gagal kompilasi: `bukaKanvasDenganIdentifikasi`, `FotoCheck.pesan`, `DialogFotoBuruk` unresolved.
- **Implementasi**:
  - `ViewModel.bukaKanvasDenganIdentifikasi()`: bitmap render terakhir → base64 → `setujuiDanIdentifikasi`; tanpa bitmap/encode gagal → jalur template lama. Injektor identifikasi hanya untuk uji.
  - `MainActivity.onBukaKanvas` dibungkus `scope.launch` ke fungsi baru (signature callback tak berubah).
  - `FotoCheck.pesan()` per alasan + `DialogFotoBuruk` (Ambil ulang / Pakai saja); `onPhotoCaptured` decode bounded → ukur → terima atau dialog.
- **GREEN**: 7/7 tes baru; full suite 346/346, 0 gagal.

## Garansi

| # | Jaminan | Test | Hasil |
|---|---------|------|-------|
| 1 | Tanpa riwayat render → jalur template, tanpa dialog | BukaKanvasIdentifikasiTest | PASS |
| 2 | Identifikasi berisi → dialog SETUJU-2 terbuka | BukaKanvasIdentifikasiTest | PASS |
| 3 | Identifikasi kosong → fallback template | BukaKanvasIdentifikasiTest | PASS |
| 4 | Tiap alasan foto punya pesan jujur; layak tak butuh pesan | FotoCheckPesanTest | PASS |
| 5 | Dialog foto buruk tampil + dua tombol panggil callback | DialogFotoBurukTest | PASS |
| 6 | Tidak ada regresi | full suite 346 | PASS |

## Gap sadar

Verifikasi visual (dialog foto buruk + alur identifikasi nyata) butuh emulator/POCO + kunci API; belum dilakukan saat tulis evidence.
