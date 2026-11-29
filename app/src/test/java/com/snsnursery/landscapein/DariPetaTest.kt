package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Peta id -> jumlah hasil identifikasi AI menjadi chip kebutuhan untuk
 * panel chat + RAB. Id tanpa nama dilewati, jumlah dijepit 1 sampai 9999.
 */
class DariPetaTest {

    private fun nama(id: String): String? = when (id) {
        "sns-sh-001" -> "Pucuk Merah"
        "sns-tr-001" -> "Beringin"
        else -> null
    }

    @Test
    fun petaKeChipDenganNamaDanJepit() {
        val chips = PreRenderQuantities.dariPeta(
            mapOf("sns-sh-001" to 2, "sns-tr-001" to 0, "sns-xx-999" to 5),
            ::nama
        )

        assertEquals(2, chips.size)
        assertEquals("sns-sh-001", chips[0].plantId)
        assertEquals("Pucuk Merah", chips[0].namaUmum)
        assertEquals(2, chips[0].jumlah)
        assertEquals(1, chips[1].jumlah)
    }

    @Test
    fun petaKosongKeDaftarKosong() {
        assertEquals(
            emptyList<com.snsnursery.landscapein.ui.ai.PreRenderChip>(),
            PreRenderQuantities.dariPeta(emptyMap(), ::nama)
        )
    }
}
