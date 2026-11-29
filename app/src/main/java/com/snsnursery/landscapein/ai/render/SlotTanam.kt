package com.snsnursery.landscapein.ai.render

/**
 * Slot-temp F1 — alokasi slot spasial eksplisit untuk spesies <= 5 unit:
 * daftar bernomor + jangkar kiri-ke-kanan di prompt render. Murni JVM.
 */
object SlotTanam {

    /** Batas slot per spesies; di atasnya tanpa enumerasi. */
    const val MAKS_SLOT = 5

    private val JANGKAR: Map<Int, List<String>> = mapOf(
        1 to listOf("center"),
        2 to listOf("left", "right"),
        3 to listOf("left", "center", "right"),
        4 to listOf("far-left", "mid-left", "mid-right", "far-right"),
        5 to listOf("far-left", "left", "center", "right", "far-right")
    )

    /**
     * Baris slot "Slots Nama: 1=kiri, ..." atau null bila jumlah di luar
     * 1..MAKS_SLOT atau nama kosong.
     */
    fun barisSlot(namaUmum: String, jumlah: Int): String? {
        if (namaUmum.isBlank()) return null
        val jangkar = JANGKAR[jumlah] ?: return null
        return "Slots $namaUmum: " + jangkar.mapIndexed { i, j ->
            "${i + 1}=$j"
        }.joinToString(", ")
    }
}
