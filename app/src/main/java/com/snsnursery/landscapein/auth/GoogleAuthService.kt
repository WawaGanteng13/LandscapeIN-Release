package com.snsnursery.landscapein.auth

import android.content.Context

/**
 * Mode backend autentikasi yang aktif.
 *
 * - [FIREBASE]: google-services.json ada + FirebaseApp terinisialisasi +
 *   web client ID terisi. Login Google memakai Credential Manager
 *   (One Tap) lalu Firebase Auth `signInWithCredential`.
 * - [DEV]: salah satu syarat di atas belum ada (mis. Blaze/google-services
 *   belum disiapkan Wawa). Aplikasi tetap jalan penuh dengan akun lokal;
 *   TIDAK ada crash, TIDAK ada jaringan yang dipanggil.
 */
enum class AuthMode { DEV, FIREBASE }

/**
 * Hasil login Google yang siap disimpan sebagai [AppUser].
 *
 * @param idToken token ID Google dari Credential Manager (tidak disimpan;
 *   hanya dipakai sekali untuk `signInWithCredential`, lalu dibuang).
 */
data class GoogleSignResult(
    val uid: String,
    val displayName: String,
    val email: String = "",
    val photoUrl: String? = null,
    val idToken: String = ""
)

/**
 * Kontrak login Google. Implementasi Firebase hidup di
 * [FirebaseGoogleAuthService]; mode dev memakai [DevGoogleAuthService]
 * yang selalu lapor tidak tersedia sehingga UI jatuh ke akun lokal.
 */
interface GoogleAuthService {

    /** True bila login Google sungguhan bisa dipakai di perangkat ini. */
    fun isAvailable(context: Context): Boolean

    /**
     * Tukar [GoogleSignResult.idToken] menjadi sesi Firebase. Hanya dipanggil
     * bila [isAvailable] true; implementasi dev melempar
     * [UnsupportedOperationException].
     */
    suspend fun signInWithGoogle(
        context: Context,
        hasil: GoogleSignResult
    ): AppUser
}

/**
 * Mode dev: login Google tidak tersedia (tanpa google-services/Blaze).
 * UI memakai akun lokal [AppUser.dev] yang tetap memberi uid stabil untuk
 * jatah render harian.
 */
class DevGoogleAuthService : GoogleAuthService {
    override fun isAvailable(context: Context): Boolean = false

    override suspend fun signInWithGoogle(
        context: Context,
        hasil: GoogleSignResult
    ): AppUser = throw UnsupportedOperationException(
        "Login Google belum tersedia (mode dev). Pakai akun lokal."
    )
}
