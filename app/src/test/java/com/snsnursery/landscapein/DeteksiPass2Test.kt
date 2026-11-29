package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.DiagnostikIdentifikasi
import com.snsnursery.landscapein.ai.GeminiLandscapeAssistant
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F1-b pass 2: bila pass 1 menemukan spesies, panggil deteksi
 * per-individu (bbox 0-1000) dan kembalikan SATU item per box —
 * otoritas jumlah engine. Pass 2 kosong = fallback item P1.
 */
class DeteksiPass2Test {

    private val asisten = GeminiLandscapeAssistant(SnsNurseryRepository())

    private val responsSpesies = """{"candidates": [{"content": {"parts": [{"text":
        "{\"tanaman\": [{\"nama\": \"Pucuk Merah\", \"confidence\": 0.95}]}"
        }]}}]}"""

    private val responsBox = """{"candidates": [{"content": {"parts": [{"text":
        "{\"deteksi\": [
          {\"nama\": \"Pucuk Merah\", \"confidence\": 0.9,
           \"bbox\": {\"x_min\": 100, \"y_min\": 100, \"x_max\": 300, \"y_max\": 400}},
          {\"nama\": \"Pucuk Merah\", \"confidence\": 0.85,
           \"bbox\": {\"x_min\": 400, \"y_min\": 100, \"x_max\": 600, \"y_max\": 420}},
          {\"nama\": \"Pucuk Merah\", \"confidence\": 0.88,
           \"bbox\": {\"x_min\": 650, \"y_min\": 100, \"x_max\": 850, \"y_max\": 410}}
        ]}"
        }]}}]}"""

    @Test
    fun `pass1 kosong tidak memicu pass2`() = runTest {
        var panggil = 0
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, _ ->
                panggil++
                """{"candidates": []}"""
            }
        )

        assertTrue(hasil.isEmpty())
        assertEquals(1, panggil)
    }

    @Test
    fun `pass1 berisi memicu pass2 deteksi`() = runTest {
        val bodi = mutableListOf<String>()
        asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, body ->
                bodi.add(body)
                if (bodi.size == 1) responsSpesies else responsBox
            }
        )

        assertEquals(2, bodi.size)
        assertTrue(bodi[1].contains("Pucuk Merah"))
        assertTrue(bodi[1].contains("0-1000"))
    }

    @Test
    fun `hasil per-instansi membawa bbox`() = runTest {
        val diagnostik = DiagnostikIdentifikasi()
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, body ->
                if (body.contains("0-1000")) responsBox else responsSpesies
            },
            diagnostik = diagnostik
        )

        assertEquals(3, hasil.size)
        assertTrue(hasil.all { it.plant.commonName == "Pucuk Merah" })
        assertEquals(100, hasil[0].bbox?.xMin)
        assertEquals(650, hasil[2].bbox?.xMin)
        assertEquals(3, diagnostik.jumlahDeteksi)
    }

    @Test
    fun `respons deteksi nyata B1 menghasilkan 5 instansi`() = runTest {
        // Fixture = respons asli gemini-3.8-flash atas render B1 (2026-11-23).
        // Nama + koordinat saja, tanpa secret.
        val p1 = """{"candidates": [{"content": {"parts": [{"text":
            "{\"tanaman\": [{\"nama\": \"Ketapang Kencana Pagoda\", \"confidence\": 0.96}, {\"nama\": \"Pucuk Merah\", \"confidence\": 0.95}, {\"nama\": \"Kacang Hias (Pinto Peanut)\", \"confidence\": 0.91}, {\"nama\": \"Lampu Sorot Taman LED\", \"confidence\": 0.88}]}"
            }]}}]}"""
        val p2 = """{"candidates": [{"content": {"parts": [{"text":
            "{\"deteksi\": [{\"nama\": \"Ketapang Kencana Pagoda\", \"confidence\": 0.96, \"bbox\": {\"x_min\": 460, \"y_min\": 322, \"x_max\": 670, \"y_max\": 470}}, {\"nama\": \"Lampu Sorot Taman LED\", \"confidence\": 0.92, \"bbox\": {\"x_min\": 555, \"y_min\": 432, \"x_max\": 574, \"y_max\": 446}}, {\"nama\": \"Kacang Hias (Pinto Peanut)\", \"confidence\": 0.94, \"bbox\": {\"x_min\": 318, \"y_min\": 435, \"x_max\": 670, \"y_max\": 544}}, {\"nama\": \"Pucuk Merah\", \"confidence\": 0.93, \"bbox\": {\"x_min\": 656, \"y_min\": 436, \"x_max\": 866, \"y_max\": 542}}, {\"nama\": \"Pucuk Merah\", \"confidence\": 0.88, \"bbox\": {\"x_min\": 597, \"y_min\": 381, \"x_max\": 743, \"y_max\": 458}}]}"
            }]}}]}"""
        var panggil = 0
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, _ ->
                panggil++
                if (panggil == 1) p1 else p2
            }
        )

        assertEquals(2, panggil)
        assertEquals(
            listOf("sns-tr-001", "sns-hd-001", "sns-gc-001", "sns-sh-001", "sns-sh-001"),
            hasil.map { it.plant.id }
        )
        assertTrue(hasil.all { it.bbox != null })
        assertEquals(460, hasil[0].bbox?.xMin)
    }

    @Test
    fun `pass2 kosong fallback ke item P1`() = runTest {
        val diagnostik = DiagnostikIdentifikasi()
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, body ->
                if (body.contains("0-1000")) """{"candidates": []}""" else responsSpesies
            },
            diagnostik = diagnostik
        )

        assertEquals(1, hasil.size)
        assertEquals("Pucuk Merah", hasil[0].plant.commonName)
        assertEquals(null, hasil[0].bbox)
        assertTrue(diagnostik.baris.any { it.contains("P1") })
    }
}
