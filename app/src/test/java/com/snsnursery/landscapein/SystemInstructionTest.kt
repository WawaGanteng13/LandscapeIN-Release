package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.EstimasiTanam
import com.snsnursery.landscapein.ai.IdentifikasiVision
import com.snsnursery.landscapein.ai.InstruksiSistem
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * SystemInstruction (§1 vault) + label interleaved (§5): konstanta
 * tunggal dipakai pass-1 render DAN pass-2 deteksi; gambar berlabel
 * [GAMBAR n - PERAN]; systemInstruction terpisah (bukan inline).
 * RED dulu, kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SystemInstructionTest {

    private fun backend(): GeminiImageBackend =
        GeminiImageBackend(apiKey = "kunci-palsu")

    @Test
    fun `konstanta memuat enam klausa vault verbatim`() {
        val teks = InstruksiSistem.SYSTEM_INSTRUCTION
        for (klausa in listOf(
            "[PERAN]",
            "[KOSAKATA EXACT-STRING]",
            "[ANTI-SLOP]",
            "[SPASIAL + HAPUS CORETAN]",
            "[PENCAHAYAAN DIKUNCI]",
            "[JSON DETEKSI]"
        )) {
            assertTrue("konstanta memuat $klausa", teks.contains(klausa))
        }
        assertTrue(teks.contains("HANYA nama persis"))
        assertTrue(teks.contains("hapus 100% tanpa residu"))
    }

    @Test
    fun `label gambar format kurung peran kapital`() {
        assertEquals("[GAMBAR 1 - LAHAN]", InstruksiSistem.labelGambar(1, "LAHAN"))
        assertEquals("[GAMBAR 2 - PETA ZONA]", InstruksiSistem.labelGambar(2, "PETA ZONA"))
    }

    @Test
    fun `badan render bawa systemInstruction terpisah`() {
        val template = RenderStyleTemplates.byId("minimalis")!!
        val badan = backend().rakitBadanJson(
            template,
            listOf("image/jpeg" to "B64_LAHAN"),
            "catatan"
        )
        assertTrue(badan.contains("systemInstruction"))
        assertTrue(badan.contains("[PERAN]"))
        // Terpisah: kunci top-level sejajar contents (parse JSON).
        val json = org.json.JSONObject(badan)
        assertTrue(json.has("systemInstruction"))
        assertTrue(json.has("contents"))
        assertTrue(json.getJSONObject("systemInstruction").toString().contains("[PERAN]"))
    }

    @Test
    fun `badan render urut label lahan lalu teks eksekusi`() {
        val template = RenderStyleTemplates.byId("minimalis")!!
        val badan = backend().rakitBadanJson(
            template,
            listOf("image/jpeg" to "B64_LAHAN", "image/jpeg" to "B64_REF"),
            "catatan"
        )
        val g1 = badan.indexOf("[GAMBAR 1 - LAHAN]")
        val img1 = badan.indexOf("B64_LAHAN")
        val g2 = badan.indexOf("[GAMBAR 2 - REFERENSI]")
        val img2 = badan.indexOf("B64_REF")
        val teks = badan.indexOf(template.promptRenderInggris.take(30))
        assertTrue(g1 >= 0 && img1 > g1)
        assertTrue(g2 > img1 && img2 > g2)
        assertTrue(teks > img2)
    }

    @Test
    fun `badan revisi bawa systemInstruction dan label`() {
        val badan = backend().rakitBadanRevisi(
            listOf("image/jpeg" to "B64_DASAR"),
            "tambah teduh"
        )
        assertTrue(badan.contains("systemInstruction"))
        assertTrue(badan.contains("[GAMBAR 1 - RENDER]"))
        assertTrue(badan.contains("B64_DASAR"))
    }

    @Test
    fun `badan deteksi bawa systemInstruction skema utuh`() {
        val badan = IdentifikasiVision.bangunBadan(
            "prompt",
            "B64_GAMBAR",
            "image/jpeg",
            IdentifikasiVision.SKEMA_SPESIES
        )
        assertTrue(badan.contains("systemInstruction"))
        assertTrue(badan.contains("[KOSAKATA EXACT-STRING]"))
        assertTrue(badan.contains("responseSchema"))
        assertTrue(badan.contains("temperature"))
    }

    @Test
    fun `badan tahap1 urut bersih coret eksekusi`() {
        val badan = EstimasiTanam.bangunBadanTahap1(
            promptTeks = EstimasiTanam.rakitPromptTahap1(
                listOf("MERAH" to "bedeng"), listOf("Pucuk Merah")
            ),
            bersihBase64 = "B64_BERSIH",
            coretBase64 = "B64_CORET"
        )
        val g1 = badan.indexOf("[GAMBAR 1 - LAHAN]")
        val bersih = badan.indexOf("B64_BERSIH")
        val g2 = badan.indexOf("[GAMBAR 2 - PETA ZONA]")
        val coret = badan.indexOf("B64_CORET")
        val teks = badan.indexOf("estimasi_tanam")
        assertTrue(g1 >= 0 && bersih > g1)
        assertTrue(g2 > bersih && coret > g2)
        assertTrue(teks > coret)
        assertTrue(badan.contains("systemInstruction"))
        assertTrue(badan.contains("responseSchema"))
    }
}
