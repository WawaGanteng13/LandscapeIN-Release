package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaTanam
import com.snsnursery.landscapein.ui.session.ChatSessionSnapshot
import com.snsnursery.landscapein.ui.session.SessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.5a — Sesi chat wajib selamat dari buka-tutup aplikasi (temuan E2E Muse #1):
 * foto, keinginan, template, poligon, persetujuan render, elemen, dan zona
 * dipulihkan utuh, bukan mulai dari kosong.
 */
class SessionRestoreTest {

    /** SessionStore palsu in-memory: tanpa Android, tanpa file. */
    private class FakeSessionStore(var snapshot: ChatSessionSnapshot? = null) : SessionStore {
        var saveCount = 0
        override fun save(snapshot: ChatSessionSnapshot) {
            this.snapshot = snapshot
            saveCount++
        }
        override fun load(): ChatSessionSnapshot? = snapshot
        override fun clear() {
            snapshot = null
        }
    }

    private fun contohSnapshot() = ChatSessionSnapshot(
        keinginan = "taman minimalis rindang",
        templateIdPilih = "tropis_rimbun",
        referensiUri = "content://media/referensi.jpg",
        fotoUri = "content://media/lahan.jpg",
        backgroundType = "custom",
        polygonAreaTanam = listOf(
            TitikAreaTanam(0.1f, 0.2f),
            TitikAreaTanam(0.9f, 0.2f),
            TitikAreaTanam(0.5f, 0.9f)
        ),
        renderDisetujui = true,
        workflowStep = 7,
        yardAreaSqm = 12f,
        placedElements = listOf(
            PlacedElement(
                id = "e1",
                plant = PlantItem(
                    id = "p1", botanicalName = "Bougainvillea", commonName = "Bougenville",
                    category = PlantCategory.SHRUB_PERDU, priceIdr = 50000, currentStock = 10,
                    densityPerSqm = 4, spacingCm = 50, sunlight = SunlightRequirement.FULL_SUN,
                    floweringNotes = "-", description = "-", drawableResId = 0,
                    sampleCalculationTip = "-"
                )
            )
        ),
        daftarZonaTanam = listOf(
            ZonaTanam(id = "z1", label = "Depan")
        )
    )

    @Test
    fun `sesi chat pulih utuh setelah buka ulang`() {
        val store = FakeSessionStore(contohSnapshot())
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store
        )
        val s = vm.uiState.value

        assertEquals("taman minimalis rindang", s.keinginanChat)
        assertEquals("tropis_rimbun", s.templateTerpilihId)
        assertEquals("content://media/referensi.jpg", s.referensiUri)
        assertEquals("content://media/lahan.jpg", s.customImageUri)
        assertEquals("custom", s.backgroundType)
        assertEquals(3, s.polygonAreaTanam.size)
        assertTrue(s.renderDisetujui)
        assertEquals(7, s.currentWorkflowStep)
        assertEquals(12f, s.yardAreaSqm)
        assertEquals(listOf("e1"), s.placedElements.map { it.id })
        assertEquals(listOf("z1"), s.daftarZonaTanam.map { it.id })
    }

    @Test
    fun `perubahan tersimpan otomatis ke store`() {
        val store = FakeSessionStore()
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store
        )

        vm.setKeinginanChat("taman kering minimalis")
        vm.setWorkflowStep(4)

        val tersimpan = store.snapshot
        assertEquals("taman kering minimalis", tersimpan?.keinginan)
        assertEquals(4, tersimpan?.workflowStep)
        assertTrue(store.saveCount >= 1)
    }

    @Test
    fun `tanpa snapshot tersimpan mulai dari default`() {
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = FakeSessionStore()
        )
        val s = vm.uiState.value

        assertEquals("", s.keinginanChat)
        assertNull(s.templateTerpilihId)
        assertEquals("kosong", s.backgroundType)
    }
}
