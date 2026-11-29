package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.render.CodecGambar
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.HttpHasil
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ui.LandscapeViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * R2 revisi follow-up: 2 turn berurutan memakai HTTP dan codec palsu.
 * Tanpa jaringan dan tanpa kunci asli (kunci palsu khusus test).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RenderLanjutanTest {

    private val fotoLahan = Uri.parse("content://landscapein.mock/lahan/modern_front")
    private val fotoReferensi = Uri.parse("content://contoh/referensi.jpg")

    /** Codec palsu: bedakan encode bitmap dasar vs encode bita referensi. */
    private class CodecPalsu : CodecGambar() {
        val bitmapDiterima = mutableListOf<Bitmap>()
        override fun keJpegBase64(mentah: ByteArray): String = "B64_REFERENSI"
        override fun bitmapKeJpegBase64(bitmap: Bitmap): String? {
            bitmapDiterima += bitmap
            return "B64_DASAR"
        }
        override fun dariBase64(data: String): Bitmap? = when (data) {
            "GAMBAR_VALID", "GAMBAR_REVISI" ->
                Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
            else -> null
        }
    }

    private fun badanSukses(data: String): String =
        """{"candidates":[{"content":{"role":"model","parts":[""" +
            """{"text":"berikut hasilnya"},""" +
            """{"inlineData":{"mimeType":"image/png","data":"$data"}}]}}]}"""

    private fun backendDuaTurn(
        codec: CodecPalsu,
        tertangkap: MutableList<String>
    ): GeminiImageBackend {
        var panggilan = 0
        return GeminiImageBackend(
            apiKey = "kunci-palsu-untuk-test",
            muatGambar = { byteArrayOf(1, 2, 3) },
            httpPost = { badan ->
                tertangkap += badan
                panggilan++
                if (panggilan == 1) HttpHasil(200, badanSukses("GAMBAR_VALID"))
                else HttpHasil(200, badanSukses("GAMBAR_REVISI"))
            },
            codecGambar = codec
        )
    }

    @Test
    fun `dua turn berurutan hasil turn-1 jadi lampiran turn-2`() = runTest {
        val codec = CodecPalsu()
        val tertangkap = mutableListOf<String>()
        val backend = backendDuaTurn(codec, tertangkap)

        val hasil1 = backend.render(
            RenderRequest(fotoLahan = fotoLahan, templateId = "minimalis")
        )
        assertTrue(hasil1 is RenderResult.Sukses)
        val bitmap1 = (hasil1 as RenderResult.Sukses).bitmap

        val hasil2 = backend.renderLanjutan(
            gambarDasar = bitmap1,
            fotoReferensi = fotoReferensi,
            instruksi = "tambah teduh di sisi kanan"
        )
        assertTrue(hasil2 is RenderResult.Sukses)
        assertSame(bitmap1, codec.bitmapDiterima.first())

        assertEquals(2, tertangkap.size)
        val badanRevisi = tertangkap[1]
        assertTrue(badanRevisi.contains("B64_DASAR"))
        assertTrue(badanRevisi.contains("B64_REFERENSI"))
        assertTrue(badanRevisi.contains("tambah teduh di sisi kanan"))
        assertTrue(badanRevisi.contains("Keep every background detail exactly"))
        assertTrue(badanRevisi.contains("responseModalities"))
        val jumlahInline = "\"inlineData\"".toRegex().findAll(badanRevisi).count()
        assertEquals(2, jumlahInline)
    }

    @Test
    fun `revisi tanpa referensi hanya kirim gambar dasar`() = runTest {
        val codec = CodecPalsu()
        val tertangkap = mutableListOf<String>()
        val backend = backendDuaTurn(codec, tertangkap)

        val hasil1 = backend.render(
            RenderRequest(fotoLahan = fotoLahan, templateId = "minimalis")
        )
        val bitmap1 = (hasil1 as RenderResult.Sukses).bitmap

        val hasil2 = backend.renderLanjutan(
            gambarDasar = bitmap1,
            fotoReferensi = null,
            instruksi = "buat lebih rimbun"
        )
        assertTrue(hasil2 is RenderResult.Sukses)
        val badanRevisi = tertangkap.last()
        val jumlahInline = "\"inlineData\"".toRegex().findAll(badanRevisi).count()
        assertEquals(1, jumlahInline)
        assertTrue(badanRevisi.contains("B64_DASAR"))
        assertTrue(badanRevisi.contains("buat lebih rimbun"))
    }

    @Test
    fun `instruksi kosong ditolak tanpa memanggil jaringan`() = runTest {
        var dipanggil = 0
        val backend = GeminiImageBackend(
            apiKey = "kunci-palsu-untuk-test",
            muatGambar = { byteArrayOf(1, 2, 3) },
            httpPost = { dipanggil++; HttpHasil(200, badanSukses("GAMBAR_REVISI")) },
            codecGambar = CodecPalsu()
        )
        val hasil = backend.renderLanjutan(
            gambarDasar = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888),
            fotoReferensi = null,
            instruksi = "   "
        )
        assertTrue(hasil is RenderResult.Gagal)
        assertEquals(0, dipanggil)
    }

    @Test
    fun `viewmodel hanya simpan 3 turn terbaru`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        repeat(4) { i ->
            vm.catatHasilRender(
                Uri.parse("content://foto/lahan-$i"),
                "minimalis",
                Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            )
        }
        val riwayat = vm.uiState.value.riwayatRender
        assertEquals(3, riwayat.size)
        assertEquals("content://foto/lahan-1", riwayat[0].fotoLahan)
        assertEquals("content://foto/lahan-3", riwayat[2].fotoLahan)
        assertEquals("minimalis", riwayat[2].templateId)
        assertEquals(riwayat.last(), vm.ambilRenderTerakhir())
    }
}
