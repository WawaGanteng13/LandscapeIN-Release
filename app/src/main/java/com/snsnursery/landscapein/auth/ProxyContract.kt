package com.snsnursery.landscapein.auth

/**
 * Lane 5 — SATU-SATUNYA sumber kebenaran kontrak proxy backend AI + billing.
 *
 * Dipakai klien ([AiBillingProxyClient]), cermin server JVM
 * ([BillingCounterServer]), dan `proxy/ai-billing-server.js`, sehingga path,
 * header, medan wajib, dan pemetaan status tidak bisa meleset diam-diam:
 * - Tanpa token App Check = 401 (sebelum counter/billing disentuh).
 * - Medan wajib hilang = 400.
 * - Kuota tidak cukup (render AI) = 429.
 * - Lolos = 200.
 *
 * Murni JVM (tanpa Android) agar teruji unit.
 */
object ProxyContract {

    /** Header token App Check (kanonis, sama dengan klien kuota lane-2). */
    const val HEADER_APP_CHECK = "X-Firebase-Appcheck"

    /** Render AI via proxy (mock lokal, tanpa kunci berbayar di client). */
    const val PATH_AI_RENDER = "/v1/ai/render"

    /** Catat pemakaian tertagih per tenant per fitur. */
    const val PATH_BILLING_CATAT = "/v1/billing/catat"

    /** Periksa pemakaian bulan berjalan per tenant per fitur. */
    const val PATH_BILLING_PERIKSA = "/v1/billing/periksa"

    /** Medan wajib badan POST render AI. */
    val AI_RENDER_WAJIB = listOf("tenantId", "projectId", "proposalId", "gaya")

    /** Medan wajib badan POST catat billing. */
    val BILLING_CATAT_WAJIB = listOf("tenantId", "fitur", "jumlah", "kunci")

    /** Medan wajib badan POST periksa billing. */
    val BILLING_PERIKSA_WAJIB = listOf("tenantId", "fitur")

    /**
     * Kembalikan nama medan wajib yang hilang atau kosong dari [badan].
     * Kosong berarti lengkap.
     */
    fun medanHilang(badan: Map<String, String?>, wajib: List<String>): List<String> =
        wajib.filter { badan[it].isNullOrBlank() }

    /** Pemetaan status jujur untuk semua endpoint proxy lane-5. */
    fun kodeUntuk(tokenAda: Boolean, medanLengkap: Boolean, kuotaCukup: Boolean): Int =
        when {
            !tokenAda -> 401
            !medanLengkap -> 400
            !kuotaCukup -> 429
            else -> 200
        }
}
