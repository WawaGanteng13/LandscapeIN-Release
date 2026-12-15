package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ai.FotoCheck
import com.snsnursery.landscapein.ui.ai.PeoplePhotoGate
import com.snsnursery.landscapein.ui.ai.PeoplePhotoGate.Keputusan
import java.net.UnknownHostException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane 3 — Gerbang foto fail-closed: satu [PeoplePhotoGate] untuk semua
 * entry render (lahan + referensi). Murni JVM: tanpa jaringan, tanpa kunci,
 * tanpa render AI.
 */
class PeoplePhotoGateTest {

    @Test
    fun `foto berisi orang ditolak`() {
        val hasil = PeoplePhotoGate.nilai(adaOrang = true, verifikasiOk = true)

        assertFalse(hasil.bolehRender)
        assertEquals(Keputusan.TOLAK_ORANG, hasil.keputusan)
    }

    @Test
    fun `deteksi galat ditolak fail-closed`() {
        val hasil = PeoplePhotoGate.nilai(adaOrang = false, verifikasiOk = false)

        assertFalse(hasil.bolehRender)
        assertEquals(Keputusan.TOLAK_TAK_TERVERIFIKASI, hasil.keputusan)
    }

    @Test
    fun `status orang tak diketahui ditolak fail-closed`() {
        val hasil = PeoplePhotoGate.nilai(adaOrang = null, verifikasiOk = true)

        assertFalse(hasil.bolehRender)
        assertEquals(Keputusan.TOLAK_TAK_TERVERIFIKASI, hasil.keputusan)
    }

    @Test
    fun `detektor melempar ditolak`() = runTest {
        val hasil = PeoplePhotoGate.periksa(deteksi = { throw IllegalStateException("detektor rusak") })

        assertFalse(hasil.bolehRender)
        assertEquals(Keputusan.TOLAK_TAK_TERVERIFIKASI, hasil.keputusan)
    }

    @Test
    fun `detektor waktu habis ditolak`() = runTest {
        val hasil = PeoplePhotoGate.periksa(
            deteksi = {
                delay(10_000)
                false
            },
            timeoutMs = 100L
        )

        assertFalse(hasil.bolehRender)
        assertEquals(Keputusan.TOLAK_TAK_TERVERIFIKASI, hasil.keputusan)
    }

    @Test
    fun `luring ditolak fail-closed`() = runTest {
        val hasil = PeoplePhotoGate.periksa(
            deteksi = { throw UnknownHostException("tidak ada jaringan") }
        )

        assertFalse(hasil.bolehRender)
        assertEquals(Keputusan.TOLAK_TAK_TERVERIFIKASI, hasil.keputusan)
    }

    @Test
    fun `referensi difilter gerbang yang sama`() {
        val daftar = listOf("bersih.jpg", "orang.jpg", "rusak.jpg")
        val putusan = mapOf(
            "bersih.jpg" to PeoplePhotoGate.nilai(adaOrang = false, verifikasiOk = true),
            "orang.jpg" to PeoplePhotoGate.nilai(adaOrang = true, verifikasiOk = true),
            "rusak.jpg" to PeoplePhotoGate.nilai(adaOrang = null, verifikasiOk = false)
        )

        val lolos = PeoplePhotoGate.saringReferensi(daftar) { putusan.getValue(it) }

        assertEquals(listOf("bersih.jpg"), lolos)
    }

    @Test
    fun `foto tanpa orang yang terverifikasi lolos`() {
        val hasil = PeoplePhotoGate.nilai(adaOrang = false, verifikasiOk = true)

        assertTrue(hasil.bolehRender)
        assertEquals(Keputusan.LOLOS, hasil.keputusan)
    }

    @Test
    fun `override pakai saja hanya untuk cacat kualitas`() {
        assertTrue(PeoplePhotoGate.bolehOverride(FotoCheck.Alasan.TERLALU_GELAP))
        assertTrue(PeoplePhotoGate.bolehOverride(FotoCheck.Alasan.TAK_BERVARIASI))
        assertTrue(PeoplePhotoGate.bolehOverride(FotoCheck.Alasan.BURAM))

        assertFalse(PeoplePhotoGate.bolehOverride(FotoCheck.Alasan.ADA_ORANG))
        assertFalse(PeoplePhotoGate.bolehOverride(FotoCheck.Alasan.DATA_TIDAK_VALID))
        assertFalse(PeoplePhotoGate.bolehOverride(FotoCheck.Alasan.LAYAK))
    }

    @Test
    fun `pesan tolak menyebut remediasi tanpa em dash`() {
        val orang = PeoplePhotoGate.pesan(Keputusan.TOLAK_ORANG)
        assertTrue(orang.contains("orang"))
        assertTrue(orang.contains("blur") || orang.contains("crop"))

        val takTerverifikasi = PeoplePhotoGate.pesan(Keputusan.TOLAK_TAK_TERVERIFIKASI)
        assertTrue(takTerverifikasi.contains("verifikasi"))

        val lolos = PeoplePhotoGate.pesan(Keputusan.LOLOS)
        assertTrue(lolos.isEmpty())

        listOf(orang, takTerverifikasi).forEach {
            assertFalse("em-dash: $it", it.contains("—"))
        }
    }
}
