package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ui.ai.IkutReferensi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gaya default otomatis: BelumPilih memakai id default (bukan null) agar
 * tombol kirim tidak mati; template eksplisit dan ikut-referensi tak
 * tersentuh. Murni JVM.
 */
class GayaDefaultTest {

    @Test
    fun eksplisitMenangAtasDefault() {
        assertEquals(
            "zen_jepang",
            IkutReferensi.idEfektif(
                IkutReferensi.ModeRender.Template("zen_jepang"),
                "minimalis"
            )
        )
    }

    @Test
    fun ikutReferensiTakTersentuhDefault() {
        assertEquals(
            RenderStyleTemplates.ID_IKUT_REFERENSI,
            IkutReferensi.idEfektif(
                IkutReferensi.ModeRender.IkutReferensi,
                "minimalis"
            )
        )
    }

    @Test
    fun belumPilihMemakaiDefault() {
        assertEquals(
            "minimalis",
            IkutReferensi.idEfektif(
                IkutReferensi.ModeRender.BelumPilih,
                "minimalis"
            )
        )
    }

    @Test
    fun belumPilihTanpaDefaultTetapNull() {
        assertNull(
            IkutReferensi.idEfektif(
                IkutReferensi.ModeRender.BelumPilih,
                null
            )
        )
    }

    @Test
    fun hintDefaultMenyebutOtomatis() {
        val hint = IkutReferensi.teksHintPrimer(
            fotoTerpasang = true,
            referensiTerpasang = false,
            templateDipilihId = null,
            namaDefault = "Minimalis"
        )
        assertTrue(hint.contains("(otomatis)"))
        assertFalse(hint.contains("Pilih gaya"))
    }
}
