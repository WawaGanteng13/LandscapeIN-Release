package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.IdentifikasiVision
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Migrasi Lite: model render gambar 2.5-flash-image (deprecated,
 * shutdown 15 Mar 2027) -> 3.1-flash-lite-image. Model teks
 * identifikasi JANGAN berubah. RED dulu.
 */
class MigrasiLiteTest {

    @Test
    fun `model gambar adalah lite 3-1`() {
        assertEquals(
            "gemini-3.1-flash-lite-image",
            GeminiImageBackend.MODEL_GEMINI_IMAGE
        )
    }

    @Test
    fun `model teks identifikasi tak tersentuh`() {
        assertEquals("gemini-3.8-flash", IdentifikasiVision.MODEL_IDENTIFIKASI)
    }
}
