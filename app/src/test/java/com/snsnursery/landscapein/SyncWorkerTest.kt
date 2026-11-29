package com.snsnursery.landscapein

import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.data.local.entity.ChatTurnEntity
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import com.snsnursery.landscapein.data.sync.KontrakSync
import com.snsnursery.landscapein.data.sync.SyncWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * SyncWorker: default mati, debounce, saring foto, bangun snapshot.
 * Tanpa jaringan (HTTP tak dipanggil di uji). Kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncWorkerTest {

    private fun worker(): SyncWorker {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return SyncWorker(context, "http://localhost:9", { "rahasia" }).apply {
            jedaDebounceMs = 60_000L
        }
    }

    private fun snap() = KontrakSync.SnapshotProyek(projectId = "p1", updatedAt = 1000L)

    @Test
    fun default_mati_menolak_antre() {
        val w = worker()
        assertFalse(w.diaktifkan)
        assertFalse(w.antrePush(snap()))
    }

    @Test
    fun aktif_menolak_foto_raksasa_dan_debounce() {
        val w = worker().apply { diaktifkan = true }
        assertFalse(w.antrePush(snap().copy(fotoTerbesarByte = KontrakSync.BATAS_FOTO_BYTE.toLong() + 1)))
        assertTrue(w.antrePush(snap()))
        assertFalse(w.antrePush(snap()))
    }

    @Test
    fun snapshot_memakai_updatedAt_terbaru() {
        val w = worker()
        val s = w.bangunSnapshot(
            ProjectEntity(id = "p1", clientName = "Tes", updatedAt = 100L),
            listOf(
                ChatTurnEntity(turnId = "t1", sessionId = "s", parentTurnId = null, projectId = "p1", timestamp = 500L)
            )
        )
        assertEquals(500L, s.updatedAt)
        assertEquals("sns-pusat", s.tenantId)
        assertTrue(KontrakSync.validPush(s))
    }

    @Test
    fun json_aman_escape_kutip_dan_backslash() {
        val w = worker()
        assertEquals("a\\\"b\\\\c", w.jsonAman("a\"b\\c"))
        val s = w.bangunSnapshot(
            ProjectEntity(id = "p1", clientName = "Bpk \"Andi\"", updatedAt = 100L),
            emptyList()
        )
        assertTrue(s.proyekJson.contains("Bpk \\\"Andi\\\""))
    }
}
