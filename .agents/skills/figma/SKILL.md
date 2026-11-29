---
name: figma
description: Bekerja dengan desain Figma lewat server Figma MCP (get design, screenshot, unduh aset) untuk diterjemahkan ke UI aplikasi. Pakai saat user menyebut file Figma, node Figma, atau minta implementasi/desain dari Figma.
---

# Figma via MCP

Prasyarat: server MCP `figma` terdaftar (`muse mcp get figma`) dan
variabel env `FIGMA_API_KEY` berisi Personal Access Token Figma yang valid
di proses induk Muse (restart Muse setelah menyetelnya). Tanpa token,
tool Figma gagal auth.

Tool yang tersedia dari `figma-developer-mcp`:

- Konteks desain dari URL file + node ID (struktur, teks, warna, tipografi).
- Screenshot node/frame untuk perbandingan visual.
- `download_figma_images` untuk mengunduh aset (hanya menulis di dalam
  image-dir server; pindahkan ke `res/drawable` setelahnya).

Alur kerja baku:

1. Minta URL file Figma (dan node/frame ID bila spesifik). Jangan menebak ID.
2. Ambil konteks desain + screenshot. Baca keduanya, bukan salah satu.
3. Petakan ke token desain aplikasi (warna, radius, spasi, tipe) sebelum
   menulis kode. Jangan hardcode heksa baru bila token setara sudah ada.
4. Aset gambar hasil unduhan: pilih drawable vektor bila memungkinkan;
   PNG hanya untuk foto/ilustrasi kompleks, letakkan di densitas yang benar.
5. Verifikasi visual: bangun, pasang di POCO, bandingkan screenshot
   perangkat dengan frame Figma berdampingan.

Batasan: server ini baca-saja terhadap Figma (tidak membuat/mengubah
desain). Perubahan desain tetap di aplikasi Figma oleh desainer.
