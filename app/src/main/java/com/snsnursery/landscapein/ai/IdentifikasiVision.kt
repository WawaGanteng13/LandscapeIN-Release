package com.snsnursery.landscapein.ai

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

/**
 * Fase 2 slice B — Identifikasi spesies pasca-render via Gemini vision.
 * Hanya bangun-badan + parsing (murni JVM, bisa diuji). Pengiriman HTTP
 * mengikuti pola [GeminiImageBackend] (OkHttp POST generateContent)
 * dan ditutup E2E + backend mock.
 */
object IdentifikasiVision {

    /**
     * T1-b — model teks identifikasi. 2.0-flash mati (404) dan 2.5-flash
     * ditolak untuk kunci baru ("no longer available", diverifikasi
     * 2026-11-22); Google mengarahkan ke 3.8-flash yang teruji hidup.
     */
    const val MODEL_IDENTIFIKASI = "gemini-3.8-flash"

    /**
     * Slot-temp — skema JSON pass spesies (subset REST yang didukung).
     * Bila server mengabaikan, parse defensif yang berlaku.
     */
    val SKEMA_SPESIES: Map<String, Any> = mapOf(
        "type" to "OBJECT",
        "properties" to mapOf(
            "tanaman" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "nama" to mapOf("type" to "STRING"),
                        "namaLatin" to mapOf("type" to "STRING"),
                        "kategori" to mapOf("type" to "STRING"),
                        "estimasiHargaIdr" to mapOf("type" to "INTEGER"),
                        "confidence" to mapOf("type" to "NUMBER")
                    ),
                    "required" to listOf("nama", "confidence")
                )
            )
        ),
        "required" to listOf("tanaman")
    )

    /** Satu kandidat hasil identifikasi model (bisa dari katalog atau bebas hasil AI). */
    @JsonClass(generateAdapter = true)
    data class Kandidat(
        val nama: String = "",
        val confidence: Double = 0.0,
        val namaLatin: String = "",
        val kategori: String = "",
        val estimasiHargaIdr: Long = 0L
    )

    @JsonClass(generateAdapter = true)
    internal data class DaftarKandidat(
        val tanaman: List<Kandidat> = emptyList()
    )

    /**
     * Identifikasi bebas-katalog + referensi katalog:
     * Model menyebutkan semua tanaman hias dan elemen taman yang benar-benar terlihat
     * pada gambar hasil AI tanpa dibatasi daftar katalog, lengkap dengan kategori
     * serta perkiraan harga pasar Indonesia (IDR) per unit untuk RAB tentatif.
     * Daftar katalog hanya dipakai sebagai rujukan nama bila spesiesnya persis sama.
     */
    fun bangunPromptIdentifikasi(namaKatalog: List<String>): String =
        "Sebutkan semua tanaman hias dan elemen taman utama yang terlihat pada foto hasil desain taman ini. " +
            "Jangan membatasi jawaban hanya pada katalog: jika gambar menampilkan tanaman di luar daftar referensi, " +
            "tetap tuliskan nama tanaman sebenarnya dalam bahasa Indonesia dan nama Latinnya, lalu perkirakan harga pasar Indonesia per polybag/unit/pohon (IDR). " +
            "Daftar referensi katalog (pakai nama persis ini HANYA jika spesies pada foto benar-benar sama): " +
            namaKatalog.joinToString("; ") + ". " +
            "Kategori yang valid: GROUND_COVER, SHRUB_PERDU, TREE_POHON, PALM_BONSAI, HARDSCAPE_LIGHTING. " +
            "Jawab HANYA JSON valid tanpa teks lain, format: " +
            "{\"tanaman\": [{\"nama\": \"<nama tanaman>\", \"namaLatin\": \"<nama ilmiah>\", " +
            "\"kategori\": \"<kategori>\", \"estimasiHargaIdr\": 45000, \"confidence\": 0.0}]}. " +
            "confidence = keyakinan 0..1. Maksimal 12 entri, tanpa markdown."

    private val moshi: Moshi by lazy { Moshi.Builder().build() }

    @Suppress("UNCHECKED_CAST")
    fun bangunBadan(
        promptTeks: String,
        gambarBase64: String,
        mime: String = "image/jpeg",
        skema: Map<String, Any>? = null,
        systemInstruction: String = InstruksiSistem.SYSTEM_INSTRUCTION
    ): String {
        // Slot-temp: suhu 0.0 + JSON mode pada DETEKSI (render artistik steril).
        val konfigurasi = mutableMapOf<String, Any>(
            "temperature" to 0.0,
            "responseMimeType" to "application/json"
        )
        if (skema != null) konfigurasi["responseSchema"] = skema
        val badan = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to InstruksiSistem.labelGambar(1, InstruksiSistem.PERAN_LAHAN)),
                        mapOf("inlineData" to mapOf("mimeType" to mime, "data" to gambarBase64)),
                        mapOf("text" to promptTeks)
                    )
                )
            ),
            "systemInstruction" to mapOf(
                "parts" to listOf(mapOf("text" to systemInstruction))
            ),
            "generationConfig" to konfigurasi
        )
        return (moshi.adapter(Map::class.java) as com.squareup.moshi.JsonAdapter<Map<String, Any>>)
            .toJson(badan)
    }

    /** Ambil teks balasan pertama lalu parse blok JSON di dalamnya; rusak = kosong. */
    fun parseRespons(jsonRespons: String): List<Kandidat> {
        val teks = ambilTeksBalasan(jsonRespons) ?: return emptyList()
        return parseDaftarTanaman(teks)
    }

    /** F1-bbox — kupas amplop generateContent ke teks balasan pertama. */
    fun ambilTeksBalasan(jsonRespons: String): String? {
        if (jsonRespons.isBlank()) return null
        return runCatching {
            val luar = moshi.adapter(Map::class.java).fromJson(jsonRespons)
                as? Map<*, *> ?: return null
            val candidates = luar["candidates"] as? List<*> ?: return null
            candidates.asSequence()
                .mapNotNull { (it as? Map<*, *>)?.get("content") as? Map<*, *> }
                .flatMap { ((it["parts"] as? List<*>) ?: emptyList<Any>()).asSequence() }
                .mapNotNull { (it as? Map<*, *>)?.get("text") as? String }
                .firstOrNull()
        }.getOrNull()
    }

    /** Kupas pagar markdown bila ada, lalu baca daftar tanaman. */
    fun parseDaftarTanaman(teks: String): List<Kandidat> {
        val bersih = teks.trim()
            .removePrefix("```json").removePrefix("```")
            .removeSuffix("```").trim()
        val awal = bersih.indexOf('{')
        val akhir = bersih.lastIndexOf('}')
        if (awal < 0 || akhir <= awal) return emptyList()
        return runCatching {
            moshi.adapter(DaftarKandidat::class.java)
                .fromJson(bersih.substring(awal, akhir + 1))
                ?.tanaman.orEmpty()
                .filter { it.nama.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
