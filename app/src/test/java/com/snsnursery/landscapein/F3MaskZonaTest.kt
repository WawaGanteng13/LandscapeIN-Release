package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.graphics.Color
import com.snsnursery.landscapein.ai.EstimasiTanam
import com.snsnursery.landscapein.ai.render.KompositRevisi
import com.snsnursery.landscapein.ai.render.MaskGanti
import com.snsnursery.landscapein.ai.render.MaskZona
import com.snsnursery.landscapein.ai.render.TahapZona
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * F3 mask-zona: (a) mask per zona dari polygon/bbox + dilasi,
 * (b) prompt 2-tahap + 2 layer + skema estimasi_tanam,
 * (c) painter back-to-front + overlap + cahaya dikunci.
 * RED dulu, kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class F3MaskZonaTest {

    private fun bitmapPenuh(warna: Int, w: Int = 40, h: Int = 40): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (x in 0 until w) for (y in 0 until h) b.setPixel(x, y, warna)
        return b
    }

    private fun kotak101520(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0.25f, 0.25f),
        TitikAreaTanam(0.5f, 0.25f),
        TitikAreaTanam(0.5f, 0.5f),
        TitikAreaTanam(0.25f, 0.5f)
    )

    // ---- F3-a: mask zona ----

    @Test
    fun `isi polygon putih dalam hitam luar seukuran gambar`() {
        val mask = MaskZona.rasterPolygon(40, 40, kotak101520(), dilasiPx = 0)
        assertEquals(40, mask.width)
        assertEquals(40, mask.height)
        assertEquals(Color.WHITE, mask.getPixel(15, 15))
        assertEquals(Color.BLACK, mask.getPixel(0, 0))
        assertEquals(Color.BLACK, mask.getPixel(39, 39))
    }

    @Test
    fun `mask dari bbox 0-1000 reuse skala F1`() {
        val mask = MaskZona.rasterBbox(40, 40, 250, 250, 500, 500, dilasiPx = 0)
        assertEquals(Color.WHITE, mask.getPixel(15, 15))
        assertEquals(Color.BLACK, mask.getPixel(0, 0))
        assertEquals(Color.BLACK, mask.getPixel(39, 39))
    }

    @Test
    fun `dilasi morfologi memperluas putih sejauh radius`() {
        val mask = MaskZona.rasterPolygon(40, 40, kotak101520(), dilasiPx = 5)
        // Tepi kotak di x=10: radius 5 -> x=6 putih, x=4 hitam.
        assertEquals(Color.WHITE, mask.getPixel(6, 15))
        assertEquals(Color.BLACK, mask.getPixel(4, 15))
    }

    @Test
    fun `polygon degenerate hasilkan mask hitam jujur`() {
        val mask = MaskZona.rasterPolygon(40, 40, listOf(TitikAreaTanam(0.5f, 0.5f)), dilasiPx = 0)
        assertEquals(Color.BLACK, mask.getPixel(20, 20))
        assertEquals(Color.BLACK, mask.getPixel(0, 0))
    }

    @Test
    fun `komposit zona luar mask identik dasar`() {
        val dasar = bitmapPenuh(Color.BLUE)
        val revisi = bitmapPenuh(Color.RED)
        val mask = MaskZona.rasterPolygon(40, 40, kotak101520(), dilasiPx = 2)
        val gabung = KompositRevisi.gabung(dasar, revisi, mask, featherPx = 8)
        assertEquals(Color.RED, gabung.getPixel(15, 15))
        assertEquals(Color.BLUE, gabung.getPixel(0, 0))
        assertEquals(Color.BLUE, gabung.getPixel(39, 39))
    }

    // ---- F3-b: 2-tahap ----

    @Test
    fun `lapis coret timpa warna solid di dalam polygon saja`() {
        val dasar = bitmapPenuh(Color.BLUE)
        val coret = EstimasiTanam.lapisCoret(dasar, kotak101520(), Color.RED, alpha = 0.75f)
        // 75% merah + 25% biru.
        assertEquals(Color.rgb(191, 0, 63), coret.getPixel(15, 15))
        assertEquals(Color.BLUE, coret.getPixel(0, 0))
    }

    @Test
    fun `prompt tahap1 bawa legenda zona dan kunci hapus coretan`() {
        val prompt = EstimasiTanam.rakitPromptTahap1(
            legenda = listOf("MERAH" to "bedeng depan"),
            katalog = listOf("Pucuk Merah", "Kamboja Fosil")
        )
        assertTrue(prompt.contains("MERAH"))
        assertTrue(prompt.contains("bedeng depan"))
        assertTrue(prompt.contains("Pucuk Merah"))
        assertTrue(prompt.contains("hapus") || prompt.contains("HAPUS"))
    }

    @Test
    fun `parse estimasi valid hasilkan butir lengkap`() {
        val json = """{"estimasi_tanam":[
            {"warna":"MERAH","id":"sns-sh-001","nama_persis":"Pucuk Merah",
             "qty":6,"alasan_spasial":"bedeng depan 2m2 spacing 50cm"},
            {"warna":"BIRU","id":"sns-gc-001","nama_persis":"Rumput Gajah Mini",
             "qty":40,"alasan_spasial":"hamparan bawah 8m2"}
        ]}"""
        val hasil = EstimasiTanam.parseEstimasi(json)
        assertEquals(2, hasil.size)
        assertEquals("sns-sh-001", hasil[0].id)
        assertEquals("Pucuk Merah", hasil[0].namaPersis)
        assertEquals(6, hasil[0].qty)
        assertEquals("BIRU", hasil[1].warna)
    }

    @Test
    fun `parse estimasi buang butir cacat tanpa gagal`() {
        val json = """{"estimasi_tanam":[
            {"warna":"MERAH","id":"","nama_persis":"","qty":0,"alasan_spasial":"x"},
            {"warna":"BIRU","id":"sns-gc-001","nama_persis":"Rumput Gajah Mini",
             "qty":40,"alasan_spasial":"hamparan"}
        ]}"""
        val hasil = EstimasiTanam.parseEstimasi(json)
        assertEquals(1, hasil.size)
        assertEquals("sns-gc-001", hasil[0].id)
    }

    @Test
    fun `skema estimasi wajibkan lima kunci`() {
        val skema = EstimasiTanam.SKEMA_ESTIMASI
        val teks = skema.toString()
        for (kunci in listOf("warna", "id", "nama_persis", "qty", "alasan_spasial")) {
            assertTrue("skema memuat $kunci", teks.contains(kunci))
        }
    }

    // ---- F3-c: painter ----

    @Test
    fun `urutan painter belakang dulu dari atas poligon`() {
        val depan = kotak101520().map { it.copy(yRatio = it.yRatio + 0.4f) }
        val urutan = TahapZona.urutBelakangKeDepan(
            listOf("depan" to depan, "belakang" to kotak101520())
        )
        assertEquals(listOf("belakang", "depan"), urutan)
    }

    @Test
    fun `overlap perluas mask ke bawah 15 sampai 20 persen`() {
        val mask = MaskZona.rasterPolygon(40, 40, kotak101520(), dilasiPx = 0)
        // Tinggi zona 10px (y 10..20): overlap 20% = 2px ke bawah.
        val tumpang = MaskZona.overlapBawah(mask, kotak101520(), 40, 40, fraksi = 0.2f)
        assertEquals(Color.BLACK, mask.getPixel(15, 21))
        assertEquals(Color.WHITE, tumpang.getPixel(15, 21))
        assertEquals(Color.BLACK, tumpang.getPixel(15, 25))
    }

    @Test
    fun `bagi tahap maksimal tiga spesies per tahap`() {
        val bagi = TahapZona.bagiTahap(listOf("a", "b", "c", "d", "e"), maksPerTahap = 3)
        assertEquals(listOf(listOf("a", "b", "c"), listOf("d", "e")), bagi)
    }

    @Test
    fun `klausa tahap bawa oklusi dan cahaya dikunci`() {
        val klausa = TahapZona.klausaTahap("Kamboja Fosil", tahap = 2, totalTahap = 3)
        assertTrue(klausa.contains("Kamboja Fosil"))
        assertTrue(klausa.contains(MaskGanti.KUNCI_CAHAYA))
        assertTrue(klausa.contains("oklusi") || klausa.contains("bayangan kontak"))
    }

    @Test
    fun `permintaan tahap2 reuse GantiRequest tiga gambar`() {
        val minta = TahapZona.permintaanTahap2(
            gambarDasar = bitmapPenuh(Color.BLACK),
            mask = bitmapPenuh(Color.WHITE),
            referensi = bitmapPenuh(Color.GREEN),
            namaA = "Zona bedeng depan",
            namaB = "Pucuk Merah",
            tetangga = listOf("dinding pagar")
        )
        assertEquals("Pucuk Merah", minta.namaB)
        assertEquals(40, minta.mask.width)
    }
}
