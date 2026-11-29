package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 2 slice A — Identifikasi pasca-render: nama dari AI dicocokkan ke
 * katalog SNS; di bawah ambang keyakinan = tak dikenal (bukan karangan).
 * Uji murni JVM: katalog asli, tanpa jaringan.
 */
class IdentifikasiCocokTest {

    private val katalog = SnsNurseryRepository().getAllPlants()

    @Test
    fun `nama umum dikenali ke spesies katalog`() {
        val hasil = IdentifikasiCocok.cocokkan("Lili Paris", 0.9, katalog)

        assertTrue(hasil?.terkonfirmasiKatalog == true)
        assertEquals(0.9, hasil?.confidence ?: 0.0, 0.0)
    }

    @Test
    fun `nama latin dikenali`() {
        val hasil = IdentifikasiCocok.cocokkan("Chlorophytum comosum", 0.85, katalog)

        assertTrue(hasil?.terkonfirmasiKatalog == true)
    }

    @Test
    fun `keyakinan di bawah ambang berarti tak dikenal`() {
        assertNull(IdentifikasiCocok.cocokkan("Lili Paris", 0.5, katalog))
        assertNull(IdentifikasiCocok.cocokkan("Tanaman Asing Xyz", 0.95, katalog))
    }

    @Test
    fun `teks kosong tidak cocok apa pun`() {
        assertNull(IdentifikasiCocok.cocokkan("   ", 0.99, katalog))
        assertNull(IdentifikasiCocok.cocokkan("", 0.99, katalog))
    }
}
