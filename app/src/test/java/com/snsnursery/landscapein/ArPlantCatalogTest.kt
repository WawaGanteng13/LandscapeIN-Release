package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.data.model.WaterRequirement
import com.snsnursery.landscapein.ui.ar.ArPlantCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * G4 — Pemetaan katalog → aset AR: tiap kategori punya slot GLB + fallback billboard
 * PNG yang selalu terisi, dan skala nyata pohon > semak > ground cover.
 */
class ArPlantCatalogTest {

    private fun plant(
        id: String,
        category: PlantCategory,
        realPhotoResId: Int? = 1234,
        drawableResId: Int = 5678,
    ) = PlantItem(
        id = id,
        botanicalName = "Botanical $id",
        commonName = "Tanaman $id",
        category = category,
        priceIdr = 10_000L,
        currentStock = 10,
        densityPerSqm = 4,
        spacingCm = 40,
        sunlight = SunlightRequirement.FULL_SUN,
        waterNeed = WaterRequirement.MODERATE,
        floweringNotes = "-",
        description = "-",
        drawableResId = drawableResId,
        realPhotoResId = realPhotoResId,
        sampleCalculationTip = "-",
    )

    @Test
    fun `setiap kategori punya tinggi default positif dan slot glb`() {
        PlantCategory.values().forEach { category ->
            val height = ArPlantCatalog.defaultHeightFor(category)
            assertTrue("tinggi $category harus > 0", height > 0f)

            val asset = ArPlantCatalog.assetFor(plant("id-$category", category))
            assertTrue(asset.glbAssetPath.startsWith("models/ar/"))
            assertTrue(asset.glbAssetPath.endsWith(".glb"))
            assertTrue(asset.fallbackDrawableRes != 0)
        }
    }

    @Test
    fun `urutan skala nyata pohon lebih tinggi dari semak lebih tinggi dari ground cover`() {
        val tree = ArPlantCatalog.defaultHeightFor(PlantCategory.TREE_POHON)
        val shrub = ArPlantCatalog.defaultHeightFor(PlantCategory.SHRUB_PERDU)
        val ground = ArPlantCatalog.defaultHeightFor(PlantCategory.GROUND_COVER)
        assertTrue(tree > shrub)
        assertTrue(shrub > ground)
    }

    @Test
    fun `id katalog dikenal memakai override tinggi dan file glb batch awal`() {
        val ketapang = ArPlantCatalog.assetFor(plant("sns-tr-001", PlantCategory.TREE_POHON))
        assertEquals(3.00f, ketapang.realWorldHeightMeters)
        assertEquals("models/ar/tree_ketapang.glb", ketapang.glbAssetPath)

        val arachis = ArPlantCatalog.assetFor(plant("sns-gc-001", PlantCategory.GROUND_COVER))
        assertEquals(0.25f, arachis.realWorldHeightMeters)
        assertEquals("models/ar/groundcover_arachis.glb", arachis.glbAssetPath)
    }

    @Test
    fun `id tak dikenal memakai default kategori dan glb generik`() {
        val custom = ArPlantCatalog.assetForPlantId(
            plantId = "foto-kustom-1",
            category = PlantCategory.SHRUB_PERDU,
            fallbackDrawableRes = 9999
        )
        assertEquals(
            ArPlantCatalog.defaultHeightFor(PlantCategory.SHRUB_PERDU),
            custom.realWorldHeightMeters
        )
        assertEquals("models/ar/shrub_generic.glb", custom.glbAssetPath)
        assertEquals(9999, custom.fallbackDrawableRes)
    }

    @Test
    fun `fallback memakai foto real bila ada else drawable ikon`() {
        val withPhoto = ArPlantCatalog.assetFor(plant("x", PlantCategory.TREE_POHON, realPhotoResId = 111))
        assertEquals(111, withPhoto.fallbackDrawableRes)

        val iconOnly = ArPlantCatalog.assetFor(
            plant("y", PlantCategory.TREE_POHON, realPhotoResId = null, drawableResId = 222)
        )
        assertEquals(222, iconOnly.fallbackDrawableRes)
    }

    @Test
    fun `id berbeda menghasilkan path glb berbeda antar batch awal`() {
        val a = ArPlantCatalog.assetFor(plant("sns-tr-001", PlantCategory.TREE_POHON))
        val b = ArPlantCatalog.assetFor(plant("sns-tr-002", PlantCategory.TREE_POHON))
        assertNotEquals(a.glbAssetPath, b.glbAssetPath)
    }
}
