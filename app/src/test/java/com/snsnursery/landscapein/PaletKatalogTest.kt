package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kunci anti-drift: setiap id di palet template render HARUS ada di
 * katalog SNS dan membawa nama Latin. Bila tidak, render gagal dengan
 * pesan spesies asing atau model menukar spesies mirip
 * (kasus rumput kucai vs rumput gajah mini).
 */
class PaletKatalogTest {

    private val repository = SnsNurseryRepository()

    @Test
    fun `semua id palet template ada di katalog`() {
        val hilang = RenderStyleTemplates.ALL.flatMap { template ->
            template.paletTanamanIds
                .filter { repository.getPlantById(it) == null }
                .map { "${template.id}:$it" }
        }
        assertTrue("Id asing di palet: $hilang", hilang.isEmpty())
    }

    @Test
    fun `semua item palet punya nama Latin`() {
        val tanpaLatin = RenderStyleTemplates.ALL.flatMap { template ->
            template.paletTanamanIds.mapNotNull { id ->
                val item = repository.getPlantById(id)
                if (item == null || item.botanicalName.isBlank()) "${template.id}:$id" else null
            }
        }
        assertTrue("Tanpa nama Latin: $tanpaLatin", tanpaLatin.isEmpty())
    }
}
