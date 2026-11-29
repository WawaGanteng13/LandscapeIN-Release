package com.snsnursery.landscapein

import com.google.ar.core.ArCoreApk
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/**
 * Infra uji: ARCore tak ada di JVM. Tanpa bayangan ini,
 * checkAvailability mem-bind InstallService dan NPE di thread binder
 * sehingga SETIAP boot MainActivity gagal. Kembalikan null agar
 * runCatching produksi (MainActivity arSiap) yang menangani.
 */
@Implements(ArCoreApk::class)
class ShadowArCoreApk {
    companion object {
        @JvmStatic
        @Implementation
        fun getInstance(): ArCoreApk? = null
    }
}
