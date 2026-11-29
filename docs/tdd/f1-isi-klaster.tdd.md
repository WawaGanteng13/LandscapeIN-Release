# TDD Isi-Klaster: Box Hamparan → N Sprite Ubin

- **RED**: tes gagal kompilasi (simbol belum ada).
- **GREEN**: 11/11 tes baru; full suite 433/435 (2 merah = RED T3 paralel, di bawah).

## Kontrak

1. N = luas box x bedeng / spacing^2, dijepit 1..40, tak pernah 0.
2. Spacing katalog <= 0 memakai bawaan 25cm.
3. Ubin grid + jitter seed-tetap, deterministik, di dalam box.
4. Jangkar bawah-tengah; skala + z reuse PenempatanBbox.
5. Klaster groundcover dari pass-2; kunci menghitung N engine.
6. Label jujur "(hamparan ±X m2)" di panel + WA.
7. Non-klaster/tanpa-bbox = perilaku lama.

## Hasil uji

| # | Perilaku | Tes | Status |
|---|----------|-----|--------|
| 1 | N Kacang B1 = 8 | IsiKlasterTest | PASS |
| 2 | Clamp 40 | ... | PASS |
| 3 | Min 1 + fallback spacing | ... | PASS |
| 4 | Deterministik + dalam box | ... | PASS |
| 5 | Z rank + skala jepit | ... | PASS |
| 6 | Format label | ... | PASS |
| 7 | Area per id | ... | PASS |
| 8 | Terapkan N elemen | ... | PASS |
| 9 | Non-klaster 1 elemen | ... | PASS |
| 10 | Kunci N engine | ... | PASS |
| 11 | Panel label hamparan | ... | PASS |
| 12 | Tidak ada regresi | full suite 433/435 | PASS-BERSYARAT |

## Catatan suite (jujur)

Dua merah berasal dari `KillAppRestoreTest` (T3, agen paralel,
mendarat 23 Nov 21:09 di tengah slice ini): gate kanvas + approval
pasca-restore — fitur T3 yang masih RED. Diverifikasi BUKAN regresi
pekerjaan ini: tes memakai API T3 baru (renderPngStore/renderHistory/
setujuiRenderUntukUji/tabTersedia) di luar jalur ubahan isi-klaster,
dan seluruh 433 sisanya (termasuk 11 baru + semua tetangga) hijau.
Perbaikan nama-tes kolon oleh penulis ini (3 baris mekanis) hanya
membuka kompilasi; implementasi T3 milik agen T3.

## Keputusan desain

- Klaster = kategori GROUND_COVER (flag di pass-2, deterministik,
  tanpa butuh model menandai).
- Rumput Gajah Mini spacing katalog 0 -> fallback 25cm (1m2 -> 16).
- yardAreaSqm sebagai luas bedeng per spec (kalibrasi milik denah).
- Pseudo-box per tile -> PenempatanBbox (nol duplikasi geometri).

## Kuota

- 0 API call (JVM murni). BUTUH-SLOT: visual ubin di perangkat.
