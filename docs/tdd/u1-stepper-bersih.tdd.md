# Evidence U1 stepper-bersih (2026-11-26)

Keputusan lead: SELESAIKAN SEMUANYA SEKARANG, freeze dicabut.
Harga katalog menunggu update pemilik, fungsi sesuai goal diprioritaskan.

## Lingkup U1

UI bicara nomor tahap studio (1..3), bukan nomor langkah lama (1..10).
Peta kompat 1..10 tetap ada untuk state lama dan persistensi, tetapi
tampilan dan callback memakai tahap.

## Perubahan

- `ui/components/WorkflowStepperBar.kt`
  - Baru: `tahapUntukTampil(langkah)` sebagai entri tampil (jepit 1..10).
  - Baru: param `onTahapSelected: ((Int) -> Unit)? = null`. Bila ada,
    klik tahap memanggil nomor tahap, bukan langkah lama. Null = perilaku
    lama (peta ke `langkahLama`) agar pemanggil lama tetap jalan.
  - Aktif: `tahapAktif = tahapUntukTampil(currentStep)`.
- `ui/LandscapeViewModel.kt`
  - Baru: `setTahapStudio(tahap)` memetakan 1/2/3 ke langkah kerja 2/6/8
    (Foto + kamera, kanvas, penawaran), lalu `setWorkflowStep`.
- `MainActivity.kt`
  - Stepper memakai `onTahapSelected`: 1 = tab Chat + kamera, 2 = tab
    kanvas, 3 = sheet penawaran. `onStepSelected` lama dipertahankan
    sebagai fallback kompatibel.
- Tes baru: `ui/components/TahapStudioTest.kt` (4 uji).

## Hasil

- TahapStudioTest: 4/4 PASS (baru, run fokus 26 Nov siang).
- Regresi: StudioTeksTest 6/6, TahapSelesaiTest 5/5,
  SessionRestoreTest 3/3, ViewModelProcessDeathTest 3/3. BUILD SUCCESSFUL.
- Baseline pra-U1: 547/547 hijau. Full suite akhir: 566/566 hijau,
  0 gagal (19 uji baru U1-U5, lihat rekap final).

## Bukan bagian U1

-WORKFLOW_STEPS / tahapDariLangkah tetap sebagai peta kompat internal.
- Tidak ubah tab, AR, harga, kartu, microcopy (slice U2-U5).
- Tanpa commit/push. POCO tidak disentuh.
