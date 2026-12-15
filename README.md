# LandscapeIN

Aplikasi Android untuk desain lanskap: user memvisualisasikan taman impian dari foto atau upload foto lahan + prompt keinginan + tandai area tanam, AI menghasilkan tampilan fotorealistik berisi tanaman asli yang bisa dipilih satu per satu dan dipindah, lalu aplikasi menghitung kebutuhan, menyusun RAB dan site plan, dan menampilkannya dalam AR. Aplikasi disewakan ke MITRA (tukang taman atau nursery) yang memakainya untuk melayani pelanggan mereka sendiri.

## Fitur utama

- **Chat AI + identifikasi tanaman** — kirim foto lahan + prompt, AI merender fotorealistik dan mengidentifikasi spesies (dialog SETUJU-2); gerbang foto menolak foto berisi orang sebelum kuota render terbakar.
- **Hitung kebutuhan** — estimasi jumlah tanaman dari luas zona tanam; satuan jujur per baris (tanaman, pot, unit).
- **Kanvas 2.5D** — tanaman hasil AI bisa digeser, dihapus, diganti (inpainting bermask), dikelompokkan dan dirotasi; ada slider sebelum-sesudah dan ekspor render.
- **RAB + penawaran + WA** — RAB 8 komponen (default tengah rentang + flag butuh kalibrasi vendor), proposal PDF berisi denah + RAB, kirim ke pelanggan via WhatsApp.
- **Katalog dual-mode** — katalog tanaman SNS Nursery + mode inspirasi (template gaya saja, bukan janji stok).
- **Folder proyek + drawer** — riwayat proyek, chat dan render tahan restart (file sesi + salinan foto milik aplikasi).
- **Inspirasi komunitas** — galeri template dan gaya untuk mulai dari contoh.
- **Denah / site plan + AR** — editor denah metrik (meter, grid 1 m) yang dirender ke PDF; AR menempel tanaman di lokasi nyata dan titiknya mengalir dua arah ke denah (jatuh ke kanvas 2.5D bila ARCore tak tersedia).

Navigasi bawah: Chat, Kanvas, Katalog, Inspirasi, Penawaran. Ada dialog Konsultasi terpisah untuk hubungi CS mitra.

## Teknologi

- Kotlin + Jetpack Compose (Material 3), Gradle (AGP 9.1.1), minSdk 24 / targetSdk 36.
- TDD: **640 uji hijau, 0 gagal, 0 error, 0 dilewati (107 suite)** — termasuk E2E workflow (`FullE2eWorkflowTest`) dan sprite objek kanvas hasil render (`CropRenderSpriteTest`) via `testDebugUnitTest`.
- Firebase / AI: Gemini (Firebase AI) untuk chat, vision, dan render gambar; App Check + kuota render per paket; login Google via Credential Manager (mode dev akun lokal bila tanpa kunci).
- Data: Room (entitas, DAO, seed katalog) + DataStore + file sesi JSON/PNG.
- Pola rahasia: kunci API dan ID klien hanya di `local.properties` (git-ignored, tidak dicomit); keystore rilis di luar repo; `debug.keystore.base64` didekode otomatis saat CI untuk build debug.

## Cara build dan uji

Prasyarat: JDK 17, Android SDK dengan platform 36 + build-tools 36.0.0, dan `local.properties` berisi `GEMINI_API_KEY` (tanpa kunci = aplikasi jalan dengan mock lokal, render nyata nonaktif; JANGAN commit file berisi kunci asli).

```powershell
# Build debug (segmen pusat, lingkungan dev)
.\gradlew.bat assemblePusatDevDebug

# Uji unit & E2E (dev, kedua segmen)
.\gradlew.bat testPusatDevDebugUnitTest testMitraDevDebugUnitTest

# Lint (mitra dev + pusat prod) dan AAB signed (pusat prod, perlu keystore rilis)
.\gradlew.bat lintMitraDevDebug lintPusatProdRelease
.\gradlew.bat bundlePusatProdRelease
```

CI/CD (`.github/workflows/ci.yml`, di `main`): menjalankan uji JVM +
node (`testPusatDevDebugUnitTest`, `testMitraDevDebugUnitTest`,
`node --test proxy/`), `lint` dua varian, merakit APK debug kedua segmen
+ AAB signed pusat-prod (keystore sekali pakai di CI), mengunggah artefak,
dan merilis pre-release otomatis ke GitHub Releases.

## Status

Aktif dikembangkan menuju demo 30 Nov 2026 (BTN Housingpreneur). Lihat `docs/` untuk kontrak perilaku per fitur (`tdd/`), scope demo, asesmen, dan evidence build.

## Tim

Mochammad Setiawan Putra (SNS Nursery).

## Lisensi

Hak cipta SNS Nursery — lisensi menyusul.
