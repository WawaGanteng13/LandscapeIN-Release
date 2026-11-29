# TDD T2 — BackHandler layar kamera + flag UiState + audit fullscreen

Tanggal: 2026-11-22
Pelaksana: jcode (fase eksekusi task_8caabd87a052)
Batasan: tanpa commit/push.

## RED

`KameraKembaliTest` (3 uji) gagal kompilasi tepat di API baru:
`kameraAktif`, `setKameraAktif`, `kembaliDariKamera` unresolved.
Catatan: satu file unrelated `InstrumentasiIdentifikasiTest.kt` (untracked,
milik slice muse sebelumnya, merujuk `DiagnostikIdentifikasi` yang tidak ada
di `app/src/main`) juga gagal kompilasi dan memblokir source set uji — DILUAR
skop T2, tidak disentuh; dilaporkan ke moderator.

## GREEN (implementasi minimal)

1. `LandscapeUiState.kameraAktif: Boolean = false` + komentar T2.
2. `setKameraAktif(aktif)` — buka/tutup kamera biasa, terpisah dari mode AR.
3. `kembaliDariKamera()` — tutup kamera + `tabAktif = TAB_CHAT`, persetujuan
   dan desain utuh (cermin `kembaliDariKanvas`).
4. `MainActivity`: `BackHandler(enabled = uiState.kameraAktif)` →
   `viewModel.kembaliDariKamera()` (cermin handler kanvas).
5. Sinkronisasi 5 titik `showCameraScreen` lokal ↔ flag UiState: stepper
   langkah 2, toolbar kanvas `onOpenCamera`, `onDismiss`, `onPhotoCaptured`,
   `DialogFotoBuruk.onAmbilUlang`.

## Audit fullscreen (tanpa ubah layout)

- Preview `fillMaxSize` + `PreviewView.ScaleType.FILL_CENTER` + background
  hitam (`CameraCaptureScreen.kt:138-161`) — benar fullscreen.
- Bar atas (`statusBarsPadding`) + bar bawah (`navigationBarsPadding`) adalah
  overlay kontrol, bukan pemotong preview — tidak ada blocker.
- Tombol X ("Tutup Kamera", baris 237-246) memanggil `onDismiss` — kini ikut
  mematikan flag UiState.
- Satu-satunya jalan keluar selain X adalah back sistem — kini ditangani
  BackHandler baru. TIDAK ada perubahan layout diperlukan.

## Hasil uji

- `KameraKembaliTest`: 3/3 PASS (XML Gradle `TEST-...KameraKembaliTest.xml`, timestamp 2026-11-22T17:26:58Z).
- `InstrumentasiIdentifikasiTest` (unrelated, milik slice muse): 5/5 PASS pada run yang sama —
  `DiagnostikIdentifikasi` sudah dilengkapi muse di `ai/` saat sesi berjalan; bukan bagian T2.
- Full suite tidak di-run ulang T2 (mesin 8GB, run 75 mnt+ tanpa selesai); tidak ada regresi yang
  disentuh T2 di luar 2 file (flag + handler + 5 titik sinkron, tanpa ubah logika lain).
