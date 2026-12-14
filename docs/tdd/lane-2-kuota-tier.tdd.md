# TDD Lane 2 — Kuota Tier Server-Side, Fail-Closed

Tanggal: 2026-12-14
Pelaksana: worker lane-2 (dispatch lane-2-quota-enforcement, basis origin/main @ 7e7ad84 incl. lane-1 merge #1)
Batasan: tanpa commit ke main, tanpa push ke main; kerja di branch `lane-2-quota-enforcement`.
Kuota: 0 render AI (murni JVM + Robolectric, bitmap sintetis).

## Kontrak

- `QuotaPolicy` SATU-SATUNYA sumber kebenaran batas:
  Starter 3/hari + 30/bulan, Pro 10/hari + 120/bulan.
  GRATIS lane-1 = Starter; PRO/ENTERPRISE = Pro.
- Hardcoded 5/hari DIHAPUS di mana pun:
  `RenderQuota.BATAS_HARIAN_DEFAULT` kini delegasi ke `QuotaPolicy.STARTER.harian`
  (nama dipertahankan untuk kompatibilitas, nilai dari single source);
  `MockAiRenderBackend` default = `QuotaPolicy.PRO.harian`;
  dummy `sisa = 5` di `RenderQuotaGateTest` diganti `QuotaPolicy.STARTER.harian`.
- Enforcement pindah ke server: proxy `/v1/quota/periksa|pakai` + App Check
  (`X-Firebase-Appcheck` wajib, 401 tanpa token valid), counter harian +
  bulanan per uid per tier dalam SATU transaksi, kunci idempotensi per request
  (replay tanpa hitungan ganda), hari/bulan dari JAM SERVER (zona Asia/Jakarta),
  bukan jam client.
- Klien fail-closed: server/gal at/penyimpanan tak-terbaca = DITOLAK
  (bukan diloloskan); UI hanya tampil sisa + `DialogUpgradeKuota`.
  Pengecualian: `prefsKuota == null` (seam uji/preview, tak terjadi di produksi
  karena MainActivity selalu mengoper `viewModel.userPrefs`) tetap diizinkan
  agar tes hijau lama tak rusak.

## RED

`QuotaPolicyTest` (12 uji: matriks tier, mapping tenant, boleh/sisa,
kunci, jam-server-vs-jam-client, pesan) + `QuotaRaceTest` (8 uji: counter,
bulanan lintas hari, race 50-way, idempotensi, race kunci-sama, isolasi,
timezone, uid-kosong) ditulis dulu tanpa kode produksi.
Verifikasi RED: `./gradlew :app:testDebugUnitTest --tests ...QuotaPolicyTest
--tests ...QuotaRaceTest` GAGAL kompilasi — `Unresolved reference:
QuotaPolicy / PenghitungKuotaServer / TierKuota` (build 3m19d, exit 1).

## GREEN

Kode produksi baru:
1. `auth/QuotaPolicy.kt` — TierKuota, BatasKuota, batas tier, mapping
   TierTenant, kunci harian/bulanan (tier bagian dari kunci), penanggalan jam
   server zona eksplisit, boleh/sisa, pesan habis + upgrade (tanpa em-dash).
2. `auth/QuotaServer.kt` — `PenghitungKuotaServer` (cermin JVM transaksi
   Firestore: satu blok `@Synchronized` per konsumsi, map idempotensi,
   ember per uid per tier per hari/bulan server, fail-closed uid kosong).
3. `auth/QuotaProxyClient.kt` — klien `/v1/quota/*` dengan header App Check;
   fail-closed pada: tanpa token, galat transport, kode non-200, badan
   tak-valid; 429 = habis + butuhUpgrade.
4. `ui/quota/DialogUpgradeKuota.kt` — hanya tampil sisa + ajakan upgrade.
5. `proxy/kuota-server.js` — referensi deploy (transaksi Firestore +
   verifikasi App Check + aturan `allow ...: if false` untuk tulis klien).

Perubahan klien:
- `UserPrefsRepository`: counter harian + bulanan per tier dalam satu edit
  atomik; `tierKuotaAktif()` dari tenant aktif lane-1 (tak-terdaftar = Starter).
- `ChatStudioScreen` + `AiSiteAnalysisDialog`: `izinDanCatat` tier-aware
  (harian DAN bulanan), fail-closed pada `IOException`; param baru
  `quotaClient: QuotaProxyClient? = null` (server memutuskan bila terisi).
- `ChatBubbleHasil` KuotaHabis: tombol "Lihat Sisa & Upgrade" + dialog
  (param baru defaulted, pemanggil lama tak berubah).
- `MockAiRenderBackend` default quota dari `QuotaPolicy.PRO.harian` (nilai 10 tetap).

Uji baru: `QuotaPolicyTest` 12/12, `QuotaRaceTest` 8/8, `QuotaProxyClientTest`
6/6 (App Check, fail-closed jaringan/401/500/badan, 429) — PASS.
`RenderQuotaGateTest` 3/3 tetap PASS (sesuai single source).

## Hasil uji

- Targeted lane-2: BUILD SUCCESSFUL.
  QuotaPolicyTest 12, QuotaRaceTest 8, QuotaProxyClientTest 6,
  RenderQuotaGateTest 3 — 0 failures, 0 errors.
- Full suite (`./gradlew :app:testDebugUnitTest --console=plain`,
  2026-12-14, Windows): 114 suites, 699 tests — 698 lolos, 1 gagal,
  0 errors, 0 skipped.
  Satu-satunya yang gagal adalah CUJ-6 `FullE2eWorkflowTest`
  ("PDF RAB via FileProvider ke WhatsApp"):
  `expected:<...action.[SEND]> but was:<...action.[VIEW]>`.
  Verifikasi pra-ada + lingkungan, BUKAN regresi lane-2:
  (a) `git diff HEAD` untuk `ProposalPdfActions.kt`,
  `WhatsappHelper.kt`, `FullE2eWorkflowTest.kt`, `filepaths.xml`,
  `AndroidManifest.xml` KOSONG (byte-identik dengan main @ 7e7ad84);
  (b) VM pada uji e2e tidak memakai `UserPrefsRepository`/kuota;
  (c) reproduksi terisolasi membuktikan `FileProvider.getUriForFile`
  melempar `IllegalArgumentException: Failed to find configured root`
  untuk path `C:\...\cache\proposals\...` di Robolectric-Windows
  (canonicalisasi path Windows), sehingga `generateAndSaveProposalPdf`
  mengembalikan null dan kode fallback `openWhatsappConsult` (VIEW)
  yang berjalan. CI berjalan di `ubuntu-latest` sehingga tidak
  terdampak masalah path Windows ini.
  Rapian: sempat diduga isi `QuotaServer.kt`/`QuotaProxyClient.kt`
  tertukar nama file vs nama kelas; verifikasi (`Select-String` +
  `javap` `SourceFile` + recompile paksa `--rerun-tasks` BUILD
  SUCCESSFUL) membuktikan penempatan sudah benar sejak awal
  (`QuotaServer.kt` = `PenghitungKuotaServer`,
  `QuotaProxyClient.kt` = `QuotaProxyClient`) — dugaan berasal dari
  hasil baca paralel yang tiba di luar urutan. Tidak ada perubahan
  logika; targeted lane-2 tetap 29/29 hijau untuk konten yang sama.

```
./gradlew :app:testDebugUnitTest --console=plain
```

- Suite penuh final: 698/699 hijau (1 gagal pra-ada Windows-FileProvider
  pada CUJ-6, 0 errors). Targeted lane-2: 29/29 hijau.
- Tanpa commit/push ke main. Tanpa render AI (kuota 0).
