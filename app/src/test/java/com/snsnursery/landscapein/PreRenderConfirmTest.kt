package com.snsnursery.landscapein

import android.net.Uri
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * R1, chat-first pra-render: satu proyek contoh, ubah chip, request render
 * berisi jumlah final. Murni lokal: tanpa jaringan dan tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PreRenderConfirmTest {

    /** Backend pencatat: merekam request tanpa jaringan dan tanpa bitmap. */
    private class BackendPencatat : AiRenderBackend {
        var terakhir: RenderRequest? = null
        override suspend fun render(request: RenderRequest): RenderResult {
            terakhir = request
            return RenderResult.Gagal("pencatat saja")
        }
    }

    @Test
    fun `satu proyek contoh ubah chip lalu request render berisi jumlah final`() = runTest {
        val repository = SnsNurseryRepository()
        val templateId = "minimalis"
        val luasLahan = 8.5f
        val deskripsi = "Halaman depan cerah untuk keluarga"
        val fotoLahan = Uri.parse("content://landscapein.mock/lahan/modern_front")

        // Jumlah awal dihitung dari calculateQuantityForArea per spesies palet.
        val awal = PreRenderQuantities.awal(repository, templateId, luasLahan)
        assertTrue("chip awal kosong untuk $templateId", awal.isNotEmpty())
        val arachis = repository.getPlantById("sns-gc-001")!!
        val harapArachis = repository.calculateQuantityForArea(arachis, luasLahan)
        val chipArachis = awal.first { it.plantId == "sns-gc-001" }
        assertEquals(harapArachis, chipArachis.jumlah)

        // Pengguna mengubah satu chip: Arachis pintoi menjadi 50.
        val diubah = PreRenderQuantities.ubah(awal, "sns-gc-001", 50)
        assertEquals(50, diubah.first { it.plantId == "sns-gc-001" }.jumlah)
        // Chip lain tidak ikut berubah.
        awal.filter { it.plantId != "sns-gc-001" }.forEach { sebelum ->
            assertEquals(
                sebelum.jumlah,
                diubah.first { it.plantId == sebelum.plantId }.jumlah
            )
        }

        // Request render memakai jumlah final dari chip.
        val permintaan = PreRenderQuantities.keRenderRequest(
            fotoLahan = fotoLahan,
            templateId = templateId,
            deskripsi = deskripsi,
            chips = diubah
        )
        assertEquals(templateId, permintaan.templateId)
        assertEquals(50, permintaan.jumlahTanaman["sns-gc-001"])
        assertEquals(diubah.size, permintaan.jumlahTanaman.size)
        assertTrue(permintaan.catatan.contains(deskripsi))
        assertTrue("catatan harus memuat jumlah final: ${permintaan.catatan}", permintaan.catatan.contains("50"))

        // Backend menerima request yang sama persis dengan jumlah final.
        val backend = BackendPencatat()
        backend.render(permintaan)
        val tercatat = backend.terakhir!!
        assertEquals(50, tercatat.jumlahTanaman["sns-gc-001"])
        assertEquals(permintaan.jumlahTanaman, tercatat.jumlahTanaman)
        assertEquals(templateId, tercatat.templateId)
    }
}
