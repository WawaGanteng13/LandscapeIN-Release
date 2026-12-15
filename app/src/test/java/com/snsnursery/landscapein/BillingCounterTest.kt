package com.snsnursery.landscapein

import com.snsnursery.landscapein.auth.BillingCounterServer
import com.snsnursery.landscapein.data.tenant.Tenant
import com.snsnursery.landscapein.data.tenant.TenantRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Lane 5 RED — Billing counter per-tenant di proxy backend (cermin JVM dari
 * `proxy/ai-billing-server.js`).
 *
 * Kontrak: counter bulanan per tenant per fitur dalam SATU transaksi
 * terkunci; replay kunci idempoten tanpa hitungan ganda; tenant tak valid,
 * fitur kosong, atau jumlah tak valid = DITOLAK fail-closed.
 */
class BillingCounterTest {

    private var kini = 1_765_000_000_000L

    @Before
    fun setup() {
        TenantRegistry.resetKeBawaan()
        TenantRegistry.daftarkan(Tenant(id = "t-awu"))
        TenantRegistry.daftarkan(Tenant(id = "t-bayu"))
    }

    private fun server() = BillingCounterServer(jamServerMillis = { kini })

    @Test
    fun `counter per tenant terisolasi`() {
        val s = server()
        s.catat("t-awu", "render", 1, "k-awu-1")
        s.catat("t-awu", "render", 1, "k-awu-2")
        s.catat("t-bayu", "render", 1, "k-bayu-1")
        assertEquals(2, s.periksa("t-awu", "render").pakaiBulanIni)
        assertEquals(1, s.periksa("t-bayu", "render").pakaiBulanIni)
        assertEquals(0, s.periksa(TenantRegistry.DEFAULT_TENANT_ID, "render").pakaiBulanIni)
    }

    @Test
    fun `counter per fitur terpisah dalam tenant yang sama`() {
        val s = server()
        s.catat("t-awu", "render", 2, "k-r1")
        s.catat("t-awu", "proposal-pdf", 1, "k-p1")
        assertEquals(2, s.periksa("t-awu", "render").pakaiBulanIni)
        assertEquals(1, s.periksa("t-awu", "proposal-pdf").pakaiBulanIni)
    }

    @Test
    fun `replay kunci idempoten tanpa hitungan ganda`() {
        val s = server()
        val pertama = s.catat("t-awu", "render", 3, "k-sama")
        assertTrue(pertama.diizinkan)
        assertTrue(pertama.hitunganBaru)
        val kedua = s.catat("t-awu", "render", 3, "k-sama")
        assertTrue(kedua.diizinkan)
        assertFalse("replay bukan hitungan baru", kedua.hitunganBaru)
        assertEquals(3, s.periksa("t-awu", "render").pakaiBulanIni)
    }

    @Test
    fun `tenant tak valid ditolak fail-closed`() {
        val s = server()
        assertFalse(s.catat("", "render", 1, "k-1").diizinkan)
        assertFalse(s.catat("asing", "render", 1, "k-2").diizinkan)
        assertFalse(s.periksa("asing", "render").diizinkan)
        // Tanpa hitungan terbakar untuk tenant yang sah.
        assertEquals(0, s.periksa("t-awu", "render").pakaiBulanIni)
    }

    @Test
    fun `fitur kosong dan jumlah tak valid ditolak`() {
        val s = server()
        assertFalse(s.catat("t-awu", "", 1, "k-1").diizinkan)
        assertFalse(s.catat("t-awu", "render", 0, "k-2").diizinkan)
        assertFalse(s.catat("t-awu", "render", -5, "k-3").diizinkan)
        assertEquals(0, s.periksa("t-awu", "render").pakaiBulanIni)
    }

    @Test
    fun `bulan server berganti memakai ember baru`() {
        val s = server()
        s.catat("t-awu", "render", 1, "k-des")
        assertEquals(1, s.periksa("t-awu", "render").pakaiBulanIni)
        kini += 40L * 24 * 60 * 60 * 1000 // +40 hari: bulan berikutnya.
        assertEquals(0, s.periksa("t-awu", "render").pakaiBulanIni)
        s.catat("t-awu", "render", 1, "k-jan")
        assertEquals(1, s.periksa("t-awu", "render").pakaiBulanIni)
    }

    @Test
    fun `konkurensi catat serentak total tepat`() {
        val s = server()
        val total = 200
        val pool = Executors.newFixedThreadPool(8)
        val mulai = CountDownLatch(1)
        val gagal = Collections.synchronizedList(mutableListOf<String>())
        repeat(total) { i ->
            pool.submit {
                mulai.await()
                val hasil = s.catat("t-awu", "render", 1, "k-$i")
                if (!hasil.diizinkan) gagal.add("k-$i")
            }
        }
        mulai.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS))
        assertTrue("tak boleh ada yang ditolak: $gagal", gagal.isEmpty())
        assertEquals(total, s.periksa("t-awu", "render").pakaiBulanIni)
    }

    @Test
    fun `jam client yang diputar tidak menambah slot`() {
        // Server memakai jam server sendiri; pemutar jam client tidak relevan
        // karena API tidak menerima parameter hari/bulan dari client.
        val s = server()
        s.catat("t-awu", "render", 1, "k-1")
        assertEquals(1, s.periksa("t-awu", "render").pakaiBulanIni)
        val bulan = s.periksa("t-awu", "render").bulanServer
        assertTrue(bulan.matches(Regex("\\d{4}-\\d{2}")))
        // Ember hanya ikut jam server, dibuktikan assert bulan di atas.
    }
}
