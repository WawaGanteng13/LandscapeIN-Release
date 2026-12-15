package com.snsnursery.landscapein.auth

/**
 * Lane 5 — Gerbang App Check murni JVM: tolak tanpa token valid SEBELUM
 * counter, billing, atau AI disentuh.
 *
 * Kontrak enforcement (cermin `verifyAppCheck` di proxy):
 * - Token kosong/null = DITOLAK 401 TANPA memanggil verifier (tanpa bakar
 *   jaringan sama sekali).
 * - Verifier false = DITOLAK 401. Verifier melempar = fail-closed DITOLAK
 *   (bukan lolos diam-diam).
 */
sealed interface HasilGateAppCheck {
    data object Lolos : HasilGateAppCheck
    data class Ditolak(val pesan: String, val kode: Int) : HasilGateAppCheck
}

/** Verifier token yang diinjeksikan (produksi: FirebaseAppCheck.getToken). */
fun interface PemverifikasiAppCheck {
    suspend fun verifikasi(token: String): Boolean
}

object AppCheckGate {

    /** Nama header kanonis, sama dengan yang dipakai proxy dan klien kuota. */
    const val HEADER = "X-Firebase-Appcheck"

    suspend fun periksa(
        token: String?,
        verifier: PemverifikasiAppCheck
    ): HasilGateAppCheck {
        if (token.isNullOrBlank()) {
            return HasilGateAppCheck.Ditolak(
                pesan = "Verifikasi perangkat hilang (App Check). Perbarui aplikasi lalu coba lagi.",
                kode = 401
            )
        }
        val sah = runCatching { verifier.verifikasi(token) }.getOrDefault(false)
        return if (sah) {
            HasilGateAppCheck.Lolos
        } else {
            HasilGateAppCheck.Ditolak(
                pesan = "Verifikasi perangkat ditolak server. Perbarui aplikasi lalu coba lagi.",
                kode = 401
            )
        }
    }
}
