package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ai.AreaTanamHelper
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.titikDiDalamRasio
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kontrak hit-test kanvas area tanam: sentuhan di dalam polygon (badan)
 * diklaim untuk seret, sentuhan di luar polygon TIDAK diklaim sehingga
 * daftar induk tetap bisa menggulir vertikal dari atas foto.
 * Murni JVM: tanpa Android, tanpa jaringan.
 */
class AreaTanamHitTest {

    private val persegi = AreaTanamHelper.persegiBawaan()

    @Test
    fun `sentuhan di dalam polygon berarti target seret badan`() {
        assertTrue(titikDiDalamRasio(TitikAreaTanam(0.5f, 0.5f), persegi))
    }

    @Test
    fun `sentuhan di luar polygon tidak mengklaim gesture untuk gulir induk`() {
        assertFalse(titikDiDalamRasio(TitikAreaTanam(0.02f, 0.02f), persegi))
        assertFalse(titikDiDalamRasio(TitikAreaTanam(0.98f, 0.98f), persegi))
        assertFalse(titikDiDalamRasio(TitikAreaTanam(0.5f, 0.05f), persegi))
    }

    @Test
    fun `polygon kurang dari tiga titik tidak punya badan`() {
        val garis = listOf(TitikAreaTanam(0.2f, 0.2f), TitikAreaTanam(0.8f, 0.8f))
        assertFalse(titikDiDalamRasio(TitikAreaTanam(0.5f, 0.5f), garis))
        assertFalse(titikDiDalamRasio(TitikAreaTanam(0.5f, 0.5f), emptyList()))
    }
}
