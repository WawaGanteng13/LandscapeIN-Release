# Evidence UI-refresh batch-1 (visual saja, logika utuh)

Tanggal: 25 Nov 2026. Kuota: 0 (tanpa API; aset sudah ada).
Aset: `app/src/main/assets/ui/` + `ui-assets.json` (10 file).
Token: AppSpace/AppCornerRadius/Type/Material (DESIGN_SYSTEM.md);
teks lewat StudioTeks (tak ada string visual baru selain label ada).

## Status: GREEN (7/7) + suite penuh 511/511, 0 gagal

## Cakupan jujur (parsial eksplisit)

Aplikasi nyata = 5 tab (Chat, Kanvas, Katalog, Komunitas/Inspirasi,
RAB/Penawaran) + sheet/dialog. Tiga slot spec TAK ADA layarnya:

- Proyek/drawer: domain jcode (in-flight) — aset empty-project +
  header-drawer DICADANGKAN, tak dipasang. SKIP jujur.
- Pengaturan: tidak ada layar — N/A.
- Onboarding: tidak ada layar (aset batch-2) — N/A.

## Per layar

### Chat — HIJAU

- Ilustrasi sapaan `empty-chat` di komposer saat Idle tanpa foto
  (`tampilkanSapaan`, default false = perilaku lama).
- Token: size 120.dp lokal komponen (bukan jarak), align tengah.
- Tes: komponen GambarAset (butir 4). Tanpa ubah alur kirim.

### Kanvas — HIJAU

- EmptyState "masih kosong" + "terkunci" ← `empty-canvas`.
- Token: ilustrasi 96.dp + radius AppCornerRadius (IlustrasiKosong).
- Tes: EmptyState ilustrasi/ikon (butir 5-6). Tanpa ubah gestur/aksi.

### Katalog — SKIP JUJUR

- EmptyState tab 2 tetap ikon (tak ada aset batch-1 untuk katalog).
- Opsi batch-2: aset empty-katalog khusus. Tanpa ubah filter/logika.

### Inspirasi (Komunitas) — HIJAU

- EmptyState "Belum ada unggahan" ← `header-inspirasi`.
- Token: sama IlustrasiKosong. Tanpa ubah reaksi/komentar.

### Penawaran — SKIP JUJUR

- Dialog proposal sudah kaya gambar (before/after AsyncImage);
  tak ada slot batch-1 yang cocok tanpa ubah tata letak.
- Tanpa ubah ekspor/PDF/kuota.

### RAB — HIJAU

- EmptyState sheet "Belum ada tanaman di kanvas" ← `empty-rab`.
- Token: sama IlustrasiKosong. Tanpa ubah hitungan.

### Gaya + latar adaptif — HIJAU

- Baris dialog gaya ← thumbnail lingkaran 40.dp per id
  (render + dialog terpetakan; tanpa aset = titik warna lama).
- Header dialog ← LatarGaya gaya aktif (cache per style via
  memoryCacheKey; tanpa aset = permukaan netral, tanpa crash).
- Muat via Coil size-batas (512/256px) — bukan bitmap mentah di state.
- Tes: mapping + fallback + cache key (butir 1-3, 7).
- Catatan: thumbnail WebP (spec) diganti downsample Coil — setara
  hemat tanpa file ganda; dicatat sebagai deviasi kecil.

## Checklist token per layar hijau

- Jarak/spacer: AppSpace (tak ada dp bebas baru kecuali size ikon/
  ilustrasi lokal komponen — diizinkan Tokens.kt).
- Radius: AppCornerRadius. Warna: Material scheme (tak ada hex bebas).
- Teks: StudioTeks / string existing (tak ada copywriting baru).

## Tes (UiRefreshTest, 7 butir)

| # | Butir | Hasil |
|---|-------|-------|
| 1 | uri aset android_asset | PASS |
| 2 | thumb 4 gaya render + 4 dialog + null | PASS |
| 3 | kunci cache stabil | PASS |
| 4 | GambarAset tampil tanpa crash | PASS |
| 5 | EmptyState ilustrasi ganti ikon | PASS |
| 6 | EmptyState tanpa ilustrasi = ikon lama | PASS |
| 7 | LatarGaya dikenal + fallback aman | PASS |

## BUTUH-SLOT (tak dikerjakan di JVM)

- Screenshot per layar sebagai evidence visual (butuh render nyata).
- OOM ldpi emulator (AVD tooling rusak) + regresi sentuh POCO.
- Perangkat milik jcode; menyusul slot.

## File

- Baru: `ui/theme/AsetUi.kt`, `UiRefreshTest.kt`.
- Ubah (visual saja): `ui/theme/AppDesign.kt` (param ilustrasi),
  `MainActivity.kt` (2 EmptyState kanvas), `ChatStudioScreen.kt`
  (+KomposerChat param sapaan), `QuotationSheetView.kt`,
  `CommunityGalleryView.kt`, `StyleMatchingDialog.kt` (thumb + latar).
- Mekanis lintas-domain (transparan): 5 backtick nama tes jcode
  (FolderProyekHistoryTest 2 + FotoProyekStoreTest 3) agar tree hijau.
