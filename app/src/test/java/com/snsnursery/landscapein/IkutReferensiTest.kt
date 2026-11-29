package com.snsnursery.landscapein

import android.net.Uri
import com.snsnursery.landscapein.ai.render.MockAiRenderBackend
import com.snsnursery.landscapein.ai.render.RenderCatalogGate
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.ai.IkutReferensi
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import com.snsnursery.landscapein.ui.ai.RenderDuluScreen
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fase A.2: ikut-referensi. Murni lokal: tanpa jaringan dan tanpa kunci.
 *
 * Bila foto referensi terpasang dan pengguna tak memilih template, tampilkan
 * status "mengikuti foto referensi" (tanpa default minimalis diam-diam);
 * galeri eksplisit tetap opsional.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IkutReferensiTest {

    @get:Rule
    val compose = createComposeRule()

    private val repository = SnsNurseryRepository()

    // ---- Mode render ----

    @Test
    fun `tanpa referensi dan template berarti belum pilih`() {
        val mode = IkutReferensi.tentukanMode(false, null)
        assertTrue(mode is IkutReferensi.ModeRender.BelumPilih)
        assertTrue(IkutReferensi.tentukanMode(false, "").let { it is IkutReferensi.ModeRender.BelumPilih })
        assertTrue(IkutReferensi.tentukanMode(false, "  ").let { it is IkutReferensi.ModeRender.BelumPilih })
    }

    @Test
    fun `referensi tanpa template berarti ikut referensi`() {
        val mode = IkutReferensi.tentukanMode(true, null)
        assertTrue(mode is IkutReferensi.ModeRender.IkutReferensi)
        assertTrue(IkutReferensi.tentukanMode(true, "").let { it is IkutReferensi.ModeRender.IkutReferensi })
    }

    @Test
    fun `template eksplisit selalu menang atas referensi`() {
        val mode = IkutReferensi.tentukanMode(true, "tropis_bali")
        assertTrue(mode is IkutReferensi.ModeRender.Template)
        assertEquals("tropis_bali", (mode as IkutReferensi.ModeRender.Template).templateId)
        val tanpaRef = IkutReferensi.tentukanMode(false, "minimalis")
        assertTrue(tanpaRef is IkutReferensi.ModeRender.Template)
    }

    // ---- Status dan hint ----

    @Test
    fun `status tampil hanya saat referensi tanpa template`() {
        assertEquals(
            "mengikuti foto referensi",
            IkutReferensi.statusTampilan(true, null)
        )
        assertNull(IkutReferensi.statusTampilan(true, "minimalis"))
        assertNull(IkutReferensi.statusTampilan(false, null))
        assertNull(IkutReferensi.statusTampilan(false, "minimalis"))
    }

    @Test
    fun `hint primer jujur di semua kombinasi`() {
        assertTrue(
            IkutReferensi.teksHintPrimer(false, false, null)
                .contains("Tambahkan foto lahan lewat tombol tambah")
        )
        assertTrue(
            IkutReferensi.teksHintPrimer(true, true, null).contains("Mengikuti foto referensi")
        )
        assertTrue(
            IkutReferensi.teksHintPrimer(true, false, "minimalis", "Minimalis")
                .contains("Gaya: Minimalis")
        )
        assertTrue(
            IkutReferensi.teksHintPrimer(true, false, null).contains("Pilih gaya")
        )
        listOf(
            IkutReferensi.teksHintPrimer(true, true, null),
            IkutReferensi.teksHintPrimer(true, false, "minimalis", "Minimalis"),
            IkutReferensi.teksHintPrimer(false, false, null),
        ).forEach { assertFalse("em-dash: $it", it.contains("—")) }
    }

    // ---- Gerbang katalog dan backend ikut-referensi ----

    @Test
    fun `chip awal ikut-referensi kosong tanpa palet`() {
        assertTrue(PreRenderQuantities.awal(repository, RenderStyleTemplates.ID_IKUT_REFERENSI, 8.5f).isEmpty())
        assertTrue(PreRenderQuantities.awal(repository, "minimalis", 8.5f).isNotEmpty())
    }

    @Test
    fun `gate ikut-referensi lolos bila jumlah dikenal`() {
        val lolos = RenderCatalogGate.validasi(
            RenderRequest(
                fotoLahan = Uri.parse("content://foto/lahan.jpg"),
                fotoInspirasi = Uri.parse("content://foto/referensi.jpg"),
                templateId = RenderStyleTemplates.ID_IKUT_REFERENSI,
                jumlahTanaman = mapOf("sns-gc-001" to 10)
            ),
            repository
        )
        assertNull("ikut-referensi dengan id dikenal harus lolos", lolos)
    }

    @Test
    fun `gate ikut-referensi menolak id asing tanpa palet`() {
        val gagal = RenderCatalogGate.validasi(
            RenderRequest(
                fotoLahan = Uri.parse("content://foto/lahan.jpg"),
                fotoInspirasi = Uri.parse("content://foto/referensi.jpg"),
                templateId = RenderStyleTemplates.ID_IKUT_REFERENSI,
                jumlahTanaman = mapOf("spesies_asing" to 3)
            ),
            repository
        )
        assertTrue("id asing harus ditolak", gagal != null)
    }

    @Test
    fun `mock ikut-referensi butuh foto referensi`() = runTest {
        val backend = MockAiRenderBackend(
            sisaKuotaAwal = 10,
            penundaLatensi = {},
            acak = kotlin.random.Random(1)
        )
        val tanpaRef = backend.render(
            RenderRequest(
                fotoLahan = Uri.parse("content://foto/lahan.jpg"),
                templateId = RenderStyleTemplates.ID_IKUT_REFERENSI,
            )
        )
        assertTrue(tanpaRef is RenderResult.Gagal)
        assertTrue((tanpaRef as RenderResult.Gagal).pesan.contains("referensi"))

        val denganRef = backend.render(
            RenderRequest(
                fotoLahan = Uri.parse("content://foto/lahan.jpg"),
                fotoInspirasi = Uri.parse("content://foto/referensi.jpg"),
                templateId = RenderStyleTemplates.ID_IKUT_REFERENSI,
            )
        )
        assertTrue(denganRef is RenderResult.Sukses)
        val sukses = denganRef as RenderResult.Sukses
        assertEquals(RenderStyleTemplates.ID_IKUT_REFERENSI, sukses.templateId)
        assertTrue(sukses.label.contains("Ikut Referensi"))
    }

    // ---- UI layar Render ----

    private fun tampilkan(referensiTerpasang: Boolean, templateId: String?) {
        compose.setContent {
            RenderDuluScreen(
                uiState = LandscapeUiState(customImageUri = "content://foto/lahan.jpg"),
                prompt = "",
                onPromptChange = {},
                referensiTerpasang = referensiTerpasang,
                referensiUri = if (referensiTerpasang) "content://foto/referensi.jpg" else null,
                onAmbilFoto = {},
                onUnggahFoto = {},
                onAmbilReferensi = {},
                onPilihTemplate = {},
                templateTerpilihId = templateId,
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun `status ikut tampil saat referensi tanpa template`() {
        tampilkan(referensiTerpasang = true, templateId = null)
        compose.onNodeWithTag("render_dulu_screen")
            .performScrollToNode(hasTestTag("ikut_referensi_status"))
        compose.waitForIdle()
        compose.onNodeWithTag("ikut_referensi_status").assertIsDisplayed()
        compose.onNodeWithText("mengikuti foto referensi", substring = true).assertIsDisplayed()
    }

    @Test
    fun `template eksplisit menyembunyikan status ikut`() {
        tampilkan(referensiTerpasang = true, templateId = "minimalis")
        compose.onNodeWithTag("render_dulu_screen")
            .performScrollToNode(hasTestTag("render_dulu_cta_hint"))
        compose.waitForIdle()
        compose.onNodeWithTag("ikut_referensi_status").assertDoesNotExist()
        compose.onNodeWithText("Gaya: Minimalis", substring = true).assertIsDisplayed()
    }

    @Test
    fun `tanpa referensi tanpa template tampil ajakan memilih`() {
        tampilkan(referensiTerpasang = false, templateId = null)
        compose.onNodeWithTag("render_dulu_screen")
            .performScrollToNode(hasTestTag("render_dulu_cta_hint"))
        compose.waitForIdle()
        compose.onNodeWithTag("ikut_referensi_status").assertDoesNotExist()
        compose.onNodeWithText("Pilih gaya atau pasang foto referensi", substring = true).assertIsDisplayed()
    }
}
