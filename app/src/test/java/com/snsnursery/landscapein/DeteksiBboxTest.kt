package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.DeteksiInstansi
import com.snsnursery.landscapein.ai.DeteksiVision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F1-bbox pass 2: deteksi per-individu tanaman sebagai bbox integer
 * 0-1000. Prompt dikunci ke nama hasil pass 1; parse memvalidasi
 * rentang + degenerat; tiap box = 1 otoritas jumlah engine.
 */
class DeteksiBboxTest {

    @Test
    fun `prompt deteksi memuat nama spesies dan skala 0-1000`() {
        val prompt = DeteksiVision.bangunPromptDeteksi(
            listOf("Pucuk Merah", "Kamboja Fosil Eksotis")
        )

        assertTrue(prompt.contains("Pucuk Merah"))
        assertTrue(prompt.contains("0-1000"))
        assertTrue(prompt.contains("JSON"))
    }

    @Test
    fun `parse deteksi valid menghasilkan daftar`() {
        val json = """{"deteksi": [
            {"nama": "Pucuk Merah", "confidence": 0.9,
             "bbox": {"x_min": 100, "y_min": 200, "x_max": 300, "y_max": 500}},
            {"nama": "Pucuk Merah", "confidence": 0.85,
             "bbox": {"x_min": 400, "y_min": 200, "x_max": 600, "y_max": 520}}
        ]}"""

        val hasil = DeteksiVision.parseDeteksi(json)

        assertEquals(2, hasil.size)
        assertEquals(DeteksiInstansi("Pucuk Merah", 0.9, 100, 200, 300, 500), hasil[0])
    }

    @Test
    fun `bbox degenerat dan di luar rentang dibuang`() {
        val json = """{"deteksi": [
            {"nama": "A", "confidence": 0.9,
             "bbox": {"x_min": 500, "y_min": 500, "x_max": 500, "y_max": 600}},
            {"nama": "B", "confidence": 0.9,
             "bbox": {"x_min": -10, "y_min": 10, "x_max": 5000, "y_max": 60}},
            {"nama": "C", "confidence": 0.9,
             "bbox": {"x_min": 10, "y_min": 10, "x_max": 50, "y_max": 60}}
        ]}"""

        val hasil = DeteksiVision.parseDeteksi(json)

        assertEquals(listOf("C"), hasil.map { it.nama })
    }

    @Test
    fun `respons rusak menghasilkan daftar kosong`() {
        assertTrue(DeteksiVision.parseDeteksi("").isEmpty())
        assertTrue(DeteksiVision.parseDeteksi("bukan json").isEmpty())
        assertTrue(DeteksiVision.parseDeteksi("""{"deteksi": []}""").isEmpty())
    }

    @Test
    fun `keyakinan rendah disaring`() {
        val json = """{"deteksi": [
            {"nama": "Pucuk Merah", "confidence": 0.4,
             "bbox": {"x_min": 10, "y_min": 10, "x_max": 50, "y_max": 60}}
        ]}"""

        assertTrue(DeteksiVision.parseDeteksi(json).isEmpty())
    }
}
