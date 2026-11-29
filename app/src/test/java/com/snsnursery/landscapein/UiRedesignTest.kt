package com.snsnursery.landscapein

import android.graphics.Bitmap
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import com.snsnursery.landscapein.ui.chat.CONTOH_CEPAT_TAMAN
import com.snsnursery.landscapein.ui.chat.LayarPembukaShowcase
import com.snsnursery.landscapein.ui.chat.StudioEditGelapDialog
import com.snsnursery.landscapein.ui.project.DrawerProyek
import com.snsnursery.landscapein.ui.theme.MyApplicationTheme
import com.snsnursery.landscapein.ui.theme.StudioTeks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiRedesignTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `semua judul dan subjudul contoh cepat memakai bahasa Indonesia bersih`() {
        CONTOH_CEPAT_TAMAN.forEach { item ->
            assertTrue("Judul tidak bersih: ${item.judul}", StudioTeks.bersih(item.judul))
            assertTrue("Subjudul tidak bersih: ${item.subjudul}", StudioTeks.bersih(item.subjudul))
            assertTrue("Deskripsi tidak bersih: ${item.deskripsiSiapPakai}", StudioTeks.bersih(item.deskripsiSiapPakai))
        }
    }

    @Test
    fun `layar pembuka showcase tampil dan kartu contoh cepat memicu aksi`() {
        var templateDipilih = ""
        var fotoDipicu = false
        var galeriDipicu = false
        compose.setContent {
            MyApplicationTheme {
                LayarPembukaShowcase(
                    onAmbilFoto = { fotoDipicu = true },
                    onUnggahFoto = { galeriDipicu = true },
                    onBukaPapanInspirasi = {},
                    onTerapkanContoh = { templateDipilih = it.templateId }
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("layar_pembuka_showcase").assertIsDisplayed()
        compose.onNodeWithTag("chat_sapaan_ilustrasi").assertExists()
        compose.onNodeWithTag("pembuka_kamera_btn").performClick()
        compose.onNodeWithTag("pembuka_galeri_btn").performClick()
        compose.onNodeWithTag("contoh_cepat_card_tropis_bali").performClick()
        assertTrue(fotoDipicu)
        assertTrue(galeriDipicu)
        assertEquals("tropis_bali", templateDipilih)
    }

    @Test
    fun `drawer terpadu menampilkan navigasi ruang kerja dan berpindah tab`() {
        var tabTerpilih = -1
        var adminDibuka = false
        val proyek = listOf(ProjectEntity(id = "p1", clientName = "Villa Ubud", areaSqm = 20f))
        compose.setContent {
            MyApplicationTheme {
                DrawerProyek(
                    drawerState = rememberDrawerState(DrawerValue.Open),
                    daftar = proyek,
                    proyekAktifId = "p1",
                    onPilih = {},
                    onBaru = {},
                    onHapus = {},
                    onTutup = {},
                    tabAktif = 0,
                    renderDisetujui = true,
                    tampilkanAdmin = true,
                    onPilihTab = { tabTerpilih = it },
                    onBukaAdmin = { adminDibuka = true },
                    konten = { Text("KONTEN") }
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("drawer_nav_chat").assertIsDisplayed()
        compose.onNodeWithTag("drawer_nav_kanvas").assertIsDisplayed()
        compose.onNodeWithTag("drawer_nav_inspirasi").assertIsDisplayed()
        compose.onNodeWithTag("drawer_nav_katalog").assertIsDisplayed()
        compose.onNodeWithTag("drawer_nav_rab").assertIsDisplayed()
        compose.onNodeWithTag("drawer_nav_rab").performClick()
        assertEquals(4, tabTerpilih)
        compose.onNodeWithTag("drawer_nav_admin").performClick()
        assertTrue(adminDibuka)
    }

    @Test
    fun `studio edit gelap menampilkan kanvas foto gelap serta tombol undo dan selesai`() {
        val dummyBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        var selesaiDipanggil = false
        var undoDipanggil = false
        compose.setContent {
            StudioEditGelapDialog(
                bitmap = dummyBitmap,
                namaGaya = "Tropis Bali",
                sebelumBitmap = dummyBitmap,
                hotspots = emptyList(),
                selectedHotspotId = null,
                bisaUndo = true,
                bisaRedo = false,
                onUndo = { undoDipanggil = true },
                onRedo = {},
                onTapFoto = { _, _, _ -> },
                onPilihHotspotChip = {},
                onTutup = { selesaiDipanggil = true }
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("studio_edit_gelap_dialog").assertIsDisplayed()
        compose.onNodeWithText("Studio Edit Gelap").assertIsDisplayed()
        compose.onNodeWithTag("studio_gelap_foto").assertIsDisplayed()
        compose.onNodeWithTag("studio_gelap_undo").performClick()
        compose.onNodeWithTag("studio_gelap_selesai").performClick()
        assertTrue(undoDipanggil)
        assertTrue(selesaiDipanggil)
    }
}
