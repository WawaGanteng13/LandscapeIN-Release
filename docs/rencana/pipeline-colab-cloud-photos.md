# Pipeline Colab → Cloud → Photos Picker — LandscapeIN

Tanggal: 2026-11-22
Penulis: jcode (reviewer konsorsium)
Status: DRAFT — tambahan atas proposal cloud free-tier, menunggu konfirmasi pemilik (Project ID, region)
Batasan: analisis tertulis, tanpa ubah kode.

---

## A. Peran Colab vs produksi

| Aspek | Colab (Google Colab) | Produksi (Cloud / Firebase) |
|---|---|---|
| Tujuan | Eksperimen offline: embedding massal katalog tanaman, uji algoritma retrieval, evaluasi kualitas render AI | Layanan live untuk user dan mitra: Auth, Firestore, App Check, render AI via backend proxy atau AI Studio |
| Yang dijalankan | Script Python untuk menghitung embedding dari daftar tanaman, mencoba berbagai model retrieval, membandingkan hasil render, menghasilkan laporan eval | Setiap permintaan user langsung: pilih foto → render → simpan RAB → kirim proposal |
| Biaya | Gratis (Colab free tier: GPU/CPU terbatas, tidak ada biaya Cloud langsung) | Dikenakan kuota Cloud/Firebase per penggunaan |
| Ada dalam alur user? | TIDAK. Colab bukan bagian pipeline live. Lingkungan pengembang sebelum rilis atau untuk evaluasi berkala | YA. Ini alur utama aplikasi |

Konsekuensi arsitektur: Colab menghasilkan file metadata/embedding yang nanti bisa diunggah ke Cloud
(misal Firestore atau Cloud Storage sebagai katalog referensi), tetapi aplikasi Android TIDAK memanggil
Colab secara langsung. Colab adalah lingkungan pengembang terpisah.

---

## B. Photos Picker API untuk seed foto

Pendekatan yang diapprove pemilik: TIDAK ada full-library sync. Pengguna memilih foto spesifik
satu per satu melalui Android Photos Picker API.

| Karakteristik | Implementasi |
|---|---|
| Izin | Tidak perlu `READ_EXTERNAL_STORAGE` atau `MANAGE_EXTERNAL_STORAGE`. Photos Picker adalah sistem UI yang memberi akses terbatas hanya ke foto yang dipilih user |
| Alur | User buka komposer → pilih "Unggah foto" → sistem membuka Photos Picker → user memilih 1 foto → aplikasi mendapatkan URI terbatas untuk foto tersebut → foto diproses untuk render atau disimpan lokal |
| Keamanan | Aplikasi tidak melihat seluruh galeri user. Hanya foto yang sengaja dipilih. Cocok untuk model mitra yang menangani data klien akhir (risiko PII lebih rendah) |
| Batasan | Foto harus dipilih ulang bila aplikasi dimulai ulang (URI kadaluarsa). Untuk seed foto berulang, simpan referensi lokal (file cache atau Room) setelah pemilihan pertama |

---

## C. Revisi angka kuota dengan pipeline ini

Dengan Colab menangani eksperimen offline dan Photos Picker membatasi pemilihan foto, kuota produksi
hanya untuk permintaan user langsung via Cloud.

| Layanan | Kuota free tier (per project/bulan) | Estimasi per user/mitra | Catatan dengan pipeline baru |
|---|---|---|---|
| Firebase Auth | 50.000 verifikasi email/sandi, 10.000 identitas sosial | ~500 user aktif/bulan aman | Tidak berubah |
| Firestore | 50.000 baca, 20.000 tulis, 10.000 hapus/hari | ~100 user aktif harian | Hanya untuk metadata RAB, tidak untuk foto |
| Firebase AI Logic / AI Studio direct | Tidak ada free tier terjamin; rate limit tergantung model | 10–50 render/user/bulan | Hanya render yang dipicu user lewat Photos Picker, tidak ada render massal otomatis |
| Cloud Storage (bila dipakai untuk foto seed) | 5 GiB penyimpanan, 1 GiB unduhan/hari | Tidak disarankan untuk sekarang | Foto disimpan lokal (Room/DataStore), tidak di-upload ke Cloud |
| Colab | Gratis, tidak dikenakan biaya Cloud | N/A (lingkungan pengembang) | 0 biaya untuk embedding/experimen |

Revisi estimasi: karena foto hanya dipilih via Photos Picker (satu per satu, tidak sinkronisasi paket),
jumlah render AI per user akan jauh lebih rendah dari skenario auto-sync. Angka di atas aman untuk ratusan
user aktif dalam free tier, asalkan tidak ada render massal terjadwal.

---

## D. Kebutuhan dari pemilik agar proposal final

1. GCP Project ID — project ID yang sudah dilanggan (misal `landscapein-6bc96` atau project baru khusus mitra)
2. Region — lokasi data center. Rekomendasi: `asia-southeast1` (Singapura) untuk latensi terendah dari Indonesia
3. Billing Account ID — ID akun penagihan Google Cloud yang akan dikenakan biaya bila melebihi free tier
4. Backend proxy vs AI Studio direct? — apakah kunci Gemini dipanggil langsung dari aplikasi Android
   (risiko bocor kunci, lebih sederhana) atau melalui backend proxy yang dikelola pemilik
   (aman untuk produksi, butuh backend tambahan)
5. Estimasi jumlah user/mitra awal — untuk menyesuaikan alokasi kuota per tenant dan memutuskan
   apakah free tier cukup atau perlu upgrade
