package com.snsnursery.landscapein.ui.chat

import java.net.URLEncoder

import com.snsnursery.landscapein.data.model.PlantCategory

/**
 * Pesan WhatsApp alur chat LandscapeIN.
 * Nomor baru 6281977358208 menggantikan default lama.
 * Murni Kotlin agar bisa diuji di JVM tanpa Android.
 * Bahasa Indonesia, tanpa em-dash.
 */
object ChatWaPesan {

    /** Nomor WA LandscapeIN format wa.me tanpa plus. */
    const val NOMOR_BARU = "6281977358208"

    /**
     * Ringkasan RAB untuk pesan WA.
     * Memuat gaya, luas, baris kebutuhan, total, dan nomor proposal bila ada.
     */
    fun pesanRingkasanRab(
        namaGaya: String,
        luasSqm: Float,
        barisKebutuhan: List<String>,
        grandTotal: Long,
        nomorProposal: String? = null,
        tentatif: Boolean = false
    ): String {
        val luasTeks = String.format(java.util.Locale.US, "%.1f", luasSqm)
        val kebutuhanTeks = if (barisKebutuhan.isEmpty()) {
            "Kebutuhan mengikuti hasil render."
        } else {
            barisKebutuhan.joinToString("\n")
        }
        val totalTeks = "Rp ${"%,d".format(grandTotal)}"
        val proposalTeks = if (nomorProposal.isNullOrBlank()) {
            ""
        } else {
            "\nNomor proposal: $nomorProposal"
        }
        val labelTotal = if (tentatif) {
            "Estimasi total (tentatif desain AI): $totalTeks$proposalTeks\n" +
                "Catatan: Harga bersifat tentatif menyesuaikan desain taman impian dan hasil survei."
        } else {
            "Estimasi total: $totalTeks$proposalTeks"
        }
        return "Halo Tim SNS Nursery Landscape,\n\n" +
            "Saya suka hasil taman gaya $namaGaya.\n" +
            "Luas lahan: $luasTeks m2\n" +
            "Kebutuhan:\n$kebutuhanTeks\n" +
            "$labelTotal\n\n" +
            "Mohon info jadwal survei lahan dan penawaran resminya. Terima kasih!"
    }

    /** Bentuk URL wa.me murni String agar mudah diuji di JVM. */
    fun urlWaMe(nomor: String, pesan: String): String {
        val digit = nomor.filter { it.isDigit() }
        val isi = runCatching {
            URLEncoder.encode(pesan, "UTF-8")
        }.getOrDefault(pesan)
        return "https://wa.me/$digit?text=$isi"
    }

    /** Baris kebutuhan jenis x jumlah untuk panel dan pesan WA. */
    fun barisKebutuhan(namaUmum: String, jumlah: Int, klasterM2: Float? = null): String =
        "$namaUmum x$jumlah" + (klasterM2?.let {
            " ${com.snsnursery.landscapein.ui.ai.IsiKlaster.labelHamparan(it)}"
        } ?: "")

    /**
     * 0.5c — Satuan jumlah per kategori: hardscape/lampu dihitung unit,
     * tanaman dihitung tanaman. Jangan hardcode "tanaman" di UI.
     */
    fun satuanJumlah(category: PlantCategory): String =
        if (category == PlantCategory.HARDSCAPE_LIGHTING) {
            "unit"
        } else {
            "tanaman"
        }
}
