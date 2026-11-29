package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.AturanSirkulasi
import com.snsnursery.landscapein.ui.ai.HasilSirkulasi
import com.snsnursery.landscapein.ui.ai.JenisLarangan
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaLarangan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fase A.6: aturan sirkulasi. Zona tangga/pintu/jalur = larangan tanam
 * (pelajaran kasus teras Wawa): render prompt menjaga jalan, validasi 2.5D
 * menolak penempatan yang menghalangi jalan. Murni lokal: tanpa jaringan
 * dan tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AturanSirkulasiTest {

    private val larangan = AturanSirkulasi.zonaTerasWawaBawaan()

    private fun zonaPenuh(): ZonaLarangan = ZonaLarangan(
        id = "uji",
        label = "zona uji",
        jenis = JenisLarangan.JALUR,
        polygon = listOf(
            TitikAreaTanam(0f, 0f),
            TitikAreaTanam(1f, 0f),
            TitikAreaTanam(1f, 1f),
            TitikAreaTanam(0f, 1f),
        )
    )

    // ---- Geometri ----

    @Test
    fun `zona bawaan wawa berisi tangga pintu jalur`() {
        assertEquals(3, larangan.size)
        val jenis = larangan.map { it.jenis }.toSet()
        assertTrue(jenis.contains(JenisLarangan.TANGGA))
        assertTrue(jenis.contains(JenisLarangan.PINTU))
        assertTrue(jenis.contains(JenisLarangan.JALUR))
    }

    @Test
    fun `titik tengah zona penuh di dalam tepi di luar`() {
        assertTrue(AturanSirkulasi.titikDiDalam(zonaPenuh().polygon, 0.5f, 0.5f))
        assertFalse(AturanSirkulasi.titikDiDalam(zonaPenuh().polygon, 1.5f, 0.5f))
        assertFalse(AturanSirkulasi.titikDiDalam(emptyList(), 0.5f, 0.5f))
        assertFalse(
            AturanSirkulasi.titikDiDalam(
                listOf(TitikAreaTanam(0f, 0f), TitikAreaTanam(1f, 1f)), 0.5f, 0.5f
            )
        )
    }

    // ---- Validasi penempatan ----

    @Test
    fun `tengah lahan lolos`() {
        val hasil = AturanSirkulasi.validasiPenempatan(0.5f, 0.5f, larangan)
        assertTrue(hasil is HasilSirkulasi.Lolos)
        val tanpaLarangan = AturanSirkulasi.validasiPenempatan(0.93f, 0.6f, emptyList())
        assertTrue(tanpaLarangan is HasilSirkulasi.Lolos)
    }

    @Test
    fun `tangga pintu jalur masing-masing ditolak`() {
        val tangga = AturanSirkulasi.validasiPenempatan(0.93f, 0.6f, larangan)
        assertTrue(tangga is HasilSirkulasi.Ditolak)
        assertTrue((tangga as HasilSirkulasi.Ditolak).alasan.contains("tangga teras"))

        val pintu = AturanSirkulasi.validasiPenempatan(0.5f, 0.1f, larangan)
        assertTrue(pintu is HasilSirkulasi.Ditolak)
        assertTrue((pintu as HasilSirkulasi.Ditolak).alasan.contains("pintu utama"))

        val jalur = AturanSirkulasi.validasiPenempatan(0.4f, 0.95f, larangan)
        assertTrue(jalur is HasilSirkulasi.Ditolak)
        assertTrue((jalur as HasilSirkulasi.Ditolak).alasan.contains("jalur jalan teras"))
    }

    @Test
    fun `koordinat non-finite ditolak bukan lolos diam-diam`() {
        val hasil = AturanSirkulasi.validasiPenempatan(Float.NaN, 0.5f, larangan)
        assertTrue(hasil is HasilSirkulasi.Ditolak)
    }

    @Test
    fun `alasan menolak menyebut jalan dan tanpa em dash`() {
        val hasil = AturanSirkulasi.validasiPenempatan(0.93f, 0.6f, larangan)
            as HasilSirkulasi.Ditolak
        assertTrue(hasil.alasan.contains("bisa dilewati"))
        assertFalse(hasil.alasan.contains("—"))
    }

    // ---- Prompt render ----

    @Test
    fun `instruksi sirkulasi menempel ke prompt inggris`() {
        val dasar = "Photorealistic garden render."
        assertEquals(dasar, AturanSirkulasi.tambahInstruksiSirkulasi(dasar, emptyList()))
        assertEquals(dasar, AturanSirkulasi.tambahInstruksiSirkulasi(dasar, listOf("  ")))
        val tambah = AturanSirkulasi.tambahInstruksiSirkulasi(
            dasar, larangan.map { it.label }
        )
        assertTrue(tambah.startsWith(dasar))
        assertTrue(tambah.contains("tangga teras"))
        assertTrue(tambah.contains("passable"))
        assertFalse(tambah.contains("—"))
    }

    // ---- Validasi 2.5D di ViewModel ----

    @Test
    fun `kanvas menolak geser ke tangga dan mengizinkan tengah`() {
        val vm = LandscapeViewModel()
        assertTrue(vm.terapkanHasilRenderKeKanvas("minimalis"))
        val target = vm.uiState.value.placedElements.first()
        val (xAwal, yAwal) = target.xRatio to target.yRatio

        vm.updateElementPosition(target.id, 0.93f, 0.6f)
        val ditolak = vm.uiState.value.placedElements.first { it.id == target.id }
        assertEquals("posisi harus tetap saat ditolak sirkulasi", xAwal, ditolak.xRatio, 0.0001f)
        assertEquals("posisi harus tetap saat ditolak sirkulasi", yAwal, ditolak.yRatio, 0.0001f)
        assertTrue(
            "umpan balik harus menyebut tangga: ${vm.uiState.value.lastFeedbackMessage}",
            vm.uiState.value.lastFeedbackMessage.orEmpty().contains("tangga")
        )

        vm.updateElementPosition(target.id, 0.5f, 0.5f)
        val lolos = vm.uiState.value.placedElements.first { it.id == target.id }
        assertEquals(0.5f, lolos.xRatio, 0.0001f)
        assertEquals(0.5f, lolos.yRatio, 0.0001f)
    }
}
