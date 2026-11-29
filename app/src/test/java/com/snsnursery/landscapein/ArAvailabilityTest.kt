package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ar.ArAvailabilityMapper
import com.snsnursery.landscapein.ui.ar.ArFallbackReason
import com.snsnursery.landscapein.ui.ar.ArModeDecision
import com.snsnursery.landscapein.ui.ar.ArSupportStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * G4 — Logika ketersediaan AR: pemetaan flag ARCore → status → keputusan mode
 * (AR nyata vs degradasi mulus ke kanvas 2.5D foto). Murni JVM, tanpa ARCore.
 */
class ArAvailabilityTest {

    @Test
    fun `didukung menjadi UseArScene`() {
        assertEquals(
            ArSupportStatus.SUPPORTED,
            ArAvailabilityMapper.fromArCoreFlags(isSupported = true, isTransient = false)
        )
        assertEquals(
            ArModeDecision.UseArScene,
            ArAvailabilityMapper.decide(ArSupportStatus.SUPPORTED)
        )
    }

    @Test
    fun `transien menjadi CheckingAvailability bukan error`() {
        assertEquals(
            ArSupportStatus.TRANSIENT_CHECKING,
            ArAvailabilityMapper.fromArCoreFlags(isSupported = false, isTransient = true)
        )
        assertEquals(
            ArModeDecision.CheckingAvailability,
            ArAvailabilityMapper.decide(ArSupportStatus.TRANSIENT_CHECKING)
        )
    }

    @Test
    fun `transien didahulukan walau flag supported ikut true`() {
        assertEquals(
            ArSupportStatus.TRANSIENT_CHECKING,
            ArAvailabilityMapper.fromArCoreFlags(isSupported = true, isTransient = true)
        )
    }

    @Test
    fun `tak didukung menjadi fallback foto dengan alasan NOT_SUPPORTED`() {
        val decision = ArAvailabilityMapper.decide(ArSupportStatus.UNSUPPORTED)
        assertTrue(decision is ArModeDecision.FallbackPhotoCanvas)
        assertEquals(
            ArFallbackReason.NOT_SUPPORTED,
            (decision as ArModeDecision.FallbackPhotoCanvas).reason
        )
    }

    @Test
    fun `arcore belum terinstal menjadi fallback NOT_INSTALLED`() {
        val decision = ArAvailabilityMapper.decideNotInstalled()
        assertTrue(decision is ArModeDecision.FallbackPhotoCanvas)
        assertEquals(
            ArFallbackReason.NOT_INSTALLED,
            (decision as ArModeDecision.FallbackPhotoCanvas).reason
        )
    }

    @Test
    fun `sesi gagal menjadi fallback SESSION_UNAVAILABLE`() {
        val decision = ArAvailabilityMapper.decideSessionFailed()
        assertTrue(decision is ArModeDecision.FallbackPhotoCanvas)
        assertEquals(
            ArFallbackReason.SESSION_UNAVAILABLE,
            (decision as ArModeDecision.FallbackPhotoCanvas).reason
        )
    }

    @Test
    fun `hanya status supported yang menawarkan AR`() {
        assertTrue(ArAvailabilityMapper.shouldOfferAr(ArSupportStatus.SUPPORTED))
        assertFalse(ArAvailabilityMapper.shouldOfferAr(ArSupportStatus.TRANSIENT_CHECKING))
        assertFalse(ArAvailabilityMapper.shouldOfferAr(ArSupportStatus.UNSUPPORTED))
    }
}
