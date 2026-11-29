package com.snsnursery.landscapein.ui.ar

import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.ai.KanvasHidup
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Spesifikasi satu objek 2.5D (hasil crop render AI atau katalog) untuk ruang AR 3D.
 *
 * Urutan prioritas visual:
 * 1. [spriteUri] (`PlacedElement.customPhotoUri` - potongan PNG dari hasil render AI)
 * 2. [imageUrl] (`PlantItem.imageUrl`)
 * 3. [fallbackDrawableRes] (`PlantItem.realPhotoResId ?: PlantItem.drawableResId`)
 */
data class ArKanvasSpriteSpec(
    val elementId: String,
    val plant: PlantItem,
    val spriteUri: String?,
    val imageUrl: String?,
    val fallbackDrawableRes: Int,
    val localXMeter: Float,
    val localZMeter: Float,
    val worldHeightMeters: Float,
    val zIndex: Int,
    val depthFactor: Float,
    val baseRotationDeg: Float,
    val scale: Float,
    val isFromAiRender: Boolean,
)

/** Pergeseran posisi 3D (meter) akibat parallax kemiringan/pergerakan perangkat. */
data class ArParallaxShiftMeters(
    val shiftXMeter: Float,
    val shiftYMeter: Float,
    val shiftZMeter: Float,
)

/**
 * Filter baseline lembut untuk pitch/roll sensor agar posisi memegang HP yang
 * menunduk ke tanah tetap menjadi titik netral (0 delta), dan gerakan/miring
 * relatif menghasilkan parallax berlapis tanpa drift permanen.
 */
class ArRelativeTiltFilter(
    private val adaptasiBaseline: Float = 0.06f,
) {
    private var baselinePitch: Float? = null
    private var baselineRoll: Float? = null
    private var lastDeltaPitch: Float = 0f
    private var lastDeltaRoll: Float = 0f

    fun update(pitchRad: Float, rollRad: Float): Pair<Float, Float> {
        if (!pitchRad.isFinite() || !rollRad.isFinite()) return lastDeltaPitch to lastDeltaRoll
        val bPitch = baselinePitch
        val bRoll = baselineRoll
        if (bPitch == null || bRoll == null) {
            baselinePitch = pitchRad
            baselineRoll = rollRad
            lastDeltaPitch = 0f
            lastDeltaRoll = 0f
            return 0f to 0f
        }
        val dPitch = (pitchRad - bPitch).coerceIn(-0.9f, 0.9f)
        val dRoll = (rollRad - bRoll).coerceIn(-0.9f, 0.9f)
        baselinePitch = bPitch + (pitchRad - bPitch) * adaptasiBaseline
        baselineRoll = bRoll + (rollRad - bRoll) * adaptasiBaseline
        lastDeltaPitch = dPitch
        lastDeltaRoll = dRoll
        return dPitch to dRoll
    }

    fun currentDelta(): Pair<Float, Float> = lastDeltaPitch to lastDeltaRoll

    fun reset() {
        baselinePitch = null
        baselineRoll = null
        lastDeltaPitch = 0f
        lastDeltaRoll = 0f
    }
}

object ArKanvas25dHelper {

    /** Amplitudo parallax maksimal di ruang AR (meter) pada lapisan terdepan (zIndex = 2). */
    const val PARALLAX_MAX_X_METERS = 0.14f
    const val PARALLAX_MAX_Y_METERS = 0.06f
    const val PARALLAX_MAX_Z_METERS = 0.08f

    /**
     * Pilih URI sprite hasil render AI untuk [plantId]:
     * pakai [explicitSpriteUri] bila tersedia, jika tidak cari di [placedElements]
     * Kanvas 2.5D yang memiliki `customPhotoUri` untuk spesies yang sama.
     */
    fun resolvePreferredSpriteUri(
        plantId: String,
        placedElements: List<PlacedElement>,
        explicitSpriteUri: String? = null,
    ): String? {
        if (!explicitSpriteUri.isNullOrBlank()) return explicitSpriteUri
        return placedElements
            .firstOrNull { it.plant.id == plantId && !it.customPhotoUri.isNullOrBlank() }
            ?.customPhotoUri
            ?.takeIf { it.isNotBlank() }
    }

    /**
     * Hitung lebar & kedalaman jejak taman di AR (meter) berdasarkan luas lahan R1 (m^2).
     */
    fun gardenFootprintMeters(luasLahanSqm: Float): Pair<Float, Float> {
        val safeArea = if (luasLahanSqm.isFinite() && luasLahanSqm > 0f) {
            luasLahanSqm.coerceIn(1f, 36f)
        } else {
            8.5f
        }
        val width = sqrt(safeArea * 1.35f).coerceIn(1.6f, 4.5f)
        val depth = (width * 0.65f).coerceIn(1.0f, 3.0f)
        return width to depth
    }

    /**
     * Petakan seluruh elemen Kanvas 2.5D ([placedElements]) menjadi komposisi taman 2.5D
     * di ruang AR relatif terhadap satu anchor lantai.
     */
    fun mapKanvasKeArSprites(
        placedElements: List<PlacedElement>,
        luasLahanSqm: Float = 8.5f,
    ): List<ArKanvasSpriteSpec> {
        if (placedElements.isEmpty()) return emptyList()
        val (widthM, depthM) = gardenFootprintMeters(luasLahanSqm)
        return placedElements.map { el ->
            val asset = ArPlantCatalog.assetFor(el.plant)
            val safeXRatio = if (el.xRatio.isFinite()) el.xRatio.coerceIn(0.05f, 0.95f) else 0.5f
            val safeYRatio = if (el.yRatio.isFinite()) el.yRatio.coerceIn(0.05f, 0.95f) else 0.6f
            val clampedZIndex = el.zIndex.coerceIn(0, 2)
            val safeScale = if (el.scale.isFinite()) el.scale.coerceIn(0.35f, 2.5f) else 1.0f
            val safeRot = if (el.rotation.isFinite()) el.rotation else 0f

            val localX = (safeXRatio - 0.5f) * widthM
            val yDepthOffset = (safeYRatio - 0.60f) * depthM * 0.65f
            val layerStep = (clampedZIndex - 1) * 0.35f
            val localZ = (yDepthOffset + layerStep).coerceIn(-2.2f, 2.2f)

            val worldHeight = (asset.realWorldHeightMeters * safeScale).coerceIn(0.18f, 3.5f)
            val spriteUri = el.customPhotoUri?.takeIf { it.isNotBlank() }

            ArKanvasSpriteSpec(
                elementId = el.id,
                plant = el.plant,
                spriteUri = spriteUri,
                imageUrl = el.plant.imageUrl?.takeIf { it.isNotBlank() },
                fallbackDrawableRes = asset.fallbackDrawableRes,
                localXMeter = localX,
                localZMeter = localZ,
                worldHeightMeters = worldHeight,
                zIndex = clampedZIndex,
                depthFactor = KanvasHidup.faktorKedalaman(clampedZIndex),
                baseRotationDeg = safeRot,
                scale = safeScale,
                isFromAiRender = spriteUri != null,
            )
        }
    }

    /**
     * Buat spesifikasi sprite 2.5D saat menanam satu tanaman dari picker AR,
     * tetap memakai potongan render AI (`customPhotoUri`) jika ada di Kanvas 2.5D.
     */
    fun spriteUntukTanamSatuan(
        nodeId: String,
        plant: PlantItem,
        placedElements: List<PlacedElement>,
    ): ArKanvasSpriteSpec {
        val asset = ArPlantCatalog.assetFor(plant)
        val matchingEl = placedElements.firstOrNull {
            it.plant.id == plant.id && !it.customPhotoUri.isNullOrBlank()
        } ?: placedElements.firstOrNull { it.plant.id == plant.id }
        val spriteUri = matchingEl?.customPhotoUri?.takeIf { it.isNotBlank() }
        val zIdx = (matchingEl?.zIndex ?: 1).coerceIn(0, 2)
        val scale = (matchingEl?.scale ?: 1.0f).coerceIn(0.35f, 2.5f)
        val safeRot = matchingEl?.rotation?.takeIf { it.isFinite() } ?: 0f
        return ArKanvasSpriteSpec(
            elementId = nodeId,
            plant = plant,
            spriteUri = spriteUri,
            imageUrl = plant.imageUrl?.takeIf { it.isNotBlank() },
            fallbackDrawableRes = asset.fallbackDrawableRes,
            localXMeter = 0f,
            localZMeter = 0f,
            worldHeightMeters = (asset.realWorldHeightMeters * scale).coerceIn(0.18f, 3.5f),
            zIndex = zIdx,
            depthFactor = KanvasHidup.faktorKedalaman(zIdx),
            baseRotationDeg = safeRot,
            scale = scale,
            isFromAiRender = spriteUri != null,
        )
    }

    /**
     * Hitung sudut pivot Y (derajat) agar billboard 2.5D (normal default +Z) selalu
     * berputar menghadap kamera HP pengguna di ruang 3D AR.
     */
    fun computeBillboardYawDeg(
        nodeWorldX: Float,
        nodeWorldZ: Float,
        cameraWorldX: Float,
        cameraWorldZ: Float,
    ): Float {
        if (!nodeWorldX.isFinite() || !nodeWorldZ.isFinite() ||
            !cameraWorldX.isFinite() || !cameraWorldZ.isFinite()
        ) {
            return 0f
        }
        val dx = (cameraWorldX - nodeWorldX).toDouble()
        val dz = (cameraWorldZ - nodeWorldZ).toDouble()
        if (dx * dx + dz * dz < 1e-6) return 0f
        val deg = (atan2(dx, dz) * (180.0 / PI)).toFloat()
        return if (deg.isFinite()) deg else 0f
    }

    /**
     * Hitung pergeseran parallax berlapis (meter) mengikuti kemiringan/pergerakan HP
     * dan bobot kedalaman lapisan (`0.35` latar, `0.65` tengah, `1.0` depan).
     */
    fun computeParallaxOffsetMeters(
        pitchRad: Float,
        rollRad: Float,
        depthFactor: Float,
    ): ArParallaxShiftMeters {
        if (!pitchRad.isFinite() || !rollRad.isFinite() || !depthFactor.isFinite()) {
            return ArParallaxShiftMeters(0f, 0f, 0f)
        }
        val factor = depthFactor.coerceIn(0f, 1f)
        val clampedRoll = rollRad.coerceIn(-1f, 1f)
        val clampedPitch = pitchRad.coerceIn(-1f, 1f)
        val x = (-clampedRoll * PARALLAX_MAX_X_METERS * factor)
            .coerceIn(-PARALLAX_MAX_X_METERS, PARALLAX_MAX_X_METERS)
        val y = (clampedPitch * PARALLAX_MAX_Y_METERS * factor)
            .coerceIn(-PARALLAX_MAX_Y_METERS, PARALLAX_MAX_Y_METERS)
        val z = (-clampedPitch * PARALLAX_MAX_Z_METERS * factor)
            .coerceIn(-PARALLAX_MAX_Z_METERS, PARALLAX_MAX_Z_METERS)
        return ArParallaxShiftMeters(
            shiftXMeter = if (x.isFinite()) x else 0f,
            shiftYMeter = if (y.isFinite()) y else 0f,
            shiftZMeter = if (z.isFinite()) z else 0f,
        )
    }
}
