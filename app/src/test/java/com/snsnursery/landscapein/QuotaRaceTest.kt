package com.snsnursery.landscapein

import com.snsnursery.landscapein.auth.PenghitungKuotaServer
import com.snsnursery.landscapein.auth.TierKuota
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lane 2 RED — counter server: harian + bulanan per-user per-tier, anti
 * double-spend (transaksi + idempotensi), anti balap (race), dan jam/timezone
 * server (bukan jam client).
 *
 * [PenghitungKuotaServer] adalah cermin JVM dari transaksi Firestore di proxy
 * (`proxy/kuota-server.js`): satu blok transaksi per konsumsi, kunci
 * idempotensi per request, dan hari/bulan dari jam server.
 */
class QuotaRaceTest {

    private fun serverPada(
        tahun: Int,
        bulan0: Int,
        tanggal: Int,
        jam: Int = 10,
        menit: Int = 0,
        zona: String = "Asia/Jakarta"
    ): PenghitungKuotaServer {
        val tetap = Calendar.getInstance(TimeZone.getTimeZone(zona)).apply {
            set(tahun, bulan0, tanggal, jam, menit, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return PenghitungKuotaServer(jamServerMillis = { tetap }, zonaServer = zona)
    }

    @Test
    fun `starter berhenti tepat di 3 harian meski dipanggil berlebih`() {
        val server = serverPada(2026, Calendar.DECEMBER, 14)
        repeat(3) { i ->
            val hasil = server.konsumsi("uid-1", TierKuota.STARTER, "req-$i")
            assertTrue("konsumsi $i harus lolos", hasil.diizinkan)
        }
        val tolak = server.konsumsi("uid-1", TierKuota.STARTER, "req-3")
        assertFalse(tolak.diizinkan)
        assertEquals(0, tolak.sisaHarian)
        assertTrue(tolak.butuhUpgrade)
    }

    @Test
    fun `bulanan menahan meski harian masih sisa lintas hari server`() {
        // Starter: 30/bln. Habiskan 30 dalam hari-hari server berbeda
        // (3 per hari x 10 hari), lalu hari ke-11 harus ditolak bulanan.
        val geser = JamGeser(2026, Calendar.DECEMBER, 1)
        val penghitung = PenghitungKuotaServer(jamServerMillis = { geser.kini() })
        var lolos = 0
        for (hari in 1..11) {
            geser.keTanggal(hari)
            repeat(3) { i ->
                val hasil = penghitung.konsumsi("uid-1", TierKuota.STARTER, "d$hari-$i")
                if (hari <= 10) {
                    assertTrue("hari $hari konsumsi $i harus lolos", hasil.diizinkan)
                    lolos++
                } else {
                    assertFalse("hari 11 harus ditolak bulanan", hasil.diizinkan)
                    assertEquals(0, hasil.sisaBulanan)
                }
            }
        }
        assertEquals(30, lolos)
    }

    @Test
    fun `race serentak tidak pernah melebihi batas harian`() {
        val penghitung = serverPada(2026, Calendar.DECEMBER, 14)
        val lolos = AtomicInteger(0)
        runBlocking(Dispatchers.Default) {
            (0 until 50).map { i ->
                async {
                    if (penghitung.konsumsi("uid-race", TierKuota.PRO, "race-$i").diizinkan) {
                        lolos.incrementAndGet()
                    }
                }
            }.awaitAll()
        }
        assertEquals(10, lolos.get())
    }

    @Test
    fun `kunci idempotensi sama hanya dihitung sekali anti double-spend`() {
        val server = serverPada(2026, Calendar.DECEMBER, 14)
        val pertama = server.konsumsi("uid-1", TierKuota.STARTER, "kunci-sama")
        val kedua = server.konsumsi("uid-1", TierKuota.STARTER, "kunci-sama")
        assertTrue(pertama.diizinkan)
        assertTrue(kedua.diizinkan)
        assertEquals(pertama.sisaHarian, kedua.sisaHarian)
        // Dua kunci berbeda = dua hitungan.
        val ketiga = server.konsumsi("uid-1", TierKuota.STARTER, "kunci-beda")
        assertEquals(pertama.sisaHarian - 1, ketiga.sisaHarian)
        // Replay kunci lama setelah habis tidak membuka slot baru.
        val ulang = server.konsumsi("uid-1", TierKuota.STARTER, "kunci-sama")
        assertTrue(ulang.diizinkan)
        assertEquals(pertama.sisaHarian, ulang.sisaHarian)
    }

    @Test
    fun `race kunci idempotensi sama tetap satu hitungan`() {
        val penghitung = serverPada(2026, Calendar.DECEMBER, 14)
        runBlocking(Dispatchers.Default) {
            (0 until 20).map {
                async { penghitung.konsumsi("uid-1", TierKuota.STARTER, "kunci-race") }
            }.awaitAll()
        }
        val status = penghitung.periksa("uid-1", TierKuota.STARTER)
        assertEquals(2, status.sisaHarian)
        assertEquals(29, status.sisaBulanan)
    }

    @Test
    fun `counter terisolasi per pengguna dan per tier`() {
        val server = serverPada(2026, Calendar.DECEMBER, 14)
        repeat(3) { i -> server.konsumsi("uid-a", TierKuota.STARTER, "a-$i") }
        assertFalse(server.konsumsi("uid-a", TierKuota.STARTER, "a-x").diizinkan)
        // Pengguna lain tidak terpengaruh.
        assertTrue(server.konsumsi("uid-b", TierKuota.STARTER, "b-0").diizinkan)
        // Tier Pro di pengguna sama punya ember sendiri.
        assertTrue(server.konsumsi("uid-a", TierKuota.PRO, "p-0").diizinkan)
    }

    @Test
    fun `batas hari ikut zona server bukan zona client`() {
        // Client di UTC melihat 14 Des 17:30, server WIB sudah 15 Des 00:30.
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 14, 17, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val server = PenghitungKuotaServer(jamServerMillis = { utc }, zonaServer = "Asia/Jakarta")
        repeat(3) { i -> server.konsumsi("uid-1", TierKuota.STARTER, "tz-$i") }
        // Menurut jam client (UTC, masih 14 Des) pemakaian "hari ini" penuh,
        // tetapi status server jujur memakai ember hari server (15 Des).
        val status = server.periksa("uid-1", TierKuota.STARTER)
        assertEquals(0, status.sisaHarian)
        assertEquals("2026-12-15", status.hariServer)
    }

    @Test
    fun `uid kosong ditolak fail-closed tanpa crash`() {
        val server = serverPada(2026, Calendar.DECEMBER, 14)
        val hasil = server.konsumsi("   ", TierKuota.STARTER, "k-0")
        assertFalse(hasil.diizinkan)
        assertFalse(hasil.butuhUpgrade)
    }

    /** Jam server yang bisa digeser antar "hari" dalam satu uji. */
    private class JamGeser(tahun: Int, bulan0: Int, tanggal: Int) {
        private val kalender = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(tahun, bulan0, tanggal, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        fun kini(): Long = kalender.timeInMillis

        fun keTanggal(tanggal: Int) {
            kalender.set(Calendar.DAY_OF_MONTH, tanggal)
        }
    }
}
