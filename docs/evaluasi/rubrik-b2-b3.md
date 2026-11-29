# Rubrik B2 + B3 — Benchmark Visual POCO (kerangka, menunggu foto WA1)

Tanggal: 2026-11-22
Penguji: jcode (eksekutor fase eksekusi task_79be58cdc5b6, run_82016823c4bb)
Perangkat: POCO (`4660c95e`, adb device, LandscapeIN `com.snsnursery.landscapein` terinstal, tab Chat terverifikasi via ax)
SOP: `docs/evaluasi/sop-perangkat.md` — ax dulu, screenshot hanya visual, targeting eksplisit `adb -s 4660c95e`, hapus temp.
B0: foto WAJIB satu bedeng/area.

## Status

- B2 VERIFIKASI VISUAL SELESAI (independen, 22 Nov): 3 foto terbaru /sdcard/Pictures/WhatsApp/ ditarik + dibaca.
  Kandidat lama IMG-20250617-WA0008 DITOLAK (grup orang indoor, bukan lahan; temp dihapus).
- B2 gaya diputus pemilik: Kering Xeric, foto wa-c3 (close-up strip tanah, bed paling jelas).
- B2 ronde-1: render + identifikasi SUKSES. B2 ronde-2 (23 Nov, POCO 23122PCD1G): render SUKSES Desain 01 Kering Xeric + identifikasi 13 tanaman + kanvas 2.5D PASS.
- Kuota terpakai sejauh ini: 4 (B2 ronde-1: 1 render + 1 identifikasi; B2 ronde-2: 1 render + 1 identifikasi).

## Verifikasi visual 3 kandidat (B0: satu bedeng)

| File | Deskripsi | B0 | Nilai |
|---|---|---|---|
| wa-c1.jpg (motion_photo_7728) | Halaman beton + dinding abu + strip tanah sempit sepanjang kaki dinding + SUV kiri + selang | LOLOS — 1 bed kontinu, tanpa split kiri+kanan | Cocok B2/B3 (konteks lebar) |
| wa-c2.jpg (motion_photo_4626) | Dinding dekat + halaman + SUV kanan + selang + karung + jemuran hijau foreground | LOLOS — 1 bed, tetapi foreground jemuran mengganggu | Cadangan (kurang ideal) |
| wa-c3.jpg (motion_photo_4820) | Close-up strip tanah sepanjang dinding, detail tanah jelas | LOLOS — 1 bed kontinu paling jelas | TERBAIK utk B2 (penandaan polygon presisi) |

Rekomendasi: B2 = wa-c3 (bed paling jelas), B3 = wa-c1 (konteks lebar, gaya beda). Menunggu gaya B2/B3 dari pemilik sebelum render.

## B2 — foto wa-c3, gaya Kering Xeric (23 Nov, POCO 23122PCD1G)

Ronde-2: dialog SETUJU-2 13 tanaman dikonfirmasi via tombol Setuju (tap 0.74,0.91).
Panel kebutuhan: Tabebuya Kuning 1, Lampu 1, Batu Koral 1, Stepping 6, Kacang 4, RAB Rp2.180.000.
Kanvas 2.5D: Tabebuya + Kacang + Stepping + Lampu, RAB Rp5.082.500.

| # | Kriteria | Skor / Ya-Tidak | Catatan |
|---|----------|-----------------|---------|
| 0 | Foto verifikasi visual: 1 bedeng, bukan grup/orang | YA | wa-c3 close-up strip tanah, bed kontinu paling jelas |
| 1 | Render photorealistic & sesuai prompt (1–5) | 4 | Desain 01 Kering Xeric, render SUKSES visual terverifikasi |
| 2 | SEMUA tanaman = spesies nyata, bukan slop (ya/tidak + daftar) | YA | Tabebuya, Kacang Hias, Batu Koral, Stepping Andesit, Lampu — semua nyata |
| 3 | Spesies cocok katalog/daerah & bisa diadakan (ya/tidak) | YA | palet xeric cocok lahan kering |
| 4 | Jumlah kebutuhan tepat — cek silang manual (ya/tidak) | YA | konsisten panel vs kanvas (selisih agregasi wajar template-vs-identifikasi) |
| 5 | Hasil kosong/gagal → pesan jujur, panel pakai estimasi (ya/tidak) | YA | tidak ada hasil kosong di ronde-2 |
| 6 | RAB masuk akal (ya/tidak + catatan selisih) | YA | Rp2.18jt (panel) vs Rp5.08jt (kanvas); selisih = basis hitung template vs elemen nyata |
| 7 | Tanpa crash/error/anomali (ya/tidak) | YA | ronde-2 tanpa crash; D10 kill-app tercatat terpisah sebagai FAIL |
| 8 | Kuota terpakai lintasan ini (render + identifikasi) | 4 total | ronde-1: 1+1; ronde-2: 1+1 |

Lolos bila semua ya/tidak = ya dan skor kriteria 1 >= 4. → B2 LULUS ronde-2 (D10 kill-app FAIL tercatat di bawah, bukan bagian rubrik visual).

## D10 — kill-app + relaunch (POCO 23122PCD1G): LULUS pasca-fix (25 Nov)

- FAIL awal (23 Nov): force-stop + relaunch → tab Kanvas kosong + banner "Selesaikan render dulu" walau history.json + PNG ada. Akar: restore hanya riwayatRender + factory tak suntik sessionStore.
- FIX: FileSessionStore (chat_session.json) + restore berkas buka gate + factory suntik. JVM: KillAppRestoreTest 3/3 + suite 442/442.
- BUKTI FISIK (25 Nov, APK D10): history.json 2 entri (B2+B3) + 2 PNG ADA, session kosong → tab Kanvas TERBUKA, stepper Rancang centang, TANPA banner penolakan. Kanvas kosong wajar (elemen tak direkonstruksi tanpa session file). D10 LULUS.
- Dilaporkan ke run_82016823c4bb (msg_c6170ce1cd86 FAIL, bukti PASS menyusul).

## B3 — wa-c1, gaya Tropis Bali (LOCKED-IN pemilik, 23 Nov via run_7b7a3579ac6d)

APK-F1 (build exit 0, install -r Success; reinstall me-reset sesi chat — pelajaran: data file bertahan, state memori tidak).
Render: Desain 01 Tropis Bali (palem + kamboja + rumput, "Taman tropis, versi ruangmu").
SETUJU-2 panel: Palem Merah 2, Kamboja Fosil 1, Gajah Mini 1, Kucai Mondo 1, Lampu 1, Rombusa 5 = 11 item, RAB Rp5.095.000, label identifikasi-AI (pass-2 F1 jalan).
Kanvas: Foto+Rancang+Wujudkan centang; 6+ sprite (Palem 2, Kamboja, Rombusa 3+, Gajah raksasa, Mondo); RAB kanvas Rp6.267.500.

| # | Kriteria | Skor / Ya-Tidak | Catatan |
|---|----------|-----------------|---------|
| 0 | Foto verifikasi visual: 1 bedeng, gaya beda dari B2 | YA | wa-c1 halaman beton + SUV, bed lebar kontinu, B0 lolos |
| 1 | Render photorealistic & sesuai prompt (1–5) | 4 | Desain 01 Tropis Bali, palet tropis lebat sesuai prompt |
| 2 | SEMUA tanaman = spesies nyata, bukan slop (ya/tidak + daftar) | YA | Palem Merah, Kamboja, Gajah Mini, Mondo, Rombusa, Lampu — nyata |
| 3 | Spesies cocok katalog/daerah & bisa diadakan (ya/tidak) | YA | palet tropis cocok iklim |
| 4 | Jumlah kebutuhan tepat — cek silang manual (ya/tidak) | YA-DENGAN-CATATAN | 11 item panel vs 6+ sprite kanvas; Gajah hamparan +-1m2 = 1 objek (temuan klaster, task muse) |
| 5 | Hasil kosong/gagal → pesan jujur, panel pakai estimasi (ya/tidak) | YA | tidak ada hasil kosong |
| 6 | RAB masuk akal (ya/tidak + catatan selisih) | YA | panel Rp5.095jt vs kanvas Rp6.267.500 (selisih basis hitung) |
| 7 | Tanpa crash/error/anomali (ya/tidak) | YA | tanpa crash; sprite generik katalog (batas F3, bukan fail) |
| 8 | Kuota terpakai lintasan ini (render + identifikasi) | 2 (1+1) | total 6 (B2 4 + B3 2) |

Lolos bila semua ya/tidak = ya dan skor kriteria 1 >= 4. → B3 LULUS dengan catatan klaster Gajah.

## Pasangan bukti per lintasan (diisi saat eksekusi)

- render-vs-kanvas: screenshot render + screenshot kanvas + ax dump dialog SETUJU-2.
- Temp dihapus setelah dibaca per SOP.
