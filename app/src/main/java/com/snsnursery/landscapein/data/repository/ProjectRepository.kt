package com.snsnursery.landscapein.data.repository

import com.snsnursery.landscapein.data.local.LandscapeDatabase
import com.snsnursery.landscapein.data.local.SeedData
import com.snsnursery.landscapein.data.local.entity.DesignElementEntity
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import com.snsnursery.landscapein.data.local.entity.QuotationSnapshotEntity
import com.snsnursery.landscapein.data.local.entity.SourcingRequestEntity
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.QuotationSummary
import com.snsnursery.landscapein.data.model.SourcingRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * G2 — Single-source-of-truth bertahap untuk data persisten.
 *
 * Katalog/harga tetap dibaca dari [SnsNurseryRepository] (data contoh = seed awal),
 * sedangkan proyek, elemen desain, snapshot quotation, sourcing request, dan cache
 * katalog yang sudah dimutasi user dibaca/ditulis lewat Room sebagai [Flow].
 * [com.snsnursery.landscapein.ui.LandscapeViewModel] tetap mengekspos [kotlinx.coroutines.flow.StateFlow].
 */
class ProjectRepository(
    private val db: LandscapeDatabase,
    val catalog: SnsNurseryRepository = SnsNurseryRepository()
) {

    val projects: Flow<List<ProjectEntity>> = db.projectDao().observeProjects()

    fun designElements(projectId: String): Flow<List<DesignElementEntity>> =
        db.designElementDao().observeByProject(projectId)

    fun quotationSnapshots(projectId: String) =
        db.quotationSnapshotDao().observeByProject(projectId)

    fun latestQuotation(projectId: String) =
        db.quotationSnapshotDao().observeLatest(projectId)

    val sourcingRequests: Flow<List<SourcingRequestEntity>> =
        db.sourcingRequestDao().observeAll()

    val catalogCache = db.catalogCacheDao().observeAll()

    /** Seed sekali saat database masih kosong; idempotent dan aman dipanggil tiap start. */
    suspend fun ensureSeeded() {
        if (db.projectDao().count() == 0) {
            db.projectDao().upsert(SeedData.defaultProject())
            db.designElementDao().upsertAll(SeedData.defaultElements(catalog = catalog))
        }
        if (db.sourcingRequestDao().count() == 0) {
            db.sourcingRequestDao().insertAll(SeedData.seedSourcingRequests(catalog))
        }
        db.catalogCacheDao().upsertAll(SeedData.catalogCache(catalog))
    }

    /**
     * Lane 1: tulis proyek SELALU lewat validasi tenant — id kosong /
     * tak-terdaftar / ditangguhkan DITOLAK ([IllegalArgumentException]).
     */
    suspend fun upsertProject(project: ProjectEntity) {
        com.snsnursery.landscapein.data.tenant.TenantRegistry.requireValid(project.tenantId)
        db.projectDao().upsert(project.copy(updatedAt = System.currentTimeMillis()))
    }

    /**
     * Folder proyek — buat proyek baru (seed default reuse SeedData).
     * Lane 1: tenant divalidasi via [TenantRegistry][requireValid];
     * tanpa tenant valid pembuatan DITOLAK. Kembalikan id proyek baru.
     */
    suspend fun buatProyekBaru(
        tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID,
        clientName: String = "Klien Baru",
        areaSqm: Float = 8.5f
    ): String {
        val tenant = com.snsnursery.landscapein.data.tenant.TenantRegistry.requireValid(tenantId)
        val id = UUID.randomUUID().toString()
        db.projectDao().upsert(
            ProjectEntity(
                id = id,
                clientName = clientName.ifBlank { "Klien Baru" },
                tenantId = tenant.id,
                areaSqm = areaSqm.coerceIn(1.0f, 250.0f)
            )
        )
        return id
    }

    /** Folder proyek — hapus proyek + seluruh data ikutannya (cascade). */
    suspend fun hapusProyek(projectId: String) {
        db.projectDao().deleteById(projectId)
    }

    /** Timpa seluruh elemen desain proyek (dipakai tiap kanvas berubah). */
    suspend fun replaceDesignElements(projectId: String, elements: List<PlacedElement>) {
        db.designElementDao().deleteByProject(projectId)
        if (elements.isEmpty()) return
        db.designElementDao().upsertAll(
            elements.map { el ->
                DesignElementEntity(
                    id = el.id,
                    projectId = projectId,
                    plantId = el.plant.id,
                    xRatio = el.xRatio,
                    yRatio = el.yRatio,
                    scale = el.scale,
                    rotation = el.rotation,
                    zIndex = el.zIndex,
                    customNotes = el.customNotes,
                    customPhotoUri = el.customPhotoUri
                )
            }
        )
    }

    /** Bangun ulang [PlacedElement] dari baris DB; baris tanpa plantId dikenal dilewati. */
    suspend fun placedElementsSnapshot(projectId: String): List<PlacedElement> {
        // Baca via Flow satu-shot lewat DAO suspend tidak tersedia untuk list,
        // jadi ambil dari snapshot tabel katalog + plantId langsung (tanpa Flow).
        val rows = currentDesignRows(projectId)
        return rows.mapNotNull { row ->
            val plant = catalog.getPlantById(row.plantId) ?: return@mapNotNull null
            PlacedElement(
                id = row.id,
                plant = plant,
                xRatio = row.xRatio,
                yRatio = row.yRatio,
                scale = row.scale,
                rotation = row.rotation,
                zIndex = row.zIndex,
                customNotes = row.customNotes,
                customPhotoUri = row.customPhotoUri
            )
        }
    }

    /** Snapshot quotation terakhir sebagai arsip (format payload v1, dibaca kembali via [parseSnapshot]). */
    suspend fun saveQuotationSnapshot(projectId: String, summary: QuotationSummary): QuotationSnapshotEntity {
        val snapshot = QuotationSnapshotEntity(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            payloadJson = encodeSnapshot(summary),
            grandTotal = summary.grandTotal
        )
        db.quotationSnapshotDao().insert(snapshot)
        return snapshot
    }

    suspend fun addSourcingRequest(
        species: PlantItem,
        clientName: String,
        clientPhone: String,
        qty: Int
    ): SourcingRequest {
        val legacy = catalog.addSourcingRequest(species, clientName, clientPhone, qty)
        db.sourcingRequestDao().upsert(
            SourcingRequestEntity(
                id = legacy.id,
                speciesName = legacy.speciesName,
                botanicalName = legacy.botanicalName,
                clientName = legacy.clientName,
                clientPhone = legacy.clientPhone,
                quantityRequested = legacy.quantityRequested,
                status = legacy.status,
                quotedPriceIdr = legacy.quotedPriceIdr,
                requestDate = legacy.requestDate
            )
        )
        return legacy
    }

    suspend fun updateSourcingStatus(requestId: String, newStatus: String, quotedPrice: Long = 0L) {
        catalog.updateSourcingRequestStatus(requestId, newStatus, quotedPrice)
        db.sourcingRequestDao().updateStatus(requestId, newStatus, quotedPrice, System.currentTimeMillis())
    }

    // R4: seam lampiran render untuk proposal R5. In-memory per proyek;
    // R5 memindahkannya ke entitas persisten + PDF proposal.
    private val lampiranRender = mutableMapOf<String, String>()

    /** Simpan URI PNG render sebagai lampiran proposal proyek. */
    fun simpanLampiranRender(projectId: String, uri: String) {
        lampiranRender[projectId] = uri
    }

    /** Ambil URI lampiran render proyek, atau null bila belum ada. */
    fun ambilLampiranRender(projectId: String): String? = lampiranRender[projectId]

    /** Hapus lampiran render proyek. */
    fun hapusLampiranRender(projectId: String) {
        lampiranRender.remove(projectId)
    }

    suspend fun refreshCatalogCache() {
        db.catalogCacheDao().upsertAll(SeedData.catalogCache(catalog))
    }

    // ---- internal ----

    private suspend fun currentDesignRows(projectId: String): List<DesignElementEntity> {
        // Room tidak memberi suspend-list di DAO Flow-only ini; gunakan query satu-shot via Flow.first().
        // Room tidak memberi suspend-list di DAO Flow-only ini; gunakan first() satu-shot.
        // (Dipisah agar DAO tetap murni Flow sesuai rekomendasi G2.)
        return db.designElementDao().observeByProject(projectId).first()
    }

    companion object {
        /** "plantId:qty;plantId:qty|grandTotal" — v1, cukup untuk arsip & uji parse. */
        fun encodeSnapshot(summary: QuotationSummary): String {
            val items = summary.items.joinToString(";") { "${it.plant.id}:${it.quantity}" }
            return "$items|${summary.grandTotal}"
        }

        fun parseSnapshot(payload: String): Pair<Map<String, Int>, Long> {
            val parts = payload.split("|")
            if (parts.size != 2) return emptyMap<String, Int>() to 0L
            val quantities = parts[0].split(";").mapNotNull { token ->
                val kv = token.split(":")
                if (kv.size == 2) kv[0] to (kv[1].toIntOrNull() ?: 0) else null
            }.toMap()
            return quantities to (parts[1].toLongOrNull() ?: 0L)
        }
    }
}
