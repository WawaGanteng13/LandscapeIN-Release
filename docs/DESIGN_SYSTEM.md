# Sistem Desain LandscapeIN

> House system aplikasi: Material3 Expressive, satu tema terang terkunci,
> satu aksen hijau SNS, satu radius, satu skala jarak. Dokumen ini mengikat
> semua layar; kode pelaksana di `app/src/main/java/com/example/ui/theme/`.

## 0. Product Read

Reading this as: **alur multi-langkah Foto-Rancang-Wujudkan** (wizard) +
**indeks** (katalog tanaman) + **detail/feed** (inspirasi) + **lembar
formulir** (RAB, konsultasi) untuk **konsumen kasual** (klien/tukang taman
SNS) pada **densitas nyaman**, volume data rendah-menengah, konsekuensi
**menengah** (RAB finansial, tapi semua aksi reversibel), dibangun di atas
**token house sendiri** (Material3 + `AppDesign.kt`).

Dials: `DENSITY 1` (nyaman/konsumen) · `DATA_COMPLEXITY 1-2` (daftar + chip
filter) · `CONSEQUENCE 2` (reversibel, konfirmasi hanya untuk hapus/keluar).

## 1. Token

### 1.1 Warna (`Color.kt`, dipakai via `MaterialTheme.colorScheme`)

Satu tema terang terkunci (`Theme.kt` tidak mengikuti dark mode perangkat).

| Peran | Token | Nilai |
|---|---|---|
| Aksen primer | `primary` (`SnsForestGreen`) | `0xFF1B4D3E` |
| Aksen sekunder | `secondary` (`SnsEmeraldGreen`) | `0xFF2D6A4F` |
| Latar aksen muda | `primaryContainer` (`SnsMintGreen`) | `0xFFD8F3DC` |
| Latar aplikasi | `background` (`SnsLightBackground`) | `0xFFF5F7F4` |
| Permukaan kartu | `surface` (`SnsLightSurface`) | putih |
| Permukaan varian | `surfaceVariant` (`SnsLightSurfaceVariant`) | `0xFFE9EFE7` |
| Garis batas | `outline` (`SnsLightBorder`) | `0xFFD0DCD0` |
| Teks utama | `onBackground`/`onSurface` | `0xFF1B241E` |
| Teks sekunder | `onSurfaceVariant` | `0xFF58665B` |

Aturan: jangan pakai heksa mentah di layar; selalu via `colorScheme`.
`SnsGold`/`SnsTerracotta` hanya untuk aksen arsitektural kecil, bukan teks.

### 1.2 Tipografi (`Type.kt`)

| Peran | Gaya | Ukuran |
|---|---|---|
| Judul layar | `headlineSmall` Bold | 20sp |
| Judul kartu | `titleLarge` Bold | 18sp |
| Judul seksi | `titleMedium` SemiBold | 16sp |
| Judul baris | `titleSmall` SemiBold | 14sp |
| Isi | `bodyLarge` | 14sp |
| Keterangan | `bodyMedium`/`labelMedium` | 12sp |
| Mikro (stok, harga satuan) | `labelSmall` Medium | 11sp |

Bobot yang diizinkan: Reguler, Medium, SemiBold, Bold. Keluarga bawaan.

### 1.3 Jarak (`Tokens.kt`, objek `AppSpace`)

`S2 S4 S6 S8 S10 S12 S14 S16 S24 S32` (dp). Semua padding/spacer/celah
memakai anggota skala ini. Ukuran ikon/bingkai milik komponen, bukan jarak.

### 1.4 Radius dan elevasi

Satu radius: `AppCornerRadius = 16.dp` untuk semua kartu, dialog, banner.
Satu elevasi kartu: `2.dp`. Tanpa nilai lain tanpa persetujuan desain.

## 2. Katalog komponen (`AppDesign.kt`)

| Komponen | Pakai saat | Jangan pakai saat |
|---|---|---|
| `SectionHeader(title, subtitle)` | Kepala tiap seksi layar | Di dalam kartu (judul kartu memakai `titleLarge` langsung) |
| `InfoBanner(message, action?)` | Info netral + ajakan kecil | Untuk galat (pakai `ErrorState`) |
| `LoadingState(message)` | Tunggu 1-10 dtk, pesan jujur ("Merender dengan AI, mohon tunggu...") | Tanpa pesan; untuk >10 dtk tanpa progres |
| `EmptyState(title, message, action)` | Tiga rasa dibedakan: belum-pernah-pakai, filter kosong, nol-sebagai-kemenangan | Satu pesan generik untuk semua |
| `ErrorState(judul, message, onRetry)` | SEMUA kegagalan muat/render; `judul` spesifik konteks ("Render gagal", "Katalog gagal dimuat") | `EmptyState`; judul generik bila konteksnya jelas |
| `SuccessTick(message)` | Konfirmasi satu baris pasca-aksi | Sebagai pengganti layar hasil |
| `LabeledField(label, errorText, input)` | Semua input formulir; label selalu di atas | Placeholder sebagai satu-satunya label |

Aturan daftar: data rapat (tanaman, RAB, galeri) memakai **baris +
pemisah**, bukan tumpukan kartu. Kartu hanya untuk widget ringkasan.

## 3. Kepemilikan gulir (aturan keras)

Satu wrapper memiliki satu sumbu gulir. Kanvas gambar di dalam daftar
**tidak boleh** mengklaim sentuhan yang dimulai di luar target seretnya:
`AreaTanamKanvas` memakai uji-sentuh-dulu (`cariTargetSeretArea` saat
sentuh turun; tanpa target, gesture dilepas untuk induk). Pola yang sama
wajib dipakai setiap kanvas interaktif baru di dalam layar gulir.
Dialog yang kontennya bisa melampaui layar wajib `verticalScroll` +
gulir-otomatis ke status (alur chat: status inline di `ChatBubbleHasil`).

## 4. Bahasa (`StudioTeks`)

Indonesia, tanpa strip panjang (`—`/`–`, diganti koma via `rapikan`),
tanpa kata Inggris (daftar `kataAsing`, dicek via `bersih`). String
dinamis dari prompt/keyword matcher wajib lewat `rapikan` sebelum tampil.

## 5. Anti-slop (larangan)

Card soup · tabel melebar · label tombol terpotong · satu empty
generik · "An error occurred" · spinner tanpa pesan · `z-index`/elevasi
ad-hoc · wadah teks lebar-tetap · tombol mati tanpa penjelasan ·
em-dash di mana pun · Bahasa Inggris di UI · heksa warna mentah.

## 6. Pre-flight (sebelum klaim selesai)

Product Read ditulis · dials ditetapkan · frame/budget px jelas ·
baris-bukan-kartu · satu pemilik gulir per sumbu · empat status
(ideal/muat/kosong/galat) tiap region data · tiga rasa empty dibedakan ·
galat selalu `ErrorState` berjudul spesifik + aksi · teks primer tidak
terpotong · wadah siap +30% (DE) · target sentuh >= 44px · nol em-dash ·
token saja, tanpa dp/sp/heksa bebas di kode baru.

## 7. Peta berkas

- `ui/theme/Theme.kt` — tema terang terkunci (satu-satunya).
- `ui/theme/Color.kt` — palet SNS.
- `ui/theme/Type.kt` — skala tipografi.
- `ui/theme/Tokens.kt` — `AppSpace` + alias layar.
- `ui/theme/AppDesign.kt` — komponen + `AppCornerRadius` + `StudioTeks`.
- Uji pengikat: `DesignTokensTest`, `ChatStudioStateTest`, `AreaTanamHitTest`.
