# Spek Alur Chat LandscapeIN (ganti alur render-dulu)

Status: disetujui Wawa 2026-11-12. Acuan pola: aplikasi chat-AI (Gemini):
komposer bawah (lampiran + ketik + kirim), gelembung user, gelembung hasil
AI sebaris + aksi, tanpa dialog konfirmasi di tengah.

## Alur benar (6 langkah, tanpa konfirmasi pra-render)

1. **Komposer**: foto (kamera) / unggah (galeri) / sisip template /
   referensi HP sebagai cip lampiran + ketik keinginan (tanaman apa, tema
   bagaimana) + tombol Kirim ("Buat Taman"). Tandai area MENEMPEL pada
   foto (toggle di foto), bukan layar terpisah.
2. **Render fotorealistik**: gelembung status ("Merender dengan AI...") di
   dalam chat, bukan dialog. Galat/kuota tampil sebaris + Coba lagi.
3. **Setuju/Revisi**: hasil foto tampil sebaris + tombol Setuju /
   kolom revisi (render lanjutan).
4. **Kebutuhan**: setelah Setuju, AI menjelaskan kebutuhan (jenis + jumlah
   dari palet tema x luas area tanam efektif — read-only, bukan editor).
   Tanpa editor jumlah pra-render.
5. **2.5D**: render kanvas 2.5D sesuai kebutuhan fotorealistik, bisa
   dibuka dari chat (move/lock tetap).
6. **Penawaran + WA**: RAB lalu CTA WhatsApp ke `6281977358208`
   (ganti default lama `6281298765432` di `UserPrefsRepository`).

## Yang dihapus dari alur utama

- `PreRenderConfirmDialog` (komposabel + pemanggil CTA/template/chat-kirim).
  Objek `PreRenderQuantities` (logika hitung) TETAP, dipakai langkah 4.
- `RenderTapStatusTest` (uji dialog) dihapus; `PreRenderConfirmTest`
  (logika jumlah) tetap hijau.
- Chip jumlah pra-render, banner stok pra-render, dropdown gaya pra-render.

## Komponen baru/ganti

- `ChatStudioScreen`: daftar gelembung + komposer (lampiran, input, kirim).
- `ChatBubbleHasil`: gambar + Setuju/Revisi/Coba-lagi + status.
- `ChatPanelKebutuhan`: daftar jenis x jumlah read-only + tombol "Lihat 2.5D".
- WA CTA memakai `WhatsappHelper` + nomor baru; message berisi ringkasan
  RAB + nomor proposal bila ada.

## Uji

- JVM: alur state chat (kirim -> muat -> hasil/gagal/kuota), hitung
  kebutuhan dari palet x luas, URL wa.me nomor baru + pesan RAB.
- Emulator: komposer -> kirim -> status terlihat -> (kuota 0 = bukti
  plumbing) ; revisi; setuju -> kebutuhan -> kanvas; WA intent.
- Bahasa Indonesia, tanpa em-dash (ikut `StudioTeks`), token desain
  (`AppSpace`, `AppCornerRadius`) — lihat `docs/DESIGN_SYSTEM.md`.
