package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.quotation.ProposalIdGenerator
import com.snsnursery.landscapein.ui.quotation.ProposalLedger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Lane 5 RED — Identitas proposal jujur: UUIDv7 (waktu + sequence + acak)
 * dan ledger transaksi anti-duplikat.
 *
 * Kontrak: setiap proposal punya id unik terurut-waktu; catat ganda dengan
 * id yang sama DITOLAK (satu id = satu transaksi).
 */
class ProposalIdGeneratorTest {

    @Test
    fun `id valid uuidv7 versi 7 dan varian benar`() {
        val id = ProposalIdGenerator.generate(1_700_000_000_000L, 1L, 0x123456789ABCDEF0L)
        assertTrue("bukan UUID valid: $id", ProposalIdGenerator.isValid(id))
        // Nibble versi (karakter ke-15 tanpa strip) = '7'.
        val polos = id.replace("-", "")
        assertEquals('7', polos[12])
        // Dua bit varian = '10' (karakter ke-17: 8/9/a/b).
        assertTrue(polos[16] in "89ab")
    }

    @Test
    fun `timestamp terekstrak sama dengan millis pembuat`() {
        val kini = 1_765_000_000_123L
        val id = ProposalIdGenerator.generate(kini, 42L, 99L)
        assertEquals(kini, ProposalIdGenerator.timestampMillis(id))
    }

    @Test
    fun `id tak valid ditolak dengan jujur`() {
        assertFalse(ProposalIdGenerator.isValid(""))
        assertFalse(ProposalIdGenerator.isValid("bukan-uuid"))
        assertFalse(ProposalIdGenerator.isValid("SNS-2026-0007"))
        assertEquals(-1L, ProposalIdGenerator.timestampMillis("bukan-uuid"))
    }

    @Test
    fun `millis sama sequence beda menghasilkan id beda`() {
        val kini = 1_765_000_000_000L
        val ids = (1L..100L).map { ProposalIdGenerator.generate(kini, it, 7L) }.toSet()
        assertEquals(100, ids.size)
    }

    @Test
    fun `konkurensi 8 thread semua id unik`() {
        val urutan = AtomicLong(0)
        val temuan = Collections.synchronizedSet(HashSet<String>())
        val pool = Executors.newFixedThreadPool(8)
        val mulai = CountDownLatch(1)
        repeat(8) { w ->
            pool.submit {
                mulai.await()
                repeat(500) {
                    val id = ProposalIdGenerator.generate(
                        1_765_000_000_000L,
                        urutan.incrementAndGet(),
                        it.toLong() * 2654435761L + w.toLong() * 1000003L
                    )
                    temuan.add(id)
                }
            }
        }
        mulai.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS))
        assertEquals(4000, temuan.size)
        assertTrue(temuan.all { ProposalIdGenerator.isValid(it) })
    }

    @Test
    fun `ledger menolak catat ganda id yang sama`() {
        val ledger = ProposalLedger()
        val id = ProposalIdGenerator.generate(1_765_000_000_000L, 1L, 5L)
        assertTrue(ledger.catat(id))
        assertTrue(ledger.sudahAda(id))
        // Replay: DITOLAK, bukan hitungan/transaksi baru.
        assertFalse(ledger.catat(id))
        assertFalse(ledger.catat(id))
    }

    @Test
    fun `ledger menolak id tak valid`() {
        val ledger = ProposalLedger()
        assertFalse(ledger.catat(""))
        assertFalse(ledger.catat("bukan-uuid"))
        assertFalse(ledger.sudahAda("bukan-uuid"))
    }

    @Test
    fun `ledger konkurensi satu id hanya satu pencatat menang`() {
        val ledger = ProposalLedger()
        val id = ProposalIdGenerator.generate(1_765_000_000_000L, 9L, 3L)
        val menang = AtomicInteger(0)
        val pool = Executors.newFixedThreadPool(8)
        val mulai = CountDownLatch(1)
        repeat(8) {
            pool.submit {
                mulai.await()
                if (ledger.catat(id)) menang.incrementAndGet()
            }
        }
        mulai.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS))
        assertEquals(1, menang.get())
    }
}
