package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Asesmen-1 template-inspirasi: prompt gaya = inspirasi visual SAJA
 * (mood + geometri + cahaya), BUKAN pakem spesies. Spesies datang dari
 * foto + intent user + identifikasi AI; palet template hanya saran chip
 * awal (tetap valid, diuji terpisah). RED dulu.
 */
class TemplateInspirasiTest {

    /** Nama Latin yang dilarang muncul di prompt gaya mana pun. */
    private val latinTerlarang = listOf(
        "Arachis pintoi",
        "Terminalia mantaly",
        "Syzygium myrtifolium",
        "Plumeria rubra",
        "Ophiopogon japonicus",
        "Chlorophytum comosum",
        "Axonopus compressus",
        "Cyrtostachys renda",
        "Tabernaemontana corymbosa",
        "Handroanthus chrysotrichus"
    )

    /** Kunci gaya per template yang WAJIB bertahan (jiwa visual). */
    private val kunciGaya = mapOf(
        "minimalis" to listOf("minimalist", "clean"),
        "zen_jepang" to listOf("zen", "raked"),
        "tropis_bali" to listOf("resort", "lush"),
        "jungle" to listOf("jungle", "dense"),
        "mediterania" to listOf("mediterranean", "dry"),
        "modern_villa" to listOf("villa", "symmetr"),
        "kering_xeric" to listOf("xeric", "gravel"),
        "kampung_asri" to listOf("village", "courtyard")
    )

    @Test
    fun `prompt tanpa nama latin spesies`() {
        RenderStyleTemplates.ALL.forEach { template ->
            latinTerlarang.forEach { latin ->
                assertFalse(
                    "prompt ${template.id} mendikte $latin",
                    template.promptRenderInggris.contains(latin)
                )
            }
        }
    }

    @Test
    fun `prompt tanpa dikte lampu eksak`() {
        val frasaPakem = listOf(
            "3000K LED uplight",
            "3000K LED spotlights",
            "3000K LED uplights",
            "3000K LED wall washers",
            "solar-style spotlight"
        )
        RenderStyleTemplates.ALL.forEach { template ->
            frasaPakem.forEach { frasa ->
                assertFalse(
                    "prompt ${template.id} mendikte $frasa",
                    template.promptRenderInggris.contains(frasa)
                )
            }
        }
    }

    @Test
    fun `jiwa visual tiap gaya bertahan`() {
        RenderStyleTemplates.ALL.forEach { template ->
            val prompt = template.promptRenderInggris.lowercase()
            val kunci = kunciGaya[template.id] ?: error("kunci hilang ${template.id}")
            kunci.forEach { kata ->
                assertTrue(
                    "prompt ${template.id} kehilangan $kata",
                    prompt.contains(kata)
                )
            }
            assertTrue(prompt.contains("no people"))
            assertTrue(prompt.contains("no text"))
            assertTrue(prompt.contains("no watermark"))
        }
    }
}
