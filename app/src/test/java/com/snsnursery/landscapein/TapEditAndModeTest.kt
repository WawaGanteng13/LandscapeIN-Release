package com.snsnursery.landscapein

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.ExperienceMode
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.SumberInspirasi
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.chat.TapEditRenderHelper
import com.snsnursery.landscapein.ui.components.AlurTerpanduHelper
import com.snsnursery.landscapein.ui.components.LangkahTerpandu
import com.snsnursery.landscapein.ui.consult.WhatsappHelper
import com.snsnursery.landscapein.ui.theme.StudioTeks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Uji unit untuk Tap-to-Select edit pada foto render, Alur Terpandu 5 Langkah,
 * peralihan Mode Pemula / Mitra tanpa reset state, resolver WhatsApp PDF,
 * serta kebersihan bahasa Indonesia di seluruh label baru (StudioTeks).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TapEditAndModeTest {

    private val repo = SnsNurseryRepository()

    @Test
    fun `hotspot dibangun dari identifikasi dan hit test memilih kotak paling tepat`() {
        val plantA = repo.getPlantById("sns-gc-001")!!
        val plantB = repo.getPlantById("sns-sh-001") ?: repo.getAllInternalPlants()[1]
        val hasilIdentifikasi = listOf(
            IdentifikasiCocok.HasilCocok(
                plant = plantA,
                confidence = 0.94,
                bbox = IdentifikasiCocok.Bbox(100, 500, 350, 850)
            ),
            IdentifikasiCocok.HasilCocok(
                plant = plantB,
                confidence = 0.90,
                bbox = IdentifikasiCocok.Bbox(600, 450, 900, 850)
            )
        )
        val placed = listOf(
            PlacedElement(id = "el-1", plant = plantA, xRatio = 0.22f, yRatio = 0.67f)
        )

        val hotspots = TapEditRenderHelper.buatHotspots(hasilIdentifikasi, placed)
        assertEquals(2, hotspots.size)
        assertEquals("el-1", hotspots[0].placedElementId)

        val hitA = TapEditRenderHelper.cariHotspotDiTap(0.22f, 0.68f, hotspots)
        assertNotNull(hitA)
        assertEquals(plantA.id, hitA?.plant?.id)

        val hitB = TapEditRenderHelper.cariHotspotDiTap(0.75f, 0.65f, hotspots)
        assertNotNull(hitB)
        assertEquals(plantB.id, hitB?.plant?.id)

        val miss = TapEditRenderHelper.cariHotspotDiTap(0.50f, 0.10f, hotspots)
        assertNull(miss)

        val mask = TapEditRenderHelper.buatMaskArea(200, 200, hitA, null)
        assertEquals(200, mask.width)
        assertEquals(200, mask.height)
        assertEquals(android.graphics.Color.WHITE, mask.getPixel(44, 136))
    }

    @Test
    fun `alur terpandu lima langkah mengikuti state nyata`() {
        val kosong = LandscapeUiState(backgroundType = "kosong")
        assertEquals(LangkahTerpandu.FOTO_INSPIRASI, AlurTerpanduHelper.tentukanLangkahAktif(kosong))

        val punyaFoto = kosong.copy(backgroundType = "custom", customImageUri = "content://foto/1.jpg")
        assertEquals(LangkahTerpandu.RENDER_EDIT, AlurTerpanduHelper.tentukanLangkahAktif(punyaFoto))

        val plant = repo.getAllInternalPlants().first()
        val identifikasiPending = punyaFoto.copy(
            renderDisetujui = true,
            identifikasi = listOf(
                IdentifikasiCocok.HasilCocok(plant, 0.92)
            ),
            identifikasiTerkunci = null
        )
        assertEquals(LangkahTerpandu.IDENTIFIKASI, AlurTerpanduHelper.tentukanLangkahAktif(identifikasiPending))

        val diKanvas = identifikasiPending.copy(
            identifikasi = emptyList(),
            tabAktif = LandscapeViewModel.TAB_KANVAS
        )
        assertEquals(LangkahTerpandu.KANVAS_AR, AlurTerpanduHelper.tentukanLangkahAktif(diKanvas))

        val diPenawaran = diKanvas.copy(tabAktif = LandscapeViewModel.TAB_PENAWARAN)
        assertEquals(LangkahTerpandu.RAB_KIRIM, AlurTerpanduHelper.tentukanLangkahAktif(diPenawaran))
    }

    @Test
    fun `ganti mode pemula dan mitra tidak menghapus proyek dan penawaran`() {
        val savedState = SavedStateHandle()
        val vm = LandscapeViewModel(savedStateHandle = savedState)
        vm.selectBackground("custom", "content://foto/halaman.jpg")
        vm.setujuiRenderUntukUji()
        val plant = repo.getAllInternalPlants().first()
        vm.addPlantToCanvas(plant)

        val countBefore = vm.uiState.value.placedElements.size
        assertEquals(1, countBefore)

        vm.setExperienceMode(ExperienceMode.MITRA)
        assertEquals(ExperienceMode.MITRA, vm.uiState.value.experienceMode)
        assertEquals(countBefore, vm.uiState.value.placedElements.size)
        assertEquals("content://foto/halaman.jpg", vm.uiState.value.customImageUri)

        vm.setExperienceMode(ExperienceMode.PEMULA)
        assertEquals(ExperienceMode.PEMULA, vm.uiState.value.experienceMode)
        assertEquals(countBefore, vm.uiState.value.placedElements.size)

        vm.tandaiPenawaranTerkirim()
        assertNotNull(vm.uiState.value.quotationSentAtMillis)
    }

    @Test
    fun `resolver whatsapp dan seluruh label baru bersih dari kata terlarang`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(WhatsappHelper.resolveWhatsappPackage(context.packageManager))

        LangkahTerpandu.values().forEach { step ->
            assertTrue("Judul tidak bersih: ${step.judul}", StudioTeks.bersih(step.judul))
            assertTrue("Ajakan tidak bersih: ${step.ajakan}", StudioTeks.bersih(step.ajakan))
        }
        ExperienceMode.values().forEach { mode ->
            assertTrue("Label mode tidak bersih: ${mode.label}", StudioTeks.bersih(mode.label))
            assertTrue("ShortLabel mode tidak bersih: ${mode.shortLabel}", StudioTeks.bersih(mode.shortLabel))
            assertTrue("Subtitle mode tidak bersih: ${mode.subtitle}", StudioTeks.bersih(mode.subtitle))
        }
        SumberInspirasi.values().forEach { src ->
            assertTrue("Label sumber tidak bersih: ${src.label}", StudioTeks.bersih(src.label))
        }
    }
}
