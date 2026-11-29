package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.DiagnostikIdentifikasi
import com.snsnursery.landscapein.ai.GeminiLandscapeAssistant
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.ai.TanamanLuarPrompt
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T1-d: alias Inggris/Latin ke Indonesia sebelum cocok, tie-break internal
 * bila ambigu, dan kandidat Latin tak-katalog dirute ke entri sementara
 * + antrean sourcing (bukan dibuang diam-diam).
 */
class AliasLuarKatalogTest {

    private val katalog = SnsNurseryRepository().getAllPlants()
    private val asisten = GeminiLandscapeAssistant(SnsNurseryRepository())
    private fun vm() = LandscapeViewModel(savedStateHandle = SavedStateHandle())

    @Test
    fun `frangipani cocok ke Kamboja`() {
        val hasil = IdentifikasiCocok.cocokkan("Frangipani", 0.9, katalog)

        assertEquals("Kamboja Fosil Eksotis", hasil?.plant?.commonName)
    }

    @Test
    fun `lawn cocok ke Rumput Gajah Mini internal`() {
        val hasil = IdentifikasiCocok.cocokkan("lawn", 0.9, katalog)

        assertEquals("Rumput Gajah Mini", hasil?.plant?.commonName)
    }

    @Test
    fun `areca palm cocok ke Palem Merah internal`() {
        val hasil = IdentifikasiCocok.cocokkan("areca palm", 0.9, katalog)

        assertEquals("Palem Merah", hasil?.plant?.commonName)
    }

    @Test
    fun `ambigu dicatat di alasan`() {
        val (hasil, alasan) = IdentifikasiCocok.cocokkanDenganAlasan("palem", 0.9, katalog)

        assertEquals("Palem Merah", hasil?.plant?.commonName)
        assertTrue(alasan.contains("ambigu"))
    }

    @Test
    fun `latin tak-katalog menjadi entri sementara`() = runTest {
        val respons = """{"candidates": [{"content": {"parts": [{"text":
            "{\"tanaman\": [{\"nama\": \"Agave americana\", \"confidence\": 0.9}]}"
            }]}}]}"""
        val diagnostik = DiagnostikIdentifikasi()
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, _ -> respons },
            diagnostik = diagnostik
        )

        assertEquals(1, hasil.size)
        assertTrue(hasil[0].plant.id.startsWith("ext-prompt-"))
        assertFalse(hasil[0].terkonfirmasiKatalog)
        assertTrue(diagnostik.baris.any { it.contains("luar-katalog") })
    }

    @Test
    fun `bukan latin tak-katalog tetap dibuang`() = runTest {
        val respons = """{"candidates": [{"content": {"parts": [{"text":
            "{\"tanaman\": [{\"nama\": \"Tanaman Asing Xyz\", \"confidence\": 0.95}]}"
            }]}}]}"""
        val diagnostik = DiagnostikIdentifikasi()
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, _ -> respons },
            diagnostik = diagnostik
        )

        assertTrue(hasil.isEmpty())
        assertTrue(diagnostik.baris.any { it.contains("tolak") })
    }

    @Test
    fun `terapkan mencatat sourcing untuk item eksternal`() {
        val v = vm()
        val luar = TanamanLuarPrompt.buatEntriSementara("Agave americana")
        val dalam = SnsNurseryRepository().getPlantById("sns-sh-001")!!
        v.terimaIdentifikasi(
            listOf(
                IdentifikasiCocok.HasilCocok(luar, 0.9, terkonfirmasiKatalog = false),
                IdentifikasiCocok.HasilCocok(dalam, 0.9)
            )
        )

        v.terapkanHasilIdentifikasi()

        val antre = v.uiState.value.sourcingRequests
            .firstOrNull { it.botanicalName == "Agave americana" }
        assertNotNull("item eksternal harus masuk antrean Sourcing Request", antre)
    }
}
