package com.snsnursery.landscapein

import com.snsnursery.landscapein.auth.QuotaProxyClient
import com.snsnursery.landscapein.auth.TierKuota
import com.snsnursery.landscapein.auth.TransportHasil
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane 2 — Klien proxy kuota: App Check wajib, jam ikut server, dan
 * fail-closed pada setiap galat (jaringan, kode, badan).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuotaProxyClientTest {

    private fun badanOk(
        diizinkan: Boolean = true,
        sisaHarian: Int = 2,
        sisaBulanan: Int = 29
    ) = "{\"diizinkan\":$diizinkan,\"sisaHarian\":$sisaHarian," +
        "\"sisaBulanan\":$sisaBulanan,\"butuhUpgrade\":${!diizinkan}," +
        "\"pesan\":\"\",\"hariServer\":\"2026-12-14\",\"bulanServer\":\"2026-12\"}"

    @Test
    fun `periksa lolos memakai jam server bukan jam client`() = runTest {
        var headerLihat: Map<String, String> = emptyMap()
        val klien = QuotaProxyClient(
            transport = { _, _, header ->
                headerLihat = header
                TransportHasil(200, badanOk())
            },
            ambilTokenAppCheck = { "token-appcheck-uji" }
        )
        val hasil = klien.periksa("uid-1", TierKuota.STARTER)
        assertTrue(hasil.diizinkan)
        assertEquals(2, hasil.sisaHarian)
        assertEquals(29, hasil.sisaBulanan)
        assertEquals("2026-12-14", hasil.hariServer)
        assertEquals("token-appcheck-uji", headerLihat["X-Firebase-Appcheck"])
    }

    @Test
    fun `tanpa token app check ditolak fail-closed tanpa panggil jaringan`() = runTest {
        var dipanggil = 0
        val klien = QuotaProxyClient(
            transport = { _, _, _ ->
                dipanggil++
                TransportHasil(200, badanOk())
            },
            ambilTokenAppCheck = { null }
        )
        val hasil = klien.periksa("uid-1", TierKuota.STARTER)
        assertFalse(hasil.diizinkan)
        assertEquals(0, dipanggil)
        assertTrue(hasil.pesan.contains("App Check"))
    }

    @Test
    fun `galat jaringan fail-closed dengan pesan jujur`() = runTest {
        val klien = QuotaProxyClient(
            transport = { _, _, _ -> throw java.io.IOException("putus") },
            ambilTokenAppCheck = { "token" }
        )
        val periksa = klien.periksa("uid-1", TierKuota.STARTER)
        assertFalse(periksa.diizinkan)
        assertEquals(0, periksa.sisaHarian)
        val pakai = klien.pakai("uid-1", TierKuota.STARTER, "k-1")
        assertFalse(pakai.diizinkan)
    }

    @Test
    fun `kode 401 dan 500 ditolak tanpa meloloskan`() = runTest {
        val klien401 = QuotaProxyClient(
            transport = { _, _, _ -> TransportHasil(401, "unauthorized") },
            ambilTokenAppCheck = { "token" }
        )
        assertFalse(klien401.periksa("uid-1", TierKuota.STARTER).diizinkan)

        val klien500 = QuotaProxyClient(
            transport = { _, _, _ -> TransportHasil(500, "sibuk") },
            ambilTokenAppCheck = { "token" }
        )
        val hasil = klien500.pakai("uid-1", TierKuota.STARTER, "k-1")
        assertFalse(hasil.diizinkan)
        assertTrue(hasil.pesan.contains("tidak berkurang"))
    }

    @Test
    fun `badan tak valid ditolak fail-closed`() = runTest {
        val klien = QuotaProxyClient(
            transport = { _, _, _ -> TransportHasil(200, "bukan-json") },
            ambilTokenAppCheck = { "token" }
        )
        assertFalse(klien.periksa("uid-1", TierKuota.STARTER).diizinkan)
    }

    @Test
    fun `429 dari server berarti habis dan butuh upgrade`() = runTest {
        val klien = QuotaProxyClient(
            transport = { _, _, _ ->
                TransportHasil(429, badanOk(diizinkan = false, sisaHarian = 0, sisaBulanan = 0))
            },
            ambilTokenAppCheck = { "token" }
        )
        val hasil = klien.pakai("uid-1", TierKuota.STARTER, "k-1")
        assertFalse(hasil.diizinkan)
        assertTrue(hasil.butuhUpgrade)
        assertEquals(0, hasil.sisaHarian)
    }
}
