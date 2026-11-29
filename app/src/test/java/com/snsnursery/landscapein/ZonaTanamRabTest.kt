package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.ai.AreaTanamHelper
import com.snsnursery.landscapein.ui.ai.GunaZona
import com.snsnursery.landscapein.ui.ai.RabZonaCalculator
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaTanam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.sqrt

/**
 * Fase A.1: RAB polygon multi-zona. Murni lokal: tanpa jaringan dan tanpa kunci.
 *
 * Luas efektif per zona = luas manual x fraksi polygon; jumlah tanaman pola
 * segitiga (bagi 0,866) dari spacing katalog; volume media = luas x tebal
 * lalu konversi karung; rumput per m2; edging per meter keliling.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ZonaTanamRabTest {

    private val repository = SnsNurseryRepository()

    private fun bingkaiPenuh(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0f, 0f),
        TitikAreaTanam(1f, 0f),
        TitikAreaTanam(1f, 1f),
        TitikAreaTanam(0f, 1f),
    )

    private fun setengahBawah(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0f, 0.5f),
        TitikAreaTanam(1f, 0.5f),
        TitikAreaTanam(1f, 1f),
        TitikAreaTanam(0f, 1f),
    )

    // ---- Geometri zona ----

    @Test
    fun `keliling rasio bingkai penuh empat dan setengah bawah tiga`() {
        assertEquals(4f, RabZonaCalculator.kelilingRasio(bingkaiPenuh()), 0.0001f)
        assertEquals(3f, RabZonaCalculator.kelilingRasio(setengahBawah()), 0.0001f)
    }

    @Test
    fun `kurang dari tiga titik keliling nol`() {
        assertEquals(0f, RabZonaCalculator.kelilingRasio(emptyList()), 0.0001f)
        assertEquals(0f, RabZonaCalculator.kelilingRasio(listOf(TitikAreaTanam(0f, 0f))), 0.0001f)
    }

    @Test
    fun `keliling meter memakai akar luas manual`() {
        // Bingkai penuh: keliling rasio 4 x akar(8,5).
        val harap = 4f * sqrt(8.5f)
        assertEquals(harap, RabZonaCalculator.kelilingMeter(bingkaiPenuh(), 8.5f), 0.0001f)
        assertEquals(0f, RabZonaCalculator.kelilingMeter(emptyList(), 8.5f), 0.0001f)
        assertEquals(0f, RabZonaCalculator.kelilingMeter(bingkaiPenuh(), 0f), 0.0001f)
        assertEquals(0f, RabZonaCalculator.kelilingMeter(bingkaiPenuh(), -2f), 0.0001f)
    }

    @Test
    fun `luas efektif zona setengah dari manual`() {
        assertEquals(8.5f, RabZonaCalculator.luasEfektifZona(bingkaiPenuh(), 8.5f)!!, 0.0001f)
        assertEquals(4.25f, RabZonaCalculator.luasEfektifZona(setengahBawah(), 8.5f)!!, 0.0001f)
        assertNull(RabZonaCalculator.luasEfektifZona(emptyList(), 8.5f))
    }

    // ---- Jumlah pola segitiga dan media ----

    @Test
    fun `jumlah segitiga membagi 0,866 dan dibulatkan ke atas`() {
        // 4,25 m2 spacing 20 cm: 4,25 / (0,04 x 0,866) = 122,7 -> 123.
        assertEquals(123, RabZonaCalculator.jumlahTanamanSegitiga(4.25f, 20))
        // Spacing 0 (slab rumput) = per m2 dibulatkan ke atas.
        assertEquals(5, RabZonaCalculator.jumlahTanamanSegitiga(4.25f, 0))
        assertEquals(0, RabZonaCalculator.jumlahTanamanSegitiga(0f, 20))
        assertEquals(0, RabZonaCalculator.jumlahTanamanSegitiga(-1f, 20))
    }

    @Test
    fun `karung media membulatkan ke atas dari volume`() {
        // 4,25 m2 x 0,08 m = 0,34 m3 -> 7 karung @0,05 m3.
        assertEquals(7, RabZonaCalculator.karungMedia(0.34f))
        assertEquals(0, RabZonaCalculator.karungMedia(0f))
        assertEquals(0, RabZonaCalculator.karungMedia(-1f))
        assertEquals(0, RabZonaCalculator.karungMedia(0.34f, 0f))
    }

    @Test
    fun `tebal media per guna dan override`() {
        assertEquals(0.08f, RabZonaCalculator.tebalMediaM(GunaZona.TANAM, null), 0.0001f)
        assertEquals(0.05f, RabZonaCalculator.tebalMediaM(GunaZona.RUMPUT, null), 0.0001f)
        assertEquals(0f, RabZonaCalculator.tebalMediaM(GunaZona.PAVING, null), 0.0001f)
        assertEquals(0f, RabZonaCalculator.tebalMediaM(GunaZona.KOLAM, null), 0.0001f)
        assertEquals(0.10f, RabZonaCalculator.tebalMediaM(GunaZona.TANAM, 10f), 0.0001f)
    }

    // ---- Hitung zona memakai katalog SNS ----

    @Test
    fun `zona tanam memakai spacing dan harga katalog`() {
        val zona = ZonaTanam(
            label = "Depan",
            guna = GunaZona.TANAM,
            polygon = setengahBawah(),
            plantId = "sns-gc-001"
        )
        val item = RabZonaCalculator.hitungZona(
            zona, 8.5f,
            spacingCmResolver = { id -> repository.getPlantById(id)?.spacingCm },
            hargaSatuanResolver = { id -> repository.getPlantById(id)?.priceIdr }
        )
        assertNotNull(item)
        item!!
        assertEquals(4.25f, item.luasSqm, 0.0001f)
        assertEquals(123, item.jumlahTanaman)
        assertEquals("polybag", item.satuanTanaman)
        assertEquals(7, item.karungMedia)
        assertTrue("edging harus positif: ${item.panjangEdgingM}", item.panjangEdgingM > 0f)
        val edgingHarap = (3f * sqrt(8.5f) * RabZonaCalculator.HARGA_EDGING_PER_M).toLong()
        val harap = 123L * 7500L + 7L * RabZonaCalculator.HARGA_MEDIA_PER_KARUNG + edgingHarap
        assertEquals(harap, item.biayaMaterial)
        assertTrue(item.catatan.contains("20 cm"))
    }

    @Test
    fun `zona tanam tanpa plantId memakai spacing bawaan`() {
        val zona = ZonaTanam(label = "Sisi", guna = GunaZona.TANAM, polygon = setengahBawah())
        val item = RabZonaCalculator.hitungZona(zona, 8.5f)!!
        // Spacing bawaan 30 cm: 4,25 / (0,09 x 0,866) = 54,5 -> 55.
        assertEquals(55, item.jumlahTanaman)
        assertTrue(item.catatan.contains("bawaan"))
    }

    @Test
    fun `zona rumput per m2 dengan media tipis`() {
        val zona = ZonaTanam(label = "Halaman", guna = GunaZona.RUMPUT, polygon = setengahBawah())
        val item = RabZonaCalculator.hitungZona(zona, 8.5f)!!
        assertEquals(5, item.jumlahTanaman)
        assertEquals("slab (m2)", item.satuanTanaman)
        assertTrue(item.volumeMediaM3 > 0f)
        assertTrue(item.biayaMaterial > 0L)
    }

    @Test
    fun `zona paving dan kolam tanpa tanaman dan media`() {
        val paving = RabZonaCalculator.hitungZona(
            ZonaTanam(label = "Teras", guna = GunaZona.PAVING, polygon = setengahBawah()), 8.5f
        )!!
        assertEquals(0, paving.jumlahTanaman)
        assertEquals(0, paving.karungMedia)
        assertEquals(0f, paving.volumeMediaM3, 0.0001f)
        assertTrue(paving.biayaMaterial > 0L)

        val kolam = RabZonaCalculator.hitungZona(
            ZonaTanam(label = "Kolam", guna = GunaZona.KOLAM, polygon = setengahBawah()), 8.5f
        )!!
        assertEquals(0, kolam.jumlahTanaman)
        assertTrue(kolam.biayaMaterial > paving.biayaMaterial)
    }

    @Test
    fun `zona tak valid mengembalikan null dan dilewati hitungSemua`() {
        val bagus = ZonaTanam(label = "Bagus", guna = GunaZona.TANAM, polygon = setengahBawah())
        val rusak = ZonaTanam(label = "Rusak", guna = GunaZona.TANAM, polygon = emptyList())
        assertNull(RabZonaCalculator.hitungZona(rusak, 8.5f))
        val semua = RabZonaCalculator.hitungSemua(listOf(bagus, rusak), 8.5f)
        assertEquals(1, semua.size)
        assertEquals("Bagus", semua.first().labelZona)
    }

    @Test
    fun `baris teks berlabel per zona tanpa em dash`() {
        val items = RabZonaCalculator.hitungSemua(
            listOf(
                ZonaTanam(label = "Depan", guna = GunaZona.TANAM, polygon = setengahBawah(), plantId = "sns-gc-001"),
                ZonaTanam(label = "Teras", guna = GunaZona.PAVING, polygon = setengahBawah()),
            ),
            8.5f,
            spacingCmResolver = { id -> repository.getPlantById(id)?.spacingCm },
            hargaSatuanResolver = { id -> repository.getPlantById(id)?.priceIdr }
        )
        val baris = RabZonaCalculator.buildRabTeks(items)
        assertEquals(2, baris.size)
        assertTrue(baris[0].contains("[Tanam]"))
        assertTrue(baris[0].contains("Depan"))
        assertTrue(baris[1].contains("[Paving]"))
        assertTrue(RabZonaCalculator.totalBiaya(items) == items.sumOf { it.biayaMaterial })
        (baris + items.map { it.catatan }).forEach { teks ->
            assertTrue(teks.isNotBlank())
            assertTrue("memakai em-dash: $teks", !teks.contains("—"))
        }
    }
}
