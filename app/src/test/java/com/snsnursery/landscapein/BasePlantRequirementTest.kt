package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.data.model.EnvironmentType
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.data.model.WaterRequirement
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.ai.AreaTanamHelper
import com.snsnursery.landscapein.ui.ai.IsiKlaster
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import com.snsnursery.landscapein.ui.ai.RabZonaCalculator
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Pure-JVM base unit test class for plant requirement calculations across
 * diverse land sizes (edge/zero/negative, balcony, residential yard, estate).
 *
 * Subclasses may override fixtures or reuse protected assertion helpers to
 * validate specialized plant catalogs, spacing rules, or quotation profiles.
 */
open class BasePlantRequirementTest {

    protected lateinit var repository: SnsNurseryRepository
        private set

    protected open val standardLandSizesSqm: List<Float> = listOf(
        0.5f,
        1.0f,
        2.5f,
        4.0f,
        5.0f,
        12.0f,
        25.0f,
        50.0f,
        100.0f,
        250.0f
    )

    @Before
    open fun setUpRepository() {
        repository = SnsNurseryRepository()
    }

    protected fun fullFramePolygon(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0f, 0f),
        TitikAreaTanam(1f, 0f),
        TitikAreaTanam(1f, 1f),
        TitikAreaTanam(0f, 1f)
    )

    protected fun halfPolygon(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0f, 0.5f),
        TitikAreaTanam(1f, 0.5f),
        TitikAreaTanam(1f, 1f),
        TitikAreaTanam(0f, 1f)
    )

    protected fun quarterPolygon(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0f, 0f),
        TitikAreaTanam(0.5f, 0f),
        TitikAreaTanam(0.5f, 0.5f),
        TitikAreaTanam(0f, 0.5f)
    )

    protected fun createTestPlant(
        id: String = "test-plant-001",
        category: PlantCategory = PlantCategory.GROUND_COVER,
        densityPerSqm: Int = 10,
        spacingCm: Int = 30,
        priceIdr: Long = 10_000L
    ): PlantItem = PlantItem(
        id = id,
        botanicalName = "Testus plantus",
        commonName = "Tanaman Uji",
        category = category,
        priceIdr = priceIdr,
        currentStock = 500,
        densityPerSqm = densityPerSqm,
        spacingCm = spacingCm,
        sunlight = SunlightRequirement.FULL_SUN,
        waterNeed = WaterRequirement.MODERATE,
        environment = EnvironmentType.OUTDOOR,
        droughtTolerant = true,
        floweringNotes = "Uji",
        description = "Fixture pengujian kebutuhan tanaman",
        drawableResId = R.drawable.ic_plant_arachis_pintoi,
        sampleCalculationTip = "Fixture",
        isInternalInventory = true,
        needsAdminQuote = false
    )

    protected fun assertQuantitiesNonDecreasing(plant: PlantItem, landSizes: List<Float>) {
        var previousQty = 0
        for (areaSqm in landSizes) {
            val qty = repository.calculateQuantityForArea(plant, areaSqm)
            assertTrue(
                "Quantity for ${plant.id} at ${areaSqm}m2 must be >= 1, got $qty",
                qty >= 1
            )
            assertTrue(
                "Quantity for ${plant.id} must be non-decreasing ($previousQty -> $qty at ${areaSqm}m2)",
                qty >= previousQty
            )
            previousQty = qty
        }
    }

    @Test
    fun `zero negative and fractional tiny land sizes clamp to minimum one unit`() {
        val arachis = repository.getPlantById("sns-gc-001")!!
        val rumput = repository.getPlantById("sns-gc-002")!!

        listOf(-10f, -0.5f, 0f, 0.01f, 0.04f).forEach { area ->
            assertEquals(1, repository.calculateQuantityForArea(arachis, area))
            assertEquals(1, repository.calculateQuantityForArea(rumput, area))
        }
    }

    @Test
    fun `fractional rounding matches density per sqm across small and medium areas`() {
        val arachis = repository.getPlantById("sns-gc-001")!! // density 20/m2
        val rombusa = repository.getPlantById("sns-sh-002")!! // density 9/m2
        val pucukMerah = repository.getPlantById("sns-sh-001")!! // density 4/m2

        val testAreas = listOf(0.5f, 1.25f, 2.5f, 4.0f, 5.0f, 8.75f, 15.3f)
        for (area in testAreas) {
            assertEquals(
                maxOf(1, (area * 20).roundToInt()),
                repository.calculateQuantityForArea(arachis, area)
            )
            assertEquals(
                maxOf(1, (area * 9).roundToInt()),
                repository.calculateQuantityForArea(rombusa, area)
            )
            assertEquals(
                maxOf(1, (area * 4).roundToInt()),
                repository.calculateQuantityForArea(pucukMerah, area)
            )
        }
    }

    @Test
    fun `all internal catalog plants scale monotonically across standard land sizes`() {
        val internalPlants = repository.getAllInternalPlants()
        assertTrue(internalPlants.isNotEmpty())

        internalPlants.forEach { plant ->
            assertQuantitiesNonDecreasing(plant, standardLandSizesSqm)
        }
    }

    @Test
    fun `preRenderQuantities scales with area and clamps extreme land sizes`() {
        val templateId = RenderStyleTemplates.ALL
            .first { !RenderStyleTemplates.isIkutReferensi(it.id) }
            .id

        val smallChips = PreRenderQuantities.awal(repository, templateId, 2.0f)
        val largeChips = PreRenderQuantities.awal(repository, templateId, 50.0f)
        assertTrue(smallChips.isNotEmpty())
        assertEquals(smallChips.size, largeChips.size)

        smallChips.zip(largeChips).forEach { (small, large) ->
            assertEquals(small.plantId, large.plantId)
            assertTrue(
                "Large area quantity (${large.jumlah}) should be >= small area (${small.jumlah}) for ${small.plantId}",
                large.jumlah >= small.jumlah
            )
        }

        // Oversized 1000 m2 estate clamps high-density species (20/m2 -> 20,000) to JUMLAH_MAKS (9999)
        val extremeChips = PreRenderQuantities.awal(repository, templateId, 1000.0f)
        extremeChips.forEach { chip ->
            assertTrue(
                "Chip ${chip.plantId} exceeded bounds: ${chip.jumlah}",
                chip.jumlah in PreRenderQuantities.JUMLAH_MIN..PreRenderQuantities.JUMLAH_MAKS
            )
        }
        val arachisChip = extremeChips.firstOrNull { it.plantId == "sns-gc-001" }
        assertNotNull(arachisChip)
        assertEquals(PreRenderQuantities.JUMLAH_MAKS, arachisChip!!.jumlah)
    }

    @Test
    fun `effective polygon area clamps to valid domain bounds across land sizes`() {
        assertNull(AreaTanamHelper.luasEfektifSqm(fullFramePolygon(), 0f))
        assertNull(AreaTanamHelper.luasEfektifSqm(fullFramePolygon(), -12f))
        assertNull(AreaTanamHelper.luasEfektifSqm(fullFramePolygon(), Float.NaN))

        // Tiny manual area or small fraction clamps upward to LUAS_MIN_SQM (0.5 m2)
        assertEquals(
            AreaTanamHelper.LUAS_MIN_SQM,
            AreaTanamHelper.luasEfektifSqm(quarterPolygon(), 1.0f)!!,
            0.0001f
        )

        // Half polygon at 20 m2 = 10 m2 effective area
        assertEquals(
            10.0f,
            AreaTanamHelper.luasEfektifSqm(halfPolygon(), 20.0f)!!,
            0.0001f
        )

        // Very large manual area clamps downward to LUAS_MAKS_SQM (250 m2)
        assertEquals(
            AreaTanamHelper.LUAS_MAKS_SQM,
            AreaTanamHelper.luasEfektifSqm(fullFramePolygon(), 600.0f)!!,
            0.0001f
        )
    }

    @Test
    fun `triangular spacing formula handles diverse zone areas and grass slabs`() {
        assertEquals(0, RabZonaCalculator.jumlahTanamanSegitiga(0f, 20))
        assertEquals(0, RabZonaCalculator.jumlahTanamanSegitiga(-3f, 20))
        assertEquals(0, RabZonaCalculator.jumlahTanamanSegitiga(Float.NaN, 20))

        // Triangular spacing formula: ceil(area / (spacingM^2 * 0.866))
        val areas = listOf(0.5f, 1.0f, 4.25f, 12.0f, 40.0f, 120.0f)
        var prev20cm = 0
        var prev30cm = 0
        for (area in areas) {
            val qty20 = RabZonaCalculator.jumlahTanamanSegitiga(area, 20)
            val qty30 = RabZonaCalculator.jumlahTanamanSegitiga(area, 30)
            val grassSlabs = RabZonaCalculator.jumlahTanamanSegitiga(area, 0)

            assertTrue(qty20 >= qty30)
            assertTrue(qty20 >= prev20cm)
            assertTrue(qty30 >= prev30cm)
            assertEquals(ceil(area).toInt().coerceAtLeast(1), grassSlabs)

            prev20cm = qty20
            prev30cm = qty30
        }
    }

    @Test
    fun `cluster bbox calculation scales proportionally and respects canvas cap`() {
        val halfFrameBox = IdentifikasiCocok.Bbox(0, 0, 1000, 500) // fraction 0.5
        val smallCount = IsiKlaster.hitungJumlah(halfFrameBox, luasBedengM2 = 2.0f, spacingCm = 25)
        val mediumCount = IsiKlaster.hitungJumlah(halfFrameBox, luasBedengM2 = 4.0f, spacingCm = 25)
        val hugeCount = IsiKlaster.hitungJumlah(halfFrameBox, luasBedengM2 = 100.0f, spacingCm = 25)

        // 0.5 * 2.0 = 1.0 m2 -> 1.0 / 0.0625 = 16
        assertEquals(16, smallCount)
        // 0.5 * 4.0 = 2.0 m2 -> 2.0 / 0.0625 = 32
        assertEquals(32, mediumCount)
        // 0.5 * 100.0 = 50.0 m2 -> clamped to MAKS_ISI (40)
        assertEquals(IsiKlaster.MAKS_ISI, hugeCount)
    }

    @Test
    fun `quotation area floor and cost scaling remain consistent across land sizes`() {
        val groundCover = createTestPlant(
            id = "test-gc-fixed",
            category = PlantCategory.GROUND_COVER,
            densityPerSqm = 10,
            priceIdr = 5_000L
        )
        val elements = listOf(PlacedElement(id = "e1", plant = groundCover, scale = 1.0f))

        // Area below 2 m2 uses effectiveArea = max(2f, areaSqm) for labor/soil/drainage
        val tinyQuote = repository.calculateQuotation(elements, areaSqm = 0.5f)
        val twoSqmQuote = repository.calculateQuotation(elements, areaSqm = 2.0f)
        val largeQuote = repository.calculateQuotation(elements, areaSqm = 50.0f)

        assertEquals(tinyQuote.installationLaborCost, twoSqmQuote.installationLaborCost)
        assertEquals(tinyQuote.soilAndCompostCost, twoSqmQuote.soilAndCompostCost)
        assertEquals(tinyQuote.drainageLayerCost, twoSqmQuote.drainageLayerCost)
        assertTrue(largeQuote.totalPlantCost > twoSqmQuote.totalPlantCost)
        assertTrue(largeQuote.grandTotal > twoSqmQuote.grandTotal)
        assertTrue(largeQuote.estimatedDays >= twoSqmQuote.estimatedDays)
    }
}
