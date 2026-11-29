package com.snsnursery.landscapein.ui.ai

import java.util.Locale
import kotlin.math.abs

/**
 * U5: area tanam yang ditandai pengguna di atas pratinjau foto lahan.
 *
 * Polygon disimpan sebagai rasio foto 0..1 (x ke kanan, y ke bawah) agar
 * tidak tergantung ukuran piksel pratinjau. Bila polygon valid (minimal
 * 3 titik), luas efektif = luas manual x fraksi polygon dan menggantikan
 * input luas manual untuk kalkulasi jumlah dan quotation.
 *
 * Murni Kotlin/JVM: tanpa Android, tanpa jaringan, tanpa kunci.
 * Semua string UI memakai tanda hubung biasa (-) dan tanpa em-dash.
 */
data class TitikAreaTanam(
    val xRatio: Float = 0f,
    val yRatio: Float = 0f,
)

object AreaTanamHelper {

    /** Batas bawah dan atas luas efektif agar tetap masuk akal. */
    const val LUAS_MIN_SQM = 0.5f
    const val LUAS_MAKS_SQM = 250f

    /** Fraksi minimum agar polygon dianggap valid (abaikan coretan kecil). */
    const val FRAKSI_MIN = 0.01f

    /**
     * Persegi bawaan saat pengguna menekan Tandai area: inset dari bingkai
     * foto sehingga keempat sudutnya langsung bisa digeser.
     */
    fun persegiBawaan(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0.20f, 0.30f),
        TitikAreaTanam(0.80f, 0.30f),
        TitikAreaTanam(0.80f, 0.78f),
        TitikAreaTanam(0.20f, 0.78f),
    )

    /** Bersihkan titik: buang non-finite, jepit tiap rasio ke 0..1. */
    fun bersihkan(polygon: List<TitikAreaTanam>): List<TitikAreaTanam> =
        polygon.map { titik ->
            val x = if (titik.xRatio.isFinite()) titik.xRatio.coerceIn(0f, 1f) else 0f
            val y = if (titik.yRatio.isFinite()) titik.yRatio.coerceIn(0f, 1f) else 0f
            TitikAreaTanam(x, y)
        }

    /**
     * Fraksi luas polygon terhadap bingkai foto 0..1 via shoelace pada
     * koordinat rasio. Kurang dari 3 titik = 0. Tanda diabaikan agar urutan
     * sudut (searah atau berlawanan jarum jam) bebas.
     */
    fun fraksiLuas(polygon: List<TitikAreaTanam>): Float {
        if (polygon.size < 3) return 0f
        var jumlah = 0f
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            jumlah += (a.xRatio * b.yRatio) - (b.xRatio * a.yRatio)
        }
        return abs(jumlah) / 2f
    }

    /**
     * Luas efektif (m2) = luas manual x fraksi polygon. Null bila polygon
     * belum valid sehingga pemanggil tetap memakai luas manual.
     */
    fun luasEfektifSqm(
        polygon: List<TitikAreaTanam>,
        luasManualSqm: Float
    ): Float? {
        if (polygon.size < 3) return null
        val fraksi = fraksiLuas(polygon)
        if (fraksi <= FRAKSI_MIN) return null
        if (!luasManualSqm.isFinite() || luasManualSqm <= 0f) return null
        return (luasManualSqm * fraksi).coerceIn(LUAS_MIN_SQM, LUAS_MAKS_SQM)
    }

    /**
     * Serialisasi polygon ke SavedStateHandle: "x,y;x,y" 4 desimal.
     * Selalu Locale.US agar desimal bertitik di semua bahasa perangkat.
     */
    fun keString(polygon: List<TitikAreaTanam>): String =
        polygon.joinToString(";") {
            String.format(Locale.US, "%.4f", it.xRatio) +
                "," + String.format(Locale.US, "%.4f", it.yRatio)
        }

    /** Kebalikan [keString]: string rusak menghasilkan daftar kosong. */
    fun dariString(mentah: String?): List<TitikAreaTanam> {
        if (mentah.isNullOrBlank()) return emptyList()
        return runCatching {
            mentah.split(";").map { pasang ->
                val (x, y) = pasang.split(",").let {
                    it[0].trim().toFloat() to it[1].trim().toFloat()
                }
                TitikAreaTanam(x, y)
            }.let(::bersihkan)
        }.getOrDefault(emptyList())
    }

    fun formatSatuDesimal(nilai: Float): String = String.format("%.1f", nilai)

    /**
     * Label luas untuk kartu area tanam: menyebut luas efektif bila polygon
     * valid, else mengajak menandai area. Tanpa em-dash.
     */
    fun teksLuasArea(luasEfektifSqm: Float?, luasManualSqm: Float): String =
        if (luasEfektifSqm != null) {
            "Area tanam ${formatSatuDesimal(luasEfektifSqm)} m2 " +
                "dari ${formatSatuDesimal(luasManualSqm)} m2 foto. " +
                "Jumlah tanaman memakai area tanam."
        } else {
            "Luas lahan ${formatSatuDesimal(luasManualSqm)} m2. " +
                "Tandai area tanam agar hitungan lebih pas."
        }

    /** Umpan balik ViewModel setelah polygon disimpan. Tanpa em-dash. */
    fun pesanTersimpan(luasEfektifSqm: Float): String =
        "Area tanam ${formatSatuDesimal(luasEfektifSqm)} m2 tersimpan. " +
            "Jumlah tanaman memakai area tanam."

    /** Umpan balik ViewModel setelah polygon dihapus. Tanpa em-dash. */
    fun pesanDihapus(luasManualSqm: Float): String =
        "Area tanam dihapus. Kembali memakai luas manual " +
            "${formatSatuDesimal(luasManualSqm)} m2."
}
