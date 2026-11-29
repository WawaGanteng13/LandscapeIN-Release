package com.snsnursery.landscapein

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.snsnursery.landscapein.data.model.UserRole
import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * G2 — Uji UserPrefsRepository murni JVM memakai DataStore fake dalam-memori.
 * (DataStore file-asli tidak dipakai di sini karena rename-tmp Windows gagal
 * pada JVM desktop — keterbatasan platform uji, bukan bug aplikasi.)
 * Nilai default = perilaku aplikasi saat ini; setter bertahan antar baca.
 */
class UserPrefsTest {

    /** Fake DataStore<Preferences> satu-contoh-per-file ala kontrak DataStore. */
    private class FakePreferencesDataStore : DataStore<Preferences> {
        private val mutex = Mutex()
        private val backing = mutableMapOf<Preferences.Key<*>, Any?>()

        // Cold flow: tiap koleksi (mis. first()) memancarkan snapshot terkini.
        override val data: Flow<Preferences> get() = flow { emit(snapshot()) }

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            mutex.withLock {
                val result = transform(snapshot())
                backing.clear()
                result.asMap().forEach { (key, value) -> backing[key] = value }
                snapshot()
            }

        @Suppress("UNCHECKED_CAST")
        private fun snapshot(): Preferences {
            val prefs = mutablePreferencesOf()
            backing.forEach { (key, value) ->
                prefs[key as Preferences.Key<Any?>] = value
            }
            return prefs
        }
    }

    @Test
    fun `default sama dengan perilaku aplikasi saat ini`() = runTest {
        val prefs = UserPrefsRepository(FakePreferencesDataStore())

        assertEquals(UserRole.CLIENT, prefs.activeRole.first())
        assertEquals(8.5f, prefs.defaultAreaSqm.first())
        assertTrue(prefs.includeInstallation.first())
        assertTrue(prefs.includeSoilCompost.first())
        assertTrue(prefs.includeDrainage.first())
        assertEquals("6281977358208", prefs.csWhatsappNumber.first())
        assertEquals("LandscapeIN", prefs.tenantCompanyName.first())
    }

    @Test
    fun `setter bertahan dan dinormalisasi`() = runTest {
        val prefs = UserPrefsRepository(FakePreferencesDataStore())

        prefs.setActiveRole(UserRole.SAAS_TENANT)
        prefs.setDefaultAreaSqm(25f)
        prefs.setIncludeInstallation(false)
        prefs.setIncludeSoilCompost(false)
        prefs.setIncludeDrainage(false)
        prefs.setCsWhatsappNumber("+62 819-7735-8208")
        prefs.setTenantCompanyName("GreenArtisan Studio")

        assertEquals(UserRole.SAAS_TENANT, prefs.activeRole.first())
        assertEquals(25f, prefs.defaultAreaSqm.first())
        assertFalse(prefs.includeInstallation.first())
        assertFalse(prefs.includeSoilCompost.first())
        assertFalse(prefs.includeDrainage.first())
        assertEquals("6281977358208", prefs.csWhatsappNumber.first())
        assertEquals("GreenArtisan Studio", prefs.tenantCompanyName.first())
    }

    @Test
    fun `luas di-clamp dan nomor kosong diabaikan`() = runTest {
        val prefs = UserPrefsRepository(FakePreferencesDataStore())

        prefs.setDefaultAreaSqm(9999f)
        assertEquals(250.0f, prefs.defaultAreaSqm.first())
        prefs.setDefaultAreaSqm(-5f)
        assertEquals(1.0f, prefs.defaultAreaSqm.first())

        prefs.setCsWhatsappNumber("   ")
        assertEquals("6281977358208", prefs.csWhatsappNumber.first())
    }
}
