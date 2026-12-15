package com.snsnursery.landscapein.auth

import com.snsnursery.landscapein.data.tenant.TenantRegistry

/**
 * Lane 5 — Billing counter per-tenant (cermin JVM dari transaksi di
 * `proxy/ai-billing-server.js`).
 *
 * Kontrak:
 * - Counter bulanan per tenant per fitur, dalam SATU blok terkunci: baca +
 *   tambah + catat idempotensi atomik, anti double-spend dan anti balap.
 * - Kunci idempotensi per request: replay mengembalikan hasil tersimpan
 *   TANPA hitungan ganda (retry jaringan aman).
 * - Ember bulan dari JAM SERVER ([jamServerMillis] + [zonaServer]), bukan jam
 *   client: client yang memutar jam perangkat tidak mendapat slot tambahan.
 * - Fail-closed: tenant kosong/tak-valid, fitur kosong, jumlah di luar
 *   1..10000, atau galat apa pun = DITOLAK ([diizinkan] false), bukan lolos.
 *
 * Murni JVM (tanpa Android/Jaringan) agar teruji unit, termasuk uji race.
 * Validasi tenant didelegasikan ke [tenantValid] (bawaan: TenantRegistry)
 * tanpa mengubah TenantRegistry.
 */
data class StatusBilling(
    val diizinkan: Boolean,
    val tenantId: String,
    val fitur: String,
    val bulanServer: String,
    val pakaiBulanIni: Int,
    val hitunganBaru: Boolean
)

class BillingCounterServer(
    private val jamServerMillis: () -> Long = { System.currentTimeMillis() },
    private val zonaServer: String = QuotaPolicy.ZONA_SERVER_DEFAULT,
    private val tenantValid: (String) -> Boolean = { TenantRegistry.valid(it) }
) {

    private val pakaiBulanan = HashMap<String, Int>()
    private val hasilPerKunci = HashMap<String, StatusBilling>()

    /** Catat [jumlah] pemakaian fitur oleh tenant dalam satu transaksi terkunci. */
    @Synchronized
    fun catat(
        tenantId: String,
        fitur: String,
        jumlah: Int,
        kunciIdempotensi: String
    ): StatusBilling {
        val tenant = tenantId.trim()
        val fiturAman = fitur.trim().take(80)
        if (tenant.isBlank() || !runCatching { tenantValid(tenant) }.getOrDefault(false)) {
            return tolak(tenant, fiturAman)
        }
        if (fiturAman.isBlank() || jumlah !in 1..10000 || kunciIdempotensi.trim().isBlank()) {
            return tolak(tenant, fiturAman)
        }
        // Replay: hasil tersimpan dikembalikan apa adanya, tanpa hitung ganda.
        hasilPerKunci[kunciIdempotensi.trim()]?.let { return it.copy(hitunganBaru = false) }
        val bulan = bulanKini()
        val kunci = "billing_${fiturAman}_${tenant}_${bulan}"
        pakaiBulanan[kunci] = pakaiBulanan.getOrDefault(kunci, 0) + jumlah
        val hasil = StatusBilling(
            diizinkan = true,
            tenantId = tenant,
            fitur = fiturAman,
            bulanServer = bulan,
            pakaiBulanIni = pakaiBulanan.getOrDefault(kunci, 0),
            hitunganBaru = true
        )
        hasilPerKunci[kunciIdempotensi.trim()] = hasil
        return hasil
    }

    /** Periksa pemakaian bulan berjalan tanpa menambah hitungan. */
    @Synchronized
    fun periksa(tenantId: String, fitur: String): StatusBilling {
        val tenant = tenantId.trim()
        val fiturAman = fitur.trim().take(80)
        val bulan = bulanKini()
        if (tenant.isBlank() || !runCatching { tenantValid(tenant) }.getOrDefault(false)) {
            return tolak(tenant, fiturAman, bulan)
        }
        val kunci = "billing_${fiturAman}_${tenant}_${bulan}"
        return StatusBilling(
            diizinkan = true,
            tenantId = tenant,
            fitur = fiturAman,
            bulanServer = bulan,
            pakaiBulanIni = pakaiBulanan.getOrDefault(kunci, 0),
            hitunganBaru = false
        )
    }

    /** Reset seluruh counter (dipakai tiap uji agar terisolasi). */
    @Synchronized
    fun reset() {
        pakaiBulanan.clear()
        hasilPerKunci.clear()
    }

    private fun bulanKini(): String =
        QuotaPolicy.bulanDariMillis(jamServerMillis(), zonaServer)

    private fun tolak(tenant: String, fitur: String, bulan: String = ""): StatusBilling =
        StatusBilling(
            diizinkan = false,
            tenantId = tenant,
            fitur = fitur,
            bulanServer = bulan.ifBlank { bulanKini() },
            pakaiBulanIni = 0,
            hitunganBaru = false
        )
}
