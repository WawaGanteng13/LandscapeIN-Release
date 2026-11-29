package com.snsnursery.landscapein

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.chat.ChatStudioScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gaya default otomatis di chat: tombol kirim hidup tanpa pilih gaya,
 * request memakai id default, label terlihat "(otomatis)", default tidak
 * bocor ke state pilihan. Murni lokal: backend palsu penangkap request.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GayaDefaultUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val repository = SnsNurseryRepository()

    private class BackendTangkap(
        var hasil: RenderResult = RenderResult.Gagal("belum diisi")
    ) : AiRenderBackend {
        val terkirim = mutableListOf<RenderRequest>()
        override suspend fun render(request: RenderRequest): RenderResult {
            terkirim.add(request)
            return hasil
        }
    }

    private val pilihanTerekam = mutableListOf<String?>()

    private fun tampilkanChat(
        backend: AiRenderBackend,
        templateAwal: String? = null,
        fotoUri: String? = "content://uji/foto-lahan",
        teks: String = "taman teduh rimbun"
    ) {
        pilihanTerekam.clear()
        compose.setContent {
            var keinginan by androidx.compose.runtime.remember {
                mutableStateOf(teks)
            }
            var template by androidx.compose.runtime.remember {
                mutableStateOf(templateAwal)
            }
            ChatStudioScreen(
                uiState = LandscapeUiState(
                    customImageUri = fotoUri
                ),
                keinginan = keinginan,
                onKeinginanChange = { keinginan = it },
                templateTerpilihId = template,
                onPilihTemplate = {
                    pilihanTerekam.add(it)
                    template = it
                },
                referensiTerpasang = false,
                referensiUri = null,
                onAmbilFoto = {},
                onUnggahFoto = {},
                onAmbilReferensi = {},
                polygonAreaTanam = emptyList(),
                onPolygonChange = {},
                onResetPolygon = {},
                repository = repository,
                onBukaKanvas = { _, _ -> },
                backendTerkait = backend
            )
        }
        compose.waitForIdle()
    }

    private fun kirim() {
        compose.onNodeWithTag("chat_kirim_taman").performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test
    fun `tombol kirim aktif tanpa pilih gaya`() {
        tampilkanChat(BackendTangkap())

        compose.onNodeWithTag("chat_kirim_taman").assertIsEnabled()
    }

    @Test
    fun `kirim memakai templateId default`() {
        val backend = BackendTangkap()
        tampilkanChat(backend)

        kirim()

        assertEquals(1, backend.terkirim.size)
        assertEquals(
            RenderStyleTemplates.ALL.first().id,
            backend.terkirim.first().templateId
        )
    }

    @Test
    fun `label gaya menampilkan otomatis dan centang di item default`() {
        tampilkanChat(BackendTangkap())
        val namaDefault = RenderStyleTemplates.ALL.first().namaIndonesia

        compose.onNodeWithTag("chat_gaya_btn")
            .assertTextContains("$namaDefault (otomatis)", substring = true)
        compose.onNodeWithTag("chat_hint")
            .assertTextContains("(otomatis)", substring = true)
        compose.onNodeWithTag("chat_gaya_btn").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Terpilih").assertIsDisplayed()
    }

    @Test
    fun `pilih gaya lain mengganti id terkirim`() {
        val backend = BackendTangkap()
        tampilkanChat(backend)

        compose.onNodeWithTag("chat_gaya_btn").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("chat_template_zen_jepang").performClick()
        compose.waitForIdle()
        kirim()

        assertEquals(listOf("zen_jepang"), pilihanTerekam)
        assertEquals(1, backend.terkirim.size)
        assertEquals("zen_jepang", backend.terkirim.first().templateId)
    }

    @Test
    fun `default tidak memanggil onPilihTemplate`() {
        val backend = BackendTangkap()
        tampilkanChat(backend)

        kirim()

        assertEquals(1, backend.terkirim.size)
        assertTrue(pilihanTerekam.isEmpty())
    }

    @Test
    fun `keinginan pendek tombol tetap mati`() {
        tampilkanChat(BackendTangkap(), teks = "ab")

        compose.onNodeWithTag("chat_kirim_taman").assertIsNotEnabled()
    }
}
