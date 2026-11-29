package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.DeteksiVision
import com.snsnursery.landscapein.ai.IdentifikasiVision
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ai.render.SlotTanam
import com.snsnursery.landscapein.ui.ai.PreRenderChip
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Slot-temp F1: slot bernomor + jangkar kiri-ke-kanan untuk spesies
 * <=5 unit di catatan render; suhu 0.0 + schema JSON pada DETEKSI
 * (render artistik steril); fallback parse defensif dipertahankan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SlotTempTest {

    @Test
    fun `baris slot format bernomor jangkar`() {
        assertEquals(
            "Slots Pucuk Merah: 1=left, 2=center, 3=right",
            SlotTanam.barisSlot("Pucuk Merah", 3)
        )
    }

    @Test
    fun `baris slot null di luar 1-5 dan nama kosong`() {
        assertNull(SlotTanam.barisSlot("X", 0))
        assertNull(SlotTanam.barisSlot("X", 6))
        assertNull(SlotTanam.barisSlot("X", 170))
        assertNull(SlotTanam.barisSlot("  ", 3))
        assertEquals("Slots X: 1=center", SlotTanam.barisSlot("X", 1))
    }

    @Test
    fun `catatan memuat slot dan segmen lama utuh`() {
        val catatan = PreRenderQuantities.keCatatan(
            "halaman teduh",
            listOf(PreRenderChip("sns-sh-001", "Pucuk Merah", 3))
        )

        assertTrue(catatan.contains("halaman teduh"))
        assertTrue(catatan.contains("Pucuk Merah x3"))
        assertTrue(catatan.contains("Slots Pucuk Merah: 1=left, 2=center, 3=right"))
    }

    @Test
    fun `catatan tanpa slot bila jumlah di atas 5`() {
        val catatan = PreRenderQuantities.keCatatan(
            "",
            listOf(PreRenderChip("sns-gc-001", "Kacang Hias", 170))
        )

        assertTrue(catatan.contains("Kacang Hias x170"))
        assertFalse(catatan.contains("Slots"))
    }

    @Test
    fun `badan deteksi membawa suhu schema dan mime`() {
        val badan = IdentifikasiVision.bangunBadan(
            promptTeks = "uji",
            gambarBase64 = "QUJD",
            skema = IdentifikasiVision.SKEMA_SPESIES
        )

        assertTrue(badan.contains("temperature"))
        assertTrue(badan.contains("responseMimeType"))
        assertTrue(badan.contains("application/json"))
        assertTrue(badan.contains("responseSchema"))
        assertTrue(badan.contains("confidence"))
    }

    @Test
    fun `badan render steril tanpa temperature`() {
        val backend = GeminiImageBackend(apiKey = "kunci-palsu")
        val template = RenderStyleTemplates.byId("minimalis")!!
        val badan = backend.rakitBadanJson(template, emptyList(), "catatan")
        val badanIkut = backend.rakitBadanJsonIkutReferensi(emptyList(), "catatan")

        assertFalse(badan.contains("temperature"))
        assertFalse(badanIkut.contains("temperature"))
    }

    @Test
    fun `deteksi berpagar markdown tetap terparse`() {
        val json = "```json\n" +
            "{\"deteksi\": [{\"nama\": \"Pucuk Merah\", \"confidence\": 0.9, " +
            "\"bbox\": {\"x_min\": 1, \"y_min\": 2, \"x_max\": 3, \"y_max\": 4}}]}" +
            "\n```"

        val hasil = DeteksiVision.parseDeteksi(json)

        assertEquals(1, hasil.size)
        assertEquals("Pucuk Merah", hasil[0].nama)
    }
}
