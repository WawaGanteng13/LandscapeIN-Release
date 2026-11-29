package com.snsnursery.landscapein.ui.ar

import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem

/**
 * G4 — Pemetaan katalog tanaman → aset AR.
 *
 * Strategi bertahap sesuai rekomendasi: tiap tanaman punya slot model GLB
 * (`assets/models/ar/<plantId>.glb`, 1–2 model low-poly per kategori dulu) dan
 * **fallback billboard PNG yang sudah ada** (`realPhotoResId` / `drawableResId`).
 * Bila file GLB belum dikapalkan atau gagal dimuat, pemuat AR wajib memakai
 * [ArPlantAsset.fallbackDrawableRes] sebagai billboard — AR tetap jalan.
 *
 * Tinggi dunia nyata ([ArPlantAsset.realWorldHeightMeters]) dipakai untuk skala
 * awal node AR agar proporsional (pohon ≠ ground cover).
 */
enum class ArAssetKind {
    /** Model GLB skala nyata tersedia di assets. */
    GLB_MODEL,

    /** Billboard PNG (foto 2.5D `real_*`) menghadap kamera. */
    BILLBOARD_FALLBACK,
}

data class ArPlantAsset(
    val plantId: String,
    /** Slot GLB di assets, mis. `models/ar/sns-tr-001.glb`. */
    val glbAssetPath: String,
    /** Drawable billboard bila GLB belum ada/gagal dimuat. */
    val fallbackDrawableRes: Int,
    /** Tinggi nyata untuk skala awal node AR (meter). */
    val realWorldHeightMeters: Float,
    /** Jenis aset yang akan dipakai bila [glbAssetPath] tersedia. */
    val preferredKind: ArAssetKind = ArAssetKind.GLB_MODEL,
)

object ArPlantCatalog {

    /** Tinggi default per kategori (meter, skala nyata). */
    fun defaultHeightFor(category: PlantCategory): Float = when (category) {
        PlantCategory.GROUND_COVER -> 0.30f
        PlantCategory.SHRUB_PERDU -> 0.80f
        PlantCategory.TREE_POHON -> 2.50f
        PlantCategory.PALM_BONSAI -> 2.00f
        PlantCategory.HARDSCAPE_LIGHTING -> 0.60f
    }

    /** Override tinggi untuk ID katalog yang sudah dikenal (proporsi khas spesies). */
    private fun heightOverrideFor(plantId: String): Float? = when (plantId) {
        "sns-tr-001" -> 3.00f // Ketapang Kencana Pagoda — focal point tinggi
        "sns-tr-002" -> 2.80f // Tabebuya Kuning
        "sns-pl-001" -> 1.80f // Kamboja Fosil — batang pendek berkarakter
        "sns-pl-002" -> 2.20f // Palem Merah rumpun
        "sns-sh-001" -> 1.00f // Pucuk Merah pagar
        "sns-gc-001" -> 0.25f // Arachis pintoi — taplak rendah
        "sns-gc-002" -> 0.15f // Rumput Gajah Mini — karpet
        "sns-hd-001" -> 0.50f // Lampu sorot — tiang pendek
        "sns-hd-002" -> 0.10f // Batu koral — decal tanah
        "sns-hd-003" -> 0.08f // Stepping stone — decal tanah
        else -> null
    }

    /** Nama file GLB per kategori untuk 1–2 model awal (sisanya ikut pola `<plantId>.glb`). */
    fun glbFileNameFor(plantId: String, category: PlantCategory): String = when (plantId) {
        // Batch awal: 2 ground cover, 2 pohon, 1 palem, 1 semak, 1 hardscape.
        "sns-gc-001" -> "groundcover_arachis.glb"
        "sns-gc-002" -> "groundcover_rumput_gajah.glb"
        "sns-tr-001" -> "tree_ketapang.glb"
        "sns-tr-002" -> "tree_tabebuya.glb"
        "sns-pl-002" -> "palm_merah.glb"
        "sns-sh-001" -> "shrub_pucuk_merah.glb"
        "sns-hd-001" -> "hardscape_lampu.glb"
        else -> when (category) {
            PlantCategory.GROUND_COVER -> "groundcover_generic.glb"
            PlantCategory.SHRUB_PERDU -> "shrub_generic.glb"
            PlantCategory.TREE_POHON -> "tree_generic.glb"
            PlantCategory.PALM_BONSAI -> "palm_generic.glb"
            PlantCategory.HARDSCAPE_LIGHTING -> "hardscape_generic.glb"
        }
    }

    /**
     * Aset AR untuk satu [PlantItem]. Fallback billboard selalu terisi:
     * `realPhotoResId` bila ada, else `drawableResId`.
     */
    fun assetFor(plant: PlantItem): ArPlantAsset = ArPlantAsset(
        plantId = plant.id,
        glbAssetPath = "models/ar/" + glbFileNameFor(plant.id, plant.category),
        fallbackDrawableRes = plant.realPhotoResId ?: plant.drawableResId,
        realWorldHeightMeters = heightOverrideFor(plant.id)
            ?: defaultHeightFor(plant.category),
    )

    /**
     * Aset AR dari field mentah (dipakai bila hanya ID + kategori + drawable diketahui,
     * mis. tanaman foto kustom pengguna).
     */
    fun assetForPlantId(
        plantId: String,
        category: PlantCategory,
        fallbackDrawableRes: Int,
    ): ArPlantAsset = ArPlantAsset(
        plantId = plantId,
        glbAssetPath = "models/ar/" + glbFileNameFor(plantId, category),
        fallbackDrawableRes = fallbackDrawableRes,
        realWorldHeightMeters = heightOverrideFor(plantId) ?: defaultHeightFor(category),
    )
}
