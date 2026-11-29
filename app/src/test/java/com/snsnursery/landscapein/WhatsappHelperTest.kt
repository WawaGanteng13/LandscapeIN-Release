package com.snsnursery.landscapein

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.ui.consult.WhatsappHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * G5 — Uji parsing nomor WA + URL kanonis wa.me.
 * Nomor CS sendiri datang dari DataStore (lihat UserPrefsTest/PersistenceTest).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WhatsappHelperTest {

    @Test
    fun `nol depan menjadi 62 dan tanda baca dibuang`() {
        assertEquals("6281234567890", WhatsappHelper.normalizeWhatsappNumber("0812-3456-7890"))
        assertEquals("6281234567890", WhatsappHelper.normalizeWhatsappNumber("0812 3456 7890"))
    }

    @Test
    fun `plus enam dua menjadi 62 tanpa plus`() {
        assertEquals("6281298765432", WhatsappHelper.normalizeWhatsappNumber("+62 812-9876-5432"))
        assertEquals("6281298765432", WhatsappHelper.normalizeWhatsappNumber("6281298765432"))
    }

    @Test
    fun `kosong bila tidak ada digit`() {
        assertEquals("", WhatsappHelper.normalizeWhatsappNumber("   "))
        assertEquals("", WhatsappHelper.normalizeWhatsappNumber("-.--"))
    }

    @Test
    fun `url kanonis wa dot me dengan pesan ter-encode`() {
        val uri = WhatsappHelper.buildWaMeConsultUrl("0812-9876-5432", "Halo SNS, luas 8.5 m2 & butuh survei?")

        assertEquals("https", uri.scheme)
        assertEquals("wa.me", uri.host)
        assertEquals("/6281298765432", uri.path)
        assertTrue(uri.toString().startsWith("https://wa.me/6281298765432?text="))
        // Pesan kembali utuh setelah decode (karakter khusus ikut ter-encode).
        assertEquals(
            "Halo SNS, luas 8.5 m2 & butuh survei?",
            uri.getQueryParameter("text")?.let { Uri.decode(it) } ?: uri.getQueryParameter("text")
        )
    }

    @Test
    fun `url tidak memakai domain lawas api whatsapp`() {
        val uri = WhatsappHelper.buildWaMeConsultUrl("+62 812-9876-5432", "Halo")
        assertFalse(uri.toString().contains("api.whatsapp.com"))
        assertTrue(uri.toString().contains("wa.me/6281298765432"))
    }

    @Test
    fun `whatsapp tidak terinstal di lingkungan uji`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(WhatsappHelper.isWhatsappInstalled(context.packageManager))
    }
}
