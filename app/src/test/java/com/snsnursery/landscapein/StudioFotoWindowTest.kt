package com.snsnursery.landscapein

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.ai.RenderDuluScreen
import com.snsnursery.landscapein.ui.components.WorkflowStepperBar
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Rombak studio Render-dulu: satu window foto berisi ambil, unggah, dan
 * tandai, plus bilah alur tiga tahap. Murni lokal: tanpa jaringan,
 * tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StudioFotoWindowTest {

    @get:Rule
    val compose = createComposeRule()

    private fun tampilkanStudio() {
        compose.setContent {
            RenderDuluScreen(
                uiState = LandscapeUiState(),
                prompt = "",
                onPromptChange = {},
                referensiTerpasang = false,
                onAmbilFoto = {},
                onUnggahFoto = {},
                onAmbilReferensi = {},
                onPilihTemplate = {},
            )
        }
        compose.waitForIdle()
    }

    private fun gulirKe(tag: String) {
        compose
            .onNodeWithTag("render_dulu_screen")
            .performScrollToNode(hasTestTag(tag))
        compose.waitForIdle()
    }

    @Test
    fun `satu window foto berisi ambil unggah dan tandai`() {
        tampilkanStudio()
        gulirKe("cta_foto_lahan")
        compose.onNodeWithTag("render_dulu_photo_state").assertExists()
        compose.onNodeWithTag("cta_foto_lahan").assertIsDisplayed()
        compose.onNodeWithTag("cta_upload_lahan").assertIsDisplayed()
        compose.onNodeWithTag("area_tanam_editor").assertExists()
        compose.onNodeWithTag("area_tanam_tandai_btn").assertExists()
    }

    @Test
    fun `label tombol memakai bahasa Indonesia`() {
        tampilkanStudio()
        gulirKe("cta_upload_lahan")
        compose
            .onNodeWithTag("cta_foto_lahan")
            .assert(hasText("Foto Lahan", substring = true))
        compose
            .onNodeWithTag("cta_upload_lahan")
            .assert(hasText("Unggah", substring = true))
    }

    @Test
    fun `tombol render dan hint tampil dalam satu layar`() {
        tampilkanStudio()
        gulirKe("render_dulu_cta_render")
        compose
            .onNodeWithTag("render_dulu_cta_render")
            .assert(hasText("Render Taman", substring = true))
        compose.onNodeWithTag("render_dulu_cta_hint").assertIsDisplayed()
    }

    @Test
    fun `bilah alur tiga tahap tampil dan bisa diketuk`() {
        var dipilih = -1
        compose.setContent {
            WorkflowStepperBar(currentStep = 2, onStepSelected = { dipilih = it })
        }
        compose.waitForIdle()
        compose.onNodeWithTag("workflow_stepper_bar").assertIsDisplayed()
        compose.onNodeWithTag("step_chip_1").assertIsDisplayed()
        compose.onNodeWithTag("step_chip_2").assertIsDisplayed()
        compose.onNodeWithTag("step_chip_3").assertIsDisplayed()
        compose.onNodeWithText("Foto", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Rancang", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Wujudkan", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("step_chip_2").performClick()
        compose.waitForIdle()
        assertEquals(6, dipilih)
    }
}
