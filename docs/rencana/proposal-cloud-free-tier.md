# Proposal Cloud Free-Tier — LandscapeIN

Tanggal: 2026-11-22
Penulis: jcode (reviewer konsorsium)
Status: DRAFT — menunggu konfirmasi pemilik (Project ID, region, Billing Account ID, keputusan proxy vs direct-call)
Sumber fakta kode: `app/build.gradle.kts`, `gradle.properties`, `.env.example`, `local.properties`, SOP `docs/evaluasi/sop-perangkat.md`

Batasan: analisis tertulis, tanpa ubah kode.

---

## 1. Inventarisasi wiring Google / Firebase / backend di repo

| Komponen | Status di kode | Keterangan |
|---|---|---|
| Firebase BOM | `implementation(platform(libs.firebase.bom))` | Diimpor, versi dikelola bersama |
| Firebase AI (`firebase-ai`) | `implementation(libs.firebase.ai)` (firebase-bom 34.17.0) — ADA di dependencies, tetapi TIDAK dipakai di kode (tidak ada `GenerativeModel` / `Firebase.ai` di `app/src`). Render memakai `GeminiImageBackend` via OkHttp langsung (`x-goog-api-key`, `GeminiImageBackend.kt:567`); Firebase AI Logic produksi (G1 hybrid-C) eksplisit di luar skop kelas itu |
| Firebase Auth | `implementation(libs.firebase.auth)` | Diimpor, dual-mode DEV/FIREBASE |
| Firestore | `// implementation(libs.firebase.firestore)` | Dikomentari, TIDAK aktif |
| Firebase App Check | `appcheck.playintegrity` + `appcheck.recaptcha` + `appcheck.debug` | Diimpor, belum enforce |
| Firebase Crashlytics | Tidak ada di dependencies | Belum terpasang |
| Firebase Remote Config | Tidak ada di dependencies | Belum terpasang |
| Firebase Storage | Tidak ada di dependencies | Belum terpasang |
| Google Services plugin | aktif, `missingGoogleServicesStrategy = WARN` | Build tidak gagal meski `google-services.json` hilang — hanya warning |
| `google-services.json` | ADA di disk (`app/google-services.json`, dipasang 19 Nov), tetapi UNTRACKED (di `.gitignore:22`, `git ls-files` kosong). Praktis NONAKTIF di checkout/repo bersih; AKTIF hanya di mesin yang file-nya dipasang manual + `GOOGLE_WEB_CLIENT_ID` terisi |
| Secrets Gradle plugin | aktif, `.env` / `.env.example` | `FIREBASE_APPCHECK_DEBUG_TOKEN` di ignore list |
| Kunci Gemini | `local.properties` (gitignored) → `BuildConfig.GEMINI_API_KEY` | Direct-call ke AI Studio dari APK |
| Google Web Client ID | `local.properties` → `BuildConfig.GOOGLE_WEB_CLIENT_ID` | Kosong = mode dev (akun lokal) |
| Auth mode | Dual-mode DEV/FIREBASE — terverifikasi di `FirebaseGoogleAuthService.kt:14-18,27-33`: Firebase dipakai hanya bila `google-services.json` terpasang (FirebaseApp terinisialisasi) DAN web client ID terisi. Tanpa itu memakai `DevGoogleAuthService` dan tidak pernah menyentuh Firebase |
| Room | `androidx.room.ktx` + `runtime` | Lokal SQLite, data lokal |
| DataStore | `androidx.datastore.preferences` (v1.1.7), `UserPrefsRepository` terverifikasi di `data/prefs/` — preferensi + identitas tenant. TIDAK ada enkripsi di paket prefs (grep `ncrypt/Crypto/Tink/Encrypted` = 0 hasil): simpanan PLAINTEXT (konsisten dengan temuan L1 audit 13 Nov) |
| CameraX | `androidx.camera.*` | Untuk kamera coret-UI |
| Backend server multi-tenant | TIDAK ADA | Fondasi render G1a tanpa Firebase (mock/lokal) |

Temuan kunci: `google-services.json` ada di disk mesin ini (dipasang 19 Nov) tetapi gitignored +
untracked — checkout/repo bersih tidak memilikinya, sehingga Firebase Auth/Firestore praktis nonaktif
tanpa pemasangan manual + `GOOGLE_WEB_CLIENT_ID`. Strategi WARN berarti build tetap jalan tanpa peringatan keras.
`firebase-ai` ada di dependencies tetapi tidak dipakai di kode mana pun (render memakai OkHttp langsung
ke AI Studio via `x-goog-api-key`). Kunci Gemini dilekatkan di BuildConfig dari `local.properties`
(direct-call, risiko ekstraksi dari APK — temuan M1 audit 13 Nov).

---

## 2. Proposal enablement free-tier + angka kuota + estimasi per user/mitra

Angka kuota mengacu pada Google Cloud / Firebase free tier per project (per bulan kecuali dinyatakan lain).

| Layanan | Kuota free tier | Estimasi per user/mitra | Rekomendasi |
|---|---|---|---|
| Firebase Auth | 50.000 verifikasi email/sandi, 10.000 identitas sosial/bulan | Ratusan user/mitra aman | Aktifkan (email + Google One Tap) |
| Firestore (Native) | 1 GiB penyimpanan; 50.000 baca, 20.000 tulis, 10.000 hapus/hari | ~50–100 user aktif harian aman | Aktifkan untuk data klien/RAB per tenant + aturan keamanan tenantId |
| App Check | 10.000 pemeriksaan/app/hari | Ratusan user aman | Aktifkan (Play Integrity + reCAPTCHA), enforce setelah uji staging |
| Firebase AI Logic | Tidak ada free tier terpisah — ikut kuota Vertex AI / Gemini API | Bergantung model + token | HINDARI untuk produksi; pakai AI Studio direct (dev) atau proxy backend (rilis) |
| AI Studio direct (Gemini API) | Rate limit gratis, model-dependent, tanpa kuota GB terjamin | 10–50 render/user/bulan | Cocok dev/prototipe, BUKAN rilis publik |
| Crashlytics | Gratis (tidak terbatas) | Aman | Aktifkan |
| Remote Config | Gratis (penggunaan development) | Aman | Aktifkan untuk feature flag |
| Firebase Storage | 5 GiB penyimpanan, 1 GiB unduhan/hari | Terbatas bila banyak foto render | JANGAN aktifkan dulu — foto simpan lokal (Room/DataStore) |

Rekomendasi arsitektur free-tier: Auth + Firestore (aturan tenantId) + App Check enforce pasca-uji.
Render AI via AI Studio direct untuk dev, via proxy backend untuk rilis publik agar kunci tidak bocor dari APK.
Crashlytics + Remote Config aktifkan (gratis, manfaat tinggi). Storage tunda.

---

## 3. Urutan prioritas + apa yang tetap mock

| Prioritas | Tindakan | Status | Alasan |
|---|---|---|---|
| P1 | App Check enforce | Aktifkan | Cegah abuse API dari luar aplikasi |
| P1 | Firebase Auth (email + Google) | Aktifkan | Login pengguna per mitra |
| P1 | Firestore + aturan tenantId | Aktifkan | Isolasi data antar-mitra |
| P1 | Kunci Gemini keluar dari BuildConfig/APK | Prioritas security | Risiko ekstraksi (M1) |
| P2 | Crashlytics | Aktifkan | Gratis, manfaat tinggi |
| P2 | Remote Config | Aktifkan | Feature flag jarak jauh |
| P3 | Firebase Storage | JANGAN aktifkan | Simpan foto lokal dulu |
| Tetap MOCK | Render AI asli | Mock untuk alur, real untuk produksi | Kuota AI Studio terbatas, butuh top-up |
| Tetap MOCK | Backend multi-tenant | Mock (data lokal Room) | Belum ada backend server multi-tenant |

---

## 4. Anti-jebol (alarm billing + kuota per tenant)

| Perlindungan | Implementasi |
|---|---|
| Alarm billing | Budget alert di Google Cloud Console (notifikasi $0, $5, $10). WAJIB sebelum rilis publik |
| Kuota per tenant | Batas render AI + operasi Firestore per mitra per hari; datakan di DataStore/Firestore, enforce di aplikasi atau backend |
| Rate limiting | App Check + rate limit per tenant ID pada setiap render AI dan write Firestore |
| Enforce lisensi | Cek status lisensi (aktif/kadaluarsa) sebelum unlock fitur premium (AR, kanvas 2.5D, export proposal) |
| Audit log | Catat render AI, ubah RAB, hapus proyek, ubah lisensi — dengan timestamp + operator ID + mitra ID |
| Kunci API tidak di APK | Pindahkan kunci Gemini ke proxy backend atau obfuskasi minimal; jangan plaintext di BuildConfig |

---

## 5. Asumsi butuh konfirmasi pemilik

1. Skema komersial: sewa per periode vs jual putus vs bagi hasil? (menentukan siapa bayar biaya AI)
2. Biaya AI ditanggung siapa: pemilik, mitra, atau klien akhir? (menentukan top-up AI Studio per mitra)
3. Satu APK multi-tenant vs satu build per mitra? (berpengaruh isolasi data + biaya maintenance)
4. Kunci Gemini: proxy backend vs tetap direct-call dari klien? (direct-call = risiko bocor kunci, lebih sederhana; proxy = aman rilis, butuh backend)
5. Firebase Storage diperlukan untuk foto render? (bila ya, kuota 5 GiB cepat penuh bila banyak user)
6. Tanggal rilis publik ke mitra? (menentukan urgency enable Auth + App Check + enforce lisensi)
