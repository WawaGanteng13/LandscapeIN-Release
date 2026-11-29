package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.session.ChatSessionSnapshot
import com.snsnursery.landscapein.ui.session.RenderHistoryStore
import com.snsnursery.landscapein.ui.session.RenderPngStore
import com.snsnursery.landscapein.ui.session.RenderTersimpan
import com.snsnursery.landscapein.ui.session.SessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * D10 — Kill-app restore: force-stop + relaunch membuka kanvas kembali.
 * RED: riwayat file (history.json + PNG) tanpa SessionStore harus tetap
 * memulihkan renderDisetujui + riwayatRender sehingga tab Kanvas terbuka.
 * Kuota 0: bitmap sintetis 2x2, tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KillAppRestoreTest {

    private class FakeRenderHistory : RenderHistoryStore {
        var daftar: List<RenderTersimpan> = emptyList()
        override fun simpan(daftar: List<RenderTersimpan>) {
            this.daftar = daftar
        }
        override fun muat(): List<RenderTersimpan> = daftar
        override fun hapus() {
            daftar = emptyList()
        }
    }

    private class FakeRenderPngStore : RenderPngStore {
        val tersimpan = mutableMapOf<String, Bitmap>()
        override fun simpan(nama: String, bitmap: Bitmap) {
            tersimpan[nama] = bitmap
        }
        override fun muat(nama: String): Bitmap? = tersimpan[nama]
        override fun hapus(nama: String) {
            tersimpan.remove(nama)
        }
        override fun hapusSemua() {
            tersimpan.clear()
        }
    }

    private fun bitmapUji(warna: Int = android.graphics.Color.GREEN): Bitmap =
        Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply { eraseColor(warna) }

    @Test
    fun `kill app tanpa sessionStore riwayat file membuka gate kanvas`() {
        val png = FakeRenderPngStore()
        val hist = FakeRenderHistory()
        // Sesi 1: render + setuju (tanpa sessionStore, seperti produksi kini).
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            renderPngStore = png,
            renderHistory = hist
        )
        vm.catatHasilRender(Uri.parse("content://media/lahan.jpg"), "tropis_bali", bitmapUji())
        vm.setujuiRenderUntukUji()

        // Kill-app = VM baru, SavedStateHandle kosong, store file sama.
        val vmBaru = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            renderPngStore = png,
            renderHistory = hist
        )

        assertNotNull("riwayat pulih dari berkas", vmBaru.ambilRenderTerakhir())
        assertTrue(
            "gate kanvas terbuka pasca kill-app",
            vmBaru.tabTersedia(LandscapeViewModel.TAB_KANVAS)
        )
    }

    @Test
    fun `kill app dengan sessionStore foto elemen approval pulih`() {
        var snap: ChatSessionSnapshot? = null
        val store = object : SessionStore {
            override fun save(snapshot: ChatSessionSnapshot) {
                snap = snapshot
            }
            override fun load(): ChatSessionSnapshot? = snap
            override fun clear() {
                snap = null
            }
        }
        val png = FakeRenderPngStore()
        val hist = FakeRenderHistory()
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store,
            renderPngStore = png,
            renderHistory = hist
        )
        vm.selectBackground("custom", "content://media/lahan.jpg")
        vm.catatHasilRender(Uri.parse("content://media/lahan.jpg"), "tropis_bali", bitmapUji())
        vm.setujuiRenderUntukUji()

        val vmBaru = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store,
            renderPngStore = png,
            renderHistory = hist
        )
        val s = vmBaru.uiState.value

        assertTrue("approval pulih", s.renderDisetujui)
        assertEquals("content://media/lahan.jpg", s.customImageUri)
        assertNotNull("riwayat pulih", vmBaru.ambilRenderTerakhir())
        assertTrue("kanvas terbuka", vmBaru.tabTersedia(LandscapeViewModel.TAB_KANVAS))
    }

    @Test
    fun `tanpa file apapun kanvas tetap terkunci perilaku lama`() {
        val vmBaru = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            renderPngStore = FakeRenderPngStore(),
            renderHistory = FakeRenderHistory()
        )
        assertTrue(
            "kanvas terkunci saat tak ada riwayat",
            !vmBaru.tabTersedia(LandscapeViewModel.TAB_KANVAS)
        )
    }
}
