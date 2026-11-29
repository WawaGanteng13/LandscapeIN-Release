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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T3 — Persistensi render: kill app lalu render kembali.
 * Riwayat render (maks 3) disimpan sebagai PNG file internal + metadata
 * di snapshot sesi; restore baca PNG kembali jadi Bitmap saat start.
 * Kuota 0: tanpa jaringan, bitmap 2x2 sintetis.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RenderPersistTest {

    /** SessionStore palsu in-memory: tanpa file, tanpa Android. */
    private class FakeSessionStore(var snapshot: ChatSessionSnapshot? = null) : SessionStore {
        override fun save(snapshot: ChatSessionSnapshot) {
            this.snapshot = snapshot
        }
        override fun load(): ChatSessionSnapshot? = snapshot
        override fun clear() {
            snapshot = null
        }
    }

    /** RenderHistoryStore palsu in-memory. */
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

    /** RenderPngStore palsu in-memory: tanpa file, tanpa Android. */
    private class FakeRenderPngStore : RenderPngStore {
        val tersimpan = mutableMapOf<String, Bitmap>()
        var hapusSemuaCount = 0

        override fun simpan(nama: String, bitmap: Bitmap) {
            tersimpan[nama] = bitmap
        }

        override fun muat(nama: String): Bitmap? = tersimpan[nama]

        override fun hapus(nama: String) {
            tersimpan.remove(nama)
        }

        override fun hapusSemua() {
            tersimpan.clear()
            hapusSemuaCount++
        }
    }

    private fun bitmapUji(warna: Int = android.graphics.Color.RED): Bitmap =
        Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply { eraseColor(warna) }

    @Test
    fun `catat render menyimpan PNG + restore kembali setelah start ulang`() {
        val png = FakeRenderPngStore()
        val store = FakeSessionStore()
        val hist = FakeRenderHistory()
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store,
            renderPngStore = png,
            renderHistory = hist
        )

        vm.catatHasilRender(Uri.parse("content://media/lahan.jpg"), "minimalis", bitmapUji())

        assertEquals(1, png.tersimpan.size)

        // Start ulang = VM baru membaca store + PNG + history yang sama (seperti file).
        val vmBaru = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store,
            renderPngStore = png,
            renderHistory = hist
        )
        val terakhir = vmBaru.ambilRenderTerakhir()

        assertNotNull(terakhir)
        assertEquals("minimalis", terakhir!!.templateId)
        assertEquals(2, terakhir.bitmap.width)
        assertEquals(2, terakhir.bitmap.height)
    }

    @Test
    fun `maks 3 PNG, turn terlama dibuang + file dihapus`() {
        val png = FakeRenderPngStore()
        val hist = FakeRenderHistory()
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            renderPngStore = png,
            renderHistory = hist
        )

        repeat(4) { i ->
            vm.catatHasilRender(Uri.parse("content://media/lahan$i.jpg"), "gaya$i", bitmapUji())
        }

        assertEquals(3, vm.ambilRenderTerakhir()?.let {
            vm.uiState.value.riwayatRender.size
        })
        assertEquals(3, png.tersimpan.size)
        assertTrue(vm.uiState.value.riwayatRender.none { it.templateId == "gaya0" })
    }

    @Test
    fun `bersihkan riwayat menghapus PNG`() {
        val png = FakeRenderPngStore()
        val hist = FakeRenderHistory()
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            renderPngStore = png,
            renderHistory = hist
        )
        vm.catatHasilRender(Uri.parse("content://media/lahan.jpg"), "minimalis", bitmapUji())

        vm.bersihkanRiwayatRender()

        assertNull(vm.ambilRenderTerakhir())
        assertTrue(png.tersimpan.isEmpty())
    }
}
