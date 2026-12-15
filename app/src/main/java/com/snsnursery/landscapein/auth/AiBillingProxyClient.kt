package com.snsnursery.landscapein.auth

/**
 * Lane 5 — Klien proxy backend AI (mock) + billing per-tenant.
 *
 * Kontrak:
 * - Setiap panggilan menyertakan token App Check ([ProxyContract.HEADER_APP_CHECK]);
 *   tanpa token = fail-closed TANPA panggil jaringan.
 * - Render AI SELALU mock lokal: badan request tidak pernah membawa kunci API
 *   (tanpa render AI berbayar dari client).
 * - Fail-closed: galat jaringan, kode non-200, atau badan tak-valid = gagal
 *   dengan pesan jujur.
 *
 * Murni suspend + injeksi transport agar teruji unit tanpa jaringan.
 * Parser JSON ditulis tangan (tanpa org.json) agar tetap jalan di uji JVM
 * murni tanpa Robolectric.
 */
data class HasilAiRender(
    val ok: Boolean,
    val mock: Boolean,
    val renderId: String,
    val pesan: String
)

data class HasilBilling(
    val ok: Boolean,
    val pakaiBulanIni: Int,
    val pesan: String,
    val bulanServer: String = ""
)

class AiBillingProxyClient(
    private val transport: TransportKuota,
    private val ambilTokenAppCheck: suspend () -> String? = { null }
) {

    /** Render AI mock via proxy. `mock=true` berarti tanpa biaya AI. */
    suspend fun renderMock(
        tenantId: String,
        projectId: String,
        proposalId: String,
        gaya: String
    ): HasilAiRender {
        val token = runCatching { ambilTokenAppCheck() }.getOrNull().orEmpty()
        if (token.isBlank()) {
            return HasilAiRender(false, true, "", "Verifikasi perangkat gagal (App Check). Periksa koneksi lalu coba lagi.")
        }
        val badan = "{\"tenantId\":\"${aman(tenantId)}\",\"projectId\":\"${aman(projectId)}\"," +
            "\"proposalId\":\"${aman(proposalId)}\",\"gaya\":\"${aman(gaya)}\"}"
        val hasil = runCatching {
            transport.pos(ProxyContract.PATH_AI_RENDER, badan, mapOf(ProxyContract.HEADER_APP_CHECK to token))
        }.getOrNull() ?: return HasilAiRender(false, true, "", "Tidak dapat menghubungi proxy AI. Coba lagi.")
        if (hasil.kode != 200) {
            return HasilAiRender(false, true, "", pesanUntukKode(hasil.kode))
        }
        return bacaRender(hasil.badan)
            ?: HasilAiRender(false, true, "", "Respons proxy AI tidak valid. Coba lagi.")
    }

    /** Catat pemakaian tertagih ke proxy. */
    suspend fun catatBilling(
        tenantId: String,
        fitur: String,
        jumlah: Int,
        kunci: String
    ): HasilBilling {
        val token = runCatching { ambilTokenAppCheck() }.getOrNull().orEmpty()
        if (token.isBlank()) {
            return HasilBilling(false, 0, "Verifikasi perangkat gagal (App Check). Periksa koneksi lalu coba lagi.")
        }
        val badan = "{\"tenantId\":\"${aman(tenantId)}\",\"fitur\":\"${aman(fitur)}\"," +
            "\"jumlah\":${jumlah.coerceAtLeast(0)},\"kunci\":\"${aman(kunci)}\"}"
        val hasil = runCatching {
            transport.pos(ProxyContract.PATH_BILLING_CATAT, badan, mapOf(ProxyContract.HEADER_APP_CHECK to token))
        }.getOrNull() ?: return HasilBilling(false, 0, "Tidak dapat menghubungi proxy billing. Coba lagi.")
        if (hasil.kode != 200) {
            return HasilBilling(false, 0, pesanUntukKode(hasil.kode))
        }
        return bacaBilling(hasil.badan)
            ?: HasilBilling(false, 0, "Respons proxy billing tidak valid. Coba lagi.")
    }

    private fun bacaRender(badan: String): HasilAiRender? = runCatching {
        val ok = boolDari(badan, "ok") ?: return null
        HasilAiRender(
            ok = ok,
            mock = boolDari(badan, "mock") ?: true,
            renderId = stringDari(badan, "renderId").orEmpty(),
            pesan = stringDari(badan, "pesan").orEmpty()
        )
    }.getOrNull()

    private fun bacaBilling(badan: String): HasilBilling? = runCatching {
        val ok = boolDari(badan, "ok") ?: return null
        HasilBilling(
            ok = ok,
            pakaiBulanIni = intDari(badan, "pakaiBulanIni")?.coerceAtLeast(0) ?: 0,
            pesan = stringDari(badan, "pesan").orEmpty(),
            bulanServer = stringDari(badan, "bulanServer").orEmpty()
        )
    }.getOrNull()

    private fun pesanUntukKode(kode: Int): String = when (kode) {
        401 -> "Verifikasi perangkat ditolak server. Perbarui aplikasi lalu coba lagi."
        429 -> "Jatah habis. Hubungi admin SNS Nursery untuk upgrade."
        in 500..599 -> "Proxy sibuk, coba lagi beberapa saat. Pemakaian tidak tercatat ganda."
        else -> "Permintaan gagal (kode $kode). Coba lagi."
    }

    private fun aman(teks: String): String =
        teks.replace("\\", "\\\\").replace("\"", "\\\"").take(120)

    private fun boolDari(badan: String, kunci: String): Boolean? =
        Regex("\"" + kunci + "\":(true|false)").find(badan)?.groupValues?.get(1)?.toBooleanStrictOrNull()

    private fun intDari(badan: String, kunci: String): Int? =
        Regex("\"" + kunci + "\":(-?\\d+)").find(badan)?.groupValues?.get(1)?.toIntOrNull()

    private fun stringDari(badan: String, kunci: String): String? =
        Regex("\"" + kunci + "\":\"((?:[^\"\\\\]|\\\\.)*)\"").find(badan)?.groupValues?.get(1)
}
