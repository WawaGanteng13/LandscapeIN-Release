package com.snsnursery.landscapein.auth

import android.content.Context
import com.snsnursery.landscapein.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Registrasi Firebase App Check (Play Integrity produksi, Debug pra-rilis).
 *
 * Aman dipanggil selalu dari aktivitas: bila google-services.json belum ada
 * (FirebaseApp kosong, mis. Blaze/api backend belum disiapkan Wawa), fungsi
 * ini diam-diam tidak melakukan apa-apa dan aplikasi lanjut dalam mode dev
 * tanpa crash. Seluruh badan dibungkus runCatching.
 */
object AppCheckRegistrar {

    fun pasang(context: Context) {
        runCatching {
            if (FirebaseApp.getApps(context.applicationContext).isEmpty()) return
            val appCheck = FirebaseAppCheck.getInstance()
            if (BuildConfig.DEBUG) {
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
            } else {
                appCheck.installAppCheckProviderFactory(
                    PlayIntegrityAppCheckProviderFactory.getInstance()
                )
            }
        }
    }
}
