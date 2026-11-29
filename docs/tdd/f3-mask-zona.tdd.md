# TDD F3 — mask-zona render-edit (pengganti sprite generik)

Tanggal: 24 Nov 2026. Task: task_427fc50e4729. Kuota: 0 (JVM + fixture).
Acuan: blueprint T5 2-tahap (jurnal 22 Nov 01:30) + fidelitas §3/§5 +
mask-code §2-§3. Target jujur: fondasi + 1 zona live; multi-zona penuh
boleh lewat 30 Nov.

## Status: GREEN critic (15/15) + suite penuh 468/468, 0 gagal

RED terverifikasi: kompilasi gagal `Unresolved reference 'MaskZona'`,
`'EstimasiTanam'`, `'TahapZona'` sebelum implementasi.

## F3-a mask zona — GREEN (5/5)

Mask biner per zona dari polygon rasio / bbox 0-1000 + dilasi
morfologi + overlap bawah. Tanpa duplikasi: dilasi memakai
`MaskGanti.dilasiUntukLebar`, ray-cast dipakai bersama
`EstimasiTanam` (internal, bukan salinan), feather/compositing
memakai `KompositRevisi.gabung`.

| # | Butir | Hasil |
|---|-------|-------|
| a1 | isi polygon putih-dalam hitam-luar seukuran gambar | PASS |
| a2 | mask bbox 0-1000 reuse skala F1 | PASS |
| a3 | dilasi morfologi sejauh radius | PASS |
| a4 | polygon degenerate = mask hitam jujur | PASS |
| a5 | komposit zona: luar mask identik dasar | PASS |

File: `ai/render/MaskZona.kt` (baru).

## F3-b prompt 2-tahap — GREEN (5/5)

Tahap-1 Vision-to-JSON (2 layer: bersih + bercoret 70-80%) DULU,
BARU tahap-2 image-edit. Meniru pola IdentifikasiVision (builder +
parse murni; HTTP milik pemanggil saat live).

| # | Butir | Hasil |
|---|-------|-------|
| b1 | lapis coret: blend 75% dalam polygon, luar identik | PASS |
| b2 | prompt tahap-1: legenda + katalog + hapus coretan | PASS |
| b3 | parse estimasi valid 2 butir lengkap | PASS |
| b4 | parse buang butir cacat tanpa gagal | PASS |
| b5 | skema wajibkan 5 kunci | PASS |

Koreksi: b2 sempat merah — klausa hapus hanya Inggris ("REMOVE").
Blueprint T5 memakai Indonesia ("hapus garis coretan"), jadi prompt
dibuat dwibahasa; kontrak blueprint menang atas draf tes.

File: `ai/EstimasiTanam.kt` (baru: ButirEstimasi + SKEMA_ESTIMASI +
lapisCoret + rakitPromptTahap1 + parseEstimasi).

## F3-c painter — GREEN (5/5)

Urutan back-to-front + overlap 15-20% + bagi tahap 2-3 spesies +
klausa oklusi + cahaya dikunci. Tahap-2 REUSE `GantiRequest`
Ganti-AI penuh (tiap tahap = 1 inpainting zona, base = output tahap
sebelumnya) — tanpa backend baru.

| # | Butir | Hasil |
|---|-------|-------|
| c1 | urut belakang-ke-depan dari atas polygon | PASS |
| c2 | overlap perluas mask ke bawah 20% | PASS |
| c3 | bagi tahap maks 3 spesies | PASS |
| c4 | klausa: oklusi + KUNCI_CAHAYA bersama | PASS |
| c5 | permintaan tahap-2 reuse GantiRequest | PASS |

File: `ai/render/TahapZona.kt` (baru); overlap di `MaskZona`.

## Keputusan desain

- Geometri cacat (bbox invalid, polygon <3) = mask hitam jujur,
  meniru aturan F1 (buang, bukan jepit karangan).
- `KUNCI_CAHAYA` tetap konstanta tunggal milik MaskGanti (§5:
  kalimat persis sama semua tahap) — F3 hanya memakai.
- Referensi B per zona + orkestrasi UI multi-tahap = kerja
  lanjutan (di luar fondasi ini); fondasi siap dicantol.
- OOM §3: raster sekali saat kirim (bukan per-frame); produksi
  wajib jalan di Dispatchers.Default (contoh ada di MainActivity
  jalur Ganti-AI).

## Validasi live (tertunda slot POCO)

Maks 3 render zona per spec — BELUM dipakai (kuota 0). Perangkat
milik jcode; fondasi + 1 zona live ikut antre slot.

## Tes

`F3MaskZonaTest.kt` (baru, 15 butir). Full suite --rerun-tasks:
468/468 hijau.

## F3-UI orkestrasi tahap — GREEN (10/10)

Dialog daftar zona terurut + tombol render-per-tahap + progres +
batal; tiap tahap memakai output tahap sebelumnya sebagai base;
tahap terakhir masuk jalur render biasa (SETUJU-2/RAB/kanvas reuse
utuh, tanpa duplikasi jalur).

| # | Butir | Hasil |
|---|-------|-------|
| u1 | rencanakan urut painter + mask tak kosong | PASS |
| u2 | jalankan rantai base + progres urut | PASS |
| u3 | gagal tengah jalan berhenti null | PASS |
| u4 | batal tengah jalan hentikan progres | PASS |
| u5 | mask kosong fallback 1-tahap | PASS |
| u6 | susun lewati zona tanpa nama/referensi | PASS |
| u7 | mulai susun daftar urut painter | PASS |
| u8 | progres dan batal perbarui status | PASS |
| u9 | terapkan hasil catat riwayat jalur biasa | PASS |
| u10 | dialog: daftar + render + progres + batal | PASS |

Keputusan: `PelukisBertahap` (engine suspend, mock-able) +
state ViewModel + `DialogTahapZona` + cantolan ChatStudioScreen
(tombol "Render per zona" + Job + base kumulatif). "Render sampai
tahap N" = kumulatif 1..N per zonaId (tahan terhadap lewati).
Hasil final mengganti statusRender Sukses → Setuju, kebutuhan,
Lihat 2.5D reuse penuh. Zona tak terpecahkan DILEWATI, bukan
dihalusinasi. Batal = Job.cancel (kontrak korutin).

Koreksi tes: u4 awal melawan structured concurrency (harapkan
null pasca-cancel) — ditulis ulang assert job cancelled +
progres mentok; u10 butuh dua fase (tombol render aktif saat
diam, Batal aktif saat berjalan).

File: `ai/render/PelukisBertahap.kt` + `ui/chat/DialogTahapZona.kt`
(baru); `LandscapeViewModel` (StatusTahapZona + TahapZonaUiState +
mulai/progres/batal/terapkan); `ChatStudioScreen` (4 callback +
tombol + dialog + job); `MainActivity` (wiring); `F3UiTest`
(10 butir). Full suite --rerun-tasks: 490/490 hijau.

BUTUH-SLOT: verifikasi sentuh POCO (aliran dialog + render-per-tahap
+ batal) menyusul slot perangkat (milik jcode). Kuota 0.
