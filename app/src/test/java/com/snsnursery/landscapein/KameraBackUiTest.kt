package com.snsnursery.landscapein

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.snsnursery.landscapein.ui.camera.LapisanKamera
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T2 fix — regresi wiring kamera-back: SATU flag menggerakkan gerbang
 * render DAN BackHandler. GAGAL pada kode belah-dua (layar tetap tampil
 * setelah back); HIJAU dengan sumber-tunggal. Tanpa Activity (aman dari
 * ARCore), tanpa CameraX (slot konten palsu).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KameraBackUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `back saat kamera aktif memanggil kembali dan menutup layar`() {
        var aktif by mutableStateOf(true)
        var kembali = 0
        var dispatcher: OnBackPressedDispatcher? = null
        compose.setContent {
            dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            LapisanKamera(
                kameraAktif = aktif,
                onKembali = { kembali++; aktif = false },
                kontenKamera = { Text("KONTEN-KAMERA-UJI") }
            )
        }
        compose.onNodeWithText("KONTEN-KAMERA-UJI").assertIsDisplayed()

        compose.runOnUiThread { dispatcher!!.onBackPressed() }
        compose.waitForIdle()

        assertEquals(1, kembali)
        compose.onAllNodesWithText("KONTEN-KAMERA-UJI").assertCountEquals(0)
    }

    @Test
    fun `tanpa flag kamera tidak ada konten`() {
        compose.setContent {
            LapisanKamera(
                kameraAktif = false,
                onKembali = {},
                kontenKamera = { Text("KONTEN-KAMERA-UJI") }
            )
        }

        compose.onAllNodesWithText("KONTEN-KAMERA-UJI").assertCountEquals(0)
    }
}
