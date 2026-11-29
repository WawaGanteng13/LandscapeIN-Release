package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.data.model.UserRole
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * G2 — Simulasi process-death ala "Don't keep activities" murni JVM:
 * status ditulis ke SavedStateHandle di tiap setter, lalu ViewModel baru
 * yang dibangun dari salinan handle harus memulihkan status yang sama.
 */
class ViewModelProcessDeathTest {

    /** Tiru kematian proses: salin isi handle lama ke handle baru yang kosong. */
    private fun killAndRecreate(handle: SavedStateHandle): SavedStateHandle {
        val snapshot = mutableMapOf<String, Any?>()
        for (key in handle.keys()) {
            snapshot[key] = handle.get<Any?>(key)
        }
        return SavedStateHandle(snapshot)
    }

    @Test
    fun `status sesi pulih setelah process death`() {
        val handle = SavedStateHandle()
        val vm1 = LandscapeViewModel(savedStateHandle = handle)

        vm1.setWorkflowStep(8)
        vm1.setUserRole(UserRole.SAAS_TENANT)
        vm1.setYardAreaSqm(25f)
        vm1.selectBackground("custom", "content://foto/lahan.jpg")
        vm1.toggleDrainageLayer(false)

        val vm2 = LandscapeViewModel(savedStateHandle = killAndRecreate(handle))
        val restored = vm2.uiState.value

        assertEquals(8, restored.currentWorkflowStep)
        assertEquals(UserRole.SAAS_TENANT, restored.currentUserRole)
        assertEquals(25f, restored.yardAreaSqm)
        assertEquals("custom", restored.backgroundType)
        assertEquals("content://foto/lahan.jpg", restored.customImageUri)
        assertFalse(restored.includeDrainageLayer)
        // Quotation dihitung ulang dari nilai yang dipulihkan — tidak nol.
        assertNotNull(restored.quotationSummary)
    }

    @Test
    fun `default tetap sama bila tidak ada status tersimpan`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        val state = vm.uiState.value

        assertEquals(6, state.currentWorkflowStep)
        assertEquals(UserRole.CLIENT, state.currentUserRole)
        assertEquals(8.5f, state.yardAreaSqm)
        assertEquals("kosong", state.backgroundType)
    }

    @Test
    fun `nilai di-clamp konsisten sebelum dan sesudah restore`() {
        val handle = SavedStateHandle()
        val vm1 = LandscapeViewModel(savedStateHandle = handle)
        vm1.setYardAreaSqm(9999f)
        vm1.setWorkflowStep(99)

        val vm2 = LandscapeViewModel(savedStateHandle = killAndRecreate(handle))
        assertEquals(250.0f, vm2.uiState.value.yardAreaSqm)
        assertEquals(10, vm2.uiState.value.currentWorkflowStep)
    }
}
