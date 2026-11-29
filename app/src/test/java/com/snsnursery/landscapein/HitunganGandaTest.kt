package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ai.PreRenderChip
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import com.snsnursery.landscapein.ui.ai.SumberKebutuhan
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Hitungan ganda (laporan pemilik 25 Nov): panel kebutuhan menukar
 * angka luas pra-render dengan angka AI pasca-render tanpa label,
 * dan spesies user yang tak dikenali AI hilang diam-diam.
 * Perbaikan disetujui: GABUNG (AI menang untuk cocok, user bertahan
 * untuk tak-cocok) + label sumber per baris. RED dulu.
 */
class HitunganGandaTest {

    private fun nama(id: String): String? = when (id) {
        "sns-sh-001" -> "Pucuk Merah"
        "sns-tr-001" -> "Beringin"
        "sns-gc-001" -> "Rumput Gajah Mini"
        else -> null
    }

    private fun chipUser(id: String, jumlah: Int): PreRenderChip =
        PreRenderChip(
            plantId = id,
            namaUmum = nama(id) ?: id,
            jumlah = jumlah,
            sumber = SumberKebutuhan.ESTIMASI
        )

    @Test
    fun `gabung ai menang untuk spesies cocok`() {
        val gabung = PreRenderQuantities.gabung(
            terkunci = mapOf("sns-sh-001" to 3),
            chipsUser = listOf(chipUser("sns-sh-001", 50)),
            namaUntuk = ::nama
        )
        assertEquals(1, gabung.size)
        assertEquals(3, gabung.single().jumlah)
        assertEquals(SumberKebutuhan.AI, gabung.single().sumber)
    }

    @Test
    fun `gabung user bertahan untuk tak cocok berlabel estimasi`() {
        val gabung = PreRenderQuantities.gabung(
            terkunci = mapOf("sns-sh-001" to 3),
            chipsUser = listOf(
                chipUser("sns-sh-001", 50),
                chipUser("sns-gc-001", 96)
            ),
            namaUntuk = ::nama
        )
        assertEquals(2, gabung.size)
        val rumput = gabung.single { it.plantId == "sns-gc-001" }
        assertEquals(96, rumput.jumlah)
        assertEquals(SumberKebutuhan.ESTIMASI, rumput.sumber)
    }

    @Test
    fun `gabung kunci kosong kembalikan chips user utuh`() {
        val user = listOf(chipUser("sns-sh-001", 50))
        val gabung = PreRenderQuantities.gabung(
            terkunci = emptyMap(),
            chipsUser = user,
            namaUntuk = ::nama
        )
        assertEquals(user, gabung)
    }

    @Test
    fun `dariPeta tandai sumber AI`() {
        val chips = PreRenderQuantities.dariPeta(mapOf("sns-sh-001" to 2), ::nama)
        assertEquals(SumberKebutuhan.AI, chips.single().sumber)
    }
}
