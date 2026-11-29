package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.TanamanLuarPrompt
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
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
 * Fase A.3: tanaman luar inventori via prompt. Murni lokal: tanpa jaringan,
 * tanpa kunci, TANPA scraping Google. Gemini mengenali nama Latin, lalu entri
 * katalog eksternal sementara dibuat (stok 0, needsAdminQuote, masuk antrean
 * Sourcing Request) dan ikut RAB berlabel.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TanamanLuarPromptTest {

    // ---- Deteksi nama Latin ----

    @Test
    fun `nama latin baku terdeteksi dan dinormalisasi`() {
        assertEquals(
            "Ophiopogon japonicus",
            TanamanLuarPrompt.deteksiNamaLatin("Tambah Ophiopogon japonicus di tepi jalan")
        )
        assertEquals(
            "Plumeria rubra",
            TanamanLuarPrompt.deteksiNamaLatin("tambah plumeria rubra dekat teras")
        )
    }

    @Test
    fun `kata umum indonesia tidak salah terdeteksi`() {
        assertNull(TanamanLuarPrompt.deteksiNamaLatin("Halaman teduh dengan lis rumput"))
        assertNull(TanamanLuarPrompt.deteksiNamaLatin("Ganti dengan rumput gajah mini"))
        assertNull(TanamanLuarPrompt.deteksiNamaLatin("tambah lampu taman"))
        assertNull(TanamanLuarPrompt.deteksiNamaLatin(""))
        assertNull(TanamanLuarPrompt.deteksiNamaLatin("halo apa kabar"))
    }

    @Test
    fun `prompt campuran melewati kata umum menuju latin`() {
        // "tambah" dan "dengan" masuk daftar abaikan, latin tetap ketemu.
        assertEquals(
            "Aglaonema commutatum",
            TanamanLuarPrompt.deteksiNamaLatin("tambah Aglaonema commutatum 5 polybag")
        )
        assertEquals(
            "Arachis pintoi",
            TanamanLuarPrompt.deteksiNamaLatin("ganti dengan Arachis pintoi")
        )
    }

    @Test
    fun `normalisasi merapikan spasi dan kapital`() {
        assertEquals("Ophiopogon japonicus", TanamanLuarPrompt.normalisasiNamaLatin("  ophiopogon   japonicus "))
        assertEquals("", TanamanLuarPrompt.normalisasiNamaLatin("   "))
    }

    @Test
    fun `id stabil berawalan ext-prompt`() {
        assertEquals(
            "ext-prompt-ophiopogon-japonicus",
            TanamanLuarPrompt.idDariLatin("Ophiopogon japonicus")
        )
        assertTrue(TanamanLuarPrompt.idDariLatin("Plumeria rubra").startsWith("ext-prompt-"))
    }

    // ---- Kategori dan entri sementara ----

    @Test
    fun `kategori ditebak dari kata kunci prompt`() {
        assertEquals(
            PlantCategory.GROUND_COVER,
            TanamanLuarPrompt.kategoriDariPrompt("tambah Ophiopogon japonicus rumput tepi")
        )
        assertEquals(
            PlantCategory.TREE_POHON,
            TanamanLuarPrompt.kategoriDariPrompt("tanam Tabebuia rosea pohon peneduh")
        )
        assertEquals(
            PlantCategory.HARDSCAPE_LIGHTING,
            TanamanLuarPrompt.kategoriDariPrompt("lampu sorot Aglaia odorata")
        )
        assertEquals(
            PlantCategory.SHRUB_PERDU,
            TanamanLuarPrompt.kategoriDariPrompt("tambah Aglaonema commutatum")
        )
    }

    @Test
    fun `entri sementara stok nol dan butuh harga admin`() {
        val entri = TanamanLuarPrompt.buatEntriSementara("Ophiopogon japonicus", "tambah rumput kucai jepang")
        assertEquals("ext-prompt-ophiopogon-japonicus", entri.id)
        assertEquals("Ophiopogon japonicus", entri.botanicalName)
        assertEquals(0L, entri.priceIdr)
        assertEquals(0, entri.currentStock)
        assertTrue(entri.needsAdminQuote)
        assertFalse(entri.isInternalInventory)
        assertTrue(entri.externalSourceNote.isNotBlank())
    }

    @Test
    fun `prompt visual menyebut latin tanpa em dash`() {
        val visual = TanamanLuarPrompt.bangunPromptVisual("Ophiopogon japonicus")
        assertTrue(visual.contains("Ophiopogon japonicus"))
        assertFalse(visual.contains("—"))
    }

    // ---- Registrasi katalog dan alur ViewModel ----

    @Test
    fun `registrasi sementara idempotent`() {
        val repo = SnsNurseryRepository()
        val entri = TanamanLuarPrompt.buatEntriSementara("Ophiopogon japonicus", "")
        assertNull(repo.getPlantById(entri.id))
        val pertama = repo.daftarkanTanamanLuarSementara(entri)
        assertEquals(entri.id, pertama.id)
        val kedua = repo.daftarkanTanamanLuarSementara(entri)
        assertEquals(entri.id, kedua.id)
        assertNotNull(repo.getPlantById(entri.id))
        val eksternal = repo.getAllExternalSpecies()
        assertEquals(1, eksternal.count { it.id == entri.id })
    }

    @Test
    fun `prompt latin masuk kanvas sourcing dan RAB`() {
        val vm = LandscapeViewModel()
        // Buka kanvas dulu lewat persetujuan render agar tambah diizinkan.
        assertTrue(vm.terapkanHasilRenderKeKanvas("minimalis"))
        vm.submitNaturalLanguagePrompt("tambah Ophiopogon japonicus di tepi teras")

        val elemen = vm.uiState.value.placedElements
            .firstOrNull { it.plant.botanicalName == "Ophiopogon japonicus" }
        assertNotNull("tanaman latin harus masuk kanvas: ${vm.uiState.value.lastFeedbackMessage}", elemen)

        val antre = vm.uiState.value.sourcingRequests
            .firstOrNull { it.botanicalName == "Ophiopogon japonicus" }
        assertNotNull("tanaman latin harus masuk antrean Sourcing Request", antre)

        val ringkasan = vm.uiState.value.quotationSummary
        assertNotNull(ringkasan)
        assertTrue(
            "item luar inventori harus menunggu harga admin",
            ringkasan!!.pendingExternalItemsCount > 0
        )
        assertTrue(
            ringkasan.items.any { it.isSourcingRequest && it.plant.botanicalName == "Ophiopogon japonicus" }
        )
    }
}
