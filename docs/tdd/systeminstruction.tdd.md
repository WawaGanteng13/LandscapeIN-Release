# TDD SystemInstruction + Label Interleaved (§1 + §5 vault)

Tanggal: 24 Nov 2026. Kuota: 0 (JVM + fixture).
Acuan: `05-knowledge/2026-11-23-gemini-systeminstruction-mask-code.md` §1
+ `05-knowledge/2026-11-23-gemini-chat-canvas-history.md` §5.

## Status: GREEN (7/7) + suite penuh 497/497, 0 gagal

## Konteks

Audit moderator 25 Nov: draf systemInstruction Gemini belum ditempel
sebagai konstanta (prompt tersebar di tiap builder); gambar request
tak berlabel (model menebak peran tiap lampiran).

## RED (SystemInstructionTest, ditulis dulu)

7 butir: 6 klausa verbatim, format label, systemInstruction terpisah
di badan render, urut label→gambar→teks, revisi berlabel, deteksi
+ skema utuh, badan tahap-1 urut bersih→coret→eksekusi.

RED terverifikasi: kompilasi gagal `Unresolved reference
'InstruksiSistem'` + `'bangunBadanTahap1'` sebelum implementasi.

## GREEN

| # | Butir | Hasil |
|---|-------|-------|
| 1 | konstanta memuat 6 klausa verbatim | PASS |
| 2 | label `[GAMBAR n - PERAN]` | PASS |
| 3 | badan render: systemInstruction top-level sejajar contents | PASS |
| 4 | badan render: G1 LAHAN → gambar → G2 REFERENSI → gambar → teks | PASS |
| 5 | badan revisi: systemInstruction + G1 RENDER | PASS |
| 6 | badan deteksi: systemInstruction + schema + suhu utuh | PASS |
| 7 | badan tahap-1: G1 bersih → G2 coret → eksekusi + schema | PASS |

## Keputusan desain

- `ai/InstruksiSistem.kt` (baru): SYSTEM_INSTRUCTION VERBATIM §1
  (tak dikarang ulang) + peran LAHAN/PETA ZONA/REFERENSI/RENDER +
  `labelGambar`. Satu rumah, tanpa duplikasi string.
- systemInstruction = field JSON terpisah (bukan inline): pass-1
  render (`rakitBadanJson`), revisi (`rakitBadanRevisi`), ganti
  (`rakitBadanGanti`), pass-2 deteksi (`bangunBadan`), tahap-1 zona
  (`bangunBadanTahap1`, baru).
- Interleaved §5: label + gambar berurutan, teks eksekusi TERAKHIR
  (urutan lama prompt-dulu dibalik; tes lama order-free, tetap hijau).
- Ganti: mask = `[GAMBAR 2 - PETA ZONA]` (semantik tepat: peta zona).
- Catatan jujur: klausa `[JSON DETEKSI]` ("HANYA JSON valid") ikut
  terkirim di pass-1 render-gambar — keputusan desain vault sendiri
  ("konstanta tunggal pass-1 + pass-2"); risiko konflik instruksi
  teks-vs-gambar dicatat untuk validasi live (gladi), bukan di sini.
- Kosakata exact-string + alias T1 tak tersentuh (prompt identifikasi
  sama; hanya amplop + systemInstruction berubah).

## File

- Baru: `ai/InstruksiSistem.kt`, `SystemInstructionTest.kt`.
- Ubah: `ai/render/GeminiImageBackend.kt` (3 rakitBadan + sistemJson),
  `ai/IdentifikasiVision.kt` (bangunBadan), `ai/EstimasiTanam.kt`
  (bangunBadanTahap1).

## Validasi live

Klausa JSON-di-render + label perlu 1 render gladi (bukan kuota task
ini; kuota 0 patuh).
