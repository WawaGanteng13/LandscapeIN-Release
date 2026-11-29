# Riset 3 Paket — LandscapeIN

Tanggal: 2026-11-22
Penulis: jcode (reviewer konsorsium, pengambilalihan dari worker riset terpisah yang gagal infra)
Status: INSPIRASI selesai (3 sumber di-fetch). KOMPETITOR + POLA RAG partial — pencarian web terblokir
anti-bot (DuckDuckGo anomaly challenge), browser bridge belum siap. Bagian yang belum terverifikasi
ditandai PERLU VERIFIKASI MANUAL.
Batasan: tertulis, tanpa ubah kode, tanpa login ke mana pun. Pinterest TIDAK diakses (login-walled,
tidak dicoba login per instruksi pemilik).

---

## Paket 1: INSPIRASI — tema taman + tanaman terlaris komunitas berkebun online

### Sumber yang di-review (semua berhasil di-fetch)

| Sumber | URL | Jenis konten |
|---|---|---|
| TamanProject | https://tamanproject.com/tanaman-hias-tropis-indonesia/ | 10 tanaman hias favorit taman tropis + tips perawatan + portofolio proyek |
| Paritama Landscape | https://paritama.com/10-tanaman-hias-untuk-iklim-tropis-indonesia/ | 10 tanaman hias iklim tropis + karakter visual + tips perawatan + layanan landscape profesional |
| Floria.id | https://floria.id/informasi/jenis-pohon-hias-populer-untuk-taman-tropis | 6 jenis pohon hias populer taman tropis + tips memilih pohon |

### Tema taman yang muncul dari 3 sumber

1. Taman Tropis Klasik — dominasi palem, pohon peneduh, tanaman berdaun lebar, hardscape (batu koral, kolam mini, lampu taman)
2. Taman Minimalis Modern / Tropis Minimalis — kombinasi tanaman tropis + tata ruang sederhana, vertical garden, dry garden / zen garden
3. Taman Kering (Dry Garden) — tanaman tahan panas, hemat air
4. Vertical Garden — tanaman di dinding, lahan sempit, sistem penyiraman otomatis

### Tanaman terlaris / populer (gabungan 3 sumber)

| Tanaman | Jenis | Keunggulan |
|---|---|---|
| Palem Raja (Roystonea regia) | Pohon peneduh | Ikon taman tropis, megah, tahan panas |
| Palem Kuning (Areca palm) | Pohon peneduh / screening | Efek resort, tahan panas, adaptif |
| Heliconia | Tanaman berbunga | Focal point, warna mencolok, tahan panas |
| Monstera | Tanaman hias | Tampilan eksotis, indoor/outdoor, mudah rawat |
| Hanjuang (Cordyline) | Tanaman aksen | Warna merah kontras, border/pintu masuk |
| Bougenville | Tanaman pagar hidup | Tahan panas, minim air, warna cerah |
| Ketapang Kencana | Pohon peneduh | Tajuk berlapis, halaman luas |
| Kamboja (Plumeria) | Pohon hias | Bunga harum, tahan panas, perawatan minimal |
| Tabebuya | Pohon hias | "Sakura tropis", bunga mencolok |
| Tanjung | Pohon hias | Daun mengilap, aroma harum, tahan polusi |
| Aglaonema (Sri Rejeki) | Tanaman indoor | Daun dekoratif, mudah tumbuh di teduh |
| Pakis Boston | Tanaman hias | Nuansa hutan hujan, area teduh, vertical garden |
| Sansiviera | Tanaman hias | Tahan panas, minim perawatan, indoor/outdoor |
| Alocasia | Tanaman hias | Daun dramatis, tropical luxury |

### Implikasi untuk LandscapeIN

- Katalog tanaman awal fokus pada 10–15 tanaman di atas (sudah divalidasi cocok iklim Indonesia)
- Template tema: Tropis Klasik, Minimalis Modern, Dry Garden, Vertical Garden — cocok untuk dropdown gaya di komposer chat
- Setiap tanaman butuh metadata: jenis (pohon/semak/tanaman hias), kebutuhan cahaya, kebutuhan air,
  zona toleransi, estimasi harga, supplier/nursery

---

## Paket 2: KOMPETITOR — aplikasi/bisnis desain taman tanaman

STATUS: partial — pencarian web terblokir anti-bot. Di bawah ini analisis berdasarkan knowledge internal,
PERLU VERIFIKASI MANUAL oleh pemilik/moderator.

### Kompetitor potensial (perlu verifikasi)

| Kategori | Nama potensial | Fitur yang perlu diverifikasi |
|---|---|---|
| Aplikasi desain taman | iScape, Home Outside, Planner 5D (garden mode) | Select/move/edit tanaman? AR? RAB? Siteplan? |
| Software landscape pro | Land F/X, Vectorworks Landmark, SketchUp + plugin | BIM/CAD, siteplan profesional, RAB, harga tinggi |
| Platform nurseri online | Tokopedia, Shopee, nurseri lokal | E-commerce tanaman, tidak ada desain |
| Jasa tukang taman lokal | TamanProject, Paritama, Floria (3 sumber paket 1) | Konsultasi WA, desain manual, pengerjaan fisik |

### Checklist fitur untuk verifikasi manual

| Fitur | LandscapeIN | Kompetitor A | Kompetitor B | Kompetitor C |
|---|---|---|---|---|
| Select/move/edit tanaman di kanvas | Ya (2.5D) | ? | ? | ? |
| AR preview taman | Ya (direncanakan) | ? | ? | ? |
| RAB / quotation otomatis | Ya | ? | ? | ? |
| Siteplan / denah | Ya | ? | ? | ? |
| Model SaaS ke mitra | Ya (perencanaan) | ? | ? | ? |
| Harga / skema berlangganan | Belum ditetapkan | ? | ? | ? |

### Implikasi untuk LandscapeIN

- Diferensiasi utama: AR + RAB otomatis + model mitra (SaaS tukang taman/nurseri) — kemungkinan
  belum ada pada kompetitor lokal (tukang taman masih konsultasi manual via WA)
- Risiko: kompetitor global mungkin sudah punya AR + siteplan, tapi tidak disesuaikan untuk iklim
  Indonesia dan model mitra lokal
- Butuh verifikasi manual apakah kompetitor Indonesia menawarkan aplikasi desain atau hanya jasa konvensional

---

## Paket 3: POLA RAG — grounding katalog tanaman di Firebase/GCP free-tier

STATUS: partial — arsitektur berdasarkan knowledge internal + angka kuota dari proposal cloud.
PERLU VERIFIKASI MANUAL terhadap dokumentasi resmi Firebase.

### Arsitektur RAG yang direkomendasikan

```
[User Query] → [Embedding via Gemini] → [Firestore query + filter] → [Top-K Tanaman] → [LLM Generate RAB/Desain] → [User]
```

### Komponen teknis (free tier)

| Komponen | Layanan | Kuota free tier | Peran |
|---|---|---|---|
| Embedding generation | Gemini API (AI Studio direct) | Rate limit gratis (tanpa kuota GB terjamin) | Mengubah query + deskripsi tanaman jadi vektor |
| Vector/metadata storage | Firestore (Native) | 1 GiB; 50rb baca, 20rb tulis, 10rb hapus/hari | Menyimpan katalog tanaman + embedding |
| Retrieval | Firestore query + filter client-side | Terbatas (tanpa native vector search) | Top-K tanaman berdasarkan kesamaan |
| LLM generation | Gemini 1.5/2.5 Flash | Rate limit gratis | Desain, RAB, rekomendasi tanaman |
| Auth | Firebase Auth | 50rb verifikasi email/sandi/bulan | User dan mitra |
| App Check | Firebase App Check | 10rb pemeriksaan/app/hari | Cegah abuse API |

### Estimasi kuota skala 1 nursery + 10 mitra

Asumsi: 1 nursery + 10 mitra, masing-masing 50 user aktif/bulan, 5 desain/user/bulan,
setiap desain memuat 10 tanaman.

| Metrik | Estimasi bulanan | Kuota free tier | Status |
|---|---|---|---|
| User aktif | 500 (10 mitra × 50) | — | — |
| Desain/bulan | 2.500 | — | — |
| Tanaman direkomendasikan/bulan | 25.000 | — | — |
| Pembacaan Firestore | ~250.000 | 50.000/hari = 1,5 juta/bulan | AMAN |
| Tulis Firestore | 2.500 | 20.000/hari = 600.000/bulan | AMAN |
| Embedding (Gemini API) | 25.000 | Rate limit gratis (per menit) | PERLU PEMANTAUAN |
| Generate LLM | 2.500 | Rate limit gratis (per menit) | AMAN untuk skala ini |

### Risiko kuota

- Gemini AI Studio direct tidak punya kuota gratis terjamin — hanya rate limit. Skala 25rb embedding +
  2,5rb generate/bulan kemungkinan masih aman tapi butuh pemantauan
- Firestore aman untuk skala ini. Bila skala naik ke 100+ mitra, kuota harian 50rb baca/hari terjangkau.
  Butuh paginasi dan caching

### Implikasi untuk LandscapeIN

- RAG katalog tanaman bisa dimulai dengan Firestore + query sederhana (filter jenis, cahaya, air)
  tanpa vector database terpisah pada tahap awal
- Embedding dihasilkan via Colab (eksperimen offline) lalu diunggah ke Firestore sebagai metadata tambahan
- Untuk produksi, pertimbangkan Firebase AI Logic atau backend proxy agar kunci tidak bocor dari APK
  (lihat proposal cloud)

---

## Sumber URL

SUDAH DI-FETCH (paket 1):
1. https://tamanproject.com/tanaman-hias-tropis-indonesia/
2. https://paritama.com/10-tanaman-hias-untuk-iklim-tropis-indonesia/
3. https://floria.id/informasi/jenis-pohon-hias-populer-untuk-taman-tropis

PERLU VERIFIKASI MANUAL (paket 2 — kompetitor, cari manual):
- iScape, Home Outside, Planner 5D (garden design apps)
- Land F/X, Vectorworks Landmark (landscape software pro)
- TamanProject, Paritama, Floria (jasa lokal — apakah ada aplikasi?)

PERLU BACA MANUAL (paket 3 — dokumentasi resmi):
- https://firebase.google.com/docs/firestore (kuota Firestore)
- https://ai.google.dev/gemini-api/docs (rate limit Gemini API)
- https://firebase.google.com/docs/auth (kuota Auth)
- https://firebase.google.com/docs/app-check (kuota App Check)
