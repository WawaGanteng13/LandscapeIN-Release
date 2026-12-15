package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.snsnursery.landscapein.ui.camera.DialogFotoBuruk
import com.snsnursery.landscapein.ui.ai.FotoCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fase 2 gerbang foto: dialog jujur saat foto ditolak (ambil ulang
 * atau pakai saja). Murni lokal: tanpa jaringan dan tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DialogFotoBurukTest {

    @get:Rule
    val compose = createComposeRule()

    private fun tampilkan(
        hasil: FotoCheck.Hasil = FotoCheck.Hasil(false, FotoCheck.Alasan.TERLALU_GELAP),
        onAmbilUlang: () -> Unit = {},
        onPakaiSaja: () -> Unit = {},
    ) {
        compose.setContent {
            DialogFotoBuruk(
                hasil = hasil,
                onAmbilUlang = onAmbilUlang,
                onPakaiSaja = onPakaiSaja,
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun `dialog tampil alasan dan dua aksi`() {
        tampilkan()

        compose.onNodeWithTag("dialog_foto_buruk").assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_ulang_btn").assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_pakai_btn").assertIsDisplayed()
    }

    @Test
    fun `ambil ulang dan pakai saja memanggil callback masing-masing`() {
        var ulang = 0
        var pakai = 0
        tampilkan(onAmbilUlang = { ulang++ }, onPakaiSaja = { pakai++ })

        compose.onNodeWithTag("foto_buruk_ulang_btn").performClick()
        assertEquals(1, ulang)
        assertEquals(0, pakai)

        compose.onNodeWithTag("foto_buruk_pakai_btn").performClick()
        assertEquals(1, ulang)
        assertEquals(1, pakai)
    }

    @Test
    fun `dialog orang tanpa override, tawarkan ambil ulang dan remediasi`() {
        tampilkan(hasil = FotoCheck.Hasil(false, FotoCheck.Alasan.ADA_ORANG))

        compose.onNodeWithTag("dialog_foto_buruk").assertIsDisplayed()
        compose.onNodeWithText("Minta orang menjauh", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_ulang_btn").assertIsDisplayed()
        compose.onNodeWithTag("foto_buruk_pakai_btn").assertDoesNotExist()
        compose.onNodeWithTag("foto_buruk_remediasi").assertIsDisplayed()
    }
}
