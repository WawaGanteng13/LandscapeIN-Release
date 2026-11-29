package com.snsnursery.landscapein

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.data.model.WaterRequirement
import com.snsnursery.landscapein.ui.ar.ArKanvas25dHelper
import com.snsnursery.landscapein.ui.ar.ArPlacementScreen
import com.snsnursery.landscapein.ui.ar.ArRelativeTiltFilter
import com.snsnursery.landscapein.ui.ar.decodeArSpriteBitmap
import com.snsnursery.landscapein.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * Verifikasi AR 2.5D berbasis objek hasil render AI:
 * 1. Pemetaan [PlacedElement] Kanvas 2.5D -> komposisi AR tetap memakai `customPhotoUri`
 *    hasil render AI (bukan ikon katalog).
 * 2. Penanaman satuan dari picker AR memprioritaskan sprite hasil render AI.
 * 3. Perhitungan pivot sumbu-Y (billboard menghadap kamera) di berbagai kuadran.
 * 4. Perhitungan parallax kedalaman berlapis (`zIndex` 0 < 1 < 2) dan filter tilt.
 * 5. Decode bitmap PNG transparan sprite AI (`decodeArSpriteBitmap`) + UI Robolectric aman.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ArKanvas25dTest {

    @get:Rule
    val compose = createComposeRule()

    private fun samplePlant(
        id: String,
        category: PlantCategory,
        realPhotoResId: Int? = 101,
        drawableResId: Int = 202,
    ) = PlantItem(
        id = id,
        botanicalName = "Botanical $id",
        commonName = "Tanaman $id",
        category = category,
        priceIdr = 25_000L,
        currentStock = 12,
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
    fun `kanvas 2_5D dengan sprite AI memetakan customPhotoUri ke AR tanpa jatuh ke ikon`() {
        val tree = samplePlant("sns-tr-001", PlantCategory.TREE_POHON)
        val shrub = samplePlant("sns-sh-001", PlantCategory.SHRUB_PERDU)
        val ground = samplePlant("sns-gc-001", PlantCategory.GROUND_COVER)

        val elements = listOf(
            PlacedElement(
                id = "el-bg",
                plant = tree,
                xRatio = 0.2f,
                yRatio = 0.35f,
                scale = 1.2f,
                rotation = -5f,
                zIndex = 0,
                customPhotoUri = "file:///sprites/ai_tree.png",
            ),
            PlacedElement(
                id = "el-mid",
                plant = shrub,
                xRatio = 0.5f,
                yRatio = 0.6f,
                scale = 1.0f,
                rotation = 0f,
                zIndex = 1,
                customPhotoUri = "file:///sprites/ai_shrub.png",
            ),
            PlacedElement(
                id = "el-fg",
                plant = ground,
                xRatio = 0.85f,
                yRatio = 0.85f,
                scale = 0.9f,
                rotation = 8f,
                zIndex = 2,
                customPhotoUri = null,
            ),
        )

        val specs = ArKanvas25dHelper.mapKanvasKeArSprites(elements, luasLahanSqm = 10f)
        assertEquals(3, specs.size)

        val bg = specs[0]
        val mid = specs[1]
        val fg = specs[2]

        assertTrue(bg.isFromAiRender)
        assertEquals("file:///sprites/ai_tree.png", bg.spriteUri)
        assertTrue(mid.isFromAiRender)
        assertEquals("file:///sprites/ai_shrub.png", mid.spriteUri)
        assertFalse(fg.isFromAiRender)
        assertNull(fg.spriteUri)

        // Urutan kiri-tengah-kanan dan kedalaman zIndex 0 < 1 < 2 terjaga di ruang AR.
        assertTrue(bg.localXMeter < mid.localXMeter)
        assertTrue(mid.localXMeter < fg.localXMeter)
        assertTrue(bg.localZMeter < mid.localZMeter)
        assertTrue(mid.localZMeter < fg.localZMeter)
        assertTrue(bg.depthFactor < mid.depthFactor)
        assertTrue(mid.depthFactor < fg.depthFactor)
    }

    @Test
    fun `tanam satuan di AR memakai sprite hasil render AI jika spesies ada di kanvas`() {
        val tree = samplePlant("sns-tr-002", PlantCategory.TREE_POHON)
        val other = samplePlant("sns-sh-001", PlantCategory.SHRUB_PERDU)
        val canvasElements = listOf(
            PlacedElement(
                id = "el-1",
                plant = tree,
                scale = 1.4f,
                zIndex = 2,
                customPhotoUri = "file:///sprites/tabebuya_ai.png",
            ),
        )

        val aiSpec = ArKanvas25dHelper.spriteUntukTanamSatuan("s1", tree, canvasElements)
        assertTrue(aiSpec.isFromAiRender)
        assertEquals("file:///sprites/tabebuya_ai.png", aiSpec.spriteUri)
        assertEquals(2, aiSpec.zIndex)

        val fallbackSpec = ArKanvas25dHelper.spriteUntukTanamSatuan("s2", other, canvasElements)
        assertFalse(fallbackSpec.isFromAiRender)
        assertNull(fallbackSpec.spriteUri)
        assertEquals(101, fallbackSpec.fallbackDrawableRes)
    }

    @Test
    fun `pivot billboard menghadap kamera di keempat kuadran`() {
        // Kamera tepat di depan (+Z) -> yaw 0 derajat
        assertEquals(0f, ArKanvas25dHelper.computeBillboardYawDeg(0f, 0f, 0f, 2f), 0.1f)
        // Kamera di kanan (+X) -> yaw +90 derajat
        assertEquals(90f, ArKanvas25dHelper.computeBillboardYawDeg(0f, 0f, 2f, 0f), 0.1f)
        // Kamera di kiri (-X) -> yaw -90 derajat
        assertEquals(-90f, ArKanvas25dHelper.computeBillboardYawDeg(0f, 0f, -2f, 0f), 0.1f)
        // Kamera di belakang (-Z) -> |yaw| 180 derajat
        assertEquals(180f, abs(ArKanvas25dHelper.computeBillboardYawDeg(0f, 0f, 0f, -2f)), 0.1f)
        // Input NaN aman -> 0
        assertEquals(0f, ArKanvas25dHelper.computeBillboardYawDeg(Float.NaN, 0f, 1f, 1f), 0.01f)
    }

    @Test
    fun `parallax berlapis proporsional terhadap faktor kedalaman dan aman terhadap nilai ekstrem`() {
        val neutral = ArKanvas25dHelper.computeParallaxOffsetMeters(0f, 0f, 1f)
        assertEquals(0f, neutral.shiftXMeter, 0.0001f)
        assertEquals(0f, neutral.shiftYMeter, 0.0001f)
        assertEquals(0f, neutral.shiftZMeter, 0.0001f)

        val bg = ArKanvas25dHelper.computeParallaxOffsetMeters(0.25f, -0.35f, 0.35f)
        val mid = ArKanvas25dHelper.computeParallaxOffsetMeters(0.25f, -0.35f, 0.65f)
        val fg = ArKanvas25dHelper.computeParallaxOffsetMeters(0.25f, -0.35f, 1.0f)

        assertTrue(abs(bg.shiftXMeter) < abs(mid.shiftXMeter))
        assertTrue(abs(mid.shiftXMeter) < abs(fg.shiftXMeter))
        assertTrue(abs(bg.shiftZMeter) < abs(fg.shiftZMeter))

        val extreme = ArKanvas25dHelper.computeParallaxOffsetMeters(Float.POSITIVE_INFINITY, Float.NaN, 1f)
        assertEquals(0f, extreme.shiftXMeter, 0.0001f)
    }

    @Test
    fun `filter tilt relatif menetapkan baseline pertama tanpa lonjakan`() {
        val filter = ArRelativeTiltFilter(adaptasiBaseline = 0.1f)
        val (p0, r0) = filter.update(-0.7f, 0.1f)
        assertEquals(0f, p0, 0.0001f)
        assertEquals(0f, r0, 0.0001f)

        val (p1, r1) = filter.update(-0.5f, 0.3f)
        assertEquals(0.2f, p1, 0.02f)
        assertEquals(0.2f, r1, 0.02f)

        filter.reset()
        assertEquals(0f to 0f, filter.currentDelta())
    }

    @Test
    fun `decodeArSpriteBitmap memuat sprite PNG lokal dan mengecilkan ukuran berlebih`() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dir = File(context.cacheDir, "ar_sprite_test").apply { mkdirs() }
        val pngFile = File(dir, "sprite_ai_test.png")
        val source = Bitmap.createBitmap(1024, 512, Bitmap.Config.ARGB_8888)
        source.eraseColor(0x882E7D32.toInt())
        FileOutputStream(pngFile).use { out ->
            source.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        source.recycle()

        val decoded = decodeArSpriteBitmap(
            context = context,
            uriString = Uri.fromFile(pngFile).toString(),
            maxDimensionPx = 256,
        )
        assertNotNull(decoded)
        assertTrue(decoded!!.width <= 256)
        assertTrue(decoded.height <= 256)
        assertEquals(256, decoded.width)
        assertEquals(128, decoded.height)
    }

    @Test
    fun `ArPlacementScreen dengan placedElements render AI tampil aman di Robolectric`() {
        val plant = samplePlant(
            id = "sns-tr-001",
            category = PlantCategory.TREE_POHON,
            realPhotoResId = R.drawable.real_ketapang_kencana,
            drawableResId = R.drawable.ic_plant_ketapang_kencana,
        )
        val placed = listOf(
            PlacedElement(
                id = "ai-1",
                plant = plant,
                xRatio = 0.45f,
                yRatio = 0.55f,
                scale = 1.15f,
                zIndex = 2,
                customPhotoUri = "file:///nonexistent_fallback_safe.png",
            ),
        )

        compose.setContent {
            MyApplicationTheme {
                ArPlacementScreen(
                    availablePlants = listOf(plant),
                    placedElements = placed,
                    luasLahanSqm = 12f,
                    kanvasHidupAktif = true,
                    onClose = {},
                    onApplyToCanvas = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("ar_placement_screen").assertIsDisplayed()
        compose.onNodeWithTag("ar_status_card").assertIsDisplayed()
    }
}
