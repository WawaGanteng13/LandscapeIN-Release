package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.render.GantiRequest
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.HttpHasil
import com.snsnursery.landscapein.ai.render.KompositRevisi
import com.snsnursery.landscapein.ai.render.MaskGanti
import com.snsnursery.landscapein.ai.render.MockAiRenderBackend
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.canvas.GantiAiDialog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Ganti-AI (§3 blueprint): mask dari geometri elemen F1 + dilasi,
 * 3 gambar berlabel + prompt locking, komposit feather sisi app,
 * dialog konfirmasi + RAB + history. RED dulu, kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GantiAiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun bitmapPenuh(warna: Int, w: Int = 40, h: Int = 40): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (x in 0 until w) for (y in 0 until h) b.setPixel(x, y, warna)
        return b
    }

    private fun tanaman(nama: String, harga: Long = 50_000L): PlantItem =
        PlantItem(
            id = "uji-$nama",
            botanicalName = "Botanica $nama",
            commonName = nama,
            category = PlantCategory.SHRUB_PERDU,
            priceIdr = harga,
            currentStock = 10,
            densityPerSqm = 4,
            spacingCm = 50,
            sunlight = com.snsnursery.landscapein.data.model.SunlightRequirement.FULL_SUN,
            floweringNotes = "",
            description = "",
            drawableResId = android.R.drawable.ic_menu_gallery,
            sampleCalculationTip = ""
        )

    // ---- 1. Mask ----

    @Test
    fun `kotak elemen berpusat di rasio dengan lebar invers F1`() {
        val kotak = MaskGanti.kotakDariElemen(
            xRatio = 0.5f, yRatio = 0.5f, scale = 1.0f,
            kategori = PlantCategory.SHRUB_PERDU, w = 400, h = 400
        )
        // SHRUB 95dp / acuan 400dp = fraksi 0.2375 -> 95px di 400px.
        assertEquals(200f, (kotak.kiri + kotak.kanan) / 2f, 0.01f)
        assertEquals(200f, (kotak.atas + kotak.bawah) / 2f, 0.01f)
        assertEquals(95f, kotak.kanan - kotak.kiri, 0.01f)
    }

    @Test
    fun `dilasi lima persen dijepit 15 sampai 30`() {
        assertEquals(15, MaskGanti.dilasiUntukLebar(100f))
        assertEquals(20, MaskGanti.dilasiUntukLebar(400f))
        assertEquals(30, MaskGanti.dilasiUntukLebar(2000f))
    }

    @Test
    fun `raster mask putih di dalam hitam di luar seukuran gambar`() {
        val kotak = MaskGanti.Kotak(10f, 10f, 20f, 20f)
        val mask = MaskGanti.rasterMask(40, 40, kotak, dilasiPx = 0)
        assertEquals(40, mask.width)
        assertEquals(40, mask.height)
        assertEquals(Color.WHITE, mask.getPixel(15, 15))
        assertEquals(Color.BLACK, mask.getPixel(0, 0))
        assertEquals(Color.BLACK, mask.getPixel(39, 39))
    }

    @Test
    fun `dilasi memperluas area putih mask`() {
        val kotak = MaskGanti.Kotak(10f, 10f, 20f, 20f)
        val tanpa = MaskGanti.rasterMask(40, 40, kotak, dilasiPx = 0)
        val dengan = MaskGanti.rasterMask(40, 40, kotak, dilasiPx = 5)
        assertEquals(Color.BLACK, tanpa.getPixel(6, 15))
        assertEquals(Color.WHITE, dengan.getPixel(6, 15))
    }

    // ---- 2. Request builder ----

    @Test
    fun `prompt ganti mengunci tetangga jangkar mati dan cahaya`() {
        val prompt = MaskGanti.rakitPromptGanti(
            namaA = "Pucuk Merah", namaB = "Kamboja Fosil",
            tetangga = listOf("Ketapang", "dinding pagar")
        )
        assertTrue(prompt.contains("Kamboja Fosil"))
        assertTrue(prompt.contains("Ketapang"))
        assertTrue(prompt.contains("dinding pagar"))
        assertTrue(prompt.contains(MaskGanti.KUNCI_CAHAYA))
    }

    @Test
    fun `badan ganti membawa 3 gambar dan klausa locking`() = runTest {
        val tertangkap = mutableListOf<String>()
        val backend = GeminiImageBackend(
            apiKey = "kunci-palsu",
            httpPost = { badan ->
                tertangkap += badan
                HttpHasil(200, badanSuksesGambar())
            },
            codecGambar = CodecUjiGanti()
        )
        val hasil = backend.renderGanti(
            GantiRequest(
                gambarDasar = bitmapPenuh(Color.BLACK),
                mask = bitmapPenuh(Color.WHITE),
                referensiB = bitmapPenuh(Color.GREEN),
                namaA = "Pucuk Merah", namaB = "Kamboja Fosil",
                tetangga = listOf("Ketapang")
            )
        )
        assertTrue(hasil is RenderResult.Sukses)
        val badan = tertangkap.single()
        // 3 inlineData: dasar + mask + referensi.
        assertEquals(3, badan.split("inlineData").size - 1)
        assertTrue(badan.contains("Kamboja Fosil"))
        assertTrue(badan.contains("Ketapang"))
    }

    @Test
    fun `mock ganti mengembalikan dasar dan memakan kuota`() = runTest {
        val mock = MockAiRenderBackend(
            sisaKuotaAwal = 2,
            rentangLatensiMs = 0L..0L,
            penundaLatensi = {}
        )
        val dasar = bitmapPenuh(Color.BLACK)
        val hasil = mock.renderGanti(
            GantiRequest(dasar, bitmapPenuh(Color.WHITE), bitmapPenuh(Color.GREEN), "A", "B", emptyList())
        )
        assertTrue(hasil is RenderResult.Sukses)
        assertEquals(1, mock.sisaKuota())
    }

    // ---- 3. Compositing ----

    @Test
    fun `komposit dalam mask revisi luar mask identik dasar`() {
        val dasar = bitmapPenuh(Color.BLUE, 40, 40)
        val revisi = bitmapPenuh(Color.RED, 40, 40)
        val mask = MaskGanti.rasterMask(40, 40, MaskGanti.Kotak(10f, 10f, 30f, 30f), 0)
        val gabung = KompositRevisi.gabung(dasar, revisi, mask, featherPx = 8)
        assertEquals(Color.RED, gabung.getPixel(20, 20))
        assertEquals(Color.BLUE, gabung.getPixel(0, 0))
        assertEquals(Color.BLUE, gabung.getPixel(39, 39))
        assertEquals(Color.BLUE, gabung.getPixel(0, 39))
    }

    // ---- 4. Wiring UI ----

    @Test
    fun `minta ganti membuka dialog batal menutup`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.setujuiRenderUntukUji()
        vm.addPlantToCanvas(tanaman("Pucuk Merah"))
        val id = vm.uiState.value.placedElements.single().id

        vm.mintaGantiAi(id, tanaman("Kamboja Fosil"))

        val dialog = vm.uiState.value.gantiAi
        assertNotNull(dialog)
        assertEquals(id, dialog!!.elementId)
        assertEquals("Pucuk Merah", dialog.namaA)
        assertEquals("Kamboja Fosil", dialog.baru.commonName)

        vm.batalGantiAi()
        assertNull(vm.uiState.value.gantiAi)
    }

    @Test
    fun `terapkan hasil ganti update elemen RAB dan history`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        // RAB hanya menghitung id katalog nyata (getPlantById), jadi pakai
        // dua perdu internal katalog dengan harga berbeda.
        val perdu = vm.repository.getAllPlants()
            .filter { it.category == PlantCategory.SHRUB_PERDU && it.isInternalInventory }
            .sortedBy { it.priceIdr }
        assertTrue(perdu.size >= 2)
        val murah = perdu.first()
        val mahal = perdu.last()
        assertTrue(mahal.priceIdr > murah.priceIdr)
        vm.setujuiRenderUntukUji()
        vm.addPlantToCanvas(murah)
        val id = vm.uiState.value.placedElements.single().id
        val totalSebelum = vm.uiState.value.quotationSummary?.grandTotal ?: 0L

        vm.terapkanHasilGantiAi(id, mahal, bitmapPenuh(Color.RED))

        val el = vm.uiState.value.placedElements.single { it.id == id }
        assertEquals(mahal.commonName, el.plant.commonName)
        assertTrue((vm.uiState.value.quotationSummary?.grandTotal ?: 0L) > totalSebelum)
        assertEquals(1, vm.uiState.value.riwayatRender.size)
        assertNull(vm.uiState.value.gantiAi)
    }

    @Test
    fun `dialog ganti tampil teks konfirmasi dan tombol`() {
        var konfirmasi = 0
        var batal = 0
        compose.setContent {
            GantiAiDialog(
                namaA = "Pucuk Merah",
                namaB = "Kamboja Fosil",
                onKonfirmasi = { konfirmasi++ },
                onBatal = { batal++ }
            )
        }
        compose.onNodeWithText("Pucuk Merah", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Kamboja Fosil", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Ganti via AI").performClick()
        assertEquals(1, konfirmasi)
        assertEquals(0, batal)
    }

    // ---- pembantu ----

    private class CodecUjiGanti : com.snsnursery.landscapein.ai.render.CodecGambar() {
        override fun bitmapKeJpegBase64(bitmap: Bitmap): String = "B64_GANTI"
        override fun dariBase64(data: String): Bitmap? =
            Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
    }

    private fun badanSuksesGambar(): String =
        """{"candidates":[{"content":{"role":"model","parts":[""" +
            """{"text":"ok"},""" +
            """{"inlineData":{"mimeType":"image/png","data":"GAMBAR"}}]}}]}"""
}
