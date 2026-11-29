package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.DiagnostikIdentifikasi
import com.snsnursery.landscapein.ai.GeminiLandscapeAssistant
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T1-a instrumentasi: tiap kandidat identifikasi membawa alasan
 * terima/tolak, respons mentah terekam untuk diagnosis POCO.
 */
class InstrumentasiIdentifikasiTest {

    private val katalog = SnsNurseryRepository().getAllPlants()
    private val asisten = GeminiLandscapeAssistant(SnsNurseryRepository())

    private val responsDua = """
        {"candidates": [{"content": {"parts": [{"text":
        "{\"tanaman\": [{\"nama\": \"Lili Paris\", \"confidence\": 0.9}, {\"nama\": \"X asing\", \"confidence\": 0.2}]}"
        }]}}]}
    """.trimIndent()

    @Test
    fun `cocok memberi alasan cocok berisi nama plant`() {
        val (hasil, alasan) = IdentifikasiCocok.cocokkanDenganAlasan("Lili Paris", 0.9, katalog)

        assertEquals("Lili Paris Variegata", hasil?.plant?.commonName)
        assertTrue(alasan.contains("cocok"))
    }

    @Test
    fun `tolak keyakinan rendah dengan alasan ambang`() {
        val (hasil, alasan) = IdentifikasiCocok.cocokkanDenganAlasan("Lili Paris", 0.4, katalog)

        assertNull(hasil)
        assertTrue(alasan.contains("ambang"))
    }

    @Test
    fun `tolak skor rendah dengan alasan skor`() {
        val (hasil, alasan) = IdentifikasiCocok.cocokkanDenganAlasan("Tanaman Asing Xyz", 0.95, katalog)

        assertNull(hasil)
        assertTrue(alasan.contains("skor"))
    }

    @Test
    fun `identifikasi mengisi diagnostik respons dan baris`() = runTest {
        // F1-bbox: kontrak 2-pass — fake menjawab per pass (spesies lalu
        // deteksi kosong) sehingga fallback P1 ikut terassert eksplisit.
        val diagnostik = DiagnostikIdentifikasi()
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, body ->
                if (body.contains("0-1000")) """{"candidates": []}""" else responsDua
            },
            diagnostik = diagnostik
        )

        assertEquals(1, hasil.size)
        assertEquals(responsDua, diagnostik.responsMentah)
        assertEquals(2, diagnostik.jumlahKandidat)
        assertEquals(0, diagnostik.jumlahDeteksi)
        assertEquals(3, diagnostik.baris.size)
        assertTrue(diagnostik.baris[0].contains("cocok"))
        assertTrue(diagnostik.baris[1].contains("tolak"))
        assertTrue(diagnostik.baris[2].contains("P1"))
    }

    @Test
    fun `model default memakai gemini-3_8-flash yang hidup`() = runTest {
        var urlTerkirim = ""
        asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { url, _ ->
                urlTerkirim = url
                """{"candidates": []}"""
            }
        )

        assertTrue(urlTerkirim.contains("gemini-3.8-flash"))
        assertFalse(urlTerkirim.contains("2.0-flash"))
    }

    @Test
    fun `respons nyata B1 menghasilkan 4 cocok`() = runTest {
        // Fixture = respons asli gemini-3.8-flash atas render B1 (2026-11-22).
        // Nama tanaman saja, tanpa secret.
        val respons = """{"candidates": [{"content": {"parts": [{"text":
            "{\"tanaman\": [{\"nama\": \"Ketapang Kencana Pagoda\", \"confidence\": 0.96}, {\"nama\": \"Pucuk Merah\", \"confidence\": 0.95}, {\"nama\": \"Kacang Hias (Pinto Peanut)\", \"confidence\": 0.91}, {\"nama\": \"Lampu Sorot Taman LED\", \"confidence\": 0.88}]}"
            }]}}]}"""
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, _ -> respons }
        )

        assertEquals(
            listOf("sns-tr-001", "sns-sh-001", "sns-gc-001", "sns-hd-001"),
            hasil.map { it.plant.id }
        )
    }

    @Test
    fun `respons rusak mengisi diagnostik tanpa kandidat`() = runTest {
        val diagnostik = DiagnostikIdentifikasi()
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, _ -> "bukan json" },
            diagnostik = diagnostik
        )

        assertTrue(hasil.isEmpty())
        assertEquals(0, diagnostik.jumlahKandidat)
        assertTrue(diagnostik.baris.any { it.contains("tanpa kandidat") })
    }
}
