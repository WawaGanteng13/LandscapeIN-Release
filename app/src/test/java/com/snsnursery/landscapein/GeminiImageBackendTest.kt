package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import com.snsnursery.landscapein.ai.render.CodecGambar
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.HttpHasil
import com.snsnursery.landscapein.ai.render.MockAiRenderBackend
import com.snsnursery.landscapein.ai.render.PESAN_BATAS_LAJU
import com.snsnursery.landscapein.ai.render.PESAN_KUOTA_HABIS
import com.snsnursery.landscapein.ai.render.RenderBackendFactory
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Backend Gemini dev lokal (G1): pemetaan galat kuota, decode base64 menjadi
 * bitmap, isi request generateContent, dan seleksi factory. Seluruh test
 * memakai HTTP dan codec palsu — DILARANG menyentuh jaringan atau kunci asli.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GeminiImageBackendTest {

    private val fotoLahan = Uri.parse("content://landscapein.mock/lahan/modern_front")

    /** Codec palsu: hindari decode bitmap nyata, tetap uji alur base64. */
    private class CodecPalsu : CodecGambar() {
        var terakhirDidekode: String? = null
        override fun keJpegBase64(mentah: ByteArray): String? = "RkFLRV9KUEVH"
        override fun dariBase64(data: String): Bitmap? {
            terakhirDidekode = data
            if (data == "GAMBAR_VALID") {
                return Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
            }
            return null
        }
    }

    private fun permintaan(catatan: String = ""): RenderRequest = RenderRequest(
        fotoLahan = fotoLahan,
        fotoInspirasi = null,
        templateId = "tropis_bali",
        catatan = catatan
    )

    private fun backend(
        codec: CodecPalsu = CodecPalsu(),
        muat: (Uri) -> ByteArray? = { byteArrayOf(1, 2, 3) },
        http: suspend (String) -> HttpHasil
    ): Pair<GeminiImageBackend, CodecPalsu> {
        val b = GeminiImageBackend(
            apiKey = "kunci-palsu-untuk-test",
            muatGambar = muat,
            httpPost = http,
            codecGambar = codec
        )
        return b to codec
    }

    private fun badanSukses(data: String = "GAMBAR_VALID"): String =
        """{"candidates":[{"content":{"role":"model","parts":[""" +
            """{"text":"berikut hasilnya"},""" +
            """{"inlineData":{"mimeType":"image/png","data":"$data"}}]}}]}"""

    @Test
    fun `respons 429 tanpa tanda harian dipetakan ke batas laju`() = runTest {
        val (b, _) = backend { HttpHasil(429, """{"error":{"code":429,"message":"quota habis"}}""") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.KuotaHabis)
        assertEquals(PESAN_BATAS_LAJU, (hasil as RenderResult.KuotaHabis).pesan)
    }

    @Test
    fun `respons 429 bertanda PerDay dipetakan ke kuota habis`() = runTest {
        val (b, _) = backend {
            HttpHasil(429, """{"error":{"status":"RESOURCE_EXHAUSTED","quotaMetric":"GenerateRequestsPerDay"}}""")
        }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.KuotaHabis)
        assertEquals(PESAN_KUOTA_HABIS, (hasil as RenderResult.KuotaHabis).pesan)
    }

    @Test
    fun `401 berarti kunci tidak valid`() = runTest {
        val (b, _) = backend { HttpHasil(401, """{"error":{"status":"UNAUTHENTICATED"}}""") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("Kunci API tidak valid"))
    }

    @Test
    fun `tanpa gambar beralasan safety jujur`() = runTest {
        val (b, _) = backend {
            HttpHasil(200, """{"candidates":[{"finishReason":"SAFETY","content":{"parts":[{"text":"blocked"}]}}]}""")
        }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("SAFETY"))
    }

    @Test
    fun `tanpa gambar tanpa petunjuk pakai pesan generik`() = runTest {
        val (b, _) = backend { HttpHasil(200, """{"candidates":[]}""") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("Coba gaya lain"))
    }

    @Test
    fun `404 berarti model tidak ditemukan`() = runTest {
        val (b, _) = backend { HttpHasil(404, """{"error":{"status":"NOT_FOUND"}}""") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("Model AI tidak ditemukan"))
    }

    @Test
    fun `402 berarti tagihan belum aktif`() = runTest {
        val (b, _) = backend { HttpHasil(402, """{"error":{"status":"PAYMENT_REQUIRED"}}""") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("Tagihan AI belum aktif"))
    }

    @Test
    fun `500 dicoba ulang sekali lalu gagal ramah`() = runTest {
        var panggilan = 0
        val (b, _) = backend {
            panggilan++
            HttpHasil(500, """{"error":"rusak"}""")
        }
        val hasil = b.render(permintaan())
        assertEquals(2, panggilan)
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("coba lagi"))
    }

    @Test
    fun `404 fallback sekali ke model cadangan`() = runTest {
        // Asesmen-3 (kontrak diubah, disetujui opsi 1): 404 = model-mati
        // → 1x fallback sekunder; gagal-dua = Gagal jujur sebut model.
        var panggilan = 0
        val (b, _) = backend {
            panggilan++
            HttpHasil(404, """{"error":{"status":"NOT_FOUND"}}""")
        }
        val hasil = b.render(permintaan())
        assertEquals(2, panggilan)
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("Model AI tidak ditemukan"))
    }

    @Test
    fun `timeout menjadi pesan kehabisan waktu`() = runTest {
        val (b, _) = backend { throw java.net.SocketTimeoutException("timed out") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("kehabisan waktu"))
    }

    @Test
    fun `tanda kuota pada badan galat ikut dipetakan ke KuotaHabis`() = runTest {
        val (b, _) = backend { HttpHasil(403, """{"error":{"status":"RESOURCE_EXHAUSTED"}}""") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.KuotaHabis)
        assertEquals(PESAN_KUOTA_HABIS, (hasil as RenderResult.KuotaHabis).pesan)
    }

    @Test
    fun `galat lain menjadi Gagal berbahasa Indonesia tanpa JSON mentah`() = runTest {
        val (b, _) = backend { HttpHasil(500, """{"candidates":[],"error":"rusak"}""") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        val pesan = (hasil as RenderResult.Gagal).pesan
        assertTrue(pesan.isNotBlank())
        assertFalse("pesan membocorkan JSON: $pesan", pesan.contains("{"))
        assertFalse("pesan membocorkan JSON: $pesan", pesan.contains("candidates"))
        assertTrue(pesan.contains("coba lagi"))
    }

    @Test
    fun `gangguan koneksi menjadi Gagal yang bisa ditindaklanjuti`() = runTest {
        val (b, _) = backend { throw java.io.IOException("jaringan putus") }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("internet"))
    }

    @Test
    fun `gambar base64 pada respons di-decode menjadi bitmap sukses`() = runTest {
        val (b, codec) = backend { HttpHasil(200, badanSukses()) }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Sukses)
        val sukses = hasil as RenderResult.Sukses
        assertEquals("tropis_bali", sukses.templateId)
        assertEquals(4, sukses.bitmap.width)
        assertEquals(3, sukses.bitmap.height)
        assertTrue(sukses.label.contains("Tropis Bali"))
        assertEquals("GAMBAR_VALID", codec.terakhirDidekode)
    }

    @Test
    fun `request memuat modalities IMAGE, inlineData, prompt template, dan catatan`() = runTest {
        var tertangkap = ""
        val (b, _) = backend(
            http = {
                tertangkap = it
                HttpHasil(200, badanSukses())
            }
        )
        b.render(permintaan(catatan = "tambah area teduh"))
        assertTrue(tertangkap.contains("responseModalities"))
        assertTrue(tertangkap.contains("\"IMAGE\""))
        assertTrue(tertangkap.contains("inlineData"))
        assertTrue(tertangkap.contains("mimeType"))
        assertTrue(tertangkap.contains("Photorealistic"))
        assertTrue(tertangkap.contains("tambah area teduh"))
    }

    @Test
    fun `foto inspirasi opsional ikut dikirim bila terbaca`() = runTest {
        var tertangkap = ""
        val (b, _) = backend(
            http = {
                tertangkap = it
                HttpHasil(200, badanSukses())
            },
            muat = { byteArrayOf(9, 9, 9) }
        )
        val hasil = b.render(
            permintaan().copy(fotoInspirasi = Uri.parse("content://contoh/inspirasi.jpg"))
        )
        assertTrue(hasil is RenderResult.Sukses)
        val jumlahInline = "\"inlineData\"".toRegex().findAll(tertangkap).count()
        assertEquals(2, jumlahInline)
    }

    @Test
    fun `respons tanpa gambar menjadi Gagal`() = runTest {
        val tanpaGambar = """{"candidates":[{"content":{"role":"model","parts":[{"text":"maaf"}]}}]}"""
        val (b, _) = backend { HttpHasil(200, tanpaGambar) }
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
    }

    @Test
    fun `template tak dikenal gagal tanpa memanggil jaringan`() = runTest {
        var dipanggil = 0
        val (b, _) = backend { dipanggil++; HttpHasil(200, badanSukses()) }
        val hasil = b.render(permintaan().copy(templateId = "gaya_asing"))
        assertTrue(hasil is RenderResult.Gagal)
        assertEquals(0, dipanggil)
    }

    @Test
    fun `foto tak terbaca gagal tanpa memanggil jaringan`() = runTest {
        var dipanggil = 0
        val (b, _) = backend(
            http = { dipanggil++; HttpHasil(200, badanSukses()) },
            muat = { null }
        )
        val hasil = b.render(permintaan())
        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("Foto lahan"))
        assertEquals(0, dipanggil)
    }

    @Test
    fun `factory tanpa kunci memakai mock, dengan kunci memakai Gemini`() {
        val tanpaKunci = RenderBackendFactory.pilihBackend("")
        assertTrue(tanpaKunci is MockAiRenderBackend)
        assertTrue(RenderBackendFactory.memakaiMock(tanpaKunci))

        val denganKunci = RenderBackendFactory.pilihBackend("kunci-palsu-untuk-test")
        assertTrue(denganKunci is GeminiImageBackend)
        assertFalse(RenderBackendFactory.memakaiMock(denganKunci))
    }
}
