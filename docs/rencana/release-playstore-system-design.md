# System Design Rilis Play Store — LandscapeIN (trek Desember 2026)

Tanggal: 2026-11-23. Status: DOKUMEN PERENCANAAN — tanpa ubah kode.
Sumber: fakta repo terverifikasi + jawaban Gemini via tab browser Orca (bagian berlabel GEMINI — klaim kebijakan 2026 wajib verifikasi ulang di Play Console saat eksekusi).

## 1. Fakta build saat ini (terverifikasi di repo)

| Item | Nilai | Status rilis |
|---|---|---|
| applicationId | `com.snsnursery.landscapein` | ✅ final |
| targetSdk / compileSdk | 36 / 36.1 | ✅ memenuhi syarat Play (aplikasi baru wajib 36 per 31 Agu 2026 — GEMINI) |
| minSdk | 24 | ✅ |
| versionCode / versionName | 1 / 1.0 | ⚠️ naikkan per rilis (versionCode monoton) |
| Format artefak | APK 76,3 MB | ❌ Play wajib AAB — aktifkan `bundleRelease` |
| Signing rilis | `my-upload-key.jks` + env (warisan AI Studio) | ❌ buat upload key asli + enroll Play App Signing |
| Minify/obfuscation | `isMinifyEnabled = false` | ❌ aktifkan + rules (gate security: kunci & log) |
| Permission manifest | INTERNET, CAMERA, WRITE_EXTERNAL_STORAGE (maxSdk 28) | ✅ tanpa READ_MEDIA — PERTAHANKAN; foto via Photo Picker (sudah dipakai D2) |
| Secrets | kunci Gemini di BuildConfig (M1) | ❌ proxy backend (diputus) / Firebase AI Logic (alternatif GEMINI) |

## 2. Database & backend (keputusan pemilik 23 Nov)

- Local-first tetap: Room (proyek, elemen kanvas, RAB, sourcing) + DataStore. Data murni lokal TIDAK dideklarasikan Collected di Data safety (GEMINI).
- Desember: proxy backend (kunci keluar APK) + Auth + Firestore (aturan tenantId) + App Check enforce. Storage TETAP lokal.
- Catatan arsitektur: alternatif GEMINI untuk soal kunci adalah Firebase AI Logic + App Check (tanpa backend sendiri). Proxy tetap pilihan utama (sudah diputus; sekalian jadi endpoint RAG). JANGAN direct-call saat rilis — kunci unrestricted diblokir + ditandai Play (GEMINI, kritis).
- DataStore plaintext → enkripsi sebelum rilis (EncryptedPreferences/DataStore + Tink).

## 3. Kebijakan Play untuk aplikasi AI (GEMINI — verifikasi di console)

1. Pengungkapan AI: label fitur generatif di listing; aset promosi hasil AI WAJIB centang self-declaration (label otomatis).
2. In-app flagging: tombol "Laporkan / Tandai Gambar" di layar hasil generate → lapor terstruktur (webhook ringan/Formulir/email intent + log prompt). TANPA ini = temuan kebijakan.
3. User Data (15 Jul 2026): integrasi AI cloud pihak ketiga wajib disclosure + limited use + consent. Foto + prompt = Photos (+ App interactions/User content), tujuan App functionality, ephemeral + HTTPS. Paid tier = pengecualian Service Provider untuk Shared (tetap ungkap di privacy policy).
4. Hapus akun: bila sewa-mitra pakai login → tombol hapus akun di app + URL penghapusan di console.

## 4. Teknis rilis (campuran fakta + GEMINI)

- [ ] AAB + Play App Signing (enroll saat upload perdana)
- [ ] Upload key asli dibuat (ganti warisan AI Studio); password di secret management, BUKAN repo
- [ ] `isMinifyEnabled = true` + ProGuard rules diuji (pastikan Room/ARCore/SceneView tak pecah)
- [ ] Uji emulator 16 KB page size (penegakan Mei 2026; termasuk .so SQLite/Room/pemrosesan gambar)
- [ ] Photo Picker dipertahankan; JANGAN tambah READ_MEDIA_* (Play menolak app non-galeri)
- [ ] In-app consent dialog SEBELUM foto pertama dikirim ke cloud (syarat §3.3)
- [ ] Tombol lapor gambar (§3.2) + label AI di UI hasil ("dibuat dengan AI")
- [ ] Akun Play Console $25 + identitas legal = email privacy policy (SAMA persis)

## 5. Privacy policy minimum (GEMINI — host di URL publik, tautkan di console + menu Tentang)

Identitas legal + email (sama dengan console); local-first + cara hapus (hapus proyek / Clear Storage); pengungkapan Gemini API sebagai pemroses pihak ketiga (tujuan: visualisasi + identifikasi; no-training bila paid); kamera/photo picker hanya atas pilihan user; klausul B2B (mitra wajib izin pemilik properti sebelum unggah foto klien).

## 6. Urutan trek Desember (usulan)

1. Kunci upload + AAB pertama ke track internal (validasi teknis Play)
2. Proxy backend + App Check (tutup M1 sebelum publik)
3. Auth + Firestore tenantId + enkripsi DataStore
4. Consent dialog + tombol lapor + label AI
5. Privacy policy + Data safety + listing (screenshot, feature graphic) + rating konten
6. Closed testing → produksi

## 7. Butuh dari pemilik (sebelum trek jalan)

- Akun Play Console: BELUM ADA (terverifikasi 23 Nov via tab browser, akun RDiananta@gmail.com) → buat baru $25. Keputusan jenis akun: Organisasi (butuh verifikasi D-U-N-S — urus SEGERA, butuh hari–minggu) vs Pribadi (verifikasi ID).
- Nama legal + email resmi untuk console + privacy policy (SAMA persis)?
- Logo/icon final + screenshot siap?
- Keputusan: proxy murni vs Firebase AI Logic (butuh backend atau tidak)?
