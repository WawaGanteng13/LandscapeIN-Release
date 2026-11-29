package com.snsnursery.landscapein

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.ai.render.RenderCatalogGate
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ai.render.RenderTemplateSeed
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
 * U3: rework beta-feedback Wawa. Murni lokal: tanpa jaringan dan tanpa kunci.
 * Mencakup gerbang persetujuan render-dulu, toggle kunci 2.5D, gate spesies
 * asing, fidelitas Rumput Kucai, dan validitas palet 8 template.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BetaFeedbackU3Test {

    private val repository = SnsNurseryRepository()
    private val fotoLahan =
        android.net.Uri.parse("content://landscapein.mock/lahan/custom")

    private fun viewModelBaru(): LandscapeViewModel =
        LandscapeViewModel(savedStateHandle = SavedStateHandle())

    // ---- 1. Layar pertama kosong + gerbang persetujuan ----

    @Test
    fun `layar pertama kosong tanpa foto contoh dan tanpa elemen`() {
        val vm = viewModelBaru()
        val state = vm.uiState.value
        assertEquals("kosong", state.backgroundType)
        assertNull(state.customImageUri)
        assertTrue(state.placedElements.isEmpty())
        assertFalse(state.renderDisetujui)
    }

    @Test
    fun `tambah tanaman diblokir sebelum render disetujui`() {
        val vm = viewModelBaru()
        val arachis = repository.getPlantById("sns-gc-001")!!
        vm.addPlantToCanvas(arachis)
        assertTrue(vm.uiState.value.placedElements.isEmpty())
        val pesan = vm.uiState.value.lastFeedbackMessage.orEmpty()
        assertTrue("pesan harus menyebut render: $pesan", pesan.contains("render", ignoreCase = true))
        assertFalse(pesan.contains("—"))
    }

    @Test
    fun `setuju render membuka kanvas dengan palet template dikenal`() {
        val vm = viewModelBaru()
        assertTrue(vm.terapkanHasilRenderKeKanvas("minimalis", mapOf("sns-gc-001" to 40)))
        val state = vm.uiState.value
        assertTrue(state.renderDisetujui)
        assertEquals(4, state.placedElements.size)
        val ids = state.placedElements.map { it.plant.id }
        assertTrue(ids.containsAll(listOf("sns-gc-001", "sns-tr-001", "sns-sh-001", "sns-hd-001")))
    }

    @Test
    fun `template asing tidak membuka kanvas`() {
        val vm = viewModelBaru()
        assertFalse(vm.terapkanHasilRenderKeKanvas("gaya_asing"))
        assertFalse(vm.uiState.value.renderDisetujui)
        assertTrue(vm.uiState.value.placedElements.isEmpty())
    }

    @Test
    fun `ganti foto mengulang persetujuan render`() {
        val vm = viewModelBaru()
        vm.terapkanHasilRenderKeKanvas("minimalis")
        assertTrue(vm.uiState.value.renderDisetujui)
        vm.selectBackground("custom", "content://foto/lahan-baru.jpg")
        assertFalse(vm.uiState.value.renderDisetujui)
    }

    @Test
    fun `katalog dibuka setelah persetujuan`() {
        val vm = viewModelBaru()
        val arachis = repository.getPlantById("sns-gc-001")!!
        vm.terapkanHasilRenderKeKanvas("minimalis")
        vm.addPlantToCanvas(arachis)
        assertEquals(5, vm.uiState.value.placedElements.size)
    }

    // ---- 2. Toggle kunci 2.5D ----

    @Test
    fun `elemen terkunci tidak bisa digeser`() {
        val vm = viewModelBaru()
        vm.terapkanHasilRenderKeKanvas("minimalis")
        val id = vm.uiState.value.placedElements.first().id
        val x0 = vm.uiState.value.placedElements.first().xRatio

        vm.toggleElementLock(id)
        assertTrue(vm.uiState.value.placedElements.first { it.id == id }.isLocked)

        vm.updateElementPosition(id, x0 + 0.2f, 0.5f)
        assertEquals(x0, vm.uiState.value.placedElements.first { it.id == id }.xRatio, 0.0001f)
    }

    @Test
    fun `elemen terkunci tidak bisa diskala lalu bisa lagi setelah dibuka`() {
        val vm = viewModelBaru()
        vm.terapkanHasilRenderKeKanvas("minimalis")
        val target = vm.uiState.value.placedElements.first()
        val skala0 = target.scale

        vm.toggleElementLock(target.id)
        vm.updateElementScale(target.id, skala0 + 0.5f)
        assertEquals(skala0, vm.uiState.value.placedElements.first { it.id == target.id }.scale, 0.0001f)
        val pesan = vm.uiState.value.lastFeedbackMessage.orEmpty()
        assertTrue("pesan harus menyebut kunci: $pesan", pesan.contains("kunci", ignoreCase = true))

        vm.toggleElementLock(target.id)
        assertFalse(vm.uiState.value.placedElements.first { it.id == target.id }.isLocked)
        vm.updateElementScale(target.id, skala0 + 0.3f)
        assertEquals(skala0 + 0.3f, vm.uiState.value.placedElements.first { it.id == target.id }.scale, 0.0001f)
    }

    @Test
    fun `elemen tidak terkunci tetap bisa digeser`() {
        val vm = viewModelBaru()
        vm.terapkanHasilRenderKeKanvas("minimalis")
        val target = vm.uiState.value.placedElements.first()
        vm.updateElementPosition(target.id, 0.7f, 0.7f)
        val pindah = vm.uiState.value.placedElements.first { it.id == target.id }
        assertEquals(0.7f, pindah.xRatio, 0.0001f)
        assertEquals(0.7f, pindah.yRatio, 0.0001f)
    }

    // ---- 3. Gate spesies asing ----

    @Test
    fun `spesies asing tetap diblokir gate walau palet memuat kucai`() {
        val hasil = RenderCatalogGate.validasi(
            RenderRequest(
                fotoLahan = fotoLahan,
                templateId = "tropis_bali",
                jumlahTanaman = mapOf("sns-gc-002" to 5, "rumput-siluman-1" to 2)
            ),
            repository
        )
        assertNotNull(hasil)
        assertTrue(hasil!!.pesan.contains("rumput-siluman-1"))
        assertFalse(hasil.pesan.contains("—"))
    }

    @Test
    fun `kucai dikenal katalog tetapi butuh sourcing admin`() {
        val daftar = RenderCatalogGate.ringkasanStok(mapOf("ext-sp-005" to 6), repository)
        assertEquals(1, daftar.size)
        val kucai = daftar.first()
        assertTrue(kucai.dikenal)
        assertTrue(kucai.perluSourcing)
        assertFalse(kucai.tersedia)
        assertFalse(RenderCatalogGate.formatStatus(kucai).contains("—"))
    }

    // ---- 4. Fidelitas Rumput Kucai ----

    @Test
    fun `kucai eksternal tanpa harga dan stok karangan`() {
        val kucai = repository.getPlantById("ext-sp-005")
        assertNotNull(kucai)
        assertEquals("Ophiopogon japonicus", kucai!!.botanicalName)
        assertTrue(kucai.commonName.contains("Kucai"))
        assertFalse(kucai.isInternalInventory)
        assertTrue(kucai.needsAdminQuote)
        assertEquals(0L, kucai.priceIdr)
        assertEquals(0, kucai.currentStock)
    }

    // ---- 5. Validitas palet 8 template ----

    @Test
    fun `semua palet hanya berisi id katalog atau sourcing`() {
        RenderStyleTemplates.ALL.forEach { template ->
            template.paletTanamanIds.forEach { id ->
                assertNotNull("palet ${template.id} memuat id tak dikenal: $id", repository.getPlantById(id))
            }
            assertNull(
                "palet ${template.id} harus lolos gate",
                RenderCatalogGate.validasi(
                    RenderRequest(fotoLahan = fotoLahan, templateId = template.id),
                    repository
                )
            )
        }
        assertEquals(8, RenderStyleTemplates.ALL.size)
    }

    @Test
    fun `lima tema berumpun memakai kucai sebagai pembeda rumput gajah mini`() {
        // Asesmen-1 (kontrak diubah, disetujui opsi 1): palet TETAP saran
        // chip (ext-sp-005 wajib ada), tetapi prompt TAK BOLEH lagi
        // mendikte nama Latin (inspirasi visual SAJA).
        val berumpun = listOf("zen_jepang", "tropis_bali", "jungle", "modern_villa", "kampung_asri")
        berumpun.forEach { id ->
            val template = RenderStyleTemplates.byId(id)!!
            assertTrue("$id harus memuat ext-sp-005", template.paletTanamanIds.contains("ext-sp-005"))
            assertFalse(
                "$id tak boleh mendikte Ophiopogon japonicus",
                template.promptRenderInggris.contains("Ophiopogon japonicus")
            )
        }
    }

    @Test
    fun `prompt memuat jiwa gaya generik tanpa em dash`() {
        // Asesmen-1 (kontrak diubah, disetujui opsi 1): prompt gaya =
        // inspirasi visual (generik), bukan dikte Latin. Em-dash +
        // ultrarealistik + format biaya tetap diuji seperti semula.
        RenderStyleTemplates.ALL.forEach { template ->
            val prompt = template.promptRenderInggris
            assertFalse("${template.id} memakai em-dash", prompt.contains("—"))
            assertTrue("${template.id} tidak ultrarealistik", prompt.contains("ltrarealistic", ignoreCase = true))
        }
        val bali = RenderStyleTemplates.byId("tropis_bali")!!.promptRenderInggris.lowercase()
        assertTrue(bali.contains("resort"))
        assertTrue(bali.contains("lush"))
        val zen = RenderStyleTemplates.byId("zen_jepang")!!.promptRenderInggris.lowercase()
        assertTrue(zen.contains("raked"))
        assertFalse(RenderStyleTemplates.byId("minimalis")!!.formatKisaranBiaya().contains("—"))
    }

    @Test
    fun `seed json cermin kode template`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dariJson = RenderTemplateSeed.muat(context)
        assertEquals(RenderStyleTemplates.ALL.size, dariJson.size)
        RenderStyleTemplates.ALL.forEach { kode ->
            val json = dariJson.firstOrNull { it.id == kode.id }
            assertNotNull("seed JSON kehilangan ${kode.id}", json)
            assertEquals(kode.namaIndonesia, json!!.namaIndonesia)
            assertEquals(kode.paletTanamanIds, json.paletTanamanIds)
            assertEquals(kode.promptRenderInggris, json.promptRenderInggris)
        }
    }
}
