# TDD Lane 5 — Identitas Proposal Jujur + Hardening Sewa + Release Hygiene

Tanggal: 2026-12-15
Pelaksana: worker lane-5 (basis pasca-merge PR 1-3; lane-4 jalan paralel di
worktree damselfish, file yang disentuhnya DIHINDARI — semua produksi lane-5
adalah file BARU).
Batasan: tanpa commit ke main; kerja di branch `lane-5-proposal-hardening`.
Kuota: 0 render AI (murni JVM + Robolectric + node --test; proxy AI selalu mock).

## Kontrak

- Identitas proposal jujur: UUIDv7 (48-bit waktu + 12-bit sequence xor acak +
  62-bit acak) + ledger transaksi anti-duplikat (replay ID sama DITOLAK).
- Badge "Terkirim" HANYA setelah delivery-receipt sukses; intent terkirim
  (WhatsApp terbuka) belum berarti diterima dan tidak memicu badge.
- Isolasi tenant: proposal per-tenant terpisah (`tenants/{t}/{p}/`), tulis
  tanpa tenant valid DITOLAK (IllegalArgumentException, tanpa dialihkan).
- App Check enforce: tolak tanpa token valid SEBELUM counter/billing/AI
  disentuh (401; verifier tak dipanggil bila token kosong; melempar =
  fail-closed).
- Proxy backend AI + billing counter per-tenant: SATU sumber kebenaran
  (`ProxyContract`: path, header, medan wajib, status 401/400/429/200);
  render AI selalu mock lokal tanpa kunci berbayar; billing counter bulanan
  per tenant per fitur dalam satu transaksi + idempotensi kunci.
- Release hygiene: product flavors per segmen (mitra vs pusat) dan lingkungan
  (dev/staging/prod), AAB signed, lint di CI.

## RED

6 file uji ditulis dulu tanpa kode produksi:
`ProposalIdGeneratorTest` (8 uji: format UUIDv7, timestamp terekstrak,
tolak tak-valid, sequence beda, konkurensi 8x500 unik, ledger tolak ganda,
ledger tolak tak-valid, ledger konkurensi satu pemenang),
`ProposalDeliveryBadgeTest` (6 uji: badge hanya setelah receipt, intent gagal
tanpa badge, intent terkirim tanpa badge, receipt gagal, receipt tanpa intent
fail-closed, retry),
`ProposalTenantIsolationTest` (6 uji: antar-tenant, antar-proyek, tenant
tak-valid, ditangguhkan, hapus lingkup sendiri, path traversal),
`AppCheckGateTest` (5 uji: tanpa token tanpa panggil verifier, token kosong,
valid lolos, palsu 401, verifier melempar fail-closed),
`ProxyContractTest` (7 uji: path /v1, header kanonis, medan AI, medan
billing, status 401/400/429/200, mock tanpa token, mock tanpa kunci API),
`BillingCounterTest` (8 uji: isolasi tenant, isolasi fitur, replay idempoten,
tenant tak-valid, jumlah tak-valid, ganti bulan, konkurensi 200 tepat,
ember ikut jam server).
Verifikasi RED: `./gradlew :app:compileDebugUnitTestKotlin` GAGAL kompilasi —
`Unresolved reference` untuk ketujuh kelas produksi (6m6d, exit 1).

## GREEN

Kode produksi baru (semua file BARU, nol sentuhan ke file lane-4):
1. `ui/quotation/ProposalIdGenerator.kt` — UUIDv7 RFC 9562 + `ProposalLedger`
   transaksi anti-duplikat terkunci.
2. `ui/quotation/ProposalDeliveryStatus.kt` — `ProposalDeliveryTracker`
   (intent vs receipt; receipt tanpa intent sukses diabaikan).
3. `ui/quotation/ProposalTenantStore.kt` — JSON file per lingkup
   `tenants/{t}/{p}/proposal_{id}.json` + tolak traversal; parser ditulis
   tangan agar jalan di JVM murni.
4. `auth/AppCheckGate.kt` — gerbang token fail-closed (kosong = 401 tanpa
   panggil verifier; melempar = ditolak).
5. `auth/ProxyContract.kt` — path/header/medan/status tunggal.
6. `auth/AiBillingProxyClient.kt` — klien render-mock + billing fail-closed,
   parser tangan (tanpa org.json agar lolos JVM murni).
7. `auth/BillingCounterServer.kt` — cermin JVM transaksi billing (ember bulan
   jam server, idempotensi kunci, fail-closed).
8. `proxy/ai-billing-server.js` — `renderMock`/`catatBilling`/`periksaBilling`
   (transaksi Firestore, mock:true) + `proxy/ai-billing-server.test.js`
   (node:test, 8 uji hijau).
9. CI: flavors segmen (mitra, pusat) x lingkungan (dev, staging, prod) di
   `app/build.gradle.kts`; `.github/workflows/ci.yml` menjalankan uji,
   `lint`, dan AAB signed (`bundlePusatProdRelease` dengan keystore sekali
   pakai yang dibuat di CI).

Hasil uji: [diisi setelah full suite].

## Hasil uji

- Targeted lane-5 (`testPusatDevDebugUnitTest`, 2026-12-15): BUILD SUCCESSFUL.
  ProposalIdGeneratorTest 8, ProposalDeliveryBadgeTest 6,
  ProposalTenantIsolationTest 6, AppCheckGateTest 5, ProxyContractTest 8,
  BillingCounterTest 8 — 41/41 hijau, 0 gagal.
- Proxy node:test (`node --test proxy/ai-billing-server.test.js`): 8/8 hijau.
- Full suite (`:app:testPusatDevDebugUnitTest`, 2026-12-15, Windows):
  122 suites, 754 tests — 753 lolos, 1 gagal, 0 error. Satu-satunya yang
  gagal adalah CUJ-6 `FullE2eWorkflowTest`
  (`expected:<...action.[SEND]> but was:<...action.[VIEW]>`) — IDENTIK
  dengan kegagalan pra-ada yang didokumentasikan lane-2/lane-3
  (kanonikalisasi path Windows di Robolectric; CI ubuntu tak terdampak),
  BUKAN regresi lane-5 (`git status` hanya menyentuh `ci.yml`, `README.md`,
  `app/build.gradle.kts` + file baru lane-5; nol sentuhan ke
  `ProposalPdfActions`, `WhatsappHelper`, `FileProvider`, manifest,
  maupun jalur kuota).
- Segmen kedua (`testMitraDevDebugUnitTest`, 2026-12-15): 41/41 uji lane-5
  hijau; seluruh suite hijau kecuali CUJ-6 `FullE2eWorkflowTest` yang SAMA
  persis dengan kegagalan pra-ada di segmen pusat (path Windows), plus satu
  `FolderProyekHistoryTest` timeout korutin 1 menit yang pada rerun terisolasi
  lolos 4/4 (flaky di bawah beban build, berkasnya nol merujuk
  `FotoProyekStore`, jadi bukan regresi lane-5).
- `lint` dua varian (`lintMitraDevDebug`, `lintPusatProdRelease`, 2026-12-15):
  BUILD SUCCESSFUL (0 error; hanya warning/hint pra-ada). Dua error pra-ada
  yang selama ini lolos karena CI belum pernah menjalankan lint diperbaiki
  minimal tanpa mengubah perilaku: (1) `FotoProyekStore.kt:61` NewApi
  WEBP_LOSSY → guard `SDK_INT >= 30` else WEBP klasik; (2)
  `LandscapeViewModel.kt` SuspiciousIndentation → bungkus `if/else` dengan
  kurawal (semantik identik). Keduanya file di luar set lane-4.
- AAB signed (`bundlePusatProdRelease` + keystore sekali pakai, 2026-12-15):
  `app-pusat-prod-release.aab` 44,6 MB terbit + `jarsigner -verify` = "jar
  verified" (peringatan hanya ciri keystore sekali pakai: self-signed,
  30 hari, tanpa timestamp).
