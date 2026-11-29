# LandscapeIN

LandscapeIN adalah aplikasi Android profesional berbasis Kotlin dan Jetpack Compose yang dirancang khusus untuk perancangan lanskap, visualisasi taman impian dengan kecerdasan buatan (AI), estimasi Rancangan Anggaran Biaya (RAB) tentatif secara real-time, pengelolaan folder proyek multi-klien dengan Room Database, serta navigasi kanvas 2.5D interaktif dan AR.

## Fitur Utama

1. **Showcase Pembuka & Inspirasi Visual**:
   - Layar awal penuh inspirasi dengan contoh cepat (Tropis Bali, Minimalis Modern, dll.).
   - Integrasi Papan Inspirasi dan sinkronisasi tautan eksternal (Pinterest / share intent).

2. **Chat Studio AI & Render Ultrarealistik**:
   - Interaksi percakapan terpadu untuk merancang taman impian klien.
   - Render foto lahan asli menjadi visual taman yang disetujui, dilengkapi mode studio gelap untuk pengeditan ketukan langsung (*tap-to-edit*).

3. **Kanvas 2.5D & Objek Render Otomatis**:
   - Setiap tanaman dan elemen yang ditempatkan di kanvas otomatis dipotong langsung dari gambar hasil render AI dengan tepi alfa halus (*soft-feathered cutouts*).
   - Pengeditan intuitif: geser (*drag*), ubah ukuran (*scale*), putar (*rotation*), kunci posisi (*lock*), dan manajemen lapisan (*z-index*).

4. **Katalog Dua Mode & Identifikasi Tanaman Bebas Katalog**:
   - Pemilihan tanaman via Katalog Internal SNS Nursery (stok & harga pasti) atau Pencarian Eksternal dengan sistem Sourcing Request admin.
   - Identifikasi tanaman dari foto render AI tanpa batasan katalog kaku, lengkap dengan penetapan harga tentatif.

5. **Kalibrasi RAB Real-Time & Ekspor Proposal**:
   - Perhitungan RAB otomatis berdasarkan luas efektif lahan, jumlah tanaman teridentifikasi, serta opsi pengerjaan (jasa tanam, media tanam komposit, dan drainase).
   - Pemilihan Mode Pengguna: **Mode Pemula** (ringkas & ramah pemula) dan **Mode Mitra / SaaS** (kalibrasi mendalam & margin komersial).
   - Ekspor Proposal ke format PDF profesional dan pengiriman langsung via WhatsApp.

6. **Manajemen Folder Proyek & Ketahanan Process-Death**:
   - Penyimpanan lokal berbasis Room Database untuk multi-proyek klien, riwayat percakapan, dan elemen desain.
   - Ketahanan penuh terhadap *process-death* menggunakan SavedStateHandle dan DataStore.

## Teknologi

- **Bahasa**: Kotlin 100%
- **Antarmuka**: Jetpack Compose & Material Design 3 (M3)
- **Arsitektur**: MVVM dengan Clean Architecture & Kotlin Coroutines/Flow
- **Basis Data Lokal**: Room Database, KSP, dan DataStore
- **Pengujian**: Robolectric Unit & End-to-End (E2E) Workflow Tests (640+ skenario uji lulus 100%)

## Lisensi & Hak Cipta

Hak Cipta © 2026 SNS Nursery & LandscapeIN. Seluruh hak cipta dilindungi undang-undang.
