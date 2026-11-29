# TDD T3 — Persistensi render (hoist + PNG + restore)

Tanggal: 2026-11-23
Pelaksana: jcode (fase eksekusi task_8caabd87a052 / dispatch ctx_a148ed8d4b55)
Batasan: tanpa commit/push. Kuota 0 (tanpa jaringan, bitmap sintetis 2x2).

## RED

`RenderPersistTest` (3 uji, Robolectric sdk 34) gagal kompilasi tepat di API
baru: `RenderPngStore`, `renderPngStore` param, `RenderTersimpan`.

## GREEN (implementasi minimal)

1. `RenderPngStore` interface: simpan/muat/hapus/hapusSemua (nama file).
2. `FileRenderPngStore(context)`: PNG di `filesDir/render/`, compress 100,
   substringAfterLast('/') anti path traversal, runCatching di semua IO.
3. `RenderTersimpan(fotoLahan, templateId, namaPng)` + field
   `ChatSessionSnapshot.daftarRenderTersimpan` (default kosong = kompatibel).
4. ViewModel param `renderPngStore? = null` (default = perilaku lama).
5. `catatHasilRender`: simpan PNG (`simpanPngRiwayat`: hapusSemua + tulis
   ulang selaras posisi `render_i.png`) + `persistSession`.
6. `persistSession`: metadata render ikut snapshot (posisi -> nama file).
7. `restoreRiwayatRender`: baca metadata -> muat PNG -> takeLast(3);
   gagal baca = lewati; kosong = diam.
8. `bersihkanRiwayatRender`: hapus memori + `hapusSemua()` file + persist.

## Hasil uji

- `RenderPersistTest`: 3/3 PASS (XML Gradle 2026-11-23T02:04:17Z, exit code suite 0).
- Regresi tetangga hijau: `SessionRestoreTest` 3/3, `KameraKembaliTest` 3/3.
- Kuota 0 (bitmap sintetis 2x2, tanpa jaringan). Tanpa commit/push.

## D10 — Kill-app restore (force-stop + relaunch membuka kanvas)

Temuan POCO (jujur): `history.json` + PNG ADA tapi kanvas terkunci.
Akar ganda: (1) `restoreRiwayatRenderDariBerkas()` hanya pulihkan
`riwayatRender`, bukan `renderDisetujui`; (2) factory tak suntik
`sessionStore` sehingga `restoreChatSession()` return awal.

RED: `KillAppRestoreTest` 3 uji (tanpa sessionStore gate terbuka;
dengan sessionStore foto+elemen+approval pulih; tanpa file tetap terkunci).

GREEN:
1. `FileSessionStore(context)`: `session/chat_session.json` via org.json;
   keinginan, foto, polygon, approval, elemen + PlantItem penuh, zona,
   metadata render; runCatching semua IO.
2. `restoreRiwayatRenderDariBerkas` diperluas: PNG terbaca = bukti
   render tercatat; `SS_APPROVED=true` + `renderDisetujui=true`.
3. Factory suntik `FileSessionStore(appContext)` (produksi); null =
   perilaku lama (kompatibel uji).
4. Mekanis transparan (blokir kompilasi muse): `IsiKlaster` typo `cyC`
   + `filterNotNull` + konsumen null-safe.

## Hasil uji D10

- `KillAppRestoreTest`: 3/3 PASS; `RenderPersistTest`: 3/3 PASS.
- Suite penuh: 442/442 hijau, 0 failures, 0 errors (XML Gradle).
- Verifikasi fisik POCO 4660c95e (APK D10 FileSessionStore, 25 Nov):
  force-stop + monkey-relaunch dengan history.json 2 entri (B2+B3) + PNG
  ADA dan session kosong (APK lama) → tab Kanvas TERBUKA, stepper
  Rancang centang, TANPA banner "Selesaikan render dulu". Kanvas kosong
  ("Kanvas masih kosong") = wajar: elemen tak direkonstruksi dari PNG
  tanpa session file. Kriteria D10 = gate terbuka → LULUS.
- Kuota 0 (bitmap sintetis, tanpa jaringan, tanpa render AI). Tanpa commit/push.
