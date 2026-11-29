package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * U2 label AR + microcopy jujur: pintu AR bernama jelas dan gagal
 * dengan pesan, bukan diam-diam. Murni lokal: tanpa jaringan.
 */
class LabelArTest {

    @Test
    fun `ar ditolak sebelum render disetujui dengan pesan jujur`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")

        vm.toggleArCameraMode()

        assertFalse(vm.uiState.value.isArCameraMode)
        assertEquals(
            "Selesaikan render dan setujui dulu untuk buka AR.",
            vm.uiState.value.lastFeedbackMessage
        )
    }

    @Test
    fun `ar dibuka sesudah render disetujui`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")
        vm.setujuiRenderUntukUji()

        vm.toggleArCameraMode()

        assertTrue(vm.uiState.value.isArCameraMode)
    }
}
