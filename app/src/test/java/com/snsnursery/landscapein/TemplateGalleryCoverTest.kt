package com.snsnursery.landscapein

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ui.ai.TemplateGalleryCover
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * U4: tiap id template resolve ke drawable sampul taman jadi yang ada.
 * Seluruh test offline, tanpa jaringan dan tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TemplateGalleryCoverTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun namaEntri(resId: Int): String =
        context.resources.getResourceEntryName(resId)

    @Test
    fun `delapan template terdaftar sesuai sebaran U4`() {
        assertEquals(
            setOf(
                "minimalis", "zen_jepang", "tropis_bali", "jungle",
                "mediterania", "modern_villa", "kering_xeric", "kampung_asri"
            ),
            RenderStyleTemplates.ALL.map { it.id }.toSet()
        )
    }

    @Test
    fun `tiap templateId resolve ke cover taman jadi miliknya`() {
        val peta = mapOf(
            "minimalis" to (R.drawable.cover_minimalis to "cover_minimalis"),
            "zen_jepang" to (R.drawable.cover_zen_jepang to "cover_zen_jepang"),
            "tropis_bali" to (R.drawable.cover_tropis_bali to "cover_tropis_bali"),
            "jungle" to (R.drawable.cover_jungle to "cover_jungle"),
            "mediterania" to (R.drawable.cover_mediterania to "cover_mediterania"),
            "modern_villa" to (R.drawable.cover_modern_villa to "cover_modern_villa"),
            "kering_xeric" to (R.drawable.cover_kering_xeric to "cover_kering_xeric"),
            "kampung_asri" to (R.drawable.cover_kampung_asri to "cover_kampung_asri")
        )
        peta.forEach { (id, harap) ->
            assertEquals("sampul salah untuk $id", harap.first, TemplateGalleryCover.untuk(id))
            assertEquals("nama drawable tak cocok untuk $id", harap.second, namaEntri(harap.first))
        }
    }

    @Test
    fun `delapan cover saling berbeda dan bukan foto yard lama`() {
        val hasil = RenderStyleTemplates.ALL.map { TemplateGalleryCover.untuk(it.id) }
        assertEquals(8, hasil.toSet().size)
        hasil.forEach { resId ->
            assertTrue("masih menunjuk yard lama", namaEntri(resId).startsWith("cover_"))
        }
    }

    @Test
    fun `nama berkas final ikut konvensi cover per tema`() {
        val harap = mapOf(
            "minimalis" to "cover_minimalis.jpg",
            "zen_jepang" to "cover_zen_jepang.jpg",
            "tropis_bali" to "cover_tropis_bali.jpg",
            "jungle" to "cover_jungle.jpg",
            "mediterania" to "cover_mediterania.jpg",
            "modern_villa" to "cover_modern_villa.jpg",
            "kering_xeric" to "cover_kering_xeric.jpg",
            "kampung_asri" to "cover_kampung_asri.jpg"
        )
        harap.forEach { (id, berkas) ->
            assertEquals(berkas, TemplateGalleryCover.namaBerkasFinal(id))
        }
    }

    @Test
    fun `id tak dikenal fallback ke yard lama`() {
        assertEquals(
            R.drawable.yard_modern_front,
            TemplateGalleryCover.untuk("gaya_asing")
        )
        assertEquals(
            "yard_modern_front",
            namaEntri(TemplateGalleryCover.untuk("gaya_asing"))
        )
    }
}
