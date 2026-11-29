package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.sync.KontrakSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sync backup: kontrak push/pull + konflik + saring foto.
 * JUnit polos (KontrakSync murni JVM, tanpa Robolectric).
 * Kuota 0, tanpa jaringan.
 */
class SyncBackupTest {

    private fun snap(id: String = "p1", jam: Long = 1000L) =
        KontrakSync.SnapshotProyek(projectId = id, updatedAt = jam)

    @Test
    fun validasi_push_menolak_kosong() {
        assertTrue(KontrakSync.validPush(snap()))
        assertFalse(KontrakSync.validPush(snap(id = "")))
        assertFalse(KontrakSync.validPush(snap().copy(tenantId = "")))
        assertFalse(KontrakSync.validPush(snap(jam = 0L)))
    }

    @Test
    fun last_write_wins_per_proyek() {
        val lama = snap(jam = 1000L)
        val baru = snap(jam = 2000L)
        assertTrue(KontrakSync.aMenang(baru, lama))
        assertFalse(KontrakSync.aMenang(lama, baru))
        assertTrue(KontrakSync.aMenang(lama, lama.copy()))
        assertFalse(KontrakSync.aMenang(lama, snap(id = "p2", jam = 500L)))
    }

    @Test
    fun foto_besar_tidak_disync() {
        assertTrue(KontrakSync.fotoBolehSync(1024L))
        assertTrue(KontrakSync.fotoBolehSync(KontrakSync.BATAS_FOTO_BYTE.toLong()))
        assertFalse(KontrakSync.fotoBolehSync(KontrakSync.BATAS_FOTO_BYTE.toLong() + 1))
        assertFalse(KontrakSync.fotoBolehSync(0L))
    }

    @Test
    fun status_selaras_kolom_room() {
        assertEquals(0, KontrakSync.LOCAL)
        assertEquals(1, KontrakSync.DIRTY)
        assertEquals(2, KontrakSync.SYNCED)
    }
}
