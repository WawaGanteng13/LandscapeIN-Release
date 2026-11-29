package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.denah.ArPoseMeter
import com.snsnursery.landscapein.ui.denah.DenahArBridge
import com.snsnursery.landscapein.ui.denah.DenahArMode
import com.snsnursery.landscapein.ui.denah.DenahBed
import com.snsnursery.landscapein.ui.denah.DenahDinding
import com.snsnursery.landscapein.ui.denah.DenahPoint
import com.snsnursery.landscapein.ui.denah.DenahSite
import com.snsnursery.landscapein.ui.denah.MapperKoordinat
import com.snsnursery.landscapein.ui.denah.siteDenahBawaan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R6 — Mapper koordinat murni + jembatan AR + store denah: round-trip,
 * tap-to-measure menjadi polygon + luas ke kalkulasi R1, offline penuh
 * (tanpa ARCore/Compose; berjalan di JVM biasa).
 */
class DenahMapperTest {

    private val site = DenahSite(
        lebarMeter = 6f,
        tinggiMeter = 4f,
        beds = emptyList(),
        dinding = listOf(
            DenahDinding(dari = DenahPoint(0f, 0f), ke = DenahPoint(6f, 0f)),
            DenahDinding(dari = DenahPoint(6f, 0f), ke = DenahPoint(6f, 4f)),
            DenahDinding(dari = DenahPoint(6f, 4f), ke = DenahPoint(0f, 4f)),
            DenahDinding(dari = DenahPoint(0f, 4f), ke = DenahPoint(0f, 0f)),
        ),
    )

    // ---- round-trip denah ke kanvas ke denah ----

    @Test
    fun `denah ke kanvas lalu kembali sama`() {
        val titik = DenahPoint(2.5f, 1.5f)
        val (px, py) = MapperKoordinat.denahKeKanvas(titik, 6f, 4f, 600f, 400f)
        assertEquals(250f, px, 0.001f)
        assertEquals(150f, py, 0.001f)
        val kembali = MapperKoordinat.kanvasKeDenah(px, py, 6f, 4f, 600f, 400f)
        assertEquals(titik.xMeter, kembali.xMeter, 0.001f)
        assertEquals(titik.yMeter, kembali.yMeter, 0.001f)
    }

    @Test
    fun `kanvas di luar lahan dijepit ke dalam site`() {
        val kembali = MapperKoordinat.kanvasKeDenah(-50f, 999f, 6f, 4f, 600f, 400f)
        assertEquals(0f, kembali.xMeter, 0.001f)
        assertEquals(4f, kembali.yMeter, 0.001f)
    }

    @Test
    fun `site nol tidak crash`() {
        val (px, py) = MapperKoordinat.denahKeKanvas(DenahPoint(1f, 1f), 0f, 0f, 600f, 400f)
        assertEquals(0f, px, 0.001f)
        assertEquals(0f, py, 0.001f)
    }

    // ---- round-trip denah ke AR ke denah ----

    @Test
    fun `denah ke AR lalu kembali sama`() {
        val titik = DenahPoint(1f, 3f)
        val pose = MapperKoordinat.denahKeAr(titik, site)
        assertEquals(-2f, pose.xMeter, 0.001f)
        assertEquals(1f, pose.zMeter, 0.001f)
        val kembali = MapperKoordinat.arKeDenah(pose, site)
        assertEquals(titik.xMeter, kembali.xMeter, 0.001f)
        assertEquals(titik.yMeter, kembali.yMeter, 0.001f)
    }

    @Test
    fun `pose AR di luar lahan dijepit`() {
        val kembali = MapperKoordinat.arKeDenah(ArPoseMeter(99f, -99f), site)
        assertEquals(6f, kembali.xMeter, 0.001f)
        assertEquals(0f, kembali.yMeter, 0.001f)
    }

    @Test
    fun `tengah lahan menjadi origin AR`() {
        val pose = MapperKoordinat.denahKeAr(DenahPoint(3f, 2f), site)
        assertEquals(0f, pose.xMeter, 0.001f)
        assertEquals(0f, pose.zMeter, 0.001f)
    }

    // ---- kompatibel rasio kanvas 2.5D ----

    @Test
    fun `denah ke rasio lalu kembali sama`() {
        val titik = DenahPoint(4.5f, 1f)
        val (rx, ry) = MapperKoordinat.denahKeRasio(titik, site)
        assertEquals(0.75f, rx, 0.001f)
        assertEquals(0.25f, ry, 0.001f)
        val kembali = MapperKoordinat.rasioKeDenah(rx, ry, site)
        assertEquals(titik.xMeter, kembali.xMeter, 0.001f)
        assertEquals(titik.yMeter, kembali.yMeter, 0.001f)
    }

    // ---- luas dan keliling polygon ----

    @Test
    fun `luas persegi 3x2 adalah 6`() {
        val polygon = listOf(
            DenahPoint(0f, 0f), DenahPoint(3f, 0f),
            DenahPoint(3f, 2f), DenahPoint(0f, 2f),
        )
        assertEquals(6f, MapperKoordinat.polygonLuas(polygon), 0.001f)
        // Urutan berlawanan arah tetap sama (nilai mutlak).
        assertEquals(6f, MapperKoordinat.polygonLuas(polygon.reversed()), 0.001f)
        assertEquals(10f, MapperKoordinat.polygonKeliling(polygon), 0.001f)
    }

    @Test
    fun `luas segitiga siku setengah alas kali tinggi`() {
        val polygon = listOf(DenahPoint(0f, 0f), DenahPoint(4f, 0f), DenahPoint(0f, 2f))
        assertEquals(4f, MapperKoordinat.polygonLuas(polygon), 0.001f)
    }

    @Test
    fun `kurang dari 3 titik luas nol`() {
        assertEquals(0f, MapperKoordinat.polygonLuas(emptyList()), 0.001f)
        assertEquals(0f, MapperKoordinat.polygonLuas(listOf(DenahPoint(1f, 1f), DenahPoint(2f, 2f))), 0.001f)
    }

    // ---- snap ke dinding ----

    @Test
    fun `titik dekat dinding menempel`() {
        val dekat = DenahPoint(3f, 0.2f)
        val hasil = MapperKoordinat.snapKeDinding(dekat, site.dinding)
        assertEquals(3f, hasil.xMeter, 0.001f)
        assertEquals(0f, hasil.yMeter, 0.001f)
    }

    @Test
    fun `titik jauh dari dinding tetap`() {
        val tengah = DenahPoint(3f, 2f)
        val hasil = MapperKoordinat.snapKeDinding(tengah, site.dinding)
        assertEquals(3f, hasil.xMeter, 0.001f)
        assertEquals(2f, hasil.yMeter, 0.001f)
    }

    @Test
    fun `tanpa dinding titik apa adanya`() {
        val titik = DenahPoint(1f, 1f)
        assertEquals(titik, MapperKoordinat.snapKeDinding(titik, emptyList()))
    }

    // ---- geser bed dijepit lahan ----

    @Test
    fun `geser bed tidak keluar lahan`() {
        val bed = DenahBed(
            nama = "Bed 1",
            polygon = listOf(
                DenahPoint(4f, 2f), DenahPoint(5.5f, 2f),
                DenahPoint(5.5f, 3.5f), DenahPoint(4f, 3.5f),
            ),
        )
        val geser = MapperKoordinat.geserBed(bed, 5f, 5f, site)
        assertTrue(geser.polygon.all { it.xMeter <= 6f && it.yMeter <= 4f })
        assertTrue(geser.polygon.all { it.xMeter >= 0f && it.yMeter >= 0f })
    }

    @Test
    fun `ukuran bed dari kotak batas`() {
        val polygon = listOf(
            DenahPoint(1f, 1f), DenahPoint(4f, 1f),
            DenahPoint(4f, 3f), DenahPoint(1f, 3f),
        )
        val (lebar, tinggi) = MapperKoordinat.ukuranBed(polygon)
        assertEquals(3f, lebar, 0.001f)
        assertEquals(2f, tinggi, 0.001f)
    }

    // ---- jembatan AR dua arah ----

    @Test
    fun `place AR menjadi titik denah terjepit`() {
        val titik = DenahArBridge.titikDenahDariPoseAr(99f, -99f, site)
        assertEquals(6f, titik.xMeter, 0.001f)
        assertEquals(0f, titik.yMeter, 0.001f)
    }

    @Test
    fun `tap denah menjadi pose AR`() {
        val pose = DenahArBridge.poseArDariDenah(DenahPoint(1f, 1f), site)
        assertEquals(-2f, pose.xMeter, 0.001f)
        assertEquals(-1f, pose.zMeter, 0.001f)
    }

    @Test
    fun `ukur kurang dari 3 titik belum valid`() {
        val (polygon, luas) = DenahArBridge.polygonDariHasilUkur(
            listOf(ArPoseMeter(-2f, -1f), ArPoseMeter(2f, -1f)), site
        )
        assertTrue(polygon.isEmpty())
        assertEquals(0f, luas, 0.001f)
    }

    @Test
    fun `ukur 4 titik menjadi polygon dan luas`() {
        // Persegi 4x2 m berpusat di tengah site 6x4.
        val poses = listOf(
            ArPoseMeter(-2f, -1f), ArPoseMeter(2f, -1f),
            ArPoseMeter(2f, 1f), ArPoseMeter(-2f, 1f),
        )
        val (polygon, luas) = DenahArBridge.polygonDariHasilUkur(poses, site)
        assertEquals(4, polygon.size)
        assertEquals(8f, luas, 0.001f)
    }

    @Test
    fun `label AR tanpa em-dash`() {
        val labelTarget = DenahArBridge.labelTargetReticle(DenahPoint(1f, 2f))
        val labelUkur = DenahArBridge.labelProgresUkur(2, 0f)
        val labelSelesai = DenahArBridge.labelProgresUkur(4, 8f)
        listOf(labelTarget, labelUkur, labelSelesai).forEach { label ->
            assertFalse(label.contains("—"))
            assertFalse(label.contains("–"))
        }
    }

    @Test
    fun `fallback tanpa AR memakai mode manual penuh`() {
        assertEquals(DenahArMode.MANUAL_PENUH, DenahArBridge.modeDenah(false))
        assertEquals(DenahArMode.HIBRIDA, DenahArBridge.modeDenah(true))
    }

    @Test
    fun `site bawaan punya bed dan 4 dinding`() {
        val bawaan = siteDenahBawaan()
        assertEquals(1, bawaan.beds.size)
        assertEquals(4, bawaan.dinding.size)
        assertTrue(MapperKoordinat.polygonLuas(bawaan.beds.first().polygon) > 0f)
    }

    // ---- store denah di ViewModel tunggal ----

    @Test
    fun `tambah dan pindah bed lewat viewmodel`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        val jumlahAwal = vm.uiState.value.denahSite.beds.size
        vm.tambahBedDenah()
        val sesudahTambah = vm.uiState.value
        assertEquals(jumlahAwal + 1, sesudahTambah.denahSite.beds.size)
        val bedBaru = sesudahTambah.denahSite.beds.last()
        assertEquals(bedBaru.id, sesudahTambah.bedTerpilihId)

        vm.pindahBedDenah(bedBaru.id, 50f, 50f)
        val sesudahGeser = vm.uiState.value.denahSite.beds.last()
        assertTrue(sesudahGeser.polygon.all { it.xMeter <= 6f && it.yMeter <= 4f })

        vm.hapusBedDenah(bedBaru.id)
        assertEquals(jumlahAwal, vm.uiState.value.denahSite.beds.size)
    }

    @Test
    fun `place AR tercatat sebagai penanda denah`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.tambahTitikDenahDariAr(DenahPoint(99f, 99f))
        val state = vm.uiState.value
        assertEquals(1, state.denahSite.penandaTanam.size)
        assertEquals(6f, state.denahSite.penandaTanam.first().xMeter, 0.001f)
        assertEquals("ar", state.sumberDenahTerakhir)
    }

    @Test
    fun `hasil ukur AR menjadi bed dan mengalir ke kalkulasi`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.tambahTitikUkurAr(ArPoseMeter(-2f, -1f))
        vm.tambahTitikUkurAr(ArPoseMeter(2f, -1f))
        vm.tambahTitikUkurAr(ArPoseMeter(2f, 1f))
        vm.tambahTitikUkurAr(ArPoseMeter(-2f, 1f))
        val luas = vm.terapkanHasilUkurAr()
        assertEquals(8f, luas, 0.001f)
        val state = vm.uiState.value
        assertTrue(state.denahSite.beds.any { it.nama == "Hasil ukur AR" })
        assertTrue(state.titikUkurAr.isEmpty())
        assertEquals("ukur", state.sumberDenahTerakhir)
        assertEquals(8f, state.yardAreaSqm, 0.001f)
        assertTrue(state.quotationSummary != null)
    }

    @Test
    fun `ukur kurang titik tidak mengubah kalkulasi`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        val luasAwal = vm.uiState.value.yardAreaSqm
        vm.tambahTitikUkurAr(ArPoseMeter(0f, 0f))
        assertEquals(0f, vm.terapkanHasilUkurAr(), 0.001f)
        assertEquals(luasAwal, vm.uiState.value.yardAreaSqm, 0.001f)
    }

    @Test
    fun `terapkan luas denah valid ke kalkulasi`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.terapkanLuasDenahKeKalkulasi(12.5f)
        assertEquals(12.5f, vm.uiState.value.yardAreaSqm, 0.001f)
    }

    @Test
    fun `terapkan luas denah nol ditolak`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        val luasAwal = vm.uiState.value.yardAreaSqm
        vm.terapkanLuasDenahKeKalkulasi(0f)
        assertEquals(luasAwal, vm.uiState.value.yardAreaSqm, 0.001f)
    }
}
