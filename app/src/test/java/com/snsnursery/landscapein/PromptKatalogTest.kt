package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.GeminiLandscapeAssistant
import com.snsnursery.landscapein.ai.IdentifikasiVision
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T1-c prompt hardening: model wajib memilih HANYA dari kosakata nama
 * katalog (exact string), menutup celah jawaban Inggris/Latin bebas.
 */
class PromptKatalogTest {

    private val asisten = GeminiLandscapeAssistant(SnsNurseryRepository())

    @Test
    fun `prompt memuat semua nama katalog yang diberikan`() {
        val prompt = IdentifikasiVision.bangunPromptIdentifikasi(
            listOf("Pucuk Merah", "Kamboja Fosil Eksotis")
        )

        assertTrue(prompt.contains("Pucuk Merah"))
        assertTrue(prompt.contains("Kamboja Fosil Eksotis"))
    }

    @Test
    fun `prompt memerintah pilih dari daftar dan JSON murni`() {
        val prompt = IdentifikasiVision.bangunPromptIdentifikasi(listOf("Pucuk Merah"))

        assertTrue(prompt.contains("HANYA"))
        assertTrue(prompt.contains("JSON"))
    }

    @Test
    fun `identifikasi mengirim prompt berkosakata katalog`() = runTest {
        var bodiTerkirim = ""
        asisten.identifikasiTanaman(
            gambarBase64 = "QUJD",
            apiKey = "uji",
            httpPost = { _, body ->
                bodiTerkirim = body
                """{"candidates": []}"""
            }
        )

        assertTrue(bodiTerkirim.contains("Pucuk Merah"))
        assertTrue(bodiTerkirim.contains("Rumput Gajah Mini"))
    }
}
