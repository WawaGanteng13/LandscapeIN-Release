package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.GeminiLandscapeAssistant
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.ai.TanamanLuarPrompt
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import com.snsnursery.landscapein.ui.ai.SetujuDuaDialog
import com.snsnursery.landscapein.ui.chat.ChatKirimWaCta
import com.snsnursery.landscapein.ui.chat.ChatWaPesan
import com.snsnursery.landscapein.ui.chat.KartuSetujuDua
import com.snsnursery.landscapein.ui.quotation.ProposalCommercials
import com.snsnursery.landscapein.ui.quotation.ProposalPdfInput
import com.snsnursery.landscapein.ui.quotation.buildProposalText
import com.snsnursery.landscapein.ui.theme.StudioTeks
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifikasi alur desain impian AI bebas katalog dan RAB tentatif:
 * 1. Image-gen AI tidak terkunci pada katalog database.
 * 2. Identifikasi AI mengenali tanaman luar katalog beserta harga pasar tentatif.
 * 3. Perhitungan RAB, ViewModel, proposal, dan UI menampilkan angka & label tentatif.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TentativeAiRabTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `render AI bebas memilih tanaman tanpa batasan katalog`() {
        val backend = GeminiImageBackend(apiKey = "kunci-palsu")
        val template = RenderStyleTemplates.byId("tropis_bali")!!
        val badan = backend.rakitBadanJson(template, listOf("image/jpeg" to "B64"), "pakai monstera dan bambu")
        val badanRef = backend.rakitBadanJsonIkutReferensi(listOf("image/jpeg" to "B64"), "taman impian")

        assertTrue(badan.contains("KEBEBASAN DESAIN IMPIAN"))
        assertFalse(badan.contains("KOSAKATA EXACT-STRING"))
        assertTrue(badan.contains("without being limited to a fixed inventory catalog"))
        assertTrue(badanRef.contains("KEBEBASAN DESAIN IMPIAN"))
        assertTrue(badanRef.contains("without restricting to a fixed catalog"))
    }

    @Test
    fun `identifikasi AI mengenali tanaman luar katalog beserta harga tentatif di Pass 1 dan Pass 2`() = runTest {
        val repo = SnsNurseryRepository()
        val asisten = GeminiLandscapeAssistant(repo)

        val p1 = """
            {"candidates": [{"content": {"parts": [{"text":
              "{\"tanaman\": [{\"nama\": \"Monstera Deliciosa\", \"namaLatin\": \"Monstera deliciosa\", \"kategori\": \"SHRUB_PERDU\", \"estimasiHargaIdr\": 125000, \"confidence\": 0.92}, {\"nama\": \"Bambu Jepang\", \"namaLatin\": \"Dracaena surculosa\", \"kategori\": \"PALM_BONSAI\", \"estimasiHargaIdr\": 0, \"confidence\": 0.85}]}"
            }]}}]}
        """.trimIndent()
        val p2 = """
            {"candidates": [{"content": {"parts": [{"text":
              "{\"deteksi\": [{\"nama\": \"Monstera Deliciosa\", \"confidence\": 0.91, \"bbox\": {\"x_min\": 100, \"y_min\": 200, \"x_max\": 350, \"y_max\": 500}}, {\"nama\": \"Bambu Jepang\", \"confidence\": 0.84, \"bbox\": {\"x_min\": 500, \"y_min\": 100, \"x_max\": 800, \"y_max\": 700}}]}"
            }]}}]}
        """.trimIndent()

        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, body -> if (body.contains("0-1000")) p2 else p1 }
        )

        assertEquals(2, hasil.size)
        val monstera = hasil.first { it.plant.commonName == "Monstera Deliciosa" }
        assertFalse(monstera.terkonfirmasiKatalog)
        assertFalse(monstera.plant.isInternalInventory)
        assertFalse(monstera.plant.needsAdminQuote)
        assertEquals(125_000L, monstera.plant.priceIdr)
        assertEquals(PlantCategory.SHRUB_PERDU, monstera.plant.category)
        assertNotNull(monstera.bbox)

        // Estimasi 0 dari AI fallback ke harga pasar bawaan kategori (PALM_BONSAI = 350.000).
        val bambu = hasil.first { it.plant.commonName == "Bambu Jepang" }
        assertEquals(PlantCategory.PALM_BONSAI, bambu.plant.category)
        assertEquals(TanamanLuarPrompt.hargaPasarBawaan(PlantCategory.PALM_BONSAI), bambu.plant.priceIdr)
    }

    @Test
    fun `quotation dan ViewModel menghitung total RAB tentatif dari tanaman AI`() {
        val repo = SnsNurseryRepository()
        val monstera = TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = "Monstera Deliciosa",
            namaLatinInput = "Monstera deliciosa",
            kategoriHint = "SHRUB_PERDU",
            estimasiHargaIdr = 125_000L
        )
        val kamboja = TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = "Kamboja Bali Pink",
            namaLatinInput = "Plumeria rubra",
            kategoriHint = "TREE_POHON",
            estimasiHargaIdr = 450_000L
        )

        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.terimaIdentifikasi(
            listOf(
                IdentifikasiCocok.HasilCocok(monstera, 0.92, terkonfirmasiKatalog = false),
                IdentifikasiCocok.HasilCocok(kamboja, 0.88, terkonfirmasiKatalog = false)
            )
        )

        assertFalse(vm.adaHargaPending())
        assertEquals(575_000L, vm.estimasiIdentifikasi())

        vm.setJumlahIdentifikasi(0, 2)
        assertEquals(700_000L, vm.estimasiIdentifikasi())

        val kunci = vm.konfirmasiIdentifikasi()
        assertEquals(2, kunci[monstera.id])
        assertEquals(1, kunci[kamboja.id])

        // Repository menghitung quotation tentatif tanpa menolaknya jadi Rp 0.
        val summary = repo.calculateQuotation(
            placedElements = listOf(
                PlacedElement(id = "e1", plant = monstera),
                PlacedElement(id = "e2", plant = monstera),
                PlacedElement(id = "e3", plant = kamboja)
            ),
            areaSqm = 10f,
            includeInstallation = false,
            includeSoilCompost = false,
            includeDrainage = false
        )
        assertEquals(700_000L, summary.totalPlantCost)
        assertEquals(700_000L, summary.grandTotal)
        assertEquals(0, summary.pendingExternalItemsCount)
        assertEquals(3, summary.tentativeAiItemsCount)
        assertTrue(summary.items.all { it.isAiTentative })

        val teksProposal = buildProposalText(
            ProposalPdfInput(
                proposalNumber = "SNS-2026-0001",
                proposalDateMillis = 0L,
                validUntilMillis = 0L,
                companyName = "SNS Nursery",
                clientName = "Klien",
                clientPhone = "0812",
                projectAddress = "Jakarta",
                yardAreaSqm = 10f,
                summary = summary,
                commercials = ProposalCommercials(700_000L, 77_000L, 0L, 777_000L, 233_100L, 543_900L)
            )
        )
        assertTrue(teksProposal.contains("estimasi tentatif AI"))
    }

    @Test
    fun `kartu dan dialog menampilkan label estimasi tentatif untuk tanaman AI`() {
        val monstera = TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = "Monstera Deliciosa",
            namaLatinInput = "Monstera deliciosa",
            kategoriHint = "SHRUB_PERDU",
            estimasiHargaIdr = 125_000L
        )
        val daftar = listOf(IdentifikasiCocok.HasilCocok(monstera, 0.92, terkonfirmasiKatalog = false))

        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar,
                dikecualikan = emptySet(),
                estimasi = 125_000L,
                hargaPending = false,
                onAlihkan = {},
                onSetuju = {},
                onLihatKanvas = {},
                bentangAwal = true
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Estimasi tentatif Rp", substring = true).assertIsDisplayed()
        compose.onNodeWithText("estimasi tentatif desain AI", substring = true).assertIsDisplayed()
    }

    @Test
    fun `dialog setuju dua dan chat WA CTA tampilkan label tentatif bersih StudioTeks`() {
        val monstera = TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = "Monstera Deliciosa",
            namaLatinInput = "Monstera deliciosa",
            kategoriHint = "SHRUB_PERDU",
            estimasiHargaIdr = 125_000L
        )
        val daftar = listOf(IdentifikasiCocok.HasilCocok(monstera, 0.92, terkonfirmasiKatalog = false))

        compose.setContent {
            SetujuDuaDialog(
                identifikasi = daftar,
                dikecualikan = emptySet(),
                estimasi = 125_000L,
                hargaPending = false,
                onAlihkan = {},
                onSetuju = {},
                onBatal = {}
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Estimasi tentatif", substring = true).assertIsDisplayed()
        compose.onNodeWithText("estimasi tentatif AI", substring = true).assertIsDisplayed()

        val labelChat = "Harga bersifat tentatif menyesuaikan desain taman impian AI dan survei lapangan"
        assertTrue(StudioTeks.bersih(labelChat))

        val pesanWa = ChatWaPesan.pesanRingkasanRab(
            namaGaya = "Tropis Bali",
            luasSqm = 10f,
            barisKebutuhan = listOf("Monstera Deliciosa x2"),
            grandTotal = 250_000L,
            tentatif = true
        )
        assertTrue(pesanWa.contains("tentatif"))
        assertTrue(StudioTeks.bersih(pesanWa))
    }

    @Test
    fun `chat kirim WA CTA tampilkan Estimasi RAB Tentatif`() {
        compose.setContent {
            ChatKirimWaCta(
                total = 550_000L,
                biayaMaterial = 400_000L,
                biayaJasa = 150_000L,
                subjudul = "Harga bersifat tentatif menyesuaikan desain taman impian AI dan survei lapangan",
                onKirimWa = {}
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Estimasi RAB (Tentatif)").assertIsDisplayed()
    }
}
