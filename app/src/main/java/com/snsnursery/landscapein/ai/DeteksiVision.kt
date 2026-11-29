package com.snsnursery.landscapein.ai

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

/**
 * F1-bbox pass 2 — satu individu tanaman terdeteksi dengan kotak
 * pembatas integer 0-1000 (relatif dimensi gambar). Murni JVM.
 */
data class DeteksiInstansi(
    val nama: String,
    val confidence: Double,
    val xMin: Int,
    val yMin: Int,
    val xMax: Int,
    val yMax: Int
)

/**
 * F1-bbox — prompt + parse deteksi per-individu (murni JVM, teruji).
 * Aturan validasi: nama tak kosong, keyakinan >= ambang katalog,
 * koordinat 0-1000 inklusif, x_min < x_max dan y_min < y_max.
 * Di luar itu DIBUANG (bukan dijepit): geometri karangan dilarang.
 */
object DeteksiVision {

    /** Batas atas koordinat ternormalisasi model. */
    const val SKALA_MAKS = 1000

    /** Slot-temp — skema JSON pass deteksi (subset REST yang didukung). */
    val SKEMA_DETEKSI: Map<String, Any> = mapOf(
        "type" to "OBJECT",
        "properties" to mapOf(
            "deteksi" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "nama" to mapOf("type" to "STRING"),
                        "confidence" to mapOf("type" to "NUMBER"),
                        "bbox" to mapOf(
                            "type" to "OBJECT",
                            "properties" to mapOf(
                                "x_min" to mapOf("type" to "INTEGER"),
                                "y_min" to mapOf("type" to "INTEGER"),
                                "x_max" to mapOf("type" to "INTEGER"),
                                "y_max" to mapOf("type" to "INTEGER")
                            ),
                            "required" to listOf("x_min", "y_min", "x_max", "y_max")
                        )
                    ),
                    "required" to listOf("nama", "confidence", "bbox")
                )
            )
        ),
        "required" to listOf("deteksi")
    )

    private val moshi: Moshi by lazy { Moshi.Builder().build() }

    @JsonClass(generateAdapter = true)
    internal data class BboxJson(
        val x_min: Double = -1.0,
        val y_min: Double = -1.0,
        val x_max: Double = -1.0,
        val y_max: Double = -1.0
    )

    @JsonClass(generateAdapter = true)
    internal data class KandidatDeteksi(
        val nama: String = "",
        val confidence: Double = 0.0,
        val bbox: BboxJson? = null
    )

    @JsonClass(generateAdapter = true)
    internal data class DaftarDeteksi(
        val deteksi: List<KandidatDeteksi> = emptyList()
    )

    /**
     * Prompt pass 2: enumerasi TIAP individu terlihat untuk spesies
     * hasil pass 1, satu entri per tanaman + bbox integer 0-1000.
     */
    fun bangunPromptDeteksi(namaSpesies: List<String>): String =
        "Untuk tiap spesies berikut, daftarkan SETIAP individu tanaman " +
            "yang terlihat pada foto sebagai entri terpisah (satu entri " +
            "per tanaman, ulangi nama bila ada banyak): " +
            namaSpesies.joinToString("; ") + ". " +
            "Jawab HANYA JSON valid tanpa teks lain, format: " +
            "{\"deteksi\": [{\"nama\": \"<nama dari daftar>\", " +
            "\"confidence\": 0.0, \"bbox\": {\"x_min\": 0, \"y_min\": 0, " +
            "\"x_max\": 0, \"y_max\": 0}}]}. " +
            "Koordinat bbox integer skala 0-1000 relatif lebar dan tinggi " +
            "foto. confidence = keyakinan 0..1. Maksimal 24 entri, " +
            "tanpa markdown."

    /** Parse + validasi daftar deteksi; rusak = kosong. */
    fun parseDeteksi(teksJson: String): List<DeteksiInstansi> {
        if (teksJson.isBlank()) return emptyList()
        return runCatching {
            val bersih = teksJson.trim()
                .removePrefix("```json").removePrefix("```")
                .removeSuffix("```").trim()
            val awal = bersih.indexOf('{')
            val akhir = bersih.lastIndexOf('}')
            if (awal < 0 || akhir <= awal) return emptyList()
            moshi.adapter(DaftarDeteksi::class.java)
                .fromJson(bersih.substring(awal, akhir + 1))
                ?.deteksi.orEmpty()
                .mapNotNull { saring(it) }
        }.getOrDefault(emptyList())
    }

    private fun saring(k: KandidatDeteksi): DeteksiInstansi? {
        if (k.nama.isBlank()) return null
        if (k.confidence < IdentifikasiCocok.AMBANG_KEYAKINAN) return null
        val b = k.bbox ?: return null
        val xMin = b.x_min.toInt()
        val yMin = b.y_min.toInt()
        val xMax = b.x_max.toInt()
        val yMax = b.y_max.toInt()
        if (listOf(xMin, yMin, xMax, yMax).any { it < 0 || it > SKALA_MAKS }) return null
        if (xMin >= xMax || yMin >= yMax) return null
        return DeteksiInstansi(k.nama, k.confidence, xMin, yMin, xMax, yMax)
    }
}
