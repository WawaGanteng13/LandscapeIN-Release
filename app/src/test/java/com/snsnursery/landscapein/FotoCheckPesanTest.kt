package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ai.FotoCheck
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 2 gerbang foto: tiap alasan penolakan punya pesan jujur
 * berbahasa Indonesia yang bisa ditampilkan ke pengguna.
 */
class FotoCheckPesanTest {

    @Test
    fun `semua alasan punya pesan jujur`() {
        val gelap = FotoCheck.pesan(FotoCheck.Hasil(false, FotoCheck.Alasan.TERLALU_GELAP))
        assertTrue(gelap.contains("gelap"))

        val datar = FotoCheck.pesan(FotoCheck.Hasil(false, FotoCheck.Alasan.TAK_BERVARIASI))
        assertTrue(datar.contains("detail"))

        val buram = FotoCheck.pesan(FotoCheck.Hasil(false, FotoCheck.Alasan.BURAM))
        assertTrue(buram.contains("buram"))

        val orang = FotoCheck.pesan(FotoCheck.Hasil(false, FotoCheck.Alasan.ADA_ORANG))
        assertTrue(orang.contains("orang"))

        val rusak = FotoCheck.pesan(FotoCheck.Hasil(false, FotoCheck.Alasan.DATA_TIDAK_VALID))
        assertTrue(rusak.contains("terbaca"))
    }

    @Test
    fun `foto layak tidak butuh pesan`() {
        assertTrue(FotoCheck.pesan(FotoCheck.Hasil(true, FotoCheck.Alasan.LAYAK)).isEmpty())
    }
}
