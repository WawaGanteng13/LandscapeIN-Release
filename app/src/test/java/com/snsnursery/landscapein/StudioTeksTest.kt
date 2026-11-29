package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.components.TAHAP_STUDIO
import com.snsnursery.landscapein.ui.components.tahapDariLangkah
import com.snsnursery.landscapein.ui.theme.StudioTeks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rombak studio: bahasa antarmuka Indonesia, tanpa strip panjang,
 * alur tiga tahap memetakan langkah lama dengan benar.
 * Murni lokal: tanpa jaringan dan tanpa kunci.
 */
class StudioTeksTest {

    @Test
    fun `rapikan mengganti strip panjang dengan koma`() {
        assertEquals("Foto, Rancang, Wujudkan", StudioTeks.rapikan("Foto—Rancang—Wujudkan"))
        assertEquals("Foto, Rancang", StudioTeks.rapikan("Foto–Rancang"))
        assertEquals("Taman asri", StudioTeks.rapikan("Taman asri"))
    }

    @Test
    fun `bersih menerima kalimat Indonesia`() {
        assertTrue(StudioTeks.bersih("Foto lahan terpasang"))
        assertTrue(StudioTeks.bersih("Tandai area tanam langsung di foto"))
        assertTrue(StudioTeks.bersih("Ketuk gaya untuk render"))
    }

    @Test
    fun `bersih menolak strip panjang dan kata Inggris`() {
        assertFalse(StudioTeks.bersih("Foto—langsung render"))
        assertFalse(StudioTeks.bersih("Upload foto dulu"))
        assertFalse(StudioTeks.bersih("Coba lagi, loading sebentar"))
    }

    @Test
    fun `tiga tahap memakai label Indonesia singkat`() {
        assertEquals(listOf("Foto", "Rancang", "Wujudkan"), TAHAP_STUDIO.map { it.label })
        TAHAP_STUDIO.forEach { assertTrue(StudioTeks.bersih(it.label)) }
    }

    @Test
    fun `langkah lama terpetakan ke tahap yang benar`() {
        assertEquals(1, tahapDariLangkah(1))
        assertEquals(1, tahapDariLangkah(2))
        assertEquals(2, tahapDariLangkah(3))
        assertEquals(2, tahapDariLangkah(6))
        assertEquals(2, tahapDariLangkah(7))
        assertEquals(3, tahapDariLangkah(8))
        assertEquals(3, tahapDariLangkah(10))
        assertEquals(3, tahapDariLangkah(99))
    }

    @Test
    fun `ketuk tahap membuka langkah kerja yang benar`() {
        assertEquals(2, TAHAP_STUDIO[0].langkahLama)
        assertEquals(6, TAHAP_STUDIO[1].langkahLama)
        assertEquals(8, TAHAP_STUDIO[2].langkahLama)
    }
}
