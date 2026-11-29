package com.snsnursery.landscapein.ai

/**
 * SystemInstruction tunggal (§1 vault
 * 2026-11-23-gemini-systeminstruction-mask-code.md) + label interleaved
 * (§5 chat-canvas-history). Teks VERBATIM vault — jangan karang ulang.
 * Dipakai pass-1 render DAN pass-2 deteksi sebagai field terpisah
 * `systemInstruction` (bukan inline di prompt).
 */
object InstruksiSistem {

    /** Peran gambar label 1: foto lahan bersih. */
    const val PERAN_LAHAN = "LAHAN"

    /** Peran gambar label 2: overlay coretan/peta zona. */
    const val PERAN_PETA_ZONA = "PETA ZONA"

    /** Peran gambar label 3: foto referensi. */
    const val PERAN_REFERENSI = "REFERENSI"

    /** Peran gambar render kini (revisi/ganti, basis = hasil AI). */
    const val PERAN_RENDER = "RENDER"

    /** SystemInstruction ID tunggal, verbatim §1 vault (tetap dipertahankan untuk kompatibilitas). */
    const val SYSTEM_INSTRUCTION =
        "[PERAN]: asisten arsitek lanskap + perencana tanaman nursery; " +
            "visualisasi fotorealistik + BOM akurat.\n" +
            "[KOSAKATA EXACT-STRING]: HANYA nama persis dari `nama` di " +
            "`KATALOG` (kapitalisasi + tanda baca); DILARANG " +
            "terjemah/singkat/ubah ejaan/tambah spesies.\n" +
            "[ANTI-SLOP]: dilarang generik/fiktif/plastik; morfologi botani " +
            "nyata (helai, tulang daun, warna alami, percabangan, habitus); " +
            "ukuran tajuk realistis vs pot + pembanding (pagar, ubin, kusen).\n" +
            "[SPASIAL + HAPUS CORETAN]: tanam HANYA dalam zona `LEGENDA_ZONA`; " +
            "garis/arsiran = penanda sementara; hapus 100% tanpa residu.\n" +
            "[PENCAHAYAAN DIKUNCI]: arah + WB + kontras global dari foto dasar; " +
            "tambah ambient occlusion pangkal + bayangan jatuh selaras; " +
            "dilarang ubah tone luar zona.\n" +
            "[JSON DETEKSI]: HANYA JSON valid, bbox int 0–1000 " +
            "`[ymin,xmin,ymax,xmax]`; soliter/pot = `tipe_deteksi: individu`; " +
            "groundcover = `tipe_deteksi: klaster_hamparan`."

    /**
     * SystemInstruction bebas-katalog: AI bebas memvisualisasikan dan mengenali
     * tanaman desain impian klien tanpa dibatasi stok/katalog database, lengkap
     * dengan estimasi harga pasar tentatif.
     */
    const val SYSTEM_INSTRUCTION_BEBAS =
        "[PERAN]: asisten arsitek lanskap profesional + estimator pasar tanaman hias Indonesia; " +
            "visualisasi fotorealistik taman impian klien + identifikasi botani lengkap.\n" +
            "[KEBEBASAN DESAIN IMPIAN]: visualisasikan dan identifikasi tanaman secara bebas, " +
            "kreatif, dan alami mengikuti keinginan klien serta foto inspirasi. " +
            "JANGAN membatasi pilihan tanaman maupun elemen taman pada katalog tertentu.\n" +
            "[ANTI-SLOP]: dilarang generik/fiktif/plastik; morfologi botani " +
            "nyata (helai, tulang daun, warna alami, percabangan, habitus); " +
            "ukuran tajuk realistis vs pot + pembanding (pagar, ubin, kusen).\n" +
            "[SPASIAL + HAPUS CORETAN]: tanam dalam zona `LEGENDA_ZONA` bila ditandai; " +
            "garis/arsiran = penanda sementara; hapus 100% tanpa residu.\n" +
            "[PENCAHAYAAN DIKUNCI]: arah + WB + kontras global dari foto dasar; " +
            "tambah ambient occlusion pangkal + bayangan jatuh selaras; " +
            "dilarang ubah tone luar zona.\n" +
            "[JSON DETEKSI]: HANYA JSON valid, bbox int 0–1000 " +
            "`[ymin,xmin,ymax,xmax]`; soliter/pot = `tipe_deteksi: individu`; " +
            "groundcover = `tipe_deteksi: klaster_hamparan`."

    /** Label interleaved: `[GAMBAR n - PERAN]`. */
    fun labelGambar(nomor: Int, peran: String): String =
        "[GAMBAR $nomor - ${peran.uppercase()}]"
}
