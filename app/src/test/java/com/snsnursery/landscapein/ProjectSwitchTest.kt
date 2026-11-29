package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Folder proyek — operasi ganti/baru/hapus di ViewModel in-memory
 * (tanpa Room: projectRepository null). Kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProjectSwitchTest {

    private fun vmBaru() = LandscapeViewModel(
        savedStateHandle = SavedStateHandle()
    )

    @Test
    fun toggle_drawer_mengubah_flag() {
        val vm = vmBaru()
        assertFalse(vm.uiState.value.tampilkanDrawerProyek)
        vm.setTampilkanDrawerProyek(true)
        assertTrue(vm.uiState.value.tampilkanDrawerProyek)
        vm.setTampilkanDrawerProyek(false)
        assertFalse(vm.uiState.value.tampilkanDrawerProyek)
    }

    @Test
    fun pilih_proyek_inmemory_mengganti_id_dan_menutup_drawer() {
        val vm = vmBaru()
        vm.setTampilkanDrawerProyek(true)
        vm.pilihProyekAktif("prj-baru")
        assertEquals("prj-baru", vm.uiState.value.proyekAktifId)
        assertFalse(vm.uiState.value.tampilkanDrawerProyek)
    }

    @Test
    fun tanpa_repo_buat_dan_hapus_diam() {
        val vm = vmBaru()
        vm.buatProyekBaru("Bpk Tes")
        vm.hapusProyek("prj-x")
        assertEquals("", vm.uiState.value.proyekAktifId)
    }

    @Test
    fun ganti_proyek_mengosongkan_bubble_dan_approval_inline() {
        val vm = vmBaru()
        vm.tandaiRenderInlineSukses("tropis_bali")
        vm.setujuiRenderInline()
        vm.catatHasilRender(
            Uri.parse("content://uji/lahan"),
            "tropis_bali",
            Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        )

        vm.pilihProyekAktif("prj-baru")

        val s = vm.uiState.value
        assertEquals("prj-baru", s.proyekAktifId)
        assertEquals("idle", s.statusRenderInline)
        assertFalse(s.renderInlineDisetujui)
        assertEquals(0, s.nomorDesainInline)
        assertNull(s.templateHasilInline)
        assertNull(s.galatRenderInline)
        assertTrue("turns proyek lama tidak terbawa", s.riwayatRender.isEmpty())
        assertFalse("approval lama tidak terbawa", s.renderDisetujui)
    }

    @Test
    fun ganti_proyek_mengosongkan_draf_komposer() {
        val vm = vmBaru()
        vm.setKeinginanChat("taman tropis teduh")
        vm.setTemplateTerpilihId("tropis_bali")
        vm.setReferensiUri("content://galeri/ref")

        vm.pilihProyekAktif("prj-baru")

        val s = vm.uiState.value
        assertEquals("", s.keinginanChat)
        assertNull(s.templateTerpilihId)
        assertNull(s.referensiUri)
    }

    @Test
    fun ganti_proyek_membubarkan_seleksi_grup() {
        val vm = vmBaru()
        vm.setujuiRenderUntukUji()
        val katalog = vm.repository.getAllInternalPlants()
        vm.addPlantToCanvas(katalog[0])
        vm.setModeGrup(true)

        vm.pilihProyekAktif("prj-baru")

        val s = vm.uiState.value
        assertTrue("seleksi proyek lama bubar", s.selectedIds.isEmpty())
        assertNull(s.selectedElementId)
        assertFalse(s.modeGrup)
    }

    @Test
    fun ganti_proyek_membersihkan_tampilan_kuotasi() {
        val vm = vmBaru()
        vm.setujuiRenderUntukUji()
        val katalog = vm.repository.getAllInternalPlants()
        vm.addPlantToCanvas(katalog[0])
        vm.ensureProposalNumber()
        Thread.sleep(2_000)
        assertTrue(vm.uiState.value.proposalNumber.isNotBlank())
        vm.lampirkanRenderKeProposal("content://galeri/render-minimalis.png")

        vm.pilihProyekAktif("prj-baru")

        val s = vm.uiState.value
        assertEquals("", s.proposalNumber)
        assertNull(s.renderLampiranUri)
        vm.refreshQuotation()
        assertTrue(vm.uiState.value.quotationSummary != null)
    }

    @Test
    fun ganti_proyek_menutup_overlay_tahap_dan_ganti() {
        val vm = vmBaru()
        vm.setujuiRenderUntukUji()
        vm.setDaftarZonaTanam(
            listOf(
                com.snsnursery.landscapein.ui.ai.ZonaTanam(
                    id = "depan",
                    label = "Depan",
                    guna = com.snsnursery.landscapein.ui.ai.GunaZona.TANAM,
                    polygon = listOf(
                        com.snsnursery.landscapein.ui.ai.TitikAreaTanam(0f, 0.5f),
                        com.snsnursery.landscapein.ui.ai.TitikAreaTanam(1f, 0.5f),
                        com.snsnursery.landscapein.ui.ai.TitikAreaTanam(1f, 1f),
                        com.snsnursery.landscapein.ui.ai.TitikAreaTanam(0f, 1f),
                    )
                )
            )
        )
        vm.mulaiTahapZona()
        val katalog = vm.repository.getAllInternalPlants()
        vm.addPlantToCanvas(katalog[0])
        val id = vm.uiState.value.placedElements.single().id
        vm.mintaGantiAi(id, katalog[1])
        assertTrue(vm.uiState.value.tahapZona != null)
        assertTrue(vm.uiState.value.gantiAi != null)

        vm.pilihProyekAktif("prj-baru")

        val s = vm.uiState.value
        assertNull(s.tahapZona)
        assertNull(s.gantiAi)
    }

    @Test
    fun ganti_proyek_membersihkan_identifikasi_dan_kebutuhan() {
        val vm = vmBaru()
        val repo = com.snsnursery.landscapein.data.repository.SnsNurseryRepository()
        val cocok = com.snsnursery.landscapein.ai.IdentifikasiCocok.HasilCocok(
            plant = repo.getPlantById("sns-sh-001")!!,
            confidence = 0.9
        )
        vm.terimaIdentifikasi(listOf(cocok))
        vm.konfirmasiIdentifikasi()

        vm.pilihProyekAktif("prj-baru")

        val s = vm.uiState.value
        assertTrue("daftar identifikasi proyek lama kosong", s.identifikasi.isEmpty())
        assertTrue("coretan proyek lama kosong", s.identifikasiDikecualikan.isEmpty())
        assertNull("kunci kebutuhan proyek lama kosong", s.identifikasiTerkunci)
        assertFalse("dialog setuju proyek lama tertutup", s.tampilkanDialogSetuju2)
    }
}
