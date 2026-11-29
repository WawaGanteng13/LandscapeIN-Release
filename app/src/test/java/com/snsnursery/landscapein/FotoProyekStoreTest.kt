package com.snsnursery.landscapein

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.ui.session.FotoProyekStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Folder proyek: foto dual-res murni JVM (tanpa IO perangkat).
 * Kuota 0: bitmap sintetis, tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FotoProyekStoreTest {

    @Test
    fun `direktori aman dari id aneh`() {
        assertEquals("projects/demo", FotoProyekStore.direktoriAman(""))
        assertEquals("projects/prj-1", FotoProyekStore.direktoriAman("prj-1"))
        assertEquals("projects/a-b", FotoProyekStore.direktoriAman("a/b"))
    }

    @Test
    fun `kecilkan bitmap tanpa upscale`() {
        val kecil = Bitmap.createBitmap(100, 80, Bitmap.Config.ARGB_8888)
        assertTrue(FotoProyekStore.muatKecil(kecil, 320) === kecil)
        val besar = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
        val hasil = FotoProyekStore.muatKecil(besar, 320)
        assertEquals(320, hasil.width)
        assertEquals(160, hasil.height)
    }

    @Test
    fun `keFile menolak traversal dan kosong`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertNull(FotoProyekStore.keFile(context, null))
        assertNull(FotoProyekStore.keFile(context, ""))
        assertNull(FotoProyekStore.keFile(context, "../luar.jpg"))
        assertNull(FotoProyekStore.keFile(context, "projects/demo/tak-ada.jpg"))
    }
}
