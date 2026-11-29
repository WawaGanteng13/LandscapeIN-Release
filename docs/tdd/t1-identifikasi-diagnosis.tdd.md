# TDD T1: Diagnosis + Hardening Identifikasi

- **RED**: tiap slice gagal dulu (kompilasi/perilaku).
- **GREEN**: 17/17 tes baru (7 + 3 + 7: tambah model hidup + fixture nyata); full suite 393/393, 0 gagal (silang per-kelas cocok; +3 dari tes paralel T3 agen lain, tanpa konflik).

## Temuan akar B1-F1 (T1-b, panggilan langsung)

- `gemini-2.0-flash` mati (404). `gemini-2.5-flash` terdaftar tapi ditolak
  untuk kunci ini ("no longer available to new users"). Google mengarahkan
  ke `gemini-3.8-flash`, teruji hidup.
- Perbaikan: `MODEL_IDENTIFIKASI = gemini-3.8-flash` (asisten + ViewModel).
- Validasi live: prompt hardening + render B1 + 3.8-flash mengembalikan
  4 nama katalog persis (Ketapang 0.96, Pucuk 0.95, Kacang 0.91, Lampu 0.88);
  pipeline mencocokkan keempatnya (fixture regresi).
- Kuota T1: 2 panggilan teks (1 OK kecil + 1 identifikasi), 2 gagal 404
  (tak tertagih), 1 daftar model. Total gambar: 0.

## Kontrak

1. Tiap kandidat membawa alasan terima/tolak; respons mentah terekam.
2. Log best-effort aman JVM dan perangkat (TAG IdentifikasiT).
3. Prompt memaksa pilih HANYA dari kosakata katalog (exact string).
4. Alias Inggris/Latin diterapkan sebelum cocok; seri dimenangkan internal.
5. Latin tak-katalog + yakin = entri sementara + antre sourcing.
6. Bukan Latin tak-katalog tetap dibuang dengan alasan.

## Hasil uji

| # | Perilaku | Tes | Status |
|---|----------|-----|--------|
| 1 | Alasan cocok berisi nama | InstrumentasiIdentifikasiTest | PASS |
| 2 | Alasan ambang keyakinan | ... | PASS |
| 3 | Alasan ambang skor | ... | PASS |
| 4 | Diagnostik terisi penuh | ... | PASS |
| 5 | Respons rusak tanpa kandidat | ... | PASS |
| 5b | Model default 3.8-flash hidup | ...model default memakai gemini-3_8-flash | PASS |
| 5c | Fixture respons nyata B1 4 cocok | ...respons nyata B1 | PASS |
| 6 | Prompt memuat kosakata | PromptKatalogTest | PASS |
| 7 | Prompt perintahkan daftar + JSON | ... | PASS |
| 8 | Request bawa kosakata katalog | ... | PASS |
| 9 | Alias frangipani/lawn/areca | AliasLuarKatalogTest | PASS |
| 10 | Ambiguitas dicatat | ... | PASS |
| 11 | Latin luar jadi entri sementara | ... | PASS |
| 12 | Bukan Latin dibuang | ... | PASS |
| 13 | Sourcing item eksternal | ... | PASS |
| 14 | Tidak ada regresi | full suite 393 | PASS |

## Catatan POCO (T1-b)

- Perangkat putus saat slice JVM selesai; run diagnostik (1 image + 1 teks)
  menunggu reconnect. Verifikasi respons asli vs perbaikan ini tertunda.
- Kuota T1 sejauh ini: 0.
