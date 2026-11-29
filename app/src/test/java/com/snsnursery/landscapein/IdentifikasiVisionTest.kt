package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.IdentifikasiVision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 2 slice B — Identifikasi pasca-render via Gemini vision.
 * Hanya body request + parsing respons yang diuji (tanpa network);
 * pengiriman HTTP ditutup E2E + mock backend.
 */
class IdentifikasiVisionTest {

    @Test
    fun `badan request memuat teks dan gambar inline`() {
        val json = IdentifikasiVision.bangunBadan(
            promptTeks = "Sebutkan tanaman",
            gambarBase64 = "QUJD",
            mime = "image/jpeg"
        )

        assertTrue(json.contains("Sebutkan tanaman"))
        assertTrue(json.contains("inlineData"))
        assertTrue(json.contains("image/jpeg"))
        assertTrue(json.contains("QUJD"))
    }

    @Test
    fun `respons valid diparse jadi daftar kandidat`() {
        val respons = """
            {
              "candidates": [{
                "content": { "parts": [{ "text":
                  "{\"tanaman\": [{\"nama\": \"Lili Paris\", \"confidence\": 0.9}, {\"nama\": \"X asing\", \"confidence\": 0.2}]}"
                }] }
              }]
            }
        """.trimIndent()

        val hasil = IdentifikasiVision.parseRespons(respons)

        assertEquals(2, hasil.size)
        assertEquals("Lili Paris", hasil[0].nama)
        assertEquals(0.9, hasil[0].confidence, 0.0)
    }

    @Test
    fun `blok kode markdown tetap diparse`() {
        val respons = """{"candidates": [{"content": {"parts": [{"text":
            "```json\n{\"tanaman\": [{\"nama\": \"A\", \"confidence\": 0.8}]}\n```"
            }]}}]}"""

        val hasil = IdentifikasiVision.parseRespons(respons)

        assertEquals(1, hasil.size)
        assertEquals("A", hasil[0].nama)
    }

    @Test
    fun `respons rusak menghasilkan daftar kosong bukan crash`() {
        assertTrue(IdentifikasiVision.parseRespons("").isEmpty())
        assertTrue(IdentifikasiVision.parseRespons("bukan json").isEmpty())
        assertTrue(IdentifikasiVision.parseRespons("{\"candidates\": []}").isEmpty())
    }
}
