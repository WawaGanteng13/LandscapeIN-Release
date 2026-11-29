package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.onNodeWithText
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Ketuk Buat Taman HARUS memunculkan gelembung status (bukan jalan buntu).
 * Murni lokal: backend palsu, tanpa jaringan, tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatKirimTapTest {

    @get:Rule
    val compose = createComposeRule()

    private val repository = SnsNurseryRepository()

    private class BackendUji(
        var hasil: RenderResult = RenderResult.Gagal("belum diisi")
    ) : AiRenderBackend {
        var dipanggil = 0
        override suspend fun render(request: RenderRequest): RenderResult {
            dipanggil++
            return hasil
        }
    }

    private fun tampilkanChat(
        backend: AiRenderBackend,
        templateId: String = RenderStyleTemplates.ALL.first().id,
        fotoUri: String? = "content://uji/foto-lahan",
        teks: String = "taman teduh rimbun"
    ) {
        compose.setContent {
            var keinginan by androidx.compose.runtime.remember {
                mutableStateOf(teks)
            }
            ChatStudioScreen(
                uiState = LandscapeUiState(
                    customImageUri = fotoUri
                ),
                keinginan = keinginan,
                onKeinginanChange = { keinginan = it },
                templateTerpilihId = templateId,
                onPilihTemplate = {},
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

    @Test
    fun `varian foto tanpa teks tetap memunculkan gelembung user`() {
        val backend = BackendUji(RenderResult.Gagal("UJI-CHAT-404"))
        tampilkanChat(backend, teks = "")

        compose.onNodeWithTag("chat_studio_daftar").assertExists()
        val anak = compose
            .onNodeWithTag("chat_studio_daftar")
            .fetchSemanticsNode()
            .children
            .map { it.config.getOrElse(SemanticsProperties.TestTag) { "?" } }
        println("PROBE-ANAK: $anak")
        compose
            .onNodeWithTag("chat_bubble_user")
            .assertExists()
    }

    @Test
    fun `ketuk Buat Taman menampilkan gelembung galat backend`() {
        val backend = BackendUji(RenderResult.Gagal("UJI-CHAT-404"))
        tampilkanChat(backend)

        compose.onNodeWithTag("chat_kirim_taman").performScrollTo().assertIsDisplayed()
        compose
            .onNodeWithTag("chat_bubble_user", useUnmergedTree = true)
            .assertExists()
        compose
            .onNodeWithTag("chat_keinginan_input")
            .assertTextContains("taman teduh", substring = true)
        compose.onNodeWithTag("chat_kirim_taman").assertIsEnabled()
        compose.onNodeWithTag("chat_kirim_taman").performScrollTo().performClick()
        compose.waitForIdle()

        assertEquals(1, backend.dipanggil)
        compose.onRoot(useUnmergedTree = true).printToLog("CHAT-TREE")
        compose
            .onNodeWithTag("chat_bubble_sapa", useUnmergedTree = true)
            .assertExists()
        compose
            .onNodeWithTag("chat_bubble_user", useUnmergedTree = true)
            .assertExists()
        compose
            .onNodeWithTag("chat_bubble_hasil", useUnmergedTree = true)
            .assertExists()
        compose
            .onNodeWithTag("chat_bubble_hasil", useUnmergedTree = true)
            .assertExists()
        compose
            .onNodeWithText("UJI-CHAT-404", substring = true, useUnmergedTree = true)
            .assertExists()
    }

    @Test
    fun `ketuk Buat Taman sukses menampilkan tombol Setuju`() {
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val backend = BackendUji(
            RenderResult.Sukses(
                bitmap = bitmap,
                templateId = RenderStyleTemplates.ALL.first().id,
                label = "UJI-CHAT-OK"
            )
        )
        tampilkanChat(backend)

        compose.onNodeWithTag("chat_kirim_taman").performScrollTo().performClick()
        compose.waitForIdle()

        assertEquals(1, backend.dipanggil)
        compose
            .onNodeWithTag("chat_bubble_hasil", useUnmergedTree = true)
            .assertExists()
        compose
            .onNodeWithTag("chat_setuju_btn", useUnmergedTree = true)
            .assertExists()
        compose
            .onNodeWithText("Setuju", substring = true, useUnmergedTree = true)
            .assertExists()
    }

    @Test
    fun `ketuk Buat Taman sukses menulis balik status inline ke pemanggil`() {
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val templateId = RenderStyleTemplates.ALL.first().id
        val backend = BackendUji(
            RenderResult.Sukses(bitmap = bitmap, templateId = templateId, label = "UJI-CHAT-OK")
        )
        var suksesId: String? = null
        compose.setContent {
            var keinginan by androidx.compose.runtime.remember {
                mutableStateOf("taman teduh rimbun")
            }
            ChatStudioScreen(
                uiState = LandscapeUiState(customImageUri = "content://uji/foto-lahan"),
                keinginan = keinginan,
                onKeinginanChange = { keinginan = it },
                templateTerpilihId = templateId,
                onPilihTemplate = {},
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
                backendTerkait = backend,
                onSuksesInline = { suksesId = it }
            )
        }
        compose.waitForIdle()

        compose.onNodeWithTag("chat_kirim_taman").performScrollTo().performClick()
        compose.waitForIdle()

        assertEquals(templateId, suksesId)
    }

    @Test
    fun `ketuk Buat Taman saat kuota habis tanpa tombol Coba lagi`() {
        val backend = BackendUji(RenderResult.KuotaHabis("UJI-KUOTA-HABIS"))
        var kuotaPesan: String? = null
        compose.setContent {
            var keinginan by androidx.compose.runtime.remember {
                mutableStateOf("taman teduh rimbun")
            }
            val templateId = RenderStyleTemplates.ALL.first().id
            ChatStudioScreen(
                uiState = LandscapeUiState(customImageUri = "content://uji/foto-lahan"),
                keinginan = keinginan,
                onKeinginanChange = { keinginan = it },
                templateTerpilihId = templateId,
                onPilihTemplate = {},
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
                backendTerkait = backend,
                onKuotaInline = { kuotaPesan = it }
            )
        }
        compose.waitForIdle()

        compose.onNodeWithTag("chat_kirim_taman").performScrollTo().performClick()
        compose.waitForIdle()

        assertEquals("UJI-KUOTA-HABIS", kuotaPesan)
        compose
            .onNodeWithText("UJI-KUOTA-HABIS", substring = true, useUnmergedTree = true)
            .assertExists()
        compose
            .onNodeWithText("Kuota habis", substring = true, useUnmergedTree = true)
            .assertExists()
        compose
            .onAllNodesWithText("Coba lagi", substring = true, useUnmergedTree = true)
            .assertCountEquals(0)
    }
}
