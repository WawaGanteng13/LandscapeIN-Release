package com.snsnursery.landscapein

import android.content.Intent
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.data.model.SumberInspirasi
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.inspiration.FileInspirationStore
import com.snsnursery.landscapein.ui.inspiration.InspirationUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Uji murni lokal untuk pustaka inspirasi multi-sumber:
 * ekstraksi tautan Pinterest/web, penjagaan host lokal (SSRF), parsing OpenGraph,
 * pemetaan gaya deterministik, persistensi FileInspirationStore, dan alur ViewModel.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InspirationUrlParserTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `ekstrak url pertama dari teks share pinterest`() {
        val raw = "Lihat taman tropis minimalis ini di Pinterest https://pin.it/abc123XYZ! Sangat asri."
        assertEquals("https://pin.it/abc123XYZ!", InspirationUrlParser.extractFirstUrl(raw))

        val clean = "Inspirasi https://www.pinterest.com/pin/123456789/."
        assertEquals("https://www.pinterest.com/pin/123456789/", InspirationUrlParser.extractFirstUrl(clean))
    }

    @Test
    fun `validasi menolak host lokal dan alamat privat`() {
        assertTrue(InspirationUrlParser.normalizeAndValidateUrl("http://localhost:8080/test").isFailure)
        assertTrue(InspirationUrlParser.normalizeAndValidateUrl("http://127.0.0.1/admin").isFailure)
        assertTrue(InspirationUrlParser.normalizeAndValidateUrl("http://192.168.1.10/foto.jpg").isFailure)
        assertTrue(InspirationUrlParser.normalizeAndValidateUrl("http://10.0.0.5/a").isFailure)
        assertTrue(InspirationUrlParser.normalizeAndValidateUrl("http://172.16.0.1/a").isFailure)
        assertTrue(InspirationUrlParser.normalizeAndValidateUrl("ftp://pinterest.com/a").isFailure)

        val valid = InspirationUrlParser.normalizeAndValidateUrl("https://id.pinterest.com/pin/998877/")
        assertTrue(valid.isSuccess)
        assertEquals("https://id.pinterest.com/pin/998877/", valid.getOrNull())
    }

    @Test
    fun `klasifikasi sumber membedakan pinterest dan tautan web umum`() {
        assertEquals(SumberInspirasi.PINTEREST, InspirationUrlParser.classifySource("https://www.pinterest.com/pin/123/"))
        assertEquals(SumberInspirasi.PINTEREST, InspirationUrlParser.classifySource("https://id.pinterest.com/pin/123/"))
        assertEquals(SumberInspirasi.PINTEREST, InspirationUrlParser.classifySource("https://pin.it/5xYz"))
        assertEquals(SumberInspirasi.TAUTAN_WEB, InspirationUrlParser.classifySource("https://contoh-taman.co.id/artikel"))
    }

    @Test
    fun `parse opengraph mengekstrak gambar dan judul dengan fallback relatif`() {
        val html = """
            <html>
              <head>
                <meta property="og:title" content="Taman Zen Jepang &amp; Batu Alam" />
                <meta property="og:image" content="/assets/zen-garden.jpg" />
                <meta property="og:description" content="Desain halaman mungil dengan kerikil putih." />
              </head>
              <body></body>
            </html>
        """.trimIndent()

        val meta = InspirationUrlParser.extractMetadataFromHtml(html, "https://contoh-taman.co.id/artikel")
        assertEquals("Taman Zen Jepang & Batu Alam", meta.title)
        assertEquals("https://contoh-taman.co.id/assets/zen-garden.jpg", meta.imageUrl)
        assertEquals("Desain halaman mungil dengan kerikil putih.", meta.description)
    }

    @Test
    fun `analisis gaya memilih template dan tanaman dari katalog resmi`() {
        val repo = SnsNurseryRepository()
        val (styleId, palette) = InspirationUrlParser.analyzeStyleAndPalette(
            judul = "Taman Tropis Bali Resort",
            catatan = "Pakai kamboja dan daun lebar",
            repository = repo
        )
        assertEquals("tropis_bali", styleId)
        assertTrue(palette.isNotEmpty())
        val allNames = repo.getAllInternalPlants().map { it.commonName }.toSet()
        assertTrue(palette.all { it in allNames })
    }

    @Test
    fun `parse share intent membaca teks pinterest maupun gambar`() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://pin.it/abc999")
            putExtra(Intent.EXTRA_SUBJECT, "Taman Depan")
        }
        val payload = InspirationUrlParser.parseShareIntent(intent)
        assertNotNull(payload)
        assertEquals("https://pin.it/abc999", payload?.sharedText)
        assertEquals("Taman Depan", payload?.subject)

        val nonShare = Intent(Intent.ACTION_MAIN)
        assertNull(InspirationUrlParser.parseShareIntent(nonShare))
    }

    @Test
    fun `store dan viewmodel menyimpan menerapkan dan menghapus inspirasi`() {
        val file = tempFolder.newFile("user_inspirations.json")
        val store = FileInspirationStore(file)
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            inspirationStore = store
        )

        val added = vm.tambahInspirasiPengguna(
            judul = "Sudut Zen Kerikil",
            sumber = SumberInspirasi.PINTEREST,
            sourceUrl = "https://id.pinterest.com/pin/111/",
            imageUri = "https://i.pinimg.com/sample.jpg",
            catatan = "Pakai batu koral putih",
            langsungTerapkan = false
        )

        assertEquals(1, vm.uiState.value.userInspirations.size)
        assertEquals("Referensi Gaya Pengguna", added.styleLabel)
        assertEquals("zen_jepang", added.detectedStyleId)

        // Muat ulang dari berkas JSON untuk verifikasi persistensi
        val reloaded = store.loadAll()
        assertEquals(1, reloaded.size)
        assertEquals(added.id, reloaded.first().id)

        // Terapkan ke Chat AI memindahkan tab ke Chat dan mengisi referensi + template
        vm.terapkanInspirasiKeChat(added)
        assertEquals(LandscapeViewModel.TAB_CHAT, vm.uiState.value.tabAktif)
        assertEquals("https://i.pinimg.com/sample.jpg", vm.uiState.value.referensiUri)
        assertEquals("zen_jepang", vm.uiState.value.templateTerpilihId)
        assertTrue(vm.uiState.value.keinginanChat.contains("Sudut Zen Kerikil"))

        // Hapus inspirasi membersihkan UI state dan berkas
        vm.hapusInspirasiPengguna(added.id)
        assertFalse(vm.uiState.value.userInspirations.any { it.id == added.id })
        assertTrue(store.loadAll().isEmpty())
    }
}
