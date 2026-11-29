package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.snsnursery.landscapein.ui.theme.AsetUi
import com.snsnursery.landscapein.ui.theme.EmptyState
import com.snsnursery.landscapein.ui.theme.GambarAset
import com.snsnursery.landscapein.ui.theme.LatarGaya
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * UI-refresh batch-1: loader aset + ilustrasi EmptyState + thumbnail
 * gaya + latar adaptif. Visual saja; logika tak tersentuh. RED dulu.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiRefreshTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `uri aset format android asset`() {
        assertEquals(
            "file:///android_asset/ui/empty-chat.jpg",
            AsetUi.gambarUri(AsetUi.EMPTY_CHAT)
        )
    }

    @Test
    fun `thumb gaya petakan empat fallback null`() {
        assertEquals(AsetUi.STYLE_MINIMALIS, AsetUi.thumbUntukGaya("minimalis"))
        assertEquals(AsetUi.STYLE_TROPIS, AsetUi.thumbUntukGaya("tropis_bali"))
        assertEquals(AsetUi.STYLE_ZEN, AsetUi.thumbUntukGaya("zen_jepang"))
        assertEquals(AsetUi.STYLE_KERING, AsetUi.thumbUntukGaya("kering_xeric"))
        // Id dialog (GardenStyleTemplate) ikut terpetakan.
        assertEquals(AsetUi.STYLE_MINIMALIS, AsetUi.thumbUntukGaya("style_modern"))
        assertEquals(AsetUi.STYLE_TROPIS, AsetUi.thumbUntukGaya("style_tropical"))
        assertEquals(AsetUi.STYLE_ZEN, AsetUi.thumbUntukGaya("style_zen"))
        assertEquals(AsetUi.STYLE_KERING, AsetUi.thumbUntukGaya("style_mediterranean"))
        assertNull(AsetUi.thumbUntukGaya("gaya_tak_ada"))
        assertNull(AsetUi.thumbUntukGaya(null))
    }

    @Test
    fun `kunci cache stabil per gaya`() {
        assertEquals(
            AsetUi.kunciCache("minimalis"),
            AsetUi.kunciCache("minimalis")
        )
        assertEquals("gaya:minimalis", AsetUi.kunciCache("minimalis"))
    }

    @Test
    fun `gambar aset tampil tanpa crash`() {
        compose.setContent {
            GambarAset(nama = AsetUi.EMPTY_CHAT, tag = "uji_gambar")
        }
        compose.onNodeWithTag("uji_gambar").assertIsDisplayed()
    }

    @Test
    fun `empty state ilustrasi ganti ikon`() {
        compose.setContent {
            EmptyState(
                title = "Kosong",
                message = "Belum ada isi.",
                actionLabel = "Tambah",
                onAction = {},
                ilustrasi = AsetUi.EMPTY_CHAT
            )
        }
        compose.onNodeWithTag("state_empty").assertIsDisplayed()
        compose.onNodeWithTag("state_empty_ilustrasi").assertIsDisplayed()
    }

    @Test
    fun `empty state tanpa ilustrasi tetap ikon lama`() {
        compose.setContent {
            EmptyState(
                title = "Kosong",
                message = "Belum ada isi.",
                actionLabel = "Tambah",
                onAction = {}
            )
        }
        compose.onNodeWithTag("state_empty").assertIsDisplayed()
        compose.onNodeWithTag("state_empty_ikon").assertIsDisplayed()
    }

    @Test
    fun `latar gaya dikenal tampil fallback aman`() {
        var gaya by androidx.compose.runtime.mutableStateOf<String?>("minimalis")
        compose.setContent {
            LatarGaya(styleId = gaya, tag = "uji_latar")
        }
        compose.onNodeWithTag("uji_latar").assertIsDisplayed()
        gaya = "gaya_tak_ada"
        compose.waitForIdle()
        compose.onNodeWithTag("uji_latar").assertIsDisplayed()
    }
}
