package com.snsnursery.landscapein.ai

import android.graphics.Bitmap
import android.graphics.Color
import com.snsnursery.landscapein.ai.render.MaskZona
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

/**
 * F3-b prompt 2-tahap (blueprint T5): tahap-1 Vision-to-JSON atas
 * 2 layer (bersih + bercoret) DULU, BARU tahap-2 image-edit per zona.
 * Murni JVM (builder + parse), meniru pola IdentifikasiVision.
 */
data class ButirEstimasi(
    val warna: String,
    val id: String,
    val namaPersis: String,
    val qty: Int,
    val alasanSpasial: String
)

object EstimasiTanam {

    /** Skema JSON tahap-1 (subset REST yang didukung). */
    val SKEMA_ESTIMASI: Map<String, Any> = mapOf(
        "type" to "OBJECT",
        "properties" to mapOf(
            "estimasi_tanam" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "warna" to mapOf("type" to "STRING"),
                        "id" to mapOf("type" to "STRING"),
                        "nama_persis" to mapOf("type" to "STRING"),
                        "qty" to mapOf("type" to "INTEGER"),
                        "alasan_spasial" to mapOf("type" to "STRING")
                    ),
                    "required" to listOf("warna", "id", "nama_persis", "qty", "alasan_spasial")
                )
            )
        ),
        "required" to listOf("estimasi_tanam")
    )

    private val moshi: Moshi by lazy { Moshi.Builder().build() }

    @JsonClass(generateAdapter = true)
    internal data class KandidatEstimasi(
        val warna: String = "",
        val id: String = "",
        val nama_persis: String = "",
        val qty: Int = 0,
        val alasan_spasial: String = ""
    )

    @JsonClass(generateAdapter = true)
    internal data class DaftarEstimasi(
        val estimasi_tanam: List<KandidatEstimasi> = emptyList()
    )

    /**
     * Layer bercoret: salinan [dasar] + [polygon] ditimpa [warna] solid
     * [alpha] (0.70-0.80 §T5). Di luar polygon piksel-identik.
     */
    fun lapisCoret(
        dasar: Bitmap,
        polygon: List<TitikAreaTanam>,
        warna: Int,
        alpha: Float = 0.75f
    ): Bitmap {
        val w = dasar.width
        val h = dasar.height
        val keluar = dasar.copy(Bitmap.Config.ARGB_8888, true)
        if (polygon.size < 3) return keluar
        val a = alpha.coerceIn(0f, 1f)
        val px = FloatArray(polygon.size) { i -> polygon[i].xRatio * w }
        val py = FloatArray(polygon.size) { i -> polygon[i].yRatio * h }
        val cr = Color.red(warna)
        val cg = Color.green(warna)
        val cb = Color.blue(warna)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (!MaskZona.diDalam(x + 0.5f, y + 0.5f, px, py)) continue
                val d = dasar.getPixel(x, y)
                keluar.setPixel(
                    x, y,
                    Color.rgb(
                        (cr * a + Color.red(d) * (1f - a)).toInt(),
                        (cg * a + Color.green(d) * (1f - a)).toInt(),
                        (cb * a + Color.blue(d) * (1f - a)).toInt()
                    )
                )
            }
        }
        return keluar
    }

    /**
     * Prompt tahap-1: kunci zona + legenda warna + kosakata katalog
     * exact-string + perintah hapus coretan di hasil akhir.
     */
    fun rakitPromptTahap1(
        legenda: List<Pair<String, String>>,
        katalog: List<String>
    ): String {
        val barisLegenda = legenda.joinToString("; ") { (warna, guna) -> "$warna=$guna" }
        return "Analyze the TWO attached layers (IMAGE 1 clean base photo, " +
            "IMAGE 2 same photo with solid-color scribble overlay). Zone " +
            "legend: $barisLegenda. Plant ONLY inside scribbled zones " +
            "following the legend; REMOVE 100% of scribble strokes in the " +
            "final result with no residue (hapus 100% garis coretan, " +
            "tanpa residu). Species names MUST be exact " +
            "strings from this catalog (no translation/abbreviation): " +
            katalog.joinToString(", ") + ". Estimate qty from relative " +
            "area vs reference objects + pot diameter. Reply ONLY with " +
            "valid JSON: {\"estimasi_tanam\":[{\"warna\",\"id\"," +
            "\"nama_persis\",\"qty\",\"alasan_spasial\"}]}."
    }

    /**
     * Badan tahap-1 (§5 interleaved persis): [GAMBAR 1 - LAHAN] bersih
     * → [GAMBAR 2 - PETA ZONA] coret → teks eksekusi; systemInstruction
     * terpisah; suhu 0.0 + JSON mode + skema (deteksi, bukan artistik).
     */
    @Suppress("UNCHECKED_CAST")
    fun bangunBadanTahap1(
        promptTeks: String,
        bersihBase64: String,
        coretBase64: String,
        mime: String = "image/jpeg"
    ): String {
        val konfigurasi = mutableMapOf<String, Any>(
            "temperature" to 0.0,
            "responseMimeType" to "application/json",
            "responseSchema" to SKEMA_ESTIMASI
        )
        val badan = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to InstruksiSistem.labelGambar(1, InstruksiSistem.PERAN_LAHAN)),
                        mapOf("inlineData" to mapOf("mimeType" to mime, "data" to bersihBase64)),
                        mapOf("text" to InstruksiSistem.labelGambar(2, InstruksiSistem.PERAN_PETA_ZONA)),
                        mapOf("inlineData" to mapOf("mimeType" to mime, "data" to coretBase64)),
                        mapOf("text" to promptTeks)
                    )
                )
            ),
            "systemInstruction" to mapOf(
                "parts" to listOf(mapOf("text" to InstruksiSistem.SYSTEM_INSTRUCTION))
            ),
            "generationConfig" to konfigurasi
        )
        return (moshi.adapter(Map::class.java) as com.squareup.moshi.JsonAdapter<Map<String, Any>>)
            .toJson(badan)
    }

    /**
     * Parse JSON tahap-1 menjadi butir valid. Butir cacat (nama/id
     * kosong, qty <= 0) DIBUANG; JSON rusak = daftar kosong.
     */
    fun parseEstimasi(json: String): List<ButirEstimasi> = runCatching {
        val adapter = moshi.adapter(DaftarEstimasi::class.java)
        val daftar = adapter.fromJson(json) ?: return emptyList()
        daftar.estimasi_tanam.mapNotNull { k ->
            if (k.warna.isBlank() || k.id.isBlank() || k.nama_persis.isBlank()) null
            else if (k.qty <= 0) null
            else ButirEstimasi(k.warna, k.id, k.nama_persis, k.qty, k.alasan_spasial)
        }
    }.getOrElse { emptyList() }
}
