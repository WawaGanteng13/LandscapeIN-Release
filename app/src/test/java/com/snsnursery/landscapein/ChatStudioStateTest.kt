package com.snsnursery.landscapein

import android.net.Uri
import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import com.snsnursery.landscapein.ui.chat.ChatStudioState
import com.snsnursery.landscapein.ui.chat.ChatWaPesan
import com.snsnursery.landscapein.ui.chat.FaseChat
import com.snsnursery.landscapein.ui.chat.KebutuhanChat
import com.snsnursery.landscapein.ui.consult.WhatsappHelper
import com.snsnursery.landscapein.ui.theme.StudioTeks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Uji JVM alur chat LandscapeIN (ganti alur render-dulu).
 * Murni lokal: tanpa jaringan dan tanpa kunci.
 * Bahasa Indonesia, tanpa em-dash.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatStudioStateTest {

    private val repository = SnsNurseryRepository()

    // ---- 1. State chat kirim lalu muat lalu hasil ----

    @Test
    fun `kirim butuh foto dan keinginan minimal tiga huruf`() {
        val tanpaFoto = ChatStudioState(keinginan = "taman teduh", fotoAda = false)
        assertFalse(tanpaFoto.bisaKirim())

        val keinginanPendek = ChatStudioState(keinginan = "ab", fotoAda = true)
        assertFalse(keinginanPendek.bisaKirim())

        val siap = ChatStudioState(keinginan = "taman teduh rimbun", fotoAda = true)
        assertTrue(siap.bisaKirim())
    }

    @Test
    fun `kirim lalu muat lalu hasil lalu disetujui`() {
        val awal = ChatStudioState(keinginan = "taman teduh rimbun", fotoAda = true)
        val muat = awal.mulaiKirim()
        assertEquals(FaseChat.MEMUAT, muat.fase)

        val kebutuhan = listOf(KebutuhanChat("sns-gc-001", "Arachis pintoi", 85))
        val hasil = muat.selesaiHasil(kebutuhan)
        assertEquals(FaseChat.HASIL, hasil.fase)
        assertEquals(1, hasil.kebutuhan.size)
        assertEquals(85, hasil.kebutuhan.first().jumlah)

        val setuju = hasil.setuju()
        assertEquals(FaseChat.DISETUJUI, setuju.fase)
        assertTrue(setuju.disetujui)
    }

    @Test
    fun `muat lalu gagal lalu coba lagi`() {
        val awal = ChatStudioState(keinginan = "taman teduh", fotoAda = true)
        val gagal = awal.mulaiKirim().selesaiGagal("Render gagal, coba lagi.")
        assertEquals(FaseChat.GAGAL, gagal.fase)
        assertTrue(gagal.pesanGalat.orEmpty().contains("Render gagal"))
        assertFalse(gagal.pesanGalat.orEmpty().contains("—"))
    }

    @Test
    fun `muat lalu kuota habis`() {
        val awal = ChatStudioState(keinginan = "taman teduh", fotoAda = true)
        val kuota = awal.mulaiKirim().selesaiKuota()
        assertEquals(FaseChat.KUOTA_HABIS, kuota.fase)
        assertTrue(kuota.pesanGalat.orEmpty().contains("Kuota"))
        assertFalse(kuota.pesanGalat.orEmpty().contains("—"))
    }

    // ---- 2. Hitung kebutuhan dari palet x luas efektif ----

    @Test
    fun `hitung kebutuhan palet minimalis kali luas manual`() {
        val chips = PreRenderQuantities.awal(repository, "minimalis", 8.5f)
        assertTrue(chips.isNotEmpty())
        val arachis = repository.getPlantById("sns-gc-001")!!
        val harap = repository.calculateQuantityForArea(arachis, 8.5f)
        assertEquals(harap, chips.first { it.plantId == "sns-gc-001" }.jumlah)
    }

    @Test
    fun `luas efektif setengah membuat jumlah ikut setengah`() {
        val penuh = PreRenderQuantities.awal(repository, "minimalis", 8.5f)
        val setengah = PreRenderQuantities.awal(repository, "minimalis", 4.25f)
        val jumlahPenuh = penuh.first { it.plantId == "sns-gc-001" }.jumlah
        val jumlahSetengah = setengah.first { it.plantId == "sns-gc-001" }.jumlah
        assertTrue(jumlahSetengah < jumlahPenuh)
        assertEquals(85, jumlahSetengah)
    }

    @Test
    fun `peta jumlah dipakai pesan dan kanvas`() {
        val chips = PreRenderQuantities.awal(repository, "minimalis", 8.5f)
        val peta = PreRenderQuantities.keMap(chips)
        assertEquals(chips.size, peta.size)
        assertTrue(peta.containsKey("sns-gc-001"))
        val catatan = PreRenderQuantities.keCatatan("halaman teduh", chips)
        assertTrue(catatan.contains("halaman teduh"))
        assertFalse(catatan.contains("—"))
    }

    // ---- 3. Nomor WA baru dan pesan RAB ----

    @Test
    fun `default cs memakai nomor baru`() {
        assertEquals("6281977358208", UserPrefsRepository.DEFAULT_CS_WHATSAPP)
        assertEquals("6281977358208", ChatWaPesan.NOMOR_BARU)
        assertEquals(
            UserPrefsRepository.DEFAULT_CS_WHATSAPP,
            ChatWaPesan.NOMOR_BARU
        )
    }

    @Test
    fun `pesan rab memuat gaya luas kebutuhan total dan proposal`() {
        val pesan = ChatWaPesan.pesanRingkasanRab(
            namaGaya = "Minimalis",
            luasSqm = 8.5f,
            barisKebutuhan = listOf(
                ChatWaPesan.barisKebutuhan("Arachis pintoi", 85),
                ChatWaPesan.barisKebutuhan("Pule pandak", 4)
            ),
            grandTotal = 12_500_000L,
            nomorProposal = "SNS-2026-0007"
        )
        assertTrue(pesan.contains("Minimalis"))
        assertTrue(pesan.contains("8.5 m2"))
        assertTrue(pesan.contains("Arachis pintoi x85"))
        assertTrue(pesan.contains("SNS-2026-0007"))
        assertTrue(pesan.contains("12.500.000") || pesan.contains("12500000") || pesan.contains("12,500,000"))
        assertFalse(pesan.contains("—"))
        assertTrue(StudioTeks.bersih("Kirim ke WhatsApp"))
        assertTrue(StudioTeks.bersih("Buat Taman"))
        assertTrue(StudioTeks.bersih("Lihat 2.5D"))
    }

    @Test
    fun `url wa me memakai nomor baru dan pesan ter encode`() {
        val pesan = ChatWaPesan.pesanRingkasanRab(
            namaGaya = "Minimalis",
            luasSqm = 4.25f,
            barisKebutuhan = listOf(ChatWaPesan.barisKebutuhan("Arachis pintoi", 85)),
            grandTotal = 6_000_000L,
            nomorProposal = null
        )
        val url = ChatWaPesan.urlWaMe(ChatWaPesan.NOMOR_BARU, pesan)
        assertTrue(url.startsWith("https://wa.me/6281977358208?text="))
        assertFalse(url.contains("6281298765432"))

        val uri = WhatsappHelper.buildWaMeConsultUrl("6281977358208", pesan)
        assertEquals("https", uri.scheme)
        assertEquals("wa.me", uri.host)
        assertEquals("/6281977358208", uri.path)
        assertTrue(uri.toString().startsWith("https://wa.me/6281977358208?text="))
        assertFalse(uri.toString().contains("6281298765432"))
    }

    @Test
    fun `helper normalisasi tetap untuk nomor baru`() {
        assertEquals("6281977358208", WhatsappHelper.normalizeWhatsappNumber("0819-7735-8208"))
        assertEquals("6281977358208", WhatsappHelper.normalizeWhatsappNumber("+62 819-7735-8208"))
        val uri = Uri.parse(ChatWaPesan.urlWaMe("0819-7735-8208", "Halo"))
        assertTrue(uri.toString().contains("wa.me"))
    }
}
