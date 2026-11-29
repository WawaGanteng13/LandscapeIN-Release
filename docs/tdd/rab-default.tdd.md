# TDD Evidence — rab-default: struktur 8 komponen + default tengah rentang + flag kalibrasi

- **Sumber plan**: dispatch gelombang 1 koordinator (run_7c5dd3de43d0) + riset vault `05-knowledge/2026-11-26-riset-ar-siteplan-rab-editor.md` (internet research agent, status bahan lane pasca-demo, BUKAN keputusan harga final).
- **User journey**: Sebagai pembeli, saya melihat estimasi awal yang jujur per m2 sebelum kanvas terisi, dengan label jelas bahwa angka itu tengah rentang dan menunggu validasi vendor, bukan harga final.
- **Aturan lane**: TDD RED-GREEN + evidence docs/tdd, JVM dulu, tanpa commit/push ke main, tanpa POCO, 0 render, kuota render hanya atas izin lead.

## Task report

- Baru: `ui/quotation/RabDefault.kt` — `KOMPONEN` 8 item (jasa_desain, tanaman, tanah_pupuk_media, hardscape, drainase, irigasi, lampu, maintenance); `masukDefaultPerM2 = false` hanya untuk jasa_desain dan maintenance; tarif `minimalis = 750rb/m2`, `tropis = 1,5jt/m2`; gaya tak dikenal jatuh ke minimalis (konservatif); `estimasiDefault = luas x tarif` (luas nol atau negatif = Rp0); `butuhKalibrasi = true` + `pesanKalibrasi` menyebut vendor Surabaya; murni Kotlin, tanpa em-dash.
- Baru: `RabDefaultTest` 8/8 — urutan 8 komponen, eksklusi desain dan maintenance dari default, tarif minimalis, tarif tropis, estimasi luas (10 m2, nol, negatif), fallback gaya asing, flag dan pesan kalibrasi, teks tanpa em-dash.
- Validasi: RED = `compileDebugUnitTestKotlin` gagal unresolved reference `RabDefault` (BUILD FAILED, bukti di log); GREEN focused `RabDefaultTest` 8/8 pass; full `:app:testDebugUnitTest` BUILD SUCCESSFUL, 89 file XML, 555 tes, 0 failures, 0 errors, 0 skipped.
- Tak diubah: `SnsNurseryRepository.calculateQuotation`, `PreRenderQuantities.estimasi`, `ChatWaPesan`, `QuotationSheetView` (harga final tetap dari katalog resmi; default ini hanya estimasi awal).

## Garansi

| # | Jaminan | Test / perintah | Tipe | Hasil |
|---|---------|-----------------|------|-------|
| 1 | 8 komponen sesuai riset, urutan tetap | `RabDefaultTest.delapan komponen sesuai riset` | unit | PASS |
| 2 | Fee desain dan maintenance di luar default per m2 | `RabDefaultTest.fee desain dan maintenance...` | unit | PASS |
| 3 | Minimalis Rp750rb/m2 | `RabDefaultTest.default tengah rentang minimalis...` | unit | PASS |
| 4 | Tropis Rp1,5jt/m2 | `RabDefaultTest.default tengah rentang tropis...` | unit | PASS |
| 5 | Estimasi = luas x tarif; nol atau negatif = Rp0 | `RabDefaultTest.estimasi default luas...` | unit | PASS |
| 6 | Gaya asing = tarif minimalis | `RabDefaultTest.gaya tak dikenal...` | unit | PASS |
| 7 | Flag kalibrasi menyala + pesan menyebut vendor | `RabDefaultTest.flag butuh kalibrasi...` | unit | PASS |
| 8 | Tanpa em-dash, Bahasa Indonesia | `RabDefaultTest.teks tanpa em dash` | unit | PASS |
| 9 | Tidak ada regresi 547 tes lama | full `testDebugUnitTest` (555 total) | unit | PASS |

## Gap sadar

- Harga final menunggu update pemilik + validasi 2-3 vendor Surabaya; `butuhKalibrasi` sengaja `true` dan UI yang memakai `estimasiDefault` wajib menampilkan `pesanKalibrasi` di samping angka. Belum ada pemakaian UI (komposer/chat/kanvas) di lane ini.
- Uji E2E di HP (POCO) untuk label estimasi awal belum dilakukan (dilarang di lane ini sampai slot 2/3 selesai). Disarankan sebelum rilis.
- Tanpa commit/push ke main sesuai aturan lane; perubahan ada di worktree branch `WawaGanteng13/rab-default` (file baru untracked + belum commit).
