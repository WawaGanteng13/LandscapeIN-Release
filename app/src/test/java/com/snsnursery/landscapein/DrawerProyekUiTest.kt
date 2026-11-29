package com.snsnursery.landscapein

import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import com.snsnursery.landscapein.ui.project.DrawerProyek
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Folder proyek drawer ala Gemini mobile: daftar, pilih, baru, hapus.
 * Murni UI (klik memanggil callback). Kuota 0, tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DrawerProyekUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val dua = listOf(
        ProjectEntity(id = "p1", clientName = "Bpk Andi", areaSqm = 8.5f),
        ProjectEntity(id = "p2", clientName = "Ibu Maya", areaSqm = 16f)
    )

    private fun tampilkan(
        daftar: List<ProjectEntity> = dua,
        aktif: String = "p1",
        onPilih: (String) -> Unit = {},
        onBaru: (String) -> Unit = {},
        onHapus: (String) -> Unit = {},
        onTutup: () -> Unit = {}
    ) {
        compose.setContent {
            DrawerProyek(
                drawerState = rememberDrawerState(DrawerValue.Open),
                daftar = daftar,
                proyekAktifId = aktif,
                onPilih = onPilih,
                onBaru = onBaru,
                onHapus = onHapus,
                onTutup = onTutup,
                konten = { Text("KONTEN-UJI") }
            )
        }
    }

    @Test
    fun daftar_tampil_dan_pilih_memanggil_id() {
        var dipilih: String? = null
        tampilkan(onPilih = { dipilih = it })
        compose.onNodeWithText("Bpk Andi").assertIsDisplayed()
        compose.onNodeWithText("Ibu Maya").assertIsDisplayed()
        compose.onNodeWithTag("drawer_proyek_item_p2").performClick()
        assertEquals("p2", dipilih)
    }

    @Test
    fun buat_baru_mengirim_nama() {
        var baru: String? = null
        tampilkan(onBaru = { baru = it })
        compose.onNodeWithTag("drawer_proyek_nama").performTextInput("Bpk Budi")
        compose.onNodeWithTag("drawer_proyek_baru").performClick()
        assertEquals("Bpk Budi", baru)
    }

    @Test
    fun hapus_mengirim_id() {
        var hapus: String? = null
        tampilkan(onHapus = { hapus = it })
        compose.onNodeWithTag("drawer_proyek_hapus_p1").performClick()
        assertEquals("p1", hapus)
    }

    @Test
    fun kosong_menampilkan_ajakan() {
        tampilkan(daftar = emptyList())
        compose.onNodeWithText("Belum ada proyek. Buat yang pertama di atas.").assertIsDisplayed()
    }
}
