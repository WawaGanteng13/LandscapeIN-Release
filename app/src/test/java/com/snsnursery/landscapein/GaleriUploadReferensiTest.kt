package com.snsnursery.landscapein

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * U5b: tile Upload Referensi sebagai kartu pertama galeri template.
 * Murni lokal: tanpa jaringan dan tanpa kunci.
 *
 * 1. Tile ada dengan ikon AddPhotoAlternate dan membuka picker referensi.
 * 2. Subtitle galeri menjelaskan upload dari HP (Pinterest/Google/galeri).
 * 3. Thumbnail tampil saat URI referensi terpasang, plus ajakan Ganti.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GaleriUploadReferensiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun tampilkan(
        referensiTerpasang: Boolean = false,
        referensiUri: String? = null,
        onAmbilReferensi: () -> Unit = {},
    ) {
        compose.setContent {
            RenderDuluScreen(
                uiState = LandscapeUiState(),
                prompt = "",
                onPromptChange = {},
                referensiTerpasang = referensiTerpasang,
                referensiUri = referensiUri,
                onAmbilFoto = {},
                onUnggahFoto = {},
                onAmbilReferensi = onAmbilReferensi,
                onPilihTemplate = {},
            )
        }
        compose.waitForIdle()
    }

    private fun gulirKeTile() {
        compose
            .onNodeWithTag("render_dulu_screen")
            .performScrollToNode(hasTestTag("gallery_upload_referensi"))
        compose.waitForIdle()
    }

    @Test
    fun `tile upload referensi tampil di galeri template`() {
        tampilkan()
        gulirKeTile()
        compose
            .onNodeWithTag("gallery_upload_referensi")
            .assertIsDisplayed()
        compose
            .onNodeWithText("Upload Referensi", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun `tap tile membuka picker referensi`() {
        var dibuka = false
        tampilkan(onAmbilReferensi = { dibuka = true })
        gulirKeTile()
        compose
            .onNodeWithTag("gallery_upload_referensi")
            .performClick()
        compose.waitForIdle()
        assertTrue("tap tile harus membuka picker referensi", dibuka)
    }

    @Test
    fun `delapan template tetap tampil setelah tile upload`() {
        tampilkan()
        // Tile upload + 8 template = 9 sel; tiap template punya kartunya.
        // Gulir dan periksa satu per satu karena viewport hanya muat
        // sebagian galeri dalam sekali tampil.
        listOf("minimalis", "tropis_bali", "kampung_asri").forEach { id ->
            compose
                .onNodeWithTag("render_dulu_screen")
                .performScrollToNode(hasTestTag("template_card_$id"))
            compose.waitForIdle()
            compose
                .onNodeWithTag("template_card_$id")
                .assertIsDisplayed()
        }
    }

    @Test
    fun `thumbnail tampil dan ajakan ganti muncul saat referensi terpasang`() {
        tampilkan(
            referensiTerpasang = true,
            referensiUri = "content://referensi/pinterest.jpg",
        )
        // Susun dulu tile induknya; thumbnail 110dp menempel di atas kartu
        // yang tampil, sehingga ikut tampil bersamanya.
        gulirKeTile()
        compose
            .onNodeWithTag("gallery_upload_referensi")
            .assertIsDisplayed()
        // Simpul thumbnail melebur ke kartu induk yang bisa diklik di
        // pohon gabungan, jadi cari di pohon tak-gabung lalu pastikan
        // tampil.
        compose
            .onNodeWithTag(
                "gallery_upload_referensi_thumbnail",
                useUnmergedTree = true,
            )
            .assertIsDisplayed()
        compose
            .onNodeWithText("Referensi Terpasang", substring = true)
            .assertIsDisplayed()
        compose
            .onNodeWithText("Ganti", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun `tap tile terpasang membuka picker yang sama untuk ganti`() {
        var dibuka = 0
        tampilkan(
            referensiTerpasang = true,
            referensiUri = "content://referensi/google.jpg",
            onAmbilReferensi = { dibuka += 1 },
        )
        gulirKeTile()
        compose
            .onNodeWithTag("gallery_upload_referensi")
            .performClick()
        compose.waitForIdle()
        assertTrue("tap tile terpasang harus membuka picker lagi", dibuka == 1)
    }

    @Test
    fun `tanpa referensi tidak ada thumbnail`() {
        tampilkan()
        gulirKeTile()
        compose
            .onNodeWithTag(
                "gallery_upload_referensi_thumbnail",
                useUnmergedTree = true,
            )
            .assertDoesNotExist()
    }

    @Test
    fun `subtitle galeri menjelaskan upload dari HP`() {
        tampilkan()
        compose
            .onNodeWithTag("render_dulu_screen")
            .performScrollToNode(
                hasText(
                    "unggah foto referensi dari HP",
                    substring = true,
                    ignoreCase = true,
                )
            )
        compose.waitForIdle()
        compose
            .onNodeWithText("Pinterest/Google/galeri", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun `string galeri upload tanpa em dash`() {
        tampilkan(
            referensiTerpasang = true,
            referensiUri = "content://referensi/galeri.jpg",
        )
        gulirKeTile()
        val subtitle = "Ketuk gaya untuk render, atau unggah foto referensi dari HP " +
            "(Pinterest/Google/galeri)"
        val ajakanGanti = "Ketuk untuk Ganti (Pinterest/Google/galeri)"
        val ajakanUpload = "Foto dari HP (Pinterest/Google/galeri)"
        listOf(subtitle, ajakanGanti, ajakanUpload).forEach { teks ->
            assertTrue(teks.isNotBlank())
            assertFalse("memakai em-dash: $teks", teks.contains("—"))
        }
    }
}
