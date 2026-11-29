package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.ModelSehat
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.HttpHasil
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ai.render.RenderRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Asesmen-3 kunci+health-check: registry model terpusat + cek hidup
 * + fallback sekunder saat 404 model-mati. RED dulu, kuota 0
 * (models.get gratis; tes pakai transport palsu).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModelSehatTest {

    @Test
    fun `registry image primer lite cadangan lama`() {
        assertEquals("gemini-3.1-flash-lite-image", ModelSehat.MODELS_IMAGE.first())
        assertTrue(ModelSehat.MODELS_IMAGE.size >= 2)
    }

    @Test
    fun `registry teks primer 3-8 tanpa sentuh`() {
        assertEquals("gemini-3.8-flash", ModelSehat.MODELS_TEXT.first())
    }

    @Test
    fun `cekModel 200 hidup selain itu mati`() = runTest {
        assertTrue(ModelSehat.cekModel({ HttpHasil(200, "{}") }, "m"))
        assertFalse(ModelSehat.cekModel({ HttpHasil(404, "x") }, "m"))
        assertFalse(ModelSehat.cekModel({ throw java.io.IOException("putus") }, "m"))
    }

    @Test
    fun `404 primer fallback sekunder sukses`() = runTest {
        var panggil = 0
        val backend = GeminiImageBackend(
            apiKey = "kunci-palsu",
            muatGambar = { ByteArray(4) },
            httpPost = {
                panggil++
                if (panggil == 1) HttpHasil(404, "not found")
                else HttpHasil(200, badanSuksesGambar())
            },
            codecGambar = CodecSukses()
        )
        val hasil = backend.render(
            RenderRequest(
                fotoLahan = android.net.Uri.parse("content://uji/lahan"),
                templateId = "minimalis"
            )
        )
        assertTrue(hasil is RenderResult.Sukses)
        assertEquals(2, panggil)
        assertEquals(
            ModelSehat.MODELS_IMAGE[1],
            backend.modelTerakhirDipakai
        )
    }

    @Test
    fun `cache harian hemat panggilan`() = runTest {
        ModelSehat.bersihkanCache()
        var panggil = 0
        val ambil: suspend (String) -> HttpHasil = {
            panggil++
            HttpHasil(200, "{}")
        }
        ModelSehat.cekSemua(ambil, sekarangMs = 1_000L)
        val pertama = panggil
        ModelSehat.cekSemua(ambil, sekarangMs = 2_000L)
        assertEquals(pertama, panggil)
        ModelSehat.cekSemua(ambil, sekarangMs = 1_000L + ModelSehat.UMUR_CACHE_MS)
        assertTrue(panggil > pertama)
        ModelSehat.bersihkanCache()
    }

    @Test
    fun `lapor model mati tulis pesan sebut nama`() {
        val vm = com.snsnursery.landscapein.ui.LandscapeViewModel(
            savedStateHandle = androidx.lifecycle.SavedStateHandle()
        )
        vm.laporkanModelMati(mapOf("gemini-X" to false, "gemini-Y" to true))
        assertTrue(vm.uiState.value.lastFeedbackMessage!!.contains("gemini-X"))
    }

    @Test
    fun `lapor semua hidup diam`() {
        val vm = com.snsnursery.landscapein.ui.LandscapeViewModel(
            savedStateHandle = androidx.lifecycle.SavedStateHandle()
        )
        vm.laporkanModelMati(mapOf("gemini-X" to true))
        assertEquals(null, vm.uiState.value.lastFeedbackMessage)
    }

    @Test
    fun `404 dua model gagal jujur sebut model`() = runTest {
        val backend = GeminiImageBackend(
            apiKey = "kunci-palsu",
            muatGambar = { ByteArray(4) },
            httpPost = { HttpHasil(404, "not found") },
            codecGambar = CodecSukses()
        )
        val hasil = backend.render(
            RenderRequest(
                fotoLahan = android.net.Uri.parse("content://uji/lahan"),
                templateId = "minimalis"
            )
        )
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("model", ignoreCase = true))
    }

    private class CodecSukses : com.snsnursery.landscapein.ai.render.CodecGambar() {
        override fun keJpegBase64(mentah: ByteArray): String = "B64"
        override fun dariBase64(data: String): android.graphics.Bitmap? =
            android.graphics.Bitmap.createBitmap(4, 3, android.graphics.Bitmap.Config.ARGB_8888)
    }

    private fun badanSuksesGambar(): String =
        """{"candidates":[{"content":{"role":"model","parts":[""" +
            """{"text":"ok"},""" +
            """{"inlineData":{"mimeType":"image/png","data":"GAMBAR"}}]}}]}"""
}
