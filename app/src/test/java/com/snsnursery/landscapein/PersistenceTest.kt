package com.snsnursery.landscapein

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.data.local.LandscapeDatabase
import com.snsnursery.landscapein.data.local.SeedData
import com.snsnursery.landscapein.data.local.entity.DesignElementEntity
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import com.snsnursery.landscapein.data.model.UserRole
import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import com.snsnursery.landscapein.data.repository.ProjectRepository
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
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
 * G2 — Uji persistensi Room (database in-memory, dibuang tiap test).
 * Meliputi DAO Flow, seed awal dari data contoh, dan ProjectRepository
 * sebagai single-source-of-truth.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersistenceTest {

    private lateinit var db: LandscapeDatabase
    private lateinit var repository: ProjectRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = LandscapeDatabase.inMemory(context)
        repository = ProjectRepository(db, SnsNurseryRepository())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `seed awal mengisi proyek demo, elemen, sourcing, dan cache katalog`() = runTest {
        repository.ensureSeeded()

        val projects = db.projectDao().observeProjects().first()
        assertEquals(1, projects.size)
        assertEquals(SeedData.DEMO_PROJECT_ID, projects.first().id)
        assertEquals("Bpk. Hendra Gunawan", projects.first().clientName)

        val elements = db.designElementDao().observeByProject(SeedData.DEMO_PROJECT_ID).first()
        assertEquals(4, elements.size)
        assertTrue(elements.all { it.projectId == SeedData.DEMO_PROJECT_ID })

        val sourcing = db.sourcingRequestDao().observeAll().first()
        assertEquals(2, sourcing.size)

        val cache = db.catalogCacheDao().observeAll().first()
        // 12 internal + 5 eksternal (termasuk Rumput Kucai ext-sp-005)
        assertEquals(17, cache.size)
        val arachis = db.catalogCacheDao().getById("sns-gc-001")
        assertNotNull(arachis)
        assertEquals(7500L, arachis!!.priceIdr)
    }

    @Test
    fun `seed idempotent saat dipanggil ulang`() = runTest {
        repository.ensureSeeded()
        repository.ensureSeeded()

        assertEquals(1, db.projectDao().observeProjects().first().size)
        assertEquals(4, db.designElementDao().observeByProject(SeedData.DEMO_PROJECT_ID).first().size)
    }

    @Test
    fun `tulis-baca elemen desain dan snapshot quotation`() = runTest {
        repository.ensureSeeded()
        val catalog = SnsNurseryRepository()
        val plant = catalog.getPlantById("sns-gc-001")!!

        repository.replaceDesignElements(
            SeedData.DEMO_PROJECT_ID,
            listOf(
                com.snsnursery.landscapein.data.model.PlacedElement(
                    id = "el-1",
                    plant = plant,
                    xRatio = 0.3f,
                    yRatio = 0.7f,
                    scale = 1.2f,
                    zIndex = 0
                )
            )
        )

        val rows = db.designElementDao().observeByProject(SeedData.DEMO_PROJECT_ID).first()
        assertEquals(1, rows.size)
        assertEquals("sns-gc-001", rows.first().plantId)

        val restored = repository.placedElementsSnapshot(SeedData.DEMO_PROJECT_ID)
        assertEquals(1, restored.size)
        assertEquals("el-1", restored.first().id)

        val summary = catalog.calculateQuotation(restored, 8.5f, true, true, true)
        val snapshot = repository.saveQuotationSnapshot(SeedData.DEMO_PROJECT_ID, summary)
        assertEquals(summary.grandTotal, snapshot.grandTotal)

        val (quantities, total) = ProjectRepository.parseSnapshot(snapshot.payloadJson)
        assertEquals(summary.grandTotal, total)
        assertTrue(quantities.isNotEmpty())

        val latest = repository.latestQuotation(SeedData.DEMO_PROJECT_ID).first()
        assertNotNull(latest)
        assertEquals(snapshot.id, latest!!.id)
    }

    @Test
    fun `sourcing request bertahan dan status bisa diperbarui`() = runTest {
        repository.ensureSeeded()
        val catalog = SnsNurseryRepository()
        val external = catalog.getAllExternalSpecies().first()

        val req = repository.addSourcingRequest(external, "Tes Klien", "0812000000", 3)
        assertEquals("MENUNGGU_REVIEW_ADMIN", req.status)

        repository.updateSourcingStatus(req.id, "DISETUJUI_DENGAN_HARGA", 500_000L)
        val rows = db.sourcingRequestDao().observeAll().first()
        val updated = rows.first { it.id == req.id }
        assertEquals("DISETUJUI_DENGAN_HARGA", updated.status)
        assertEquals(500_000L, updated.quotedPriceIdr)
    }

    @Test
    fun `hapus proyek menghapus elemen lewat cascade`() = runTest {
        repository.ensureSeeded()
        db.projectDao().deleteById(SeedData.DEMO_PROJECT_ID)

        assertTrue(db.projectDao().observeProjects().first().isEmpty())
        assertTrue(db.designElementDao().observeByProject(SeedData.DEMO_PROJECT_ID).first().isEmpty())
    }

    @Test
    fun `upsert proyek menyimpan data klien baru`() = runTest {        repository.ensureSeeded()
        val project = ProjectEntity(
            id = "project-baru-1",
            clientName = "Ibu Maya Santoso",
            clientPhone = "0811-2345-6789",
            areaSqm = 16.5f
        )
        db.projectDao().upsert(project)

        val projects = db.projectDao().observeProjects().first()
        assertEquals(2, projects.size)

        val observed = db.projectDao().observeProject("project-baru-1").first()
        assertNotNull(observed)
        assertEquals("Ibu Maya Santoso", observed!!.clientName)

        db.designElementDao().upsertAll(
            listOf(
                DesignElementEntity(
                    id = "el-x",
                    projectId = "project-baru-1",
                    plantId = "sns-tr-002",
                    xRatio = 0.5f,
                    yRatio = 0.5f
                )
            )
        )
        assertEquals(1, db.designElementDao().observeByProject("project-baru-1").first().size)
    }

    @Test
    fun `datastore asli terbaca dengan nilai default aplikasi`() = runTest {
        // Read-only (tanpa tulis) — membuktikan wiring fromContext + default G2.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPrefsRepository.fromContext(context)

        assertEquals(UserRole.CLIENT, prefs.activeRole.first())
        assertEquals(8.5f, prefs.defaultAreaSqm.first())
        assertEquals("6281977358208", prefs.csWhatsappNumber.first())
    }
}
