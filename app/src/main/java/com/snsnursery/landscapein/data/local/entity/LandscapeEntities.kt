package com.snsnursery.landscapein.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * G2 — Persistensi lokal Room. Satu proyek = satu desain/klien (fondasi multi-proyek G6).
 * Data contoh di [com.snsnursery.landscapein.data.repository.SnsNurseryRepository] dipakai sebagai seed awal,
 * bukan satu-satunya sumber (lihat SeedData + ProjectRepository).
 */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val clientName: String = "",
    val clientPhone: String = "",
    val projectAddress: String = "",
    val clientNotes: String = "",
    val areaSqm: Float = 8.5f,
    val backgroundType: String = "modern_front",
    val backgroundUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // Folder proyek (cloud-ready, Desember): tenant + status sinkron.
    // 0=local, 1=dirty, 2=synced. Default lokal aman.
    val tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID,
    val syncStatus: Int = 0
)

@Entity(
    tableName = "design_elements",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class DesignElementEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val plantId: String,
    val xRatio: Float = 0.5f,
    val yRatio: Float = 0.6f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val zIndex: Int = 1,
    val customNotes: String = "",
    val customPhotoUri: String? = null
)

@Entity(
    tableName = "quotation_snapshots",
    indices = [Index("projectId")]
)
data class QuotationSnapshotEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    /** Ringkasan QuotationSummary versi v1 (format "plantId:qty;...|grandTotal"), bukan relasi. */
    val payloadJson: String = "",
    val grandTotal: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

/** Migrasi bertahap dari daftar in-memory SnsNurseryRepository ke tabel persisten. */
@Entity(tableName = "sourcing_requests")
data class SourcingRequestEntity(
    @PrimaryKey val id: String,
    val speciesName: String = "",
    val botanicalName: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val quantityRequested: Int = 1,
    val status: String = "MENUNGGU_REVIEW_ADMIN",
    val quotedPriceIdr: Long = 0L,
    val requestDate: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/** Cache offline katalog (fondasi N8): harga/stok terakhir + blob JSON kecil per tanaman. */
@Entity(tableName = "catalog_cache")
data class CatalogCacheEntity(
    @PrimaryKey val plantId: String,
    val payloadJson: String = "{}",
    val priceIdr: Long = 0L,
    val stock: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Folder proyek — riwayat percakapan MENGIKUTI SKEMA GEMINI 23 Nov.
 * Satu turn = satu kirim/pesan; parentTurnId = cabang revisi/undo.
 * Foto DUAL-RESOLUTION sebagai path relatif filesDir (JANGAN blob):
 * working max 1280-1536px JPEG85 + thumbnail 320px WebP75.
 * Vektor coretan 0-1000 + id spesies (<5KB) di vectorPathsJson.
 */
@Entity(
    tableName = "chat_turns",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("projectId"), Index("parentTurnId")]
)
data class ChatTurnEntity(
    @PrimaryKey val turnId: String,
    val sessionId: String,
    val parentTurnId: String? = null,
    val projectId: String,
    val role: String = "user",
    val timestamp: Long = System.currentTimeMillis(),
    // Gambar: path relatif filesDir (tahan restart, bukan content URI).
    val baseImagePath: String? = null,
    val maskOverlayPath: String? = null,
    val renderedImagePath: String? = null,
    val vectorPathsJson: String = "[]",
    // Isi: BOM + transform sprite + teks prompt + model + token.
    val plantsBomJson: String = "[]",
    val spritesTransformJson: String = "{}",
    val promptText: String = "",
    val modelVersion: String = "",
    val aspectRatio: String = "",
    val promptTokens: Int = 0,
    val candidatesTokens: Int = 0,
    // Cloud-ready (Desember): 0=local, 1=dirty, 2=synced.
    val syncStatus: Int = 0
)
