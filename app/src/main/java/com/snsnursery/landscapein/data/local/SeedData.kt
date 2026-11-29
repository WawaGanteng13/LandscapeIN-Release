package com.snsnursery.landscapein.data.local

import com.snsnursery.landscapein.data.local.entity.CatalogCacheEntity
import com.snsnursery.landscapein.data.local.entity.DesignElementEntity
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import com.snsnursery.landscapein.data.local.entity.SourcingRequestEntity
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import java.util.UUID

/**
 * G2 — Data contoh sebagai SEED AWAL (bukan satu-satunya sumber).
 * Isi awal diambil dari [SnsNurseryRepository] agar harga/contoh yang sudah ada tetap sama,
 * lalu Room menjadi single-source-of-truth setelah [ProjectRepository.ensureSeeded].
 */
object SeedData {

    const val DEMO_PROJECT_ID = "project-demo-001"

    fun defaultProject(): ProjectEntity = ProjectEntity(
        id = DEMO_PROJECT_ID,
        clientName = "Bpk. Hendra Gunawan",
        clientPhone = "0812-9876-5432",
        projectAddress = "Cluster Pine Forest No. 18, BSD City",
        clientNotes = "Taman depan bernuansa modern minimalis tahan panas",
        areaSqm = 8.5f,
        backgroundType = "modern_front",
        backgroundUri = null
    )

    /** Elemen kanvas bawaan untuk seed arsip Room (U3: kanvas aplikasi mulai kosong). */
    fun defaultElements(
        projectId: String = DEMO_PROJECT_ID,
        catalog: SnsNurseryRepository = SnsNurseryRepository()
    ): List<DesignElementEntity> {
        fun element(plantId: String, x: Float, y: Float, scale: Float, z: Int): DesignElementEntity? {
            if (catalog.getPlantById(plantId) == null) return null
            return DesignElementEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                plantId = plantId,
                xRatio = x,
                yRatio = y,
                scale = scale,
                rotation = 0f,
                zIndex = z
            )
        }
        return listOfNotNull(
            element("sns-gc-001", 0.58f, 0.68f, 1.35f, 0),
            element("sns-tr-001", 0.22f, 0.42f, 1.15f, 1),
            element("sns-sh-001", 0.82f, 0.52f, 0.95f, 1),
            element("sns-hd-001", 0.28f, 0.72f, 0.90f, 2)
        )
    }

    /** Cache harga/stok awal dari inventaris internal (fondasi cache offline N8). */
    fun catalogCache(
        catalog: SnsNurseryRepository = SnsNurseryRepository()
    ): List<CatalogCacheEntity> {
        val now = System.currentTimeMillis()
        return catalog.getAllPlants().map { plant ->
            CatalogCacheEntity(
                plantId = plant.id,
                payloadJson = seedPlantJson(
                    plant.id,
                    plant.botanicalName,
                    plant.commonName,
                    plant.isInternalInventory
                ),
                priceIdr = plant.priceIdr,
                stock = plant.currentStock,
                updatedAt = now
            )
        }
    }

    fun seedSourcingRequests(
        catalog: SnsNurseryRepository = SnsNurseryRepository()
    ): List<SourcingRequestEntity> {
        val now = System.currentTimeMillis()
        return catalog.getSourcingRequests().map { req ->
            SourcingRequestEntity(
                id = req.id,
                speciesName = req.speciesName,
                botanicalName = req.botanicalName,
                clientName = req.clientName,
                clientPhone = req.clientPhone,
                quantityRequested = req.quantityRequested,
                status = req.status,
                quotedPriceIdr = req.quotedPriceIdr,
                requestDate = req.requestDate,
                createdAt = now,
                updatedAt = now
            )
        }
    }

    private fun escape(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")

    private fun seedPlantJson(id: String, botanical: String, common: String, internal: Boolean): String =
        """{"id":"${escape(id)}","botanicalName":"${escape(botanical)}","commonName":"${escape(common)}","internal":$internal,"v":1}"""
}
