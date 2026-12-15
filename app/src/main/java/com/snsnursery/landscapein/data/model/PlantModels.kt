package com.snsnursery.landscapein.data.model

import androidx.annotation.DrawableRes

enum class UserRole(val label: String, val badgeColor: Long) {
    CLIENT("Klien Mandiri", 0xFF2D6A4F),
    BUSINESS_ADMIN("Admin SNS Nursery", 0xFF1B4D3E),
    SAAS_TENANT("Mitra Kontraktor (SaaS)", 0xFFBC6C25)
}

enum class ExperienceMode(val label: String, val shortLabel: String, val subtitle: String) {
    PEMULA("Mode Pemula", "Pemula", "Alur ringkas dan mudah dipahami"),
    MITRA("Mode Mitra", "Mitra", "Kontrol lengkap RAB, harga, dan klien")
}

enum class PlantCategory(val title: String, val subtitle: String) {
    GROUND_COVER("Penutup Tanah", "Ground Cover & Rumput"),
    SHRUB_PERDU("Semak & Perdu", "Tanaman Hias & Pembatas"),
    TREE_POHON("Pohon Utama", "Pohon Peneduh & Focal Point"),
    PALM_BONSAI("Palem & Bonsai", "Aksen Eksotis & Fosil"),
    HARDSCAPE_LIGHTING("Elemen Lanskap", "Lampu Taman & Batu Alam")
}

enum class SunlightRequirement(val label: String) {
    FULL_SUN("Panas Penuh (Full Sun)"),
    PARTIAL_SHADE("Teduh Parsial"),
    SHADE("Tahan Teduh (Indoor/Shade)")
}

enum class WaterRequirement(val label: String) {
    LOW("Hemat Air (Rendah)"),
    MODERATE("Sedang (1x Sehari)"),
    HIGH("Tinggi (Suka Lembap)")
}

enum class EnvironmentType(val label: String) {
    OUTDOOR("Outdoor"),
    INDOOR_SEMI("Indoor / Semi-Outdoor"),
    VERSATILE("Fleksibel")
}

enum class TimeOfDay(val label: String) {
    DAY("Siang Terik"),
    DUSK("Senja (Golden Hour)"),
    NIGHT("Malam (Lampu Lanskap)")
}

enum class Season(val label: String) {
    RAINY_LUSH("Musim Hujan (Lush Hijau)"),
    DRY_KEMARAU("Musim Kemarau (Toleran Kering)")
}

enum class ClimateFilter(val label: String) {
    ALL("Semua Koleksi"),
    FULL_SUN("Tahan Panas Terik"),
    PARTIAL_SHADE("Tahan Teduh"),
    DROUGHT_TOLERANT("Hemat Air / Kering")
}

data class PlantItem(
    val id: String,
    val botanicalName: String,
    val commonName: String,
    val category: PlantCategory,
    val priceIdr: Long,
    val currentStock: Int,
    val densityPerSqm: Int, // Recommended pieces per 1 m²
    val spacingCm: Int,
    val sunlight: SunlightRequirement,
    val waterNeed: WaterRequirement = WaterRequirement.MODERATE,
    val environment: EnvironmentType = EnvironmentType.OUTDOOR,
    val droughtTolerant: Boolean = false,
    val floweringNotes: String,
    val description: String,
    @DrawableRes val drawableResId: Int,
    @DrawableRes val realPhotoResId: Int? = null, // Real photographic 2.5D cutout
    val imageUrl: String? = null,                // Internet image URL
    val sampleCalculationTip: String,
    // Dual-Mode Selection Requirements
    val isInternalInventory: Boolean = true, // Mode 1 vs Mode 2
    val needsAdminQuote: Boolean = false,    // Automatic flagging for external species
    val externalSourceNote: String = ""
)

data class PlacedElement(
    val id: String,
    val plant: PlantItem,
    val xRatio: Float = 0.5f,
    val yRatio: Float = 0.6f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val zIndex: Int = 1, // 0 = Background/Ground cover, 1 = Midground, 2 = Foreground/Lighting
    val customNotes: String = "",
    val customPhotoUri: String? = null, // Real photo uploaded by user
    // U3: kunci posisi per elemen. Elemen terkunci tidak bisa digeser maupun
    // diubah skalanya dari kanvas 2.5D sampai dibuka lagi lewat toggle kunci.
    val isLocked: Boolean = false
)

data class QuotationItem(
    val plant: PlantItem,
    val quantity: Int,
    val unitPrice: Long,
    val subtotal: Long,
    val isSourcingRequest: Boolean = false,
    val isAiTentative: Boolean = false
)

data class QuotationSummary(
    val items: List<QuotationItem>,
    val totalPlantCost: Long,
    val installationLaborCost: Long,
    val soilAndCompostCost: Long,
    val drainageLayerCost: Long,
    val grandTotal: Long,
    val estimatedDays: Int,
    val pendingExternalItemsCount: Int = 0,
    val tentativeAiItemsCount: Int = 0,
    /** Lane 4: total biaya material zona tanam (0 bila tanpa zona). */
    val zoneTotal: Long = 0L
)

data class SourcingRequest(
    val id: String,
    val speciesName: String,
    val botanicalName: String,
    val clientName: String,
    val clientPhone: String,
    val quantityRequested: Int,
    val status: String = "MENUNGGU_REVIEW_ADMIN", // "MENUNGGU_REVIEW_ADMIN", "DISETUJUI_DENGAN_HARGA", "SEDANG_DISURVEI"
    val quotedPriceIdr: Long = 0L,
    val requestDate: String = "2026-11-09",
    // Login: uid pembuat permintaan (identitas penanggung jawab). Kosong =
    // permintaan lama sebelum fitur login.
    val requestedByUid: String = ""
)

data class GardenStyleTemplate(
    val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val colorAccentHex: Long,
    val recommendedPlantIds: List<String>,
    val defaultGroundCoverId: String,
    val defaultFocalTreeId: String
)

data class CommunityPost(
    val id: String,
    val title: String,
    val designerName: String,
    val companyBadge: String,
    val styleName: String,
    val areaSqm: Float,
    val backgroundType: String,
    val plantNames: List<String>,
    val likesCount: Int,
    val datePosted: String,
    // Moderation requirement: restriction on free-form text input, pre-approved reactions only
    val userReaction: String? = null,
    val preApprovedComments: List<String> = emptyList()
)
