package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ar.ArFallbackReason
import com.snsnursery.landscapein.ui.ar.toFallbackReason
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * G4 — Fallback: kegagalan sesi ARCore terpetakan ke alasan degradasi yang tepat
 * (pesan UI "kembali ke kanvas 2.5D foto").
 */
class ArSessionFallbackTest {

    @Test
    fun `instal dibatalkan atau usang menjadi NOT_INSTALLED`() {
        assertEquals(
            ArFallbackReason.NOT_INSTALLED,
            UnavailableArcoreNotInstalledException().toFallbackReason()
        )
        assertEquals(
            ArFallbackReason.NOT_INSTALLED,
            UnavailableUserDeclinedInstallationException().toFallbackReason()
        )
        assertEquals(
            ArFallbackReason.NOT_INSTALLED,
            UnavailableApkTooOldException().toFallbackReason()
        )
    }

    @Test
    fun `perangkat tak kompatibel menjadi NOT_SUPPORTED`() {
        assertEquals(
            ArFallbackReason.NOT_SUPPORTED,
            UnavailableDeviceNotCompatibleException().toFallbackReason()
        )
    }

    @Test
    fun `kamera tak tersedia menjadi SESSION_UNAVAILABLE`() {
        assertEquals(
            ArFallbackReason.SESSION_UNAVAILABLE,
            CameraNotAvailableException().toFallbackReason()
        )
    }
}
