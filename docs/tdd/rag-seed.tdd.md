# TDD RAG Seed + Grounding (local-first, siap-Firestore)

Tanggal: 2026-11-25
Pelaksana: jcode (dispatch rag-seed, dep folder lunas)
Batasan: tanpa commit/push. Kuota 0 (JVM; tanpa jaringan).
Data seed JANGAN masuk repo — baca dari path lokal pemilik.

## RED

`RagSeedTest` (5 uji, fixture sintetis 161/26): validasi lolos/menolak,
query nama/genus/kategori + tenant, kosakata + prompt, verifikasi
Dikenal/TakDikenal jujur. `ImporSeedTest` (3 uji): parse CSV, pecah kutip,
dedup sufiks.

## GREEN

1. `SkemaTanaman.kt`: `DokumenTanaman` (id, genus, subGenus, nama,
   kategori, sizePotCm, fotoRef, updatedAt, tenantId, syncStatus) +
   `KOLEKSI_TANAMAN` + `ValidasiSeed` (161 baris, 26 genus, id unik).
   TANPA harga di skema (arahan pemilik).
2. `ImporSeed.kt`: parser CSV kutip-ganda tanpa dep; kolom harga
   DIABAIKAN TOTAL; id `seed-<nomor>` + sufiks -b/-c untuk duplikat;
   baris tanpa nama dilewati.
3. `QueryGrounding.kt`: `QueryTanaman` (nama/genus/kategori + tenantId)
   di atas cache Room yang ADA; `GroundingSeed` (kosakata, penggal
   prompt, verifikasi anti-slop via IdentifikasiCocok + alias T1).

## Validasi file asli (sekali, via skrip — bukan di repo)

- `seed-tanaman-csv.txt`: 165 baris fisik, 4 tanpa nama → 161 valid.
- 26 genus unik (Anthurium 37, Philodendron 37, Monstera 17, ...).
- 13 nomor duplikat → parser beri sufiks (-b dst), id final unik.

## Hasil uji

- `RagSeedTest`: 5/5 PASS; `ImporSeedTest`: 3/3 PASS (XML Gradle).
- Suite penuh final: 526/526 hijau, 0 failures, 0 errors, 82 suite (XML).
- Firestore query + impor produksi: DI LUAR SKOP (skema siap, Desember).
- Embedding: TIDAK PERLU (query sederhana cukup untuk 161 baris).
- Kuota 0. Tanpa commit/push.
