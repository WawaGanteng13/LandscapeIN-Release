package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.ButirEstimasi
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.GantiRequest
import com.snsnursery.landscapein.ai.render.MockAiRenderBackend
import com.snsnursery.landscapein.ai.render.PelukisBertahap
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaTanam
import com.snsnursery.landscapein.ui.StatusTahapZona
import com.snsnursery.landscapein.ui.chat.DialogTahapZona
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * F3-UI orkestrasi painter: rencana tahap + chaining base +
 * progres + batal + fallback 1-tahap + wiring hasil ke jalur
 * render biasa. RED dulu, kuota 0 (mock transport).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class F3UiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun bitmapPenuh(warna: Int, w: Int = 40, h: Int = 40): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (x in 0 until w) for (y in 0 until h) b.setPixel(x, y, warna)
        return b
    }

    private fun zona(id: String, y0: Float, y1: Float): ZonaTanam =
        ZonaTanam(
            id = id, label = "Zona $id",
            polygon = listOf(
                TitikAreaTanam(0.25f, y0),
                TitikAreaTanam(0.5f, y0),
                TitikAreaTanam(0.5f, y1),
                TitikAreaTanam(0.25f, y1)
            )
        )

    private fun tahapSiap(nama: String): PelukisBertahap.TahapSiap =
        PelukisBertahap.TahapSiap(
            namaA = "zona $nama",
            namaB = nama,
            mask = bitmapPenuh(Color.WHITE),
            referensi = bitmapPenuh(Color.GREEN),
            tetangga = emptyList()
        )

    private fun mockCepat(kuota: Int = 10): MockAiRenderBackend =
        MockAiRenderBackend(
            sisaKuotaAwal = kuota,
            rentangLatensiMs = 0L..0L,
            penundaLatensi = {}
        )

    // ---- rencana ----

    @Test
    fun `rencanakan urut belakang dulu mask tak kosong`() {
        val rencana = PelukisBertahap.rencanakan(
            40, 40,
            listOf(zona("depan", 0.6f, 0.9f), zona("belakang", 0.1f, 0.4f))
        )
        assertEquals(listOf("belakang", "depan"), rencana.map { it.zonaId })
        for (tahap in rencana) {
            assertEquals(40, tahap.mask.width)
            assertTrue(PelukisBertahap.putihPertama(tahap.mask) != null)
        }
    }

    // ---- chaining ----

    @Test
    fun `jalankan rantai base progres urut`() = runTest {
        val progres = mutableListOf<Pair<Int, Int>>()
        val hasil = PelukisBertahap.jalankan(
            mockCepat(), bitmapPenuh(Color.BLACK),
            listOf(tahapSiap("A"), tahapSiap("B")),
            onProgres = { s, t -> progres += s to t }
        )
        assertTrue(hasil != null)
        assertEquals(listOf(1 to 2, 2 to 2), progres)
    }

    @Test
    fun `gagal tengah jalan berhenti jujur null`() = runTest {
        val backend = object : AiRenderBackend {
            var panggil = 0
            override suspend fun render(request: RenderRequest): RenderResult =
                RenderResult.Gagal("tak dipakai")
            override suspend fun renderGanti(request: GantiRequest): RenderResult {
                panggil++
                return if (panggil == 1) {
                    RenderResult.Sukses(bitmapPenuh(Color.RED), "ganti-ai", "ok")
                } else {
                    RenderResult.Gagal("kuota habis")
                }
            }
        }
        val progres = mutableListOf<Pair<Int, Int>>()
        val hasil = PelukisBertahap.jalankan(
            backend, bitmapPenuh(Color.BLACK),
            listOf(tahapSiap("A"), tahapSiap("B")),
            onProgres = { s, t -> progres += s to t }
        )
        assertNull(hasil)
        assertEquals(listOf(1 to 2), progres)
    }

    @Test
    fun `batal tengah jalan hentikan progres`() = runTest {
        val mulaiKedua = CompletableDeferred<Unit>()
        val gerbang = CompletableDeferred<Unit>()
        val backend = object : AiRenderBackend {
            var panggil = 0
            override suspend fun render(request: RenderRequest): RenderResult =
                RenderResult.Gagal("tak dipakai")
            override suspend fun renderGanti(request: GantiRequest): RenderResult {
                panggil++
                if (panggil == 1) {
                    return RenderResult.Sukses(bitmapPenuh(Color.RED), "ganti-ai", "ok")
                }
                mulaiKedua.complete(Unit)
                gerbang.await()
                return RenderResult.Gagal("tak tercapai")
            }
        }
        val progres = mutableListOf<Pair<Int, Int>>()
        val job = launch {
            PelukisBertahap.jalankan(
                backend, bitmapPenuh(Color.BLACK),
                listOf(tahapSiap("A"), tahapSiap("B")),
                onProgres = { s, t -> progres += s to t }
            )
        }
        mulaiKedua.await()
        job.cancelAndJoin()
        // Batal merambat sebagai CancellationException (kontrak korutin);
        // bukti berhenti: job cancelled + progres mentok 1/2.
        assertTrue(job.isCancelled)
        assertEquals(listOf(1 to 2), progres)
    }

    @Test
    fun `mask kosong fallback satu tahap seluruh gambar`() = runTest {
        var panggil = 0
        val backend = object : AiRenderBackend {
            override suspend fun render(request: RenderRequest): RenderResult =
                RenderResult.Gagal("tak dipakai")
            override suspend fun renderGanti(request: GantiRequest): RenderResult {
                panggil++
                return RenderResult.Sukses(request.gambarDasar, "ganti-ai", "ok")
            }
        }
        val dasar = bitmapPenuh(Color.BLACK)
        val hasil = PelukisBertahap.jalankan(
            backend, dasar, emptyList(),
            namaBFallback = "Taman",
            referensiFallback = bitmapPenuh(Color.GREEN),
            onProgres = { _, _ -> }
        )
        assertEquals(1, panggil)
        assertTrue(hasil != null)
    }

    @Test
    fun `susun lewati zona tanpa nama atau referensi`() {
        val rencana = PelukisBertahap.rencanakan(
            40, 40, listOf(zona("a", 0.1f, 0.4f), zona("b", 0.5f, 0.8f))
        )
        val (siap, lewati) = PelukisBertahap.susunTahap(
            rencana,
            namaBUntuk = { if (it == "a") "Pucuk Merah" else null },
            referensiUntuk = { bitmapPenuh(Color.GREEN) }
        )
        assertEquals(1, siap.size)
        assertEquals("Pucuk Merah", siap.single().namaB)
        assertEquals(listOf("b"), lewati)
    }

    // ---- ViewModel ----

    @Test
    fun `mulai susun daftar urut painter`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.setDaftarZonaTanam(
            listOf(zona("depan", 0.6f, 0.9f), zona("belakang", 0.1f, 0.4f))
        )
        vm.mulaiTahapZona()
        val ui = vm.uiState.value.tahapZona
        assertTrue(ui != null)
        assertEquals(listOf("belakang", "depan"), ui!!.daftar.map { it.zonaId })
        assertEquals(0, ui.selesai)
    }

    @Test
    fun `progres dan batal perbarui status`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.setDaftarZonaTanam(listOf(zona("a", 0.1f, 0.4f), zona("b", 0.5f, 0.8f)))
        vm.mulaiTahapZona()
        vm.progresTahapZona(1, 2)
        assertEquals(1, vm.uiState.value.tahapZona!!.selesai)
        vm.batalTahapZona()
        assertNull(vm.uiState.value.tahapZona)
    }

    @Test
    fun `terapkan hasil catat riwayat jalur biasa`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.setDaftarZonaTanam(listOf(zona("a", 0.1f, 0.4f)))
        vm.mulaiTahapZona()
        vm.terapkanHasilTahapZona(bitmapPenuh(Color.RED))
        assertEquals(1, vm.uiState.value.riwayatRender.size)
        assertEquals("tahap-zona", vm.uiState.value.riwayatRender.single().templateId)
        assertNull(vm.uiState.value.tahapZona)
    }

    // ---- dialog compose ----

    @Test
    fun `dialog tahap tampil daftar tombol progres batal`() {
        var sampai = -1
        var semua = 0
        var batal = 0
        var berjalan by androidx.compose.runtime.mutableStateOf(false)
        compose.setContent {
            DialogTahapZona(
                daftar = listOf(
                    StatusTahapZona("a", "Zona A", StatusTahapZona.Status.MENUNGGU),
                    StatusTahapZona("b", "Zona B", StatusTahapZona.Status.SELESAI)
                ),
                berjalan = berjalan,
                selesai = 1,
                total = 2,
                onRenderSampai = { sampai = it },
                onRenderSemua = { semua++ },
                onBatal = { batal++ },
                onTutup = {}
            )
        }
        compose.onNodeWithText("Zona A").assertIsDisplayed()
        compose.onNodeWithText("1 / 2", substring = true).assertIsDisplayed()
        // Diam: tombol render aktif, batal mati.
        compose.onNodeWithTag("tahap_render_0").performClick()
        compose.onNodeWithText("Render semua").performClick()
        assertEquals(0, sampai)
        assertEquals(1, semua)
        // Berjalan: sebaliknya.
        berjalan = true
        compose.waitForIdle()
        compose.onNodeWithText("Batal").performClick()
        assertEquals(1, batal)
    }
}
