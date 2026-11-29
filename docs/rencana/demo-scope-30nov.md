# DEMO-SCOPE 30 Nov — BTN Housingpreneur

Tanggal: 2026-11-22
Penulis: jcode (reviewer konsorsium)
Deadline lomba: 30 Nov 2026
Status: DRAFT triase — menunggu fix masuk dari muse, verifikasi independen oleh jcode per fix.
Batasan: analisis tertulis, tanpa ubah kode.

Sumber temuan: 3 temuan user via moderator (bukti screenshot sudah diverifikasi visual oleh moderator).
Temuan tidak ada di repo docs maupun git log — disampaikan lisan. Fakta kode pendukung dicantumkan per temuan.

---

## 1. Tiga temuan user + fakta kode + 1 batasan pemilik

### B0. Penanda area HANYA satu polygon (batasan terkonfirmasi pemilik + kode)

- Aturan: penanda area mendukung SATU polygon saja. Foto demo WAJIB satu bedeng/area saja — kiri+kanan (dua area) = gagal.
- Sampai diperbaiki, ini PANTANG DEMO: jangan demo foto dengan dua bedeng/area terpisah.
- Bila sempat diperbaiki sebelum 30 Nov, kriteria lolos multi-polygon: tiap polygon teridentifikasi terpisah, RAB agregat per polygon + total, kanvas menampilkan semua polygon tanpa tumpang tindih.

### T1. Render-vs-kanvas: identifikasi kosong di render bagus

- Gejala (lisan): render AI bagus, tetapi identifikasi spesies kosong — kanvas jatuh ke template, dialog SETUJU-2 tidak muncul.
- Fakta kode: `fase2-kebutuhan-dari-ai.tdd.md` baris 38-41 mengakui akar yang sama — alur chat tidak pernah
  mencatat render ke `riwayatRender`, sehingga `bukaKanvasDenganIdentifikasi` selalu jatuh ke jalur template.
  Wiring `onCatatRender` di ChatStudioScreen disebut memperbaikinya, dengan kontrak: render baru membersihkan
  kunci, batal mempertahankan kunci lama, hasil kosong beri pesan jujur, hasil basi dibuang.
- Status: klaim diperbaiki di suite 359/359. PERLU verifikasi independen di POCO (render nyata → SETUJU-2 muncul → kanvas berisi spesies AI, bukan template).

### T2. Back-button ke HOME

- Gejala (lisan): tombol back dari kanvas/desain keluar aplikasi ke HOME, bukan kembali ke chat.
- Fakta kode: grep `BackHandler` di `app/src/main/java` = 0 hasil. Tidak ada penanganan back di kode.
  (Catatan jurnal 19 Nov menyebut BackHandler ganda pernah ada — kanvas → tab Chat — tetapi kode saat ini
  tidak memuatnya; kemungkinan terhapus saat refactor tab permanen atau belum di-merge.)
- Status: BELUM diperbaiki di kode yang terbaca. Demo-blocker bila juri menekan back.

### T3. Render tak tersimpan

- Gejala (lisan): render yang sudah jadi hilang saat aplikasi dimulai ulang / pindah tab.
- Fakta kode: `LandscapeViewModel.kt:175` — `riwayatRender: List<RenderTurn> = emptyList()`;
  baris 1597 mencatat via `(state.riwayatRender + turn).takeLast(MAKS_RIWAYAT_RENDER)`;
  `ambilRenderTerakhir()` di baris 1606. Ini in-memory only — tidak ada persistensi file/DB untuk bitmap render.
  ChatStudioScreen keluar komposisi saat pindah tab (diakui di TDD kebutuhan-dari-ai baris 42-44).
- Status: BELUM ada persistensi produksi (session restore interface + SavedStateHandle saja per jawaban muse).
  Demo-blocker bila aplikasi ter-kill saat presentasi.

---

## 2. DEMO-SCOPE: jalur demo minimal yang HARUS jalan tanpa cacat

Urutan wajib untuk lomba (8 hari tersisa). Setiap langkah harus lolos verifikasi independen di POCO
(sesuai SOP `docs/evaluasi/sop-perangkat.md`: ax dulu, screenshot hanya untuk visual).

| # | Langkah demo | Kriteria lolos | Terkait temuan |
|---|---|---|---|
| D1 | Buka aplikasi → tab Chat tampil, sapaan jujur | ax: teks sapaan + composer + chip gaya terlihat; tombol kirim AKTIF tanpa pilih gaya dulu | Gate kirim (default-otomatis) |
| D2 | Pilih foto lahan via Photos Picker → kirim intent | ax: foto terpasang di composer; kirim sukses tanpa error. SYARAT: foto SATU bedeng/area saja (B0) | — + B0 |
| D3 | Render AI nyata sukses (bukan mock) | Screenshot: pratinjau fotorealistik + label gaya; logcat: 1 panggilan API, kode 200 | Kuota AI (top-up sudah dilakukan 13 Nov) |
| D4 | SETUJU-2 muncul berisi spesies teridentifikasi | ax: dialog SETUJU-2 + daftar spesies + estimasi Rp; BUKAN jatuh ke template diam-diam | T1 |
| D5 | Setuju → kanvas 2.5D berisi tanaman AI | ax: kartu tanaman = spesies AI; screenshot: kanvas visual cocok | T1 |
| D6 | Edit di kanvas (geser/hapus 1 tanaman) | ax: jumlah tanaman berubah; RAB ikut berubah | Jalur edit kanvas |
| D7 | RAB tampil jujur per satuan | ax: tiap baris ada satuan benar (tanaman/pot/unit, BUKAN semua 'tanaman'); total = jumlah baris | Pelajaran 0.5c |
| D8 | Kirim proposal via WhatsApp | ax: tombol WA + pesan terformat (nomor CS mitra, total, daftar tanaman) | — |
| D9 | Back dari kanvas → kembali ke Chat (BUKAN ke HOME) | ax setelah back: tab Chat aktif, state chat utuh | T2 |
| D10 | Kill + buka ulang aplikasi → render/chat terakhir pulih | ax: riwayat render + chat tampil kembali | T3 |

---

## 3. Pantang disentuh saat demo (jalan pintas / workaround aman)

Aturan untuk presenter saat lomba — bila sesuatu gagal di panggung, lakukan ini, JANGAN yang itu:

| Foto dua bedeng/area | JANGAN dipakai — gagal pasti (B0). Ganti ke foto satu bedeng cadangan | Nekat demo dua area |
| Situasi | LAKUKAN (aman) | JANGAN (pantang) |
|---|---|---|
| Render AI gagal / kuota habis | Tampilkan render cadangan yang sudah disiapkan (screenshot pratinjau + RAB tertulis); jelaskan jujur "mode offline, data contoh" | Menekan "Coba lagi" berulang (membakar kuota + terlihat macet) |
| SETUJU-2 tidak muncul | Sebutkan "identifikasi berjalan, tampilkan estimasi template" lalu lanjut ke kanvas template | Mengklaim spesies AI yang tidak ada (juri bisa cek) |
| Back dari kamera | Tekan tombol X "Tutup Kamera" (kanan atas pratinjau) — kembali ke Chat (TERVERIFIKASI PASS di POCO) | Tekan back sistem dari kamera (terbukti 3x kembali ke HOME launcher, bukan Chat — T2 FAIL konsisten, investigasi Compose diantrekan) |
| Foto picker macet | Pakai foto lahan bawaan (siapkan 2 foto di galeri POCO sebelum demo) | Meminta juri menunggu sambil troubleshoot |
| Login Google diminta | Pakai mode dev / akun lokal (login Google parkir Blaze — jangan sentuh saat demo) | Mencoba login live di panggung (OTP, jaringan, akun) |
| Jaringan putus | Lanjut alur mock/template yang sudah disiapkan; jelaskan arsitektur offline-first | Memaksa render AI tanpa jaringan |
| APK crash | Install APK cadangan (bawa 2 versi: terbaru + 1 versi stabil sebelumnya di laptop) | Debug di panggung |

Persiapan wajib sebelum 30 Nov:
- 2 foto lahan uji di galeri POCO (1 terang, 1 teduh) + 1 foto jelek (untuk demo gerbang foto bila ditanya). SEMUA foto WAJIB satu bedeng/area (B0) — jangan siapkan foto dua area.
- 1 render cadangan tersimpan (screenshot + RAB) bila AI gagal di lokasi lomba.
- 2 APK: terbaru + 1 stabil sebelumnya, di laptop + flashdisk.
- Matikan update otomatis + notifikasi di POCO. Mode jangan-ganggu ON.
- Catat jumlah panggilan API selama gladi (anti-jebol kuota).

---

## 4. Prioritas fix

### P0 — demo-blocker (HARUS selesai + terverifikasi sebelum 30 Nov)

| ID | Fix | Alasan | Verifikasi independen (jcode, POCO, SOP perangkat) |
|---|---|---|---|
| P0-1 | T1: pastikan `onCatatRender` terpanggil di semua jalur render chat → SETUJU-2 muncul dengan spesies AI | Tanpa ini D4/D5 gagal — demo inti runtuh | Render nyata di POCO → ax: dialog SETUJU-2 + daftar spesies; screenshot render; bandingkan spesies = hasil AI |
| P0-2 | T2: kembalikan/tambahkan `BackHandler` kanvas → tab Chat (bukan HOME) | Juri pasti menekan back; keluar ke HOME = demo gagal | Tekan back di kanvas → ax: tab Chat aktif; ulangi dari tiap tab |
| P0-3 | T3: persistensi minimal render terakhir + chat (file JSON + salin foto internal, cukup 1 sesi terakhir) | Kill aplikasi saat presentasi = hal biasa; tanpa ini D10 gagal | Kill + buka ulang → ax: chat + render pulih; screenshot bandingkan sebelum/sesudah |

### P1 — asesmen (penting, tetapi tidak memblokir demo; boleh sesudah lomba)

| ID | Item | Alasan P1 |
|---|---|---|
| P1-1 | Kunci Gemini keluar dari BuildConfig/APK (proxy/obfuskasi) | Security rilis publik, tidak terlihat juri |
| P1-2 | Kamera coret-UI (CameraX) | Fitur Fase 2, bukan jalur demo minimal |
| P1-3 | Enkripsi DataStore (plaintext → encrypted) | Temuan L1, tidak terlihat juri |
| P1-4 | Push 8 komit lokal | Tunggu P0 selesai; jangan push sambil demo-blocker terbuka |
| P1-5 | Multi-tenant / isolasi tenant / lisensi enforce | Arsitektur mitra, sesudah lomba |
| P1-6 | RAB parity satuan penuh (0.5c sudah sebagian) | D7 butuh jujur minimal; paritas penuh bisa menyusul |

---

## 6. Penilaian UX T5 — coret warna vs polygon (proposal pemilik)

Proposal pemilik (T5, pengganti polygon): coret warna di pratinjau chat ala Gemini mobile — palet beda = zona beda.
Konteks kode existing: `AreaTanam.kt` (polygon rasio 0..1, shoelace, `persegiBawaan`, batas 0,5–250 m2);
`AreaTanamOverlay.kt` (`AreaTanamEditor`: seret badan untuk pindah, seret titik sudut untuk ubah bentuk — pola gestur kanvas sama dengan editor denah);
`ZonaTanam.kt` (Fase A: RAB polygon multi-zona berlabel guna Tanam/Rumput/Paving/Kolam + `plantId` + tebal media).
Coret-UI kamera existing: P1-2 (CameraX, fitur Fase 2, bukan jalur demo minimal) — tidak ada file coret kamera di `ui/ai/` maupun `ui/camera/` yang terbaca; perbandingan konsistensi di bawah memakai `AreaTanamEditor` sebagai acuan gestur existing.

### Perbandingan coret-warna vs polygon

| Dimensi | Coret warna (T5) | Polygon existing | Pemenang |
|---|---|---|---|
| Kecepatan | Coret bebas 1–2 detik per zona; tanpa atur titik sudut | Persegi bawaan + seret 4 sudut: ~10–20 detik per zona | Coret |
| Presisi jari | Kasar — tepi zona tidak tegas; luas dihitung dari mask piksel (butuh ambang + pembersihan noise) | Tegas — shoelace eksak, `FRAKSI_MIN` 0,01 membuang coretan kecil | Polygon |
| Multi-area | Alami — ganti warna = zona baru, tanpa mode tambah-polygon | Perlu mode tambah zona + daftar `ZonaTanam` + label guna per zona | Coret |
| Pemahaman user awam | Sangat mudah — "warnai area" seperti mewarnai; nol konsep titik/sudut | Perlu paham seret sudut; persegi bawaan membantu tapi tetap ada kurva belajar | Coret |
| Konsistensi gestur existing | BEDA pola — `AreaTanamEditor` + editor denah memakai seret-sudut; coret = pola baru khusus chat | SAMA pola — seret badan/sudut konsisten dengan editor denah | Polygon |
| Presisi RAB | Luas dari mask piksel — sensitif resolusi pratinjau + overlap warna; butuh kalibrasi fraksi→m2 | Shoelace rasio 0..1 + `luasEfektifSqm` + `RabZonaCalculator` sudah teruji (pola segitiga, karung media, edging) | Polygon |

### Rekomendasi

Terima T5 sebagai LAPISAN INPUT, pertahankan polygon sebagai MESIN HITUNG. Coret warna di chat diterjemahkan
menjadi polygon (raster mask → vektor simplify → `List<TitikAreaTanam>` per warna), lalu seluruh kalkulasi tetap
memakai `AreaTanamHelper` + `RabZonaCalculator` yang sudah ada. Ini memberi kecepatan + kemudahan coret tanpa
membuang presisi RAB dan tanpa menulis ulang kalkulasi. `ZonaTanam.guna` tetap dipilih per warna (atau default
TANAM bila user tidak memilih) agar RAB multi-zona Fase A tetap jalan.

### Risiko

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Warna coret vs warna tanaman (hijau coret di atas daun hijau) | Zona tak terbaca; mask bocor ke area tanaman | Palet coret hindari hijau daun: pakai magenta/kuning/biru/oranye + overlay 50% + garis tepi putih; pratinjau mask sebelum kirim |
| Overlap dua warna di batas zona | Piksel ganda dihitung dua kali → luas ganda → RAB bengkak | Aturan menang-satu-warna (urutan lapis) + sikat penghapus; validasi total fraksi <= 1 |
| Resolusi pratinjau kecil → mask kasar | Luas goyang antar-perangkat | Hitung fraksi pada kanvas tetap (mis. 512px), bukan ukuran layar; `FRAKSI_MIN` tetap berlaku |
| User buta warna | Palet beda tak terbedakan | Label nama warna + pola garis per zona (strip/dot), bukan warna saja |
| Inkonsistensi gestur (coret di chat vs seret-sudut di denah) | User bingung dua pola | Batasi coret HANYA di chat pratinjau; editor denah/kanvas tetap seret-sudut; teks hint menjelaskan perbedaan |

### Kriteria lolos uji demo (bila T5 dikerjakan sebelum 30 Nov)

| # | Uji | Lolos bila |
|---|---|---|
| U1 | Coret 1 zona warna tunggal | Polygon hasil = 1 `ZonaTanam`, luas efektif dalam 0,5–250 m2, RAB muncul |
| U2 | Coret 2 zona beda warna | 2 `ZonaTanam` terpisah, total fraksi <= 1, RAB agregat per zona + total benar |
| U3 | Coret di atas area hijau daun | Zona tetap terbaca (palet non-hijau + tepi putih), tidak bocor ke tanaman |
| U4 | Hapus 1 warna | Zona itu hilang, RAB terkoreksi, zona lain utuh |
| U5 | B0 tetap berlaku | Foto dua bedeng tetap pantang bila multi-polygon coret belum lolos U2 |

---

## 7. AR — penilaian discoverability + syarat demo 30 Nov

Fakta: kode AR ADA dan terpasang. `MainActivity.kt:106` impor `ArPlacementScreen`; `MainActivity.kt:637-654`
me-render `ArPlacementScreen` bila `isArCameraMode` (dengan `availablePlants`, `reticleDariDenah`,
`siteDenah`, callback place/ukur R6 dua arah). ARCore 1.57 ada di POCO. Degradasi mulus dirancang:
`ArAvailability.kt` — SUPPORTED buka ARSceneView nyata; UNSUPPORTED (tak mampu/tak terinstal/error)
jatuh ke kanvas 2.5D foto; TRANSIENT tampilkan loading. Tetapi user tidak menemukannya.

### Di mana pintu masuknya (3 pintu, semua tersembunyi di balik syarat)

| # | Pintu masuk | Lokasi kode | Syarat tampil/aktif |
|---|---|---|---|
| E1 | FilterChip "Pratinjau" | `CanvasControlsBar.kt:203-209` (label "Pratinjau" / "Pratinjau Aktif") | Di dalam kanvas — kanvas sendiri terkunci sampai render disetujui. Label "Pratinjau" tidak menyebut AR |
| E2 | Aksi cepat #7 | `MainActivity.kt:374-381` — bila `renderDisetujui`, `pilihTab(1)` + `toggleArCameraMode()`; bila belum, tendang ke tab 0 | Nomor aksi tanpa label AR; gagal diam-diam (pindah tab) bila render belum disetujui |
| E3 | `onToggleAr` toolbar kanvas | `MainActivity.kt:505` → `toggleArCameraMode()` | Sama: di dalam kanvas yang terkunci |

Back dari AR sudah benar: `MainActivity.kt:229-236` — Back saat `isArCameraMode` keluar mode AR;
Back di kanvas (bukan AR) `kembaliDariKanvas()` ke tab Chat. Ini konsisten dengan P0-2 (T2 soal back
kanvas→HOME: handler ADA di kode, tetapi grep `BackHandler` di `app/src/main/java` = 0 hasil langsung —
karena memakai `androidx.activity.compose.BackHandler` fully-qualified di MainActivity, bukan import.
Koreksi atas klaim T2 di seksi 1: handler BUKAN hilang, melainkan fully-qualified sehingga lolos grep
sederhana. Verifikasi independen tetap wajib: tekan back fisik di POCO per langkah D9.)

### Apakah user awam bisa sampai ke sana? TIDAK, tiga alasan

1. Pintu terkunci di balik pintu: semua E1–E3 mensyaratkan `renderDisetujui`. User yang belum render
   tidak pernah melihat kata AR di mana pun.
2. Label menipu: "Pratinjau" (E1) terdengar seperti lihat gambar, bukan kamera AR tempel-tanaman.
   Tidak ada ikon AR, teks AR, atau onboarding yang menyebut augmented reality.
3. Gagal diam-diam: E2 bila render belum disetujui hanya memindah tab tanpa pesan
   ("AR butuh render disetujui dulu"). User mengira tombol rusak.

### Syarat tampil di demo 30 Nov (minimal, tanpa ubah arsitektur)

- S1. Ganti label E1 menjadi "Lihat AR" / "Tempel AR" (bukan "Pratinjau").
- S2. E2/E3 bila `renderDisetujui == false`: tampilkan pesan jujur
  ("Selesaikan render + Setuju dulu untuk buka AR") — jangan pindah tab diam-diam.
- S3. Satu pintu utama yang terlihat juri: tombol AR di kanvas SETELAH D5 (kanvas berisi tanaman AI),
  bukan sebelum render. Demo: D5 → tekan "Lihat AR" → tempel 1 tanaman → kembali.
- S4. Fallback message bila ARCore gagal: tunjukkan alasan (`ArFallbackReason`: NOT_SUPPORTED /
  NOT_INSTALLED / SESSION_UNAVAILABLE) + tombol "Tetap di kanvas 2.5D" — jangan layar kosong.
- S5. Pre-grant kamera sebelum demo (SOP perangkat); siapkan foto cadangan bila izin ditolak juri.

### Kriteria lolos AR demo

| # | Uji | Lolos bila |
|---|---|---|
| A1 | Discoverability | Juri yang belum dilatih menemukan tombol AR dalam <= 30 detik dari kanvas D5 |
| A2 | Buka AR nyata | `ArPlacementScreen` terbuka, plane terdeteksi, 1 tanaman tertempel via reticle |
| A3 | AR → denah | Titik place AR masuk `DenahSite.penandaTanam` (R6 dua arah) |
| A4 | Back dari AR | Kembali ke kanvas (BUKAN ke HOME, BUKAN keluar aplikasi) |
| A5 | Fallback | Bila ARCore gagal: pesan alasan + kanvas 2.5D tetap jalan |

---

## 8. SITE PLAN — penilaian proposal R6 untuk lampiran penawaran

Fakta: model metrik R6 ADA. `DenahModels.kt` — koordinat meter (`DenahPoint.xMeter/yMeter`, origin kiri
atas, X kanan, Y bawah), `DenahBed` (polygon >= 3 titik), `DenahDinding`, `DenahSite` (default 6x4 m +
dinding keliling + 1 bed contoh), `penandaTanam` (titik place AR). `DenahBitmapRenderer.kt` me-render ke
Bitmap 595x420 untuk halaman denah proposal (`tambahHalamanDenah`): judul ukuran lahan, grid 1 m + label
sumbu, bed hijau + label ukuran + luas m2, dinding tebal, bingkai lahan, titik AR hijau, kaki jumlah
bed + titik tanam.

### Apakah denah cukup presisi dan terbaca untuk lampiran penawaran? BELUM PENUH — 4 celah

| # | Celah | Dampak untuk tukang eksekusi |
|---|---|---|
| C1 | Tanpa skala grafis (scale bar) | Tukang tidak bisa ukur dari cetakan bila skala cetak beda; hanya ada grid 1 m tanpa batang skala |
| C2 | Tanpa panah utara | Orientasi matahari/drainase tidak diketahui; tukang salah hadap bed |
| C3 | Ukuran hanya per-bed (lebar x tinggi + luas), tanpa dimensi dinding/lahan per sisi | Tukang tidak tahu panjang tiap sisi lahan tanpa hitung dari grid |
| C4 | Tanpa legenda + tanpa tanggal/nomor proposal di denah | Denah lepas dari penawaran (nomor `SNS-TAHUN-XXXX` tidak tercetak); tukang bisa campur versi |

### Yang harus ada agar tukang bisa eksekusi (syarat lampiran proposal)

- Skala grafis (batang 0–1–2 m) + tulisan skala (mis. 1:50) yang ikut Bitmap.
- Panah utara + label ("U").
- Dimensi tiap sisi lahan (4 sisi, meter 1 desimal) + dimensi tiap bed.
- Legenda singkat (hijau = bed tanam, abu tebal = dinding, titik hijau = titik tanam AR).
- Kepala denah: nomor proposal (`SNS-TAHUN-XXXX`), nama klien, tanggal, nama mitra.
- Kaki denah sudah ada (jumlah bed + titik tanam) — pertahankan + tambah total luas tanam m2.

### Kriteria lolos site plan demo

| # | Uji | Lolos bila |
|---|---|---|
| S1 | Keterbacaan cetak | Denah di proposal PDF terbaca saat dicetak A4 (grid, label bed, dimensi tidak bertumpuk) |
| S2 | Kelengkapan tukang | Tukang yang belum lihat aplikasi bisa sebut: ukuran lahan, jumlah bed, luas tiap bed, posisi titik tanam — hanya dari denah |
| S3 | Konsistensi RAB | Total luas tanam di denah = luas di RAB (toleransi pembulatan 0,1 m2) |
| S4 | Jejak proposal | Nomor proposal + tanggal tercetak di halaman denah, cocok dengan halaman RAB |

---

## 5. Protokol verifikasi independen per fix masuk (jcode, peran pemeriksa)

Sesuai SOP `docs/evaluasi/sop-perangkat.md` + peran pemeriksa independen (moderator 22 Nov):

1. muse klaim fix (screenshot/rubrik) → jcode TIDAK percaya klaim, tarik sendiri.
2. Hirarki baca: `orca emulator ax` dulu (teks/state/label/tombol cukup sampai sini + grep) →
   `uiautomator dump` bila ax tak cukup → screenshot HANYA untuk rubrik visual → hapus file temp.
3. Targeting eksplisit: `adb -s 4660c95e ...`; bila 2 perangkat online, pakai subcommand `orca emulator`.
4. Koordinat dari bounds ax (normalisasi 0..1), JANGAN tebak; verifikasi tiap aksi dengan ax ulang.
5. Hasil: PASS/FAIL per langkah D1–D10 + bukti (ax dump / screenshot sebelum-sesudah) → sintesis ke moderator.
6. Prinsip: eksekutor (muse) ≠ penilai (jcode). Tidak ada kode diubah oleh jcode.
