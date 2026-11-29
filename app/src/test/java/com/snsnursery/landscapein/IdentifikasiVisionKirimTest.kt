package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.GeminiLandscapeAssistant
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 2 slice B — pengiriman vision identification (opsi A: di dalam
 * GeminiLandscapeAssistant, HTTP di-inject agar bisa diuji tanpa network).
 */
class IdentifikasiVisionKirimTest {

    private val asisten = GeminiLandscapeAssistant(SnsNurseryRepository())

    private val responsDua = """
        {"candidates": [{"content": {"parts": [{"text":
        "{\"tanaman\": [{\"nama\": \"Lili Paris\", \"confidence\": 0.9}, {\"nama\": \"X asing\", \"confidence\": 0.2}]}"
        }]}}]}
    """.trimIndent()

    @Test
    fun `identifikasi cocokkan nama ke katalog`() = runTest {
        var bodiTerkirim = ""
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, body ->
                bodiTerkirim = body
                responsDua
            }
        )

        assertEquals(1, hasil.size)
        assertEquals("Lili Paris Variegata", hasil[0].plant.commonName)
        assertTrue(bodiTerkirim.contains("inlineData"))
    }

    @Test
    fun `respons rusak menghasilkan daftar kosong`() = runTest {
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, _ -> "bukan json" }
        )

        assertTrue(hasil.isEmpty())
    }

    @Test
    fun `keyakinan rendah disaring walau nama dikenal`() = runTest {
        val rendah = """{"candidates": [{"content": {"parts": [{"text":
            "{\"tanaman\": [{\"nama\": \"Lili Paris\", \"confidence\": 0.4}]}"
            }]}}]}"""
        val hasil = asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, _ -> rendah }
        )

        assertTrue(hasil.isEmpty())
    }
}
