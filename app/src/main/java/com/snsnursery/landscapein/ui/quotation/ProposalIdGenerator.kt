package com.snsnursery.landscapein.ui.quotation

import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

/**
 * Lane 5 — Identitas proposal jujur: UUIDv7 (waktu + sequence + acak).
 *
 * Format RFC 9562: 48-bit unix_ts_ms + 4-bit versi 7 + 12-bit rand_a
 * (sequence xor acak) + 2-bit varian + 62-bit rand_b (acak). Terurut-waktu
 * sehingga bisa diurutkan, dan unik walau dibuat serentak: pemanggil wajib
 * memberi [sequence] berbeda per ID (mis. AtomicLong global).
 *
 * Murni JVM (tanpa Android) agar teruji unit, termasuk uji konkurensi.
 */
object ProposalIdGenerator {

    private val urutanInternal = AtomicLong(0)
    private val acakAman = SecureRandom()

    /** Varian untuk pemakaian produksi: sequence + acak internal. */
    fun generate(nowMillis: Long = System.currentTimeMillis()): String =
        generate(nowMillis, urutanInternal.incrementAndGet(), acakAman.nextLong())

    /**
     * Varian deterministik untuk uji: [sequence] dan [randomBits] eksplisit.
     * Dua panggilan dengan (millis, sequence, randomBits) yang sama
     * menghasilkan ID yang sama; beda salah satunya berarti beda ID
     * (kecuali tabrakan 12-bit rand_a yang diatasi rand_b 62-bit).
     */
    fun generate(nowMillis: Long, sequence: Long, randomBits: Long): String {
        val waktu48 = nowMillis and 0xFFFFFFFFFFFFL
        val randA = ((sequence xor randomBits) and 0xFFFL)
        val randB = randomBits and 0x3FFFFFFFFFFFFFFFL
        val msb = (waktu48 shl 16) or (7L shl 12) or randA
        val lsb = (2L shl 62) or randB
        return UUID(msb, lsb).toString()
    }

    private val POLA_UUIDV7 =
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-7[0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$")

    /** True bila [id] berbentuk UUIDv7 yang sah. */
    fun isValid(id: String): Boolean = POLA_UUIDV7.matches(id.trim())

    /**
     * Ekstrak unix_ts_ms dari [id]; -1 bila bukan UUIDv7 valid.
     * Dipakai untuk audit ("proposal ini dibuat kapan") tanpa percaya
     * klaim waktu dari client lain.
     */
    fun timestampMillis(id: String): Long {
        if (!isValid(id)) return -1L
        return runCatching {
            id.trim().replace("-", "").substring(0, 12).toLong(16)
        }.getOrDefault(-1L)
    }
}

/**
 * Lane 5 — Ledger transaksi anti-duplikat: satu ID proposal = satu
 * transaksi tercatat. `catat` kedua dengan ID yang sama DITOLAK (false),
 * sehingga retry jaringan tidak melahirkan proposal kembar.
 *
 * Terkunci penuh agar aman dari balap antar thread.
 */
class ProposalLedger {

    private val tercatat = HashSet<String>()

    /** True bila ID baru dicatat; false bila duplikat atau ID tak valid. */
    @Synchronized
    fun catat(id: String): Boolean {
        val kunci = id.trim()
        if (!ProposalIdGenerator.isValid(kunci)) return false
        return tercatat.add(kunci)
    }

    /** True bila ID sudah pernah dicatat. */
    @Synchronized
    fun sudahAda(id: String): Boolean = tercatat.contains(id.trim())

    /** Kosongkan ledger (dipakai tiap uji agar terisolasi). */
    @Synchronized
    fun reset() {
        tercatat.clear()
    }
}
