package com.snsnursery.landscapein.auth

/**
 * Identitas pengguna yang masuk lewat layar login.
 *
 * Keputusan Wawa 2026-11-11: login = identitas (bukan billing per user;
 * API Gemini tidak mendukung billing per user). [uid] dipakai sebagai kunci
 * jatah render harian, kontrol akses beta, dan dasar tier berbayar.
 * Billing AI tetap lewat Firebase AI Logic Blaze di backend.
 *
 * @param uid kunci stabil per pengguna. Akun dev memakai turunan nama
 *   ("dev-<nama>") agar jatah harian tetap per pengguna antar sesi.
 * @param provider [PROVIDER_GOOGLE] untuk Firebase/Credential Manager,
 *   [PROVIDER_DEV] untuk akun lokal (mode dev tanpa google-services/Blaze).
 */
data class AppUser(
    val uid: String,
    val displayName: String,
    val email: String = "",
    val photoUrl: String? = null,
    val provider: String = PROVIDER_DEV
) {
    /** True bila akun lokal dev (bukan Google terverifikasi). */
    val isDevAccount: Boolean get() = provider == PROVIDER_DEV

    companion object {
        const val PROVIDER_DEV = "dev"
        const val PROVIDER_GOOGLE = "google"

        /**
         * Bangun akun lokal dari nama tampilan. Murni fungsi string agar
         * mudah diuji tanpa Android: kosong menjadi "Pengguna".
         */
        fun dev(namaTampilan: String): AppUser {
            val nama = namaTampilan.trim().ifBlank { "Pengguna" }.take(60)
            val kunci = nama.lowercase()
                .map { c -> if (c.isLetterOrDigit()) c else '-' }
                .joinToString("")
                .replace(Regex("-+"), "-")
                .trim('-')
                .ifBlank { "pengguna" }
                .take(40)
            return AppUser(
                uid = "dev-$kunci",
                displayName = nama,
                provider = PROVIDER_DEV
            )
        }

        /** Bangun akun Google dari hasil Firebase Auth / Credential Manager. */
        fun google(
            uid: String,
            displayName: String,
            email: String = "",
            photoUrl: String? = null
        ): AppUser = AppUser(
            uid = uid.trim(),
            displayName = displayName.trim().ifBlank { "Pengguna Google" }.take(60),
            email = email.trim().take(120),
            photoUrl = photoUrl?.take(500),
            provider = PROVIDER_GOOGLE
        )
    }
}
