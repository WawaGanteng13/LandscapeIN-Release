package com.snsnursery.landscapein.ai

import com.snsnursery.landscapein.ai.render.HttpHasil

/**
 * Asesmen-3: registry model terpusat + health-check + cache harian.
 * Satu-satunya tempat daftar model hidup; backend fallback ke entri
 * berikut saat 404 model-mati. Murni JVM, teruji; HTTP diinjeksikan.
 */
object ModelSehat {

    /**
     * Rantai model gambar: primer Lite 3.1, cadangan 2.5 (hidup s.d.
     * shutdown Mar 2027 — ganti cadangan sebelum tanggal itu).
     */
    val MODELS_IMAGE: List<String> = listOf(
        "gemini-3.1-flash-lite-image",
        "gemini-2.5-flash-image"
    )

    /**
     * Rantai model teks: hanya 3.8 (2.0 mati 404 terverifikasi; 2.5
     * ditolak untuk kunci baru — tak ada cadangan jujur saat ini).
     */
    val MODELS_TEXT: List<String> = listOf(
        "gemini-3.8-flash"
    )

    /** Umur cache sehat per model (1 hari, in-memory proses). */
    const val UMUR_CACHE_MS = 24L * 60L * 60L * 1000L

    private val cache: MutableMap<String, Pair<Boolean, Long>> = mutableMapOf()

    /**
     * True bila [model] hidup (GET models/{id} = 200). Galat jaringan
     * = mati (jujur: tak bisa dibuktikan hidup). Tanpa kuota.
     */
    suspend fun cekModel(
        httpGet: suspend (url: String) -> HttpHasil,
        model: String
    ): Boolean = runCatching {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model"
        httpGet(url).kode == 200
    }.getOrDefault(false)

    /**
     * Cek semua model terdaftar; hasil per model di-cache 1 hari.
     * [sekarangMs] diinjeksikan agar teruji deterministik.
     */
    suspend fun cekSemua(
        httpGet: suspend (url: String) -> HttpHasil,
        sekarangMs: Long = System.currentTimeMillis()
    ): Map<String, Boolean> {
        val semua = (MODELS_IMAGE + MODELS_TEXT).distinct()
        val hasil = mutableMapOf<String, Boolean>()
        for (model in semua) {
            val simpan = cache[model]
            if (simpan != null && sekarangMs - simpan.second < UMUR_CACHE_MS) {
                hasil[model] = simpan.first
                continue
            }
            val ok = cekModel(httpGet, model)
            cache[model] = ok to sekarangMs
            hasil[model] = ok
        }
        return hasil
    }

    /** Bersihkan cache (tes + paksa cek ulang). */
    fun bersihkanCache() {
        cache.clear()
    }
}
