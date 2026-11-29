package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.PenempatanBbox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * F1-penempatan: box deteksi menjadi elemen kanvas (jangkar tengah +
 * skala fraksi-lebar + z peringkat-yMax) dan panel memakai hitungan
 * engine (bukan template). Tanpa bbox = slot lama.
 */
class PenempatanBboxTest {

    private val repo = SnsNurseryRepository()
    private fun vm() = LandscapeViewModel(savedStateHandle = SavedStateHandle())

    private fun box(xMin: Int, yMin: Int, xMax: Int, yMax: Int) =
        IdentifikasiCocok.Bbox(xMin, yMin, xMax, yMax)

    private fun masukan(
        kategori: PlantCategory = PlantCategory.SHRUB_PERDU,
        bbox: IdentifikasiCocok.Bbox? = box(100, 200, 300, 500)
    ) = PenempatanBbox.Masukan(kategori, bbox)

    @Test
    fun `jangkar adalah tengah box`() {
        val hasil = PenempatanBbox.tempatkan(listOf(masukan()))

        assertEquals(0.2f, hasil[0]!!.xRatio, 0.001f)
        assertEquals(0.35f, hasil[0]!!.yRatio, 0.001f)
    }

    @Test
    fun `skala dari fraksi lebar terhadap acuan kategori`() {
        // Lebar 210/1000 lawan acuan perdu 95/400 = 0.884.
        val hasil = PenempatanBbox.tempatkan(
            listOf(masukan(PlantCategory.SHRUB_PERDU, box(0, 0, 210, 300)))
        )

        assertEquals(0.884f, hasil[0]!!.scale, 0.01f)
    }

    @Test
    fun `skala dijepit rentang slider`() {
        val hasil = PenempatanBbox.tempatkan(
            listOf(
                masukan(PlantCategory.HARDSCAPE_LIGHTING, box(0, 0, 19, 30)),
                masukan(PlantCategory.SHRUB_PERDU, box(0, 0, 900, 950))
            )
        )

        assertEquals(0.4f, hasil[0]!!.scale, 0.001f)
        assertEquals(2.5f, hasil[1]!!.scale, 0.001f)
    }

    @Test
    fun `z adalah peringkat yMax menaik`() {
        val hasil = PenempatanBbox.tempatkan(
            listOf(
                masukan(bbox = box(0, 0, 100, 500)),
                masukan(bbox = box(0, 0, 100, 200)),
                masukan(bbox = box(0, 0, 100, 800))
            )
        )

        assertEquals(listOf(1, 0, 2), hasil.map { it!!.zIndex })
    }

    @Test
    fun `tanpa bbox hasil null`() {
        val hasil = PenempatanBbox.tempatkan(listOf(masukan(bbox = null)))

        assertEquals(listOf(null), hasil)
    }

    private fun cocok(id: String, bbox: IdentifikasiCocok.Bbox?) =
        IdentifikasiCocok.HasilCocok(repo.getPlantById(id)!!, 0.9, true, bbox)

    @Test
    fun `terapkan menempatkan dari bbox`() {
        val v = vm()
        v.terimaIdentifikasi(
            listOf(
                cocok("sns-sh-001", box(100, 200, 300, 500)),
                cocok("sns-tr-001", box(400, 100, 800, 300))
            )
        )

        v.terapkanHasilIdentifikasi()

        val elemen = v.uiState.value.placedElements
        assertEquals(2, elemen.size)
        assertEquals(0.2f, elemen[0].xRatio, 0.001f)
        assertEquals(0.35f, elemen[0].yRatio, 0.001f)
        assertEquals(0.6f, elemen[1].xRatio, 0.001f)
        // yMax 500 vs 300: yang bawah (indeks 0) di depan.
        assertEquals(1, elemen[0].zIndex)
        assertEquals(0, elemen[1].zIndex)
    }

    @Test
    fun `tanpa bbox memakai slot lama`() {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocok("sns-sh-001", null)))

        v.terapkanHasilIdentifikasi()

        val elemen = v.uiState.value.placedElements.single()
        assertEquals(0.58f, elemen.xRatio, 0.001f)
        assertEquals(0.68f, elemen.yRatio, 0.001f)
        assertEquals(1.0f, elemen.scale, 0.001f)
    }

    @Test
    fun `kunci menghitung per-instansi engine`() {
        val v = vm()
        v.terimaIdentifikasi(
            listOf(
                cocok("sns-tr-001", box(460, 322, 670, 470)),
                cocok("sns-hd-001", box(555, 432, 574, 446)),
                cocok("sns-gc-001", box(318, 435, 670, 544)),
                cocok("sns-sh-001", box(656, 436, 866, 542)),
                cocok("sns-sh-001", box(597, 381, 743, 458))
            )
        )

        val jumlah = v.konfirmasiIdentifikasi()

        assertEquals(1, jumlah["sns-tr-001"])
        assertEquals(1, jumlah["sns-hd-001"])
        assertEquals(1, jumlah["sns-gc-001"])
        assertEquals(2, jumlah["sns-sh-001"])
    }
}
