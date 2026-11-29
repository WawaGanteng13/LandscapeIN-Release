package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.RenderCatalogGate
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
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
 * R3: kunci stok katalog saat visualisasi (anti-halusinasi gambar).
 * Murni lokal: tanpa jaringan dan tanpa kunci API.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RenderCatalogGateTest {

    private val repository = SnsNurseryRepository()
    private val fotoLahan = Uri.parse("content://landscapein.mock/lahan/modern_front")

    /** Backend lokal pencatat: membuktikan gate memblokir sebelum jaringan. */
    private class BackendLokal(
        val suksesDengan: Bitmap = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
    ) : AiRenderBackend {
        var dipanggil = 0
        var terakhir: RenderRequest? = null
        override suspend fun render(request: RenderRequest): RenderResult {
            dipanggil++
            terakhir = request
            return RenderResult.Sukses(
                bitmap = suksesDengan,
                templateId = request.templateId,
                label = "Pratinjau lokal"
            )
        }
    }

    private fun permintaan(
        templateId: String = "minimalis",
        jumlah: Map<String, Int> = mapOf("sns-gc-001" to 50)
    ): RenderRequest = RenderRequest(
        fotoLahan = fotoLahan,
        fotoInspirasi = null,
        templateId = templateId,
        catatan = "uji R3",
        jumlahTanaman = jumlah
    )

    // ---- 1. Spesies asing di jumlah R1: Gagal berpesan + tawaran sourcing ----

    @Test
    fun `spesies asing pada jumlah R1 menghasilkan Gagal berpesan dan tawaran sourcing`() = runTest {
        val asing = "tanaman-asing-xyz"
        val hasil = RenderCatalogGate.validasi(
            permintaan(jumlah = mapOf("sns-gc-001" to 10, asing to 3)),
            repository
        )
        assertNotNull("spesies asing harus diblokir", hasil)
        val pesan = hasil!!.pesan
        assertTrue("pesan harus menyebut id asing: $pesan", pesan.contains(asing))
        assertTrue(
            "pesan harus mengarahkan ke Sourcing Request: $pesan",
            pesan.contains("Sourcing Request")
        )
        assertTrue("pesan harus berbahasa Indonesia: $pesan", pesan.contains("katalog"))
        assertFalse("string UI tanpa em-dash: $pesan", pesan.contains("\u2014"))
    }

    @Test
    fun `gate memblokir sebelum backend dipanggil sehingga tanpa jaringan`() = runTest {
        val backend = BackendLokal()
        val hasil = RenderCatalogGate.renderTervalidasi(
            backend,
            permintaan(jumlah = mapOf("sns-gc-001" to 5, "spesies-siluman-1" to 1)),
            repository
        )
        assertTrue(hasil is RenderResult.Gagal)
        assertEquals(0, backend.dipanggil)
        val pesan = (hasil as RenderResult.Gagal).pesan
        assertTrue(pesan.contains("Sourcing Request"))
        assertTrue(pesan.contains("spesies-siluman-1"))
        assertFalse(pesan.contains("\u2014"))
    }

    // ---- 2. Spesies katalog lolos, backend sukses tidak berubah ----

    @Test
    fun `spesies katalog lolos dan backend sukses tidak berubah`() = runTest {
        val jumlah = mapOf("sns-gc-001" to 50, "sns-tr-001" to 1)
        val request = permintaan(templateId = "minimalis", jumlah = jumlah)
        assertNull(RenderCatalogGate.validasi(request, repository))

        val backend = BackendLokal()
        val hasil = RenderCatalogGate.renderTervalidasi(backend, request, repository)
        assertTrue(hasil is RenderResult.Sukses)
        assertEquals(1, backend.dipanggil)
        assertEquals(request, backend.terakhir)
        val sukses = hasil as RenderResult.Sukses
        assertEquals("minimalis", sukses.templateId)
        assertEquals(4, sukses.bitmap.width)
        assertEquals(3, sukses.bitmap.height)
    }

    @Test
    fun `semua palet template bawaan lolos validasi katalog`() {
        com.snsnursery.landscapein.ai.render.RenderStyleTemplates.ALL.forEach { template ->
            val hasil = RenderCatalogGate.validasi(
                RenderRequest(
                    fotoLahan = fotoLahan,
                    templateId = template.id,
                    jumlahTanaman = emptyMap()
                ),
                repository
            )
            assertNull("palet ${template.id} harus lolos katalog", hasil)
            assertTrue(
                "id asing harus kosong untuk ${template.id}",
                RenderCatalogGate.cariIdAsing(template.id, emptyMap(), repository).isEmpty()
            )
        }
    }

    // ---- 3. Ringkasan stok untuk dialog R1 ----

    @Test
    fun `ringkasan stok mencantumkan ketersediaan per spesies tanpa em-dash`() {
        val jumlah = mapOf("sns-gc-001" to 50, "sns-tr-001" to 1)
        val daftar = RenderCatalogGate.ringkasanStok(jumlah, repository)
        assertEquals(2, daftar.size)
        val arachis = daftar.first { it.plantId == "sns-gc-001" }
        assertTrue(arachis.dikenal)
        assertTrue(arachis.tersedia)
        assertFalse(arachis.perluSourcing)
        assertEquals(50, arachis.diminta)

        val ringkas = RenderCatalogGate.formatRingkasan(daftar)
        assertTrue(ringkas.contains("2 dari 2"))
        assertFalse(ringkas.contains("\u2014"))
        daftar.forEach { status ->
            val baris = RenderCatalogGate.formatStatus(status)
            assertTrue(baris.contains("${status.diminta}"))
            assertTrue(baris.contains("${status.stok}"))
            assertFalse(baris.contains("\u2014"))
        }
    }

    @Test
    fun `id tak dikenal pada ringkasan ditandai perlu sourcing bukan tersedia diam-diam`() {
        val daftar = RenderCatalogGate.ringkasanStok(
            mapOf("sns-gc-001" to 5, "hantu-hijau-9" to 2),
            repository
        )
        val asing = daftar.first { it.plantId == "hantu-hijau-9" }
        assertFalse(asing.dikenal)
        assertFalse(asing.tersedia)
        assertTrue(asing.perluSourcing)
        val baris = RenderCatalogGate.formatStatus(asing)
        assertTrue(baris.contains("Sourcing Request"))
        assertFalse(baris.contains("\u2014"))
    }

    @Test
    fun `gaya tak dikenal tetap Gagal berbahasa Indonesia`() {
        val hasil = RenderCatalogGate.validasi(
            permintaan(templateId = "gaya_asing"),
            repository
        )
        assertNotNull(hasil)
        assertTrue(hasil!!.pesan.isNotBlank())
        assertFalse(hasil.pesan.contains("\u2014"))
    }
}
