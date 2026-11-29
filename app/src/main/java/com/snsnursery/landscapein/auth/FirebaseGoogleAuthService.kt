package com.snsnursery.landscapein.auth

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Login Google sungguhan: Firebase Auth `signInWithCredential` memakai token
 * ID dari Credential Manager (One Tap).
 *
 * Dipakai hanya bila [isAvailable] true: google-services.json terpasang
 * (FirebaseApp terinisialisasi) DAN web client ID terisi dari
 * `local.properties` (`GOOGLE_WEB_CLIENT_ID`, via BuildConfig). Tanpa itu
 * aplikasi memakai [DevGoogleAuthService] dan TIDAK PERNAH menyentuh
 * Firebase sehingga tidak crash di mode dev.
 *
 * Token ID tidak disimpan di mana pun (termasuk log); yang disimpan sebagai
 * [AppUser] hanya uid, nama, email, dan URL foto.
 */
class FirebaseGoogleAuthService(
    private val webClientId: String
) : GoogleAuthService {

    override fun isAvailable(context: Context): Boolean {
        if (webClientId.isBlank()) return false
        return runCatching {
            Class.forName("com.google.firebase.FirebaseApp")
            com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()
        }.getOrDefault(false)
    }

    override suspend fun signInWithGoogle(
        context: Context,
        hasil: GoogleSignResult
    ): AppUser {
        if (hasil.idToken.isBlank()) {
            throw IllegalArgumentException("Token Google kosong. Ulangi login.")
        }
        val kredensial = GoogleAuthProvider.getCredential(hasil.idToken, null)
        val auth = FirebaseAuth.getInstance()
        val firebaseUser = suspendCancellableCoroutine { lanjut ->
            val tugas = auth.signInWithCredential(kredensial)
            tugas.addOnCompleteListener { selesai ->
                if (selesai.isSuccessful) {
                    val pengguna = selesai.result?.user
                    if (pengguna != null) lanjut.resume(pengguna)
                    else lanjut.resumeWithException(
                        IllegalStateException("Login Google gagal tanpa info pengguna.")
                    )
                } else {
                    lanjut.resumeWithException(
                        selesai.exception
                            ?: IllegalStateException("Login Google gagal. Coba lagi.")
                    )
                }
            }
            lanjut.invokeOnCancellation { /* biarkan Firebase menyelesaikan tugasnya */ }
        }
        return AppUser.google(
            uid = firebaseUser.uid,
            displayName = firebaseUser.displayName.orEmpty().ifBlank { hasil.displayName },
            email = firebaseUser.email.orEmpty().ifBlank { hasil.email },
            photoUrl = firebaseUser.photoUrl?.toString() ?: hasil.photoUrl
        )
    }
}
