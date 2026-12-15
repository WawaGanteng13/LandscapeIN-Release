package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.GantiRequest
import com.snsnursery.landscapein.ai.render.RenderCatalogGate
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.auth.IzinRender
import com.snsnursery.landscapein.auth.RenderQuota
import com.snsnursery.landscapein.auth.RenderQuotaGate
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane 4 RED — Semua revisi dan tap-edit wajib lewat [RenderCatalogGate]:
 * spesies asing diblokir sebelum backend (tanpa jaringan, tanpa kuota),
 * spesies katalog lolos tanpa mengubah perilaku sukses.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RenderGateRevisiTest {

    private val repository = SnsNurseryRepository()

    private class BackendRevisi(
        val suksesDengan: Bitmap = Bitmap.createBitmap(8, 6, Bitmap.Config.ARGB_8888)
    ) : AiRenderBackend {
        var lanjutanDipanggil = 0
        var gantiDipanggil = 0
        override suspend fun render(request: com.snsnursery.landscapein.ai.render.RenderRequest): RenderResult =
            RenderResult.Sukses(suksesDengan, request.templateId, "uji")
        override suspend fun renderLanjutan(
            gambarDasar: Bitmap,
            fotoReferensi: Uri?,
            instruksi: String
        ): RenderResult {
            lanjutanDipanggil++
            return RenderResult.Sukses(suksesDengan, "revisi", "Revisi uji")
        }
        override suspend fun renderGanti(request: GantiRequest): RenderResult {
            gantiDipanggil++
            return RenderResult.Sukses(suksesDengan, "ganti", "Ganti uji")
        }
    }

    private fun dasar(): Bitmap = Bitmap.createBitmap(8, 6, Bitmap.Config.ARGB_8888)

    private fun gantiRequest(): GantiRequest = GantiRequest(
        gambarDasar = dasar(),
        mask = dasar(),
        referensiB = dasar(),
        namaA = "Kacang Hias",
        namaB = "Pucuk Merah"
    )

    private fun izin(boleh: Boolean) = IzinRender(
        diizinkan = boleh,
        pesanHabis = RenderQuota.pesanHabis("Wawa"),
        sisa = if (boleh) 1 else 0
    )

    @Test
    fun `revisi teks dengan spesies asing diblokir tanpa panggil backend`() = runTest {
        val backend = BackendRevisi()
        val hasil = RenderCatalogGate.renderLanjutanTervalidasi(
            backend = backend,
            gambarDasar = dasar(),
            fotoReferensi = null,
            instruksi = "tambah rimbun",
            idsTerkait = listOf("sns-gc-001", "spesies-siluman-9"),
            repository = repository
        )
        assertTrue(hasil is RenderResult.Gagal)
        assertEquals(0, backend.lanjutanDipanggil)
        val pesan = (hasil as RenderResult.Gagal).pesan
        assertTrue("pesan menyebut id asing: $pesan", pesan.contains("spesies-siluman-9"))
        assertTrue(pesan.contains("Sourcing Request"))
        assertFalse(pesan.contains("—"))
    }

    @Test
    fun `revisi teks dengan spesies katalog lolos dan backend dipanggil sekali`() = runTest {
        val backend = BackendRevisi()
        val hasil = RenderCatalogGate.renderLanjutanTervalidasi(
            backend = backend,
            gambarDasar = dasar(),
            fotoReferensi = null,
            instruksi = "buat lebih rimbun",
            idsTerkait = listOf("sns-gc-001", "sns-sh-001"),
            repository = repository
        )
        assertTrue(hasil is RenderResult.Sukses)
        assertEquals(1, backend.lanjutanDipanggil)
    }

    @Test
    fun `revisi tanpa id terkait lolos seperti perilaku lama`() = runTest {
        assertNull(RenderCatalogGate.validasiIds(emptyList(), repository))
        val backend = BackendRevisi()
        val hasil = RenderCatalogGate.renderLanjutanTervalidasi(
            backend, dasar(), null, "rapikan", emptyList(), repository
        )
        assertTrue(hasil is RenderResult.Sukses)
        assertEquals(1, backend.lanjutanDipanggil)
    }

    @Test
    fun `tap-edit ganti ke spesies asing diblokir tanpa panggil backend`() = runTest {
        val backend = BackendRevisi()
        val hasil = RenderCatalogGate.renderGantiTervalidasi(
            backend = backend,
            request = gantiRequest(),
            idsTerkait = listOf("sns-sh-001", "tanaman-hantu-7"),
            repository = repository
        )
        assertTrue(hasil is RenderResult.Gagal)
        assertEquals(0, backend.gantiDipanggil)
        assertTrue((hasil as RenderResult.Gagal).pesan.contains("tanaman-hantu-7"))
    }

    @Test
    fun `tap-edit ganti katalog lolos dan komposit pemanggil tidak berubah`() = runTest {
        val backend = BackendRevisi()
        val hasil = RenderCatalogGate.renderGantiTervalidasi(
            backend = backend,
            request = gantiRequest(),
            idsTerkait = listOf("sns-sh-001", "sns-gc-001"),
            repository = repository
        )
        assertTrue(hasil is RenderResult.Sukses)
        assertEquals(1, backend.gantiDipanggil)
        assertEquals(8, (hasil as RenderResult.Sukses).bitmap.width)
    }

    @Test
    fun `kuota habis menahan revisi dan ganti sebelum gate katalog`() = runTest {
        val backend = BackendRevisi()
        var tercatat = 0
        val revisi = RenderQuotaGate.renderLanjutanTervalidasiKuota(
            backend, dasar(), null, "rapikan", listOf("spesies-siluman-9"),
            repository, izin(false)
        ) { tercatat++ }
        assertTrue(revisi is RenderResult.Gagal)
        val ganti = RenderQuotaGate.renderGantiTervalidasiKuota(
            backend, gantiRequest(), listOf("sns-gc-001"), repository, izin(false)
        ) { tercatat++ }
        assertTrue(ganti is RenderResult.Gagal)
        assertEquals(0, backend.lanjutanDipanggil)
        assertEquals(0, backend.gantiDipanggil)
        assertEquals(0, tercatat)
    }

    @Test
    fun `kuota ada tapi spesies asing tetap diblokir gate dan tanpa catat`() = runTest {
        val backend = BackendRevisi()
        var tercatat = 0
        val hasil = RenderQuotaGate.renderLanjutanTervalidasiKuota(
            backend, dasar(), null, "tambah", listOf("spesies-siluman-9"),
            repository, izin(true)
        ) { tercatat++ }
        assertTrue(hasil is RenderResult.Gagal)
        assertEquals(0, backend.lanjutanDipanggil)
        assertEquals(0, tercatat)
        assertNotNull(RenderCatalogGate.validasiIds(listOf("spesies-siluman-9"), repository))
    }
}
