package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.snsnursery.landscapein.ui.ai.FotoCheck
import com.snsnursery.landscapein.ui.camera.DialogFotoBuruk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane 3 — UI gerbang foto fail-closed: tidak ada tombol override
 * "Pakai saja" untuk orang maupun gagal-deteksi; penggantinya arahan
 * blur/crop/ambil ulang. Murni lokal: tanpa jaringan dan tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhotoGateUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun tampilkan(hasil: FotoCheck.Hasil) {
        compose.setContent {
            DialogFotoBuruk(
                hasil = hasil,
                onAmbilUlang = {},
                onPakaiSaja = {},
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun `dialog orang tanpa tombol pakai saja`() {
        tampilkan(FotoCheck.Hasil(false, FotoCheck.Alasan.ADA_ORANG))

        compose.onNodeWithTag("dialog_foto_buruk").assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_pakai_btn").assertDoesNotExist()
        compose.onNodeWithText("Pakai saja").assertDoesNotExist()
    }

    @Test
    fun `dialog orang menawarkan ambil ulang dan remediasi`() {
        tampilkan(FotoCheck.Hasil(false, FotoCheck.Alasan.ADA_ORANG))

        compose.onNodeWithTag("foto_buruk_ulang_btn").assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_remediasi").assertIsDisplayed()
        compose.onNodeWithText("blur", substring = true, ignoreCase = true).assertIsDisplayed()
    }

    @Test
    fun `dialog gagal deteksi tanpa tombol pakai saja`() {
        tampilkan(FotoCheck.Hasil(false, FotoCheck.Alasan.DATA_TIDAK_VALID))

        compose.onNodeWithTag("dialog_foto_buruk").assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_pakai_btn").assertDoesNotExist()
        compose.onNodeWithText("Pakai saja").assertDoesNotExist()
        compose.onNodeWithTag("foto_buruk_ulang_btn").assertIsDisplayed()
    }

    @Test
    fun `dialog cacat kualitas masih boleh pakai saja`() {
        tampilkan(FotoCheck.Hasil(false, FotoCheck.Alasan.TERLALU_GELAP))

        compose.onNodeWithTag("dialog_foto_buruk").assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_pakai_btn").assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_remediasi").assertDoesNotExist()
    }
}
