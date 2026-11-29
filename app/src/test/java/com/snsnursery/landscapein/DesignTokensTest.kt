package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.theme.AppContentSpacing
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppScreenPadding
import com.snsnursery.landscapein.ui.theme.AppSpace
import com.snsnursery.landscapein.ui.theme.StudioTeks
import com.snsnursery.landscapein.ui.theme.Typography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kontrak token house system LandscapeIN: skala jarak, radius tunggal,
 * skala tipografi, dan penjaga bahasa. Murni JVM: tanpa Android.
 */
class DesignTokensTest {

    @Test
    fun `skala jarak naik monoton sesuai token`() {
        assertEquals(2, AppSpace.S2.value.toInt())
        assertEquals(4, AppSpace.S4.value.toInt())
        assertEquals(6, AppSpace.S6.value.toInt())
        assertEquals(8, AppSpace.S8.value.toInt())
        assertEquals(10, AppSpace.S10.value.toInt())
        assertEquals(12, AppSpace.S12.value.toInt())
        assertEquals(14, AppSpace.S14.value.toInt())
        assertEquals(16, AppSpace.S16.value.toInt())
        assertEquals(24, AppSpace.S24.value.toInt())
        assertEquals(32, AppSpace.S32.value.toInt())
    }

    @Test
    fun `satu radius dan padding layar terikat token`() {
        assertEquals(16, AppCornerRadius.value.toInt())
        assertEquals(16, AppScreenPadding.value.toInt())
        assertEquals(12, AppContentSpacing.value.toInt())
    }

    @Test
    fun `skala tipografi sesuai tabel sistem`() {
        assertEquals(20, Typography.headlineSmall.fontSize.value.toInt())
        assertEquals(18, Typography.titleLarge.fontSize.value.toInt())
        assertEquals(16, Typography.titleMedium.fontSize.value.toInt())
        assertEquals(14, Typography.titleSmall.fontSize.value.toInt())
        assertEquals(14, Typography.bodyLarge.fontSize.value.toInt())
        assertEquals(12, Typography.bodyMedium.fontSize.value.toInt())
        assertEquals(13, Typography.labelLarge.fontSize.value.toInt())
    }

    @Test
    fun `penjaga bahasa menolak strip panjang dan kata asing`() {
        assertTrue(StudioTeks.bersih("Render Taman"))
        assertTrue(StudioTeks.bersih("Kuota habis"))
        assertFalse(StudioTeks.bersih("Ubah gaya \u2014 taman"))
        assertFalse(StudioTeks.bersih("Upload foto"))
    }

    @Test
    fun `rapikan mengganti strip panjang dengan koma`() {
        assertEquals("a, b", StudioTeks.rapikan("a \u2014 b"))
        assertEquals("a, b", StudioTeks.rapikan("a \u2013 b"))
    }
}
