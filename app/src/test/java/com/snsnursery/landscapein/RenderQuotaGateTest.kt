package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.auth.IzinRender
import com.snsnursery.landscapein.auth.QuotaPolicy
import com.snsnursery.landscapein.auth.RenderQuota
import com.snsnursery.landscapein.auth.RenderQuotaGate
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gerbang kuota harian: tolak tanpa jaringan bila habis, catat hanya
 * bila backend sukses. Backend dan pencatat palsu dalam-memori.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RenderQuotaGateTest {

    private val repository = SnsNurseryRepository()

    private class BackendHitung(
        val hasil: RenderResult = RenderResult.Sukses(
            bitmap = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888),
            templateId = "minimalis",
            label = "uji"
        )
    ) : AiRenderBackend {
        var dipanggil = 0
        override suspend fun render(request: RenderRequest): RenderResult {
            dipanggil++
            return hasil
        }
    }

    private fun permintaan() = RenderRequest(
        fotoLahan = Uri.parse("content://landscapein.mock/lahan/modern_front"),
        templateId = "minimalis"
    )

    private fun izin(boleh: Boolean) = IzinRender(
        diizinkan = boleh,
        pesanHabis = RenderQuota.pesanHabis("Wawa"),
        sisa = if (boleh) QuotaPolicy.STARTER.harian else 0
    )

    @Test
    fun `tolak tanpa panggil backend bila kuota habis`() = runTest {
        val backend = BackendHitung()
        var tercatat = 0
        val hasil = RenderQuotaGate.renderTervalidasiKuota(
            backend, permintaan(), repository, izin(false)
        ) { tercatat++ }
        assertTrue(hasil is RenderResult.Gagal)
        assertEquals(0, backend.dipanggil)
        assertEquals(0, tercatat)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("Wawa"))
    }

    @Test
    fun `catat hanya bila backend sukses`() = runTest {
        val ok = BackendHitung()
        var tercatatOk = 0
        val sukses = RenderQuotaGate.renderTervalidasiKuota(
            ok, permintaan(), repository, izin(true)
        ) { tercatatOk++ }
        assertTrue(sukses is RenderResult.Sukses)
        assertEquals(1, tercatatOk)

        val gagal = BackendHitung(RenderResult.Gagal("rusak"))
        var tercatatGagal = 0
        val hasil = RenderQuotaGate.renderTervalidasiKuota(
            gagal, permintaan(), repository, izin(true)
        ) { tercatatGagal++ }
        assertTrue(hasil is RenderResult.Gagal)
        assertEquals(0, tercatatGagal)
    }

    @Test
    fun `jalanDenganKuota melindungi revisi dengan aturan sama`() = runTest {
        var jalan = 0
        val tolak = RenderQuotaGate.jalanDenganKuota(izin(false), {}) { jalan++; RenderResult.Gagal("x") }
        assertTrue(tolak is RenderResult.Gagal)
        assertEquals(0, jalan)

        var tercatat = 0
        val lolos = RenderQuotaGate.jalanDenganKuota(izin(true), { tercatat++ }) {
            jalan++
            BackendHitung().hasil
        }
        assertTrue(lolos is RenderResult.Sukses)
        assertEquals(1, tercatat)
    }
}
