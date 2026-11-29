package com.snsnursery.landscapein

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.data.local.LandscapeDatabase
import com.snsnursery.landscapein.data.local.entity.ChatTurnEntity
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Folder proyek RED: riwayat percakapan skema Gemini + kolom cloud-ready.
 * turn_id, session_id, parent_turn_id (branching), dual-res path,
 * vektor 0-1000, BOM JSON, token. Kuota 0: tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FolderProyekHistoryTest {

    private lateinit var db: LandscapeDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = LandscapeDatabase.inMemory(context)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `proyek punya kolom cloud ready default aman`() = runTest {
        db.projectDao().upsert(ProjectEntity(id = "prj-1", clientName = "Tes"))
        val got = db.projectDao().observeProject("prj-1").first()
        assertNotNull(got)
        assertEquals("sns-pusat", got!!.tenantId)
        assertEquals(0, got.syncStatus)
        assertTrue(got.updatedAt > 0L)
    }

    @Test
    fun `turns tersimpan berurutan dengan parent branching`() = runTest {
        db.projectDao().upsert(ProjectEntity(id = "prj-1", clientName = "Tes"))
        val dao = db.chatTurnDao()
        dao.insert(
            ChatTurnEntity(
                turnId = "t1", sessionId = "s1", parentTurnId = null,
                projectId = "prj-1", role = "user",
                promptText = "taman tropis", timestamp = 1L
            )
        )
        dao.insert(
            ChatTurnEntity(
                turnId = "t2", sessionId = "s1", parentTurnId = "t1",
                projectId = "prj-1", role = "model",
                renderedImagePath = "projects/prj-1/render_t2.jpg",
                plantsBomJson = "[{\"nama\":\"Palem\",\"qty\":2}]",
                timestamp = 2L
            )
        )
        dao.insert(
            ChatTurnEntity(
                turnId = "t3", sessionId = "s1", parentTurnId = "t1",
                projectId = "prj-1", role = "model",
                promptText = "cabang revisi",
                timestamp = 3L
            )
        )
        val turns = dao.observeBySession("s1").first()
        assertEquals(3, turns.size)
        assertEquals("t1", turns[0].turnId)
        val anak = dao.anakDari("t1").first()
        assertEquals(2, anak.size)
    }

    @Test
    fun `hapus proyek menghapus turns lewat cascade`() = runTest {
        db.projectDao().upsert(ProjectEntity(id = "prj-1"))
        db.chatTurnDao().insert(
            ChatTurnEntity(
                turnId = "t1", sessionId = "s1", parentTurnId = null,
                projectId = "prj-1", role = "user", timestamp = 1L
            )
        )
        db.projectDao().deleteById("prj-1")
        assertEquals(0, db.chatTurnDao().hitungSesi("s1"))
    }

    @Test
    fun `skema turn membawa vektor token dan resolusi`() = runTest {
        db.projectDao().upsert(ProjectEntity(id = "prj-9", clientName = "Tes"))
        db.chatTurnDao().insert(
            ChatTurnEntity(
                turnId = "t9", sessionId = "s9", parentTurnId = null,
                projectId = "prj-9", role = "model",
                baseImagePath = "projects/prj-9/working_t8.jpg",
                maskOverlayPath = "projects/prj-9/mask_t9.json",
                vectorPathsJson = "[{\"id\":\"sns-tr-001\",\"box\":[100,200,300,400]}]",
                renderedImagePath = "projects/prj-9/render_t9.jpg",
                spritesTransformJson = "{\"sns-tr-001\":{\"x\":0.5}}",
                modelVersion = "gemini-3-flash",
                aspectRatio = "4:3",
                promptTokens = 120, candidatesTokens = 340,
                timestamp = 9L
            )
        )
        val got = db.chatTurnDao().observeBySession("s9").first().single()
        assertEquals("[{\"id\":\"sns-tr-001\",\"box\":[100,200,300,400]}]", got.vectorPathsJson)
        assertEquals(120, got.promptTokens)
        assertEquals(340, got.candidatesTokens)
        assertEquals("gemini-3-flash", got.modelVersion)
    }
}
