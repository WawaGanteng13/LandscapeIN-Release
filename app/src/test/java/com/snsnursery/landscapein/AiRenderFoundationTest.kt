package com.snsnursery.landscapein

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.MockAiRenderBackend
import com.snsnursery.landscapein.ai.render.PESAN_KUOTA_HABIS
import com.snsnursery.landscapein.ai.render.PESAN_KUOTA_MOCK_HABIS
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ai.render.RenderTemplateSeed
import com.snsnursery.landscapein.ai.render.keUiState
import com.snsnursery.landscapein.ai.render.RenderUiState
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fondasi render AI G1a (tanpa Firebase): paket 8 template gaya, kontrak
 * [AiRenderBackend], parsing seed JSON + hasil sealed, dan skenario kuota.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiRenderFoundationTest {

    private val repository = SnsNurseryRepository()

    private fun backendTanpaJeda(sisaKuota: Int = 10): MockAiRenderBackend =
        MockAiRenderBackend(
            sisaKuotaAwal = sisaKuota,
            rentangLatensiMs = 0L..0L,
            penundaLatensi = {}
        )

    private fun permintaanContoh(templateId: String = "minimalis"): RenderRequest =
        RenderRequest(
            fotoLahan = Uri.parse("content://landscapein.mock/lahan/modern_front"),
            fotoInspirasi = null,
            templateId = templateId,
            catatan = ""
        )

    // ---- 1. Validasi 8 template gaya ----

    @Test
    fun `delapan template gaya terdaftar dengan id unik`() {
        val semua = RenderStyleTemplates.ALL
        assertEquals(8, semua.size)
        assertEquals(8, semua.map { it.id }.toSet().size)
        assertEquals(
            setOf(
                "minimalis", "zen_jepang", "tropis_bali", "jungle",
                "mediterania", "modern_villa", "kering_xeric", "kampung_asri"
            ),
            semua.map { it.id }.toSet()
        )
    }

    @Test
    fun `setiap template punya nama dan prompt render Inggris yang valid`() {
        RenderStyleTemplates.ALL.forEach { template ->
            assertTrue("nama kosong: ${template.id}", template.namaIndonesia.isNotBlank())
            assertTrue("prompt kosong: ${template.id}", template.promptRenderInggris.isNotBlank())
            val prompt = template.promptRenderInggris.lowercase()
            assertTrue(
                "prompt ${template.id} harus fotorealistik",
                prompt.contains("photorealistic")
            )
            assertTrue(
                "prompt ${template.id} harus menjaga geometri lahan",
                prompt.contains("preserve")
            )
        }
    }

    @Test
    fun `palet setiap template hanya berisi id spesies katalog yang ada`() {
        RenderStyleTemplates.ALL.forEach { template ->
            assertTrue("palet kosong: ${template.id}", template.paletTanamanIds.isNotEmpty())
            template.paletTanamanIds.forEach { idSpesies ->
                assertNotNull(
                    "id $idSpesies pada ${template.id} tidak ada di katalog",
                    repository.getPlantById(idSpesies)
                )
            }
        }
    }

    @Test
    fun `kisaran biaya setiap template positif dan min kurang dari maks`() {
        RenderStyleTemplates.ALL.forEach { template ->
            assertTrue("biaya min <= 0: ${template.id}", template.biayaMinPerM2Idr > 0)
            assertTrue(
                "biaya min >= maks: ${template.id}",
                template.biayaMinPerM2Idr < template.biayaMaksPerM2Idr
            )
            assertTrue(
                "format kisaran kosong: ${template.id}",
                template.formatKisaranBiaya().isNotBlank()
            )
        }
    }

    // ---- 2. Kontrak interface ----

    @Test
    fun `mock mengimplementasikan kontrak AiRenderBackend`() {
        val backend: AiRenderBackend = backendTanpaJeda()
        assertTrue(backend is MockAiRenderBackend)
    }

    @Test
    fun `render template valid menghasilkan Sukses dengan bitmap placeholder berlabel`() = runTest {
        val backend = backendTanpaJeda()
        val hasil = backend.render(permintaanContoh("tropis_bali"))

        assertTrue(hasil is RenderResult.Sukses)
        val sukses = hasil as RenderResult.Sukses
        assertEquals("tropis_bali", sukses.templateId)
        assertTrue(sukses.label.contains("Tropis Bali"))
        assertEquals(640, sukses.bitmap.width)
        assertEquals(480, sukses.bitmap.height)
        assertNotNull(sukses.bitmap)
    }

    @Test
    fun `render template tak dikenal menghasilkan Gagal berpesan`() = runTest {
        val backend = backendTanpaJeda()
        val hasil = backend.render(permintaanContoh("gaya_asing"))

        assertTrue(hasil is RenderResult.Gagal)
        assertTrue((hasil as RenderResult.Gagal).pesan.isNotBlank())
    }

    @Test
    fun `RenderRequest menyimpan semua field termasuk default opsional`() {
        val foto = Uri.parse("content://contoh/lahan.jpg")
        val inspirasi = Uri.parse("content://contoh/inspirasi.jpg")

        val penuh = RenderRequest(
            fotoLahan = foto,
            fotoInspirasi = inspirasi,
            templateId = "jungle",
            catatan = "banyak teduh"
        )
        assertEquals(foto, penuh.fotoLahan)
        assertEquals(inspirasi, penuh.fotoInspirasi)
        assertEquals("jungle", penuh.templateId)
        assertEquals("banyak teduh", penuh.catatan)

        val minimal = permintaanContoh()
        assertNull(minimal.fotoInspirasi)
        assertEquals("", minimal.catatan)
    }

    // ---- 3. Parsing hasil ----

    @Test
    fun `seed JSON di assets terparse menjadi 8 template yang cocok dengan object Kotlin`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dariSeed = RenderTemplateSeed.muat(context)

        assertEquals(8, dariSeed.size)
        assertEquals(
            RenderStyleTemplates.ALL.map { it.id }.toSet(),
            dariSeed.map { it.id }.toSet()
        )
        dariSeed.forEach { template ->
            val padanan = RenderStyleTemplates.byId(template.id)
            assertNotNull(padanan)
            assertEquals(padanan!!.namaIndonesia, template.namaIndonesia)
            assertEquals(padanan.promptRenderInggris, template.promptRenderInggris)
            assertEquals(padanan.paletTanamanIds, template.paletTanamanIds)
        }
    }

    @Test
    fun `setiap varian RenderResult terpetakan ke status UI yang tepat`() = runTest {
        val backend = backendTanpaJeda()
        val sukses = backend.render(permintaanContoh("zen_jepang")).keUiState()
        assertTrue(sukses is RenderUiState.Sukses)
        assertEquals("Zen Jepang", (sukses as RenderUiState.Sukses).namaTemplate)

        val gagal = RenderResult.Gagal("jaringan putus").keUiState()
        assertTrue(gagal is RenderUiState.Gagal)
        assertEquals("jaringan putus", (gagal as RenderUiState.Gagal).pesan)

        val kuota = RenderResult.KuotaHabis(PESAN_KUOTA_HABIS).keUiState()
        assertTrue(kuota is RenderUiState.KuotaHabis)
        assertEquals(PESAN_KUOTA_HABIS, (kuota as RenderUiState.KuotaHabis).pesan)
    }

    // ---- 4. Skenario kuota ----

    @Test
    fun `kuota habis setelah jatah terpakai lalu pulih setelah isi ulang`() = runTest {
        val backend = backendTanpaJeda(sisaKuota = 1)

        val pertama = backend.render(permintaanContoh())
        assertTrue(pertama is RenderResult.Sukses)

        val kedua = backend.render(permintaanContoh())
        assertTrue(kedua is RenderResult.KuotaHabis)
        assertEquals(PESAN_KUOTA_MOCK_HABIS, (kedua as RenderResult.KuotaHabis).pesan)
        assertEquals(
            RenderUiState.KuotaHabis(PESAN_KUOTA_MOCK_HABIS),
            kedua.keUiState()
        )

        backend.isiUlangKuota(2)
        assertTrue(backend.render(permintaanContoh()) is RenderResult.Sukses)
    }

    @Test
    fun `latensi tiruan berada dalam rentang yang dikonfigurasi`() = runTest {
        val tercatat = mutableListOf<Long>()
        val backend = MockAiRenderBackend(
            sisaKuotaAwal = 2,
            rentangLatensiMs = 2_500L..2_500L,
            penundaLatensi = { tercatat.add(it) }
        )

        backend.render(permintaanContoh())
        assertEquals(listOf(2_500L), tercatat)
    }
}
