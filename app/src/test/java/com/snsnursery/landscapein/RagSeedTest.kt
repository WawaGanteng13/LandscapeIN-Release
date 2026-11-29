package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.data.rag.DokumenTanaman
import com.snsnursery.landscapein.data.rag.GroundingSeed
import com.snsnursery.landscapein.data.rag.QueryTanaman
import com.snsnursery.landscapein.data.rag.ValidasiSeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * RAG seed: skema + validasi + query + grounding (fixture sintetis
 * 161 baris / 26 genus; file pemilik menyusul). Kuota 0, tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RagSeedTest {

    /** Fixture sintetis: 161 baris, 26 genus, id unik. */
    private fun fixture(): List<DokumenTanaman> {
        val genus = (1..26).map { "Genus%02d".format(it) }
        return (0 until 161).map { i ->
            DokumenTanaman(
                id = "seed-%03d".format(i + 1),
                genus = genus[i % 26],
                nama = "Tanaman ${genus[i % 26]} ${i + 1}",
                kategori = if (i % 2 == 0) "pohon" else "semak"
            )
        }
    }

    private fun katalogSatu(): List<PlantItem> = listOf(
        PlantItem(
            id = "sns-tr-001", botanicalName = "Plumeria rubra",
            commonName = "Kamboja Putih", category = PlantCategory.TREE_POHON,
            priceIdr = 150000L, currentStock = 5, densityPerSqm = 1,
            spacingCm = 200, sunlight = SunlightRequirement.FULL_SUN,
            floweringNotes = "", description = "", drawableResId = 0,
            sampleCalculationTip = ""
        )
    )

    @Test
    fun validasi_lolos_161_26_unik() {
        assertTrue(ValidasiSeed.validasi(fixture()).isEmpty())
    }

    @Test
    fun validasi_menolak_ganda_dan_kosong() {
        val rusak = fixture().toMutableList()
        rusak[0] = rusak[0].copy(id = "seed-003")
        rusak[1] = rusak[1].copy(id = "", nama = "")
        val masalah = ValidasiSeed.validasi(rusak)
        assertTrue(masalah.any { it.startsWith("id ganda") })
        assertTrue(masalah.any { it.contains("tanpa id/nama") })
    }

    @Test
    fun query_nama_genus_kategori_tenant() {
        val f = fixture()
        assertEquals(7, QueryTanaman.cariNama("Genus01", f).size)
        assertEquals(80, QueryTanaman.saringKategori("semak", f).size)
        assertEquals(7, QueryTanaman.saringGenus("genus02", f).size)
        assertTrue(QueryTanaman.cariNama("Genus01", f, tenantId = "asing").isEmpty())
        assertTrue(QueryTanaman.cariNama("", f).isEmpty())
    }

    @Test
    fun grounding_kosakata_dan_prompt() {
        val f = fixture()
        assertEquals(161, GroundingSeed.kosakata(f).size)
        val penggal = GroundingSeed.penggalPrompt(f.take(3), maks = 3)
        assertTrue(penggal.startsWith("Kandidat spesies valid"))
        assertTrue(GroundingSeed.penggalPrompt(emptyList()).isEmpty())
    }

    @Test
    fun verifikasi_dikenal_dan_takdikenal_jujur() {
        val f = fixture()
        val dikenal = GroundingSeed.verifikasi("kamboja putih", 0.9, katalogSatu(), f)
        assertTrue(dikenal is GroundingSeed.HasilVerifikasi.Dikenal)
        val asing = GroundingSeed.verifikasi("xyzabc qwerty", 0.9, katalogSatu(), f)
        assertTrue(asing is GroundingSeed.HasilVerifikasi.TakDikenal)
        val rendah = GroundingSeed.verifikasi("kamboja putih", 0.1, katalogSatu(), f)
        assertTrue(rendah is GroundingSeed.HasilVerifikasi.TakDikenal)
    }
}
