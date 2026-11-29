package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.rag.ImporSeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * RAG impor: parser CSV sheet (harga diabaikan total). Kuota 0.
 * File asli 161 baris divalidasi via skrip sekali (bukan di repo).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImporSeedTest {

    private val sampel = "\"No Foto\",\"Foto\",\"Genus\",\"Sub Genus\",\"Jenis/Nama Barang\",\"Kategori\",\"Size\"\n" +
        "\"1\",\"\",\"Monstera\",\"\",\"Monstera Varigata 1 S\",\"PREMIUM\",\"Small (5-12)\"\n" +
        "\"2\",\"\",\"Plumeria\",\"\",\"Kamboja Putih\",\"POHON\",\"Medium\"\n" +
        "\"\",\"\",\"\",\"\",\"\",\"\",\"\"\n"

    @Test
    fun parse_dua_baris_harga_diabaikan() {
        val hasil = ImporSeed.parseCsv(sampel)
        assertEquals(2, hasil.size)
        assertEquals("seed-1", hasil[0].id)
        assertEquals("Monstera", hasil[0].genus)
        assertEquals("Monstera Varigata 1 S", hasil[0].nama)
        assertEquals("PREMIUM", hasil[0].kategori)
        assertEquals("Kamboja Putih", hasil[1].nama)
        // Skema tanpa harga: pastikan tidak ada harga tersimpan.
        assertTrue(hasil.none { it.nama.contains("Rp") })
    }

    @Test
    fun pecah_csv_kutip_kompleks() {
        val kolom = ImporSeed.pecahCsv("\"a\",\"b, c\",\"d\"\"e\"")
        assertEquals(listOf("a", "b, c", "d\"e"), kolom)
    }

    @Test
    fun nomor_duplikat_dapat_sufiks_unik() {
        val ganda = "\"No\",\"Foto\",\"Genus\",\"Sub\",\"Jenis/Nama Barang\",\"Kategori\",\"Size\"\n" +
            "\"5\",\"\",\"A\",\"\",\"Nama Satu\",\"K\",\"S\"\n" +
            "\"5\",\"\",\"B\",\"\",\"Nama Dua\",\"K\",\"S\"\n"
        val hasil = ImporSeed.parseCsv(ganda)
        assertEquals(2, hasil.size)
        assertEquals("seed-5", hasil[0].id)
        assertEquals("seed-5-b", hasil[1].id)
    }
}
