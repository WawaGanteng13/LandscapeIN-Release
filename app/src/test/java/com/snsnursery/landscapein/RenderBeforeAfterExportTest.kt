package com.snsnursery.landscapein

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.data.local.LandscapeDatabase
import com.snsnursery.landscapein.data.local.SeedData
import com.snsnursery.landscapein.data.repository.ProjectRepository
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.RenderExportHelper
import com.snsnursery.landscapein.ui.ai.hitungFraksiTampil
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * R4: slider before/after + ekspor PNG render.
 * Murni lokal: tanpa jaringan dan tanpa kunci, bitmap kecil buatan test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RenderBeforeAfterExportTest {

    private fun bitmapContoh(lebar: Int = 8, tinggi: Int = 6): Bitmap =
        Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888)

    // ---- Nama berkas ----

    @Test
    fun `nama berkas render aman dan berekstensi png`() {
        val nama = RenderExportHelper.buildRenderFileName("tropis_bali", 1700000000000L)
        assertEquals("render-tropis-bali-1700000000000.png", nama)
    }

    @Test
    fun `id template asing disanitasi tanpa merusak ekstensi`() {
        val nama = RenderExportHelper.buildRenderFileName("gaya aneh/..", 1L)
        assertTrue(nama.startsWith("render-"))
        assertTrue(nama.endsWith(".png"))
        assertTrue(nama.none { it == '/' || it == ' ' || it == '.' && nama.indexOf(it) < nama.length - 4 })
    }

    // ---- Byte PNG ----

    @Test
    fun `bitmap menjadi byte PNG yang tidak kosong`() {
        val png = RenderExportHelper.bitmapKePngBytes(bitmapContoh())
        assertTrue(png.isNotEmpty())
        // Tanda tangan PNG: 89 50 4E 47 0D 0A 1A 0A.
        assertEquals(0x89.toByte(), png[0])
        assertEquals(0x50.toByte(), png[1])
        assertEquals(0x4E.toByte(), png[2])
        assertEquals(0x47.toByte(), png[3])
    }

    // ---- Simpan PNG: berkas terbentuk ----

    @Test
    fun `simpan PNG ke cache membentuk berkas dan Uri`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nama = RenderExportHelper.buildRenderFileName("minimalis", 2L)
        val uri = RenderExportHelper.simpanPngKeCache(context, bitmapContoh(), nama)
        assertNotNull(uri)
        // FileProvider bila terdaftar (content://), fallback berkas bila tidak.
        assertTrue(uri!!.scheme == "content" || uri.scheme == "file")
        val berkas = java.io.File(java.io.File(context.cacheDir, "renders"), nama)
        assertTrue(berkas.exists())
        assertTrue(berkas.length() > 0)
    }

    @Test
    fun `saveRenderPng mengembalikan Uri tanpa jaringan`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uri = RenderExportHelper.saveRenderPng(context, bitmapContoh(), "minimalis")
        assertNotNull(uri)
    }

    // ---- Intent berbagi ----

    @Test
    fun `intent berbagi gambar terbentuk dengan stream dan izin baca`() {
        val uri = Uri.parse("content://com.snsnursery.landscapein.fileprovider/render_cache/render-minimalis-1.png")
        val niat = RenderExportHelper.buildShareRenderIntent(uri, "Pratinjau Minimalis (mock - bukan hasil AI)")

        assertEquals(Intent.ACTION_SEND, niat.action)
        assertEquals("image/png", niat.type)
        assertEquals(uri, niat.getParcelableExtra(Intent.EXTRA_STREAM))
        assertTrue(niat.getStringExtra(Intent.EXTRA_TEXT)!!.contains("Minimalis"))
        assertTrue(niat.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    // ---- Label jujur + tanpa em-dash ----

    @Test
    fun `sanitasi label menghapus em-dash tapi info mock tetap ada`() {
        val bersih = RenderExportHelper.sanitasiLabel("Pratinjau Tropis Bali (mock — bukan hasil AI)")
        assertTrue(bersih.contains("mock - bukan hasil AI"))
        assertTrue(bersih.none { it == '—' || it == '–' })
    }

    @Test
    fun `pesan WA render jujur menyebut mock dan tanpa em-dash`() {
        val pesan = RenderExportHelper.buildRenderWhatsappMessage(
            namaTemplate = "Tropis Bali",
            label = "Pratinjau Tropis Bali (mock — bukan hasil AI)",
            luasM2 = 8.5f,
            kisaranBiaya = "Rp 1,2 jt - Rp 1,8 jt per m2"
        )
        assertTrue(pesan.contains("Tropis Bali"))
        assertTrue(pesan.contains("mock - bukan hasil AI"))
        assertTrue(pesan.contains("8.5 m2"))
        assertTrue(pesan.none { it == '—' || it == '–' })
    }

    // ---- Slider ----

    @Test
    fun `fraksi slider dijepit ke rentang nol sampai satu`() {
        assertEquals(0f, hitungFraksiTampil(-0.5f))
        assertEquals(0.5f, hitungFraksiTampil(0.5f))
        assertEquals(1f, hitungFraksiTampil(1.4f))
    }

    // ---- Seam lampiran proposal (ViewModel + Repository) ----

    @Test
    fun `viewmodel menyimpan uri lampiran render di state`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        assertNull(vm.uiState.value.renderLampiranUri)

        vm.lampirkanRenderKeProposal("content://galeri/render-minimalis.png")
        assertEquals("content://galeri/render-minimalis.png", vm.uiState.value.renderLampiranUri)

        vm.hapusLampiranRender()
        assertNull(vm.uiState.value.renderLampiranUri)
    }

    @Test
    fun `repository menyimpan seam lampiran render per proyek`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = LandscapeDatabase.inMemory(context)
        try {
            val repo = ProjectRepository(db, SnsNurseryRepository())
            assertNull(repo.ambilLampiranRender(SeedData.DEMO_PROJECT_ID))

            repo.simpanLampiranRender(SeedData.DEMO_PROJECT_ID, "content://galeri/render-zen.png")
            assertEquals(
                "content://galeri/render-zen.png",
                repo.ambilLampiranRender(SeedData.DEMO_PROJECT_ID)
            )

            repo.hapusLampiranRender(SeedData.DEMO_PROJECT_ID)
            assertNull(repo.ambilLampiranRender(SeedData.DEMO_PROJECT_ID))
        } finally {
            db.close()
        }
    }
}
