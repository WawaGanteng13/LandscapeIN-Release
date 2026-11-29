package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.KanvasHidup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fase A.4: kanvas hidup (persiapan 3D). Murni lokal: tanpa jaringan dan
 * tanpa kunci. Parallax sensor rotation-vector di kanvas 2.5D memakai faktor
 * kedalaman per tanaman, throttle ~30Hz, berhenti saat diam, dan ada toggle.
 * Struktur data lapisan/posisi disiapkan agar bisa dipakai ulang renderer 3D.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KanvasHidupTest {

    private fun tanamanContoh(id: String, zIndex: Int, skala: Float = 1f): PlacedElement =
        PlacedElement(
            id = id,
            plant = PlantItem(
                id = "sns-gc-001",
                botanicalName = "Arachis pintoi",
                commonName = "Kacang Hias",
                category = PlantCategory.GROUND_COVER,
                priceIdr = 7500L,
                currentStock = 10,
                densityPerSqm = 20,
                spacingCm = 20,
                sunlight = SunlightRequirement.FULL_SUN,
                floweringNotes = "",
                description = "",
                drawableResId = 0,
                sampleCalculationTip = ""
            ),
            xRatio = 0.4f,
            yRatio = 0.6f,
            scale = skala,
            zIndex = zIndex
        )

    // ---- Faktor kedalaman ----

    @Test
    fun `faktor kedalaman naik per lapisan dan dijepit`() {
        assertEquals(0.35f, KanvasHidup.faktorKedalaman(0), 0.0001f)
        assertEquals(0.65f, KanvasHidup.faktorKedalaman(1), 0.0001f)
        assertEquals(1f, KanvasHidup.faktorKedalaman(2), 0.0001f)
        assertEquals(1f, KanvasHidup.faktorKedalaman(9), 0.0001f)
        assertEquals(0.35f, KanvasHidup.faktorKedalaman(-3), 0.0001f)
    }

    // ---- Offset parallax ----

    @Test
    fun `diam berarti offset nol`() {
        val (x, y) = KanvasHidup.offsetParallax(0f, 0f, 1f)
        assertEquals(0f, x, 0.0001f)
        assertEquals(0f, y, 0.0001f)
    }

    @Test
    fun `roll menggeser x dan pitch menggeser y proporsional faktor`() {
        val (xPenuh, yPenuh) = KanvasHidup.offsetParallax(0.1f, 0.1f, 1f)
        val (xDangkal, yDangkal) = KanvasHidup.offsetParallax(0.1f, 0.1f, 0.35f)
        assertEquals(-1.4f, xPenuh, 0.0001f)
        assertEquals(1.4f, yPenuh, 0.0001f)
        assertEquals(xPenuh * 0.35f, xDangkal, 0.0001f)
        assertEquals(yPenuh * 0.35f, yDangkal, 0.0001f)
        assertTrue("lapisan depan bergerak lebih jauh", kotlin.math.abs(xPenuh) > kotlin.math.abs(xDangkal))
    }

    @Test
    fun `offset dijepit ke amplitudo dan non-finite jadi nol`() {
        // x = -roll x amplitudo: roll -10 -> +140 -> jepit +14.
        // y = pitch x amplitudo: pitch 10 -> +140 -> jepit +14.
        val (x, y) = KanvasHidup.offsetParallax(10f, -10f, 1f)
        assertEquals(KanvasHidup.AMPLITUDO_MAKS_DP, x, 0.0001f)
        assertEquals(KanvasHidup.AMPLITUDO_MAKS_DP, y, 0.0001f)
        val (xn, yn) = KanvasHidup.offsetParallax(Float.NaN, Float.NaN, 1f)
        assertEquals(0f, xn, 0.0001f)
        assertEquals(0f, yn, 0.0001f)
    }

    // ---- Throttle dan diam ----

    @Test
    fun `throttle 33ms menahan kirim terlalu cepat`() {
        assertTrue(KanvasHidup.bolehKirim(100L, 0L))
        assertTrue(KanvasHidup.bolehKirim(33L, 0L))
        assertFalse(KanvasHidup.bolehKirim(32L, 0L))
        assertFalse(KanvasHidup.bolehKirim(0L, 0L))
    }

    @Test
    fun `ambang diam memisahkan gerak dan diam`() {
        assertFalse(KanvasHidup.masihBergerak(0f, 0f))
        assertFalse(KanvasHidup.masihBergerak(0.001f, 0.001f))
        assertTrue(KanvasHidup.masihBergerak(0.01f, 0f))
        assertTrue(KanvasHidup.masihBergerak(0f, -0.01f))
    }

    // ---- Scene siap 3D ----

    @Test
    fun `scene 3D memetakan semua elemen dengan z dan faktor`() {
        val elements = listOf(
            tanamanContoh("a", 0),
            tanamanContoh("b", 1, 1.2f),
            tanamanContoh("c", 2),
        )
        val scene = KanvasHidup.keSceneSiap3D(elements)
        assertEquals(3, scene.size)
        assertEquals("a", scene[0].id)
        assertEquals(0f, scene[0].z, 0.0001f)
        assertEquals(0.5f, scene[1].z, 0.0001f)
        assertEquals(1f, scene[2].z, 0.0001f)
        assertEquals(0.35f, scene[0].faktorKedalaman, 0.0001f)
        assertEquals(0.65f, scene[1].faktorKedalaman, 0.0001f)
        assertEquals(1f, scene[2].faktorKedalaman, 0.0001f)
        assertEquals(0.4f, scene[0].xRatio, 0.0001f)
        assertEquals(0.6f, scene[0].yRatio, 0.0001f)
        assertEquals(1.2f, scene[1].skala, 0.0001f)
        assertEquals(emptyList<com.snsnursery.landscapein.ui.ai.SceneNode3D>(), KanvasHidup.keSceneSiap3D(emptyList()))
    }

    // ---- Toggle ViewModel ----

    @Test
    fun `toggle kanvas hidup berbalik tiap tekan`() {
        val vm = LandscapeViewModel()
        assertFalse(vm.uiState.value.kanvasHidupAktif)
        vm.toggleKanvasHidup()
        assertTrue(vm.uiState.value.kanvasHidupAktif)
        vm.toggleKanvasHidup()
        assertFalse(vm.uiState.value.kanvasHidupAktif)
    }
}
