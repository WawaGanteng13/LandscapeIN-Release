# TDD Evidence — 0.5b Satu Sumber RAB + 0.5c Satuan Item

- **Sumber plan**: /plan v2 2026-11-19 — temuan E2E Muse #2 (kartu Rp892.500 vs pil Rp3.525.000) dan #3 ("Lampu Sorot — N tanaman").
- **User journey**: Sebagai pembeli, saya melihat angka yang jujur dan konsisten: estimasi kebutuhan di chat dan total final di kanvas, dengan satuan yang benar.
- **Akar masalah terverifikasi**: kartu dan pil memakai sumber SAMA (`quotationSummary.grandTotal` dari `placedElements`) tetapi di STATE BERBEDA — kartu tampil saat kanvas masih kosong (total = jasa+media+drainase tanpa tanaman), pil tampil setelah 4 tanaman dipasang. Angka "benar" tapi menyesatkan.

## Task report

- 0.5b: `PreRenderQuantities.estimasi()` satu-satunya jalan hitung estimasi (jumlah × harga resmi, id asing = Rp0); kartu chat: kanvas kosong → estimasi kebutuhan + subjudul "Estimasi awal ... final di kanvas", kanvas terisi → total quotation; pil tidak berubah.
- 0.5c: `ChatWaPesan.satuanJumlah()` (HARDSCAPE_LIGHTING = "unit", sisanya "tanaman"); dipakai di baris kebutuhan via resolver `satuanUntuk` (default aman "tanaman").
- Validasi: `:app:testDebugUnitTest` full — RED = unresolved references; GREEN = `RabParityTest` 4/4; full 298/298, 0 failures.

## Garansi

| # | Jaminan | Test / perintah | Tipe | Hasil |
|---|---------|-----------------|------|-------|
| 1 | Estimasi kebutuhan = jumlah × harga resmi | `RabParityTest.estimasi kebutuhan` | unit | PASS |
| 2 | Id asing/kosong = Rp0, bukan crash | `RabParityTest.id tak dikenal...` | unit | PASS |
| 3 | Input setara → estimasi == totalPlantCost quotation | `RabParityTest.paritas kebutuhan vs elemen` | unit | PASS |
| 4 | Hardscape/lampu = "unit", tanaman = "tanaman" | `RabParityTest.satuan non tanaman` | unit | PASS |
| 5 | Tidak ada regresi 294 test lama | full `testDebugUnitTest` (298 total) | unit | PASS |

## Gap sadar

Uji E2E di HP (POCO) untuk tampilan label + pesan WA belum diulang — disarankan sebelum rilis; verifikasi visual manual.
