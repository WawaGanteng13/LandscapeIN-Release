# TDD Lane 3 — Gate Foto Fail-Closed (`PeoplePhotoGate`)

Tanggal: 2026-12-15
Pelaksana: worker lane-3 (basis `WawaGanteng13/manta` pasca-merge PR 1+2)
Batasan: tanpa commit ke main; kerja di branch `lane-3-photo-gate`.
Kuota: 0 render AI (murni JVM + Robolectric, bitmap sintetis).

## Kontrak

- SATU gerbang untuk SEMUA entry render: foto lahan (kamera + galeri) dan
  foto referensi (picker referensi, sebelumnya tanpa gerbang sama sekali).
- Fail-closed: orang ditolak; galat deteksi, waktu habis, dan luring
  ditolak (status orang tak diketahui, bukan diloloskan).
- `FaceDetector` fail-open DIHAPUS: `FotoCheck.adaWajah()` kini
  mengembalikan `HasilDeteksi` sealed (`Bersih`/`Berorang`/`TakDiketahui`),
  bukan `Boolean`; `ukurDariBitmap()` memetakan `TakDiketahui` ke
  `DATA_TIDAK_VALID` dan `Berorang` ke `ADA_ORANG` (orang tak pernah
  diturunkan ke alasan kualitas yang bisa dioverride).
- Override "Pakai saja" HANYA untuk cacat kualitas (gelap, datar, buram).
  Untuk orang dan gagal-deteksi tidak ada override; penggantinya arahan
  blur/crop/ambil ulang di dialog + callback `onPakaiSaja` dijaga ganda
  di `MainActivity` (tak bisa dioverride walau dipanggil manual).
- Referensi yang ditolak masuk state `referensiBuruk` dengan dialog yang
  sama; ambil ulang membuka picker referensi yang sama.

## RED

`PeoplePhotoGateTest` (10 uji: orang ditolak, galat ditolak, tak-diketahui
ditolak, detektor melempar ditolak, waktu habis ditolak, luring ditolak,
referensi difilter, non-orang lolos, aturan override, pesan remediasi)
+ `PhotoGateUiTest` (4 uji: dialog orang tanpa pakai-saja + remediasi,
dialog gagal-deteksi tanpa pakai-saja, dialog gelap tetap boleh pakai-saja)
ditulis dulu tanpa kode produksi.
Verifikasi RED: `./gradlew :app:testDebugUnitTest ...` GAGAL kompilasi —
`Unresolved reference: PeoplePhotoGate` (build 6m2d, exit 1).

## GREEN

Kode produksi baru:
1. `ui/ai/PeoplePhotoGate.kt` — `nilai()` (hanya terverifikasi + tanpa
   orang yang lolos), `periksa()` (bungkus detektor suspend + batas waktu
   3000ms; sela/waktu-habis/luring = ditolak, pembatalan diteruskan),
   `saringReferensi()`, `bolehOverride()`, `pesan()` (tanpa em-dash).
2. `ui/ai/FotoCheck.kt` — `adaWajah()` fail-closed + `ukurDariBitmap()`
   person-first di level pipeline (`nilai()` murni tak berubah sehingga
   `FotoCheckOrangTest` prioritas kualitas-vs-orang tetap hijau).
3. `ui/camera/DialogFotoBuruk.kt` — tombol "Pakai saja" hanya bila
   `bolehOverride`; bila tidak, tampil teks remediasi blur/crop
   (`foto_buruk_remediasi`).
4. `MainActivity.kt` — picker referensi dirutekan lewat gerbang yang sama;
   state `referensiBuruk` + dialog; guard `bolehOverride` di kedua callback
   `onPakaiSaja` (lahan + referensi).

Uji yang diperbarui: `DialogFotoBurukTest` kasus orang (assert lama
"pakai_btn tampil" usang karena override orang dihapus sesuai kontrak;
diganti assert tanpa-override + remediasi). Satu kegagalan Falls-positif
perantara (`onNodeWithText("orang")` cocok 2 node: pesan + remediasi)
diperbaiki di sisi assertion (jadi "Minta orang menjauh"), bukan di
produksi.

## Hasil uji

- Targeted lane-3: BUILD SUCCESSFUL (2m9d).
  PeoplePhotoGateTest 10, PhotoGateUiTest 4, DialogFotoBurukTest 3,
  FotoCheckOrangTest 4, FotoCheckTest 5, FotoCheckPesanTest 2,
  FotoCheckPikselTest 4 — 32/32 hijau, 0 gagal.
- Full suite (`./gradlew :app:testDebugUnitTest`, 2026-12-15, Windows):
  116 suites, 713 tests — 712 lolos, 1 gagal, 0 errors.
  Satu-satunya yang gagal adalah CUJ-6 `FullE2eWorkflowTest`
  ("PDF RAB via FileProvider ke WhatsApp"):
  `expected:<...action.[SEND]> but was:<...action.[VIEW]>` —
  IDENTIK dengan kegagalan pra-ada yang didokumentasikan lane-2
  (kanonikalisasi path Windows di Robolectric, CI ubuntu tak terdampak),
  BUKAN regresi lane-3: `git diff --name-only` hanya menyentuh
  `MainActivity.kt`, `FotoCheck.kt`, `DialogFotoBuruk.kt`,
  `DialogFotoBurukTest.kt` + file baru lane-3 (`PeoplePhotoGate`,
  2 file uji, doc ini); tak ada sentuhan ke `ProposalPdfActions`,
  `WhatsappHelper`, `FileProvider`, `AndroidManifest`, maupun jalur kuota.
- Tanpa commit/push ke main. Tanpa render AI (kuota 0).
