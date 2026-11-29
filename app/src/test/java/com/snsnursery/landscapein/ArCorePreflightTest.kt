package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ar.ArCorePreflight
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Uji unit murni JVM untuk deteksi pra-kondisi ARCore agar tidak memanggil
 * `ArCoreApk.checkAvailability` (yang mem-bind Play Store InstallService)
 * saat berjalan di emulator tanpa Play Services for AR.
 */
class ArCorePreflightTest {

    @Test
    fun `emulator standar terdeteksi`() {
        assertTrue(
            ArCorePreflight.isEmulator(
                fingerprint = "google/sdk_gphone64_x86_64/emu64xa:14/UE1A.230829.036/11228894:userdebug/dev-keys",
                model = "sdk_gphone64_x86_64",
                manufacturer = "Google",
                brand = "google",
                device = "emu64xa",
                product = "sdk_gphone64_x86_64",
                hardware = "ranchu",
            )
        )
    }

    @Test
    fun `emulator cuttlefish terdeteksi`() {
        assertTrue(
            ArCorePreflight.isEmulator(
                fingerprint = "google/aosp_cf_x86_64_phone/vsoc_x86_64:14/AP1A/123:userdebug/dev-keys",
                model = "Cuttlefish x86_64 phone",
                manufacturer = "Google",
                brand = "google",
                device = "vsoc_x86_64",
                product = "aosp_cf_x86_64_phone",
                hardware = "cutf_cvm",
            )
        )
    }

    @Test
    fun `perangkat fisik tidak dianggap emulator`() {
        assertFalse(
            ArCorePreflight.isEmulator(
                fingerprint = "samsung/dm1qxxx/dm1q:14/UP1A.231005.007/S911BXXU3BWJM:user/release-keys",
                model = "SM-S911B",
                manufacturer = "samsung",
                brand = "samsung",
                device = "dm1q",
                product = "dm1qxxx",
                hardware = "qcom",
            )
        )
    }
}
