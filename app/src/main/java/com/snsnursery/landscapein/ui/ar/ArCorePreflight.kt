package com.snsnursery.landscapein.ui.ar

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

/**
 * Pemeriksaan pra-kondisi sebelum memanggil `ArCoreApk.getInstance().checkAvailability(context)`.
 *
 * SDK ARCore memanggil `InstallService.bind()` ke Play Store (`com.android.vending`, aksi
 * `com.google.android.play.core.install.BIND_INSTALL_SERVICE`) setiap kali `checkAvailability`
 * dijalankan bila `com.google.ar.core` belum terpasang. Pada emulator / perangkat tanpa
 * Play Store atau layanan instalasi yang bisa di-bind, pemanggilan itu memicu error logcat
 * `E/ARCore-InstallService: Play Store install service could not be bound.`
 */
object ArCorePreflight {

    private const val ARCORE_PACKAGE = "com.google.ar.core"
    private const val PLAY_STORE_PACKAGE = "com.android.vending"
    private const val ACTION_BIND_INSTALL_SERVICE =
        "com.google.android.play.core.install.BIND_INSTALL_SERVICE"

    fun canQueryArCore(context: Context): Boolean {
        val pm = context.packageManager
        if (isPackageInstalledAndEnabled(pm, ARCORE_PACKAGE)) return true
        if (isEmulator()) return false
        return hasBindablePlayInstallService(pm)
    }

    internal fun isPackageInstalledAndEnabled(pm: PackageManager, packageName: String): Boolean {
        val info: PackageInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        }.getOrNull() ?: return false
        return info.applicationInfo?.enabled == true
    }

    internal fun hasBindablePlayInstallService(pm: PackageManager): Boolean {
        if (!isPackageInstalledAndEnabled(pm, PLAY_STORE_PACKAGE)) return false
        val intent = Intent(ACTION_BIND_INSTALL_SERVICE).setPackage(PLAY_STORE_PACKAGE)
        val resolved: ResolveInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveService(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveService(intent, 0)
            }
        }.getOrNull() ?: return false
        val serviceInfo = resolved.serviceInfo ?: return false
        val appEnabled = serviceInfo.applicationInfo?.enabled == true
        return serviceInfo.exported && serviceInfo.enabled && appEnabled
    }

    internal fun isEmulator(
        fingerprint: String = Build.FINGERPRINT.orEmpty(),
        model: String = Build.MODEL.orEmpty(),
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty(),
        device: String = Build.DEVICE.orEmpty(),
        product: String = Build.PRODUCT.orEmpty(),
        hardware: String = Build.HARDWARE.orEmpty(),
    ): Boolean {
        val hwLower = hardware.lowercase()
        val prodLower = product.lowercase()
        val devLower = device.lowercase()
        val fpLower = fingerprint.lowercase()
        return fpLower.startsWith("generic") ||
            fpLower.startsWith("unknown") ||
            fpLower.contains("robolectric") ||
            model.contains("google_sdk", ignoreCase = true) ||
            model.contains("Emulator", ignoreCase = true) ||
            model.contains("Android SDK built for", ignoreCase = true) ||
            model.contains("Cuttlefish", ignoreCase = true) ||
            manufacturer.contains("Genymotion", ignoreCase = true) ||
            hwLower.contains("goldfish") ||
            hwLower.contains("ranchu") ||
            hwLower.contains("cutf") ||
            hwLower.contains("vsoc") ||
            prodLower.startsWith("sdk") ||
            prodLower.contains("emulator") ||
            prodLower.contains("simulator") ||
            prodLower.contains("cuttlefish") ||
            prodLower.contains("cf_x86") ||
            prodLower.contains("cf_arm") ||
            devLower.contains("emu64") ||
            devLower.contains("vsoc") ||
            (brand.startsWith("generic", ignoreCase = true) &&
                device.startsWith("generic", ignoreCase = true))
    }
}
