# TDD F1-bbox: Deteksi Per-Individu 0-1000

- **RED**: tiap slice gagal dulu (kompilasi/perilaku).
- **GREEN**: 10/10 tes baru (5 + 5); full suite 405/405, 0 gagal.

## Kontrak

1. Pass 1 kosong = tanpa pass 2 (hemat panggilan).
2. Pass 1 berisi = pass 2 deteksi dengan prompt terikat spesies P1.
3. Satu item HasilCocok per box valid (bbox terisi) = otoritas jumlah.
4. Box degenerat/di-luar-0-1000/keyakinan-rendah DIBUANG (tanpa jepit).
5. Pass 2 kosong = fallback item P1 (bbox null) + catatan diagnostik.
6. Pencocokan nama pass 2 memakai alias + margin + rute luar-katalog.

## Hasil uji

| # | Perilaku | Tes | Status |
|---|----------|-----|--------|
| 1 | Prompt deteksi berisi spesies + skala + JSON | DeteksiBboxTest | PASS |
| 2 | Parse valid 2 box | ... | PASS |
| 3 | Degenerat/luar-rentang dibuang | ... | PASS |
| 4 | Rusak = kosong | ... | PASS |
| 5 | Keyakinan rendah disaring | ... | PASS |
| 6 | P1 kosong tanpa P2 | DeteksiPass2Test | PASS |
| 7 | P1 berisi picu P2 | ... | PASS |
| 8 | Per-instansi + bbox + jumlahDeteksi | ... | PASS |
| 9 | P2 kosong fallback P1 | ... | PASS |
| 9b | Fixture deteksi nyata B1 5 instansi | ...respons deteksi nyata B1 | PASS |
| 10 | Tidak ada regresi | full suite 405 | PASS |

## Keputusan desain (asumsi, menunggu spec penuh)

- Dispatch hanya ringkas ("2-pass detection int 0-1000 +
  otoritas jumlah engine"); detail dieksekusi dari konteks ini.
- Konsumsi (spawn N sprite, panel jumlah engine) = task sibling
  task_d570b85d6fcd; antar-muka: 1 HasilCocok per box + bbox.
- Validasi tolak-mentah (tanpa clamp geometri karangan).

## Validasi live (F1-c)

- Direct-call 3.8-flash + prompt produksi + render B1: 5 box nama
  katalog persis (Ketapang .96, Lampu .92, Kacang .94, Pucuk .93/.88),
  semua dalam 0-1000 dan valid. Pipeline mencocokkan 5/5 (fixture).
- Kuota F1: 1 panggilan teks, 0 gambar. Tanpa POCO (milik T3).

## Slot-temp F1 (task_d6ff594bd191, 23 Nov, kuota 0)

RED dulu: SlotTempTest 7 butir ditulis sebelum implementasi (slot
bernomor, suhu/schema deteksi, render steril, fallback).

GREEN: SlotTanam.kt baru (barisSlot jangkar kiri-ke-kanan untuk
spesies <=5 unit, disisipkan ke rakitPrompt catatan render);
suhuDeteksi=0.0 + responseMimeType/responseSchema pada badan JSON
deteksi; rakitBadanJson render TIDAK bawa suhu/schema (steril
artistik); fallback parse defensif dipertahankan (tes: skema
diabaikan server tetap lolos).

| # | Butir | Hasil |
|---|-------|-------|
| 1 | barisSlot format bernomor jangkar | PASS |
| 2 | barisSlot kosong bila >5 unit | PASS |
| 3 | prompt render memuat daftar slot | PASS |
| 4 | prompt render tanpa slot bila >5 | PASS |
| 5 | badan deteksi suhu 0.0 + schema | PASS |
| 6 | badan render steril (tanpa schema) | PASS |
| 7 | fallback parse bila schema diabaikan | PASS |
| 8 | Tidak ada regresi | full suite 442 PASS |

Catatan alat: filter --tests + config-cache menayangkan XML basi
(1 gagal semu "not mocked"); hijau valid didapat dari
:testDebugUnitTest --rerun-tasks penuh. Kegagalan kompilasi sesaat
di tengah jalan = edit paralel checkout bersama, pulih sendiri.
