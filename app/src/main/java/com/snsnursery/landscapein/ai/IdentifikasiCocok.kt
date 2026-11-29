package com.snsnursery.landscapein.ai

import com.snsnursery.landscapein.data.model.PlantItem

/**
 * Fase 2 slice A — Identifikasi pasca-render: nama spesies dari AI
 * dicocokkan ke katalog SNS. Di bawah ambang keyakinan atau tanpa
 * kecocokan token = tak dikenal (null), bukan karangan.
 * Murni Kotlin/JVM, tanpa jaringan.
 */
object IdentifikasiCocok {

    /** Ambang keyakinan AI di bawah ini = tolak walau nama cocok. */
    const val AMBANG_KEYAKINAN = 0.6

    /** Fraksi minimum token nama AI yang harus cocok ke satu spesies. */
    const val AMBANG_SKOOR = 0.5

    /**
     * T1-d — alias Inggris/Latin ke token Indonesia sebelum cocok. Target
     * alias adalah token yang ada di nama katalog internal.
     */
    val ALIAS_KE_INDONESIA: Map<String, String> = mapOf(
        "frangipani" to "kamboja", "plumeria" to "kamboja", "adenium" to "kamboja",
        "palm" to "palem", "areca" to "palem", "dypsis" to "palem",
        "cycas" to "palem", "sikas" to "palem",
        "lawn" to "rumput", "grass" to "rumput", "turf" to "rumput",
        "axonopus" to "rumput", "mondo" to "rumput", "ophiopogon" to "rumput",
        "arachis" to "kacang", "peanut" to "kacang",
        "syzygium" to "pucuk", "terminalia" to "ketapang"
    )

    data class HasilCocok(
        val plant: PlantItem,
        val confidence: Double,
        val terkonfirmasiKatalog: Boolean = true,
        val bbox: Bbox? = null,
        val klaster: Boolean = false
    )

    /** F1-bbox — kotak individu ternormalisasi 0-1000 dari pass deteksi. */
    data class Bbox(
        val xMin: Int,
        val yMin: Int,
        val xMax: Int,
        val yMax: Int
    )

    fun cocokkan(
        namaAi: String,
        confidence: Double,
        katalog: List<PlantItem>
    ): HasilCocok? = cocokkanDenganAlasan(namaAi, confidence, katalog).first

    /**
     * T1-a — varian [cocokkan] dengan alasan: kembalikan hasil plus satu
     * baris "cocok: ..." atau "tolak: ..." untuk diagnostik POCO.
     */
    fun cocokkanDenganAlasan(
        namaAi: String,
        confidence: Double,
        katalog: List<PlantItem>
    ): Pair<HasilCocok?, String> {
        if (confidence < AMBANG_KEYAKINAN) {
            return null to "tolak: keyakinan $confidence di bawah ambang $AMBANG_KEYAKINAN"
        }
        val token = namaAi.lowercase()
            .split(Regex("[^a-z]+"))
            .filter { it.length > 2 }
            .map { ALIAS_KE_INDONESIA[it] ?: it }
            .toSet()
        if (token.isEmpty()) return null to "tolak: tanpa token nama"
        val skor = katalog.map { plant ->
            val nama = "${plant.commonName} ${plant.botanicalName}".lowercase()
            plant to token.count { nama.contains(it) }.toDouble() / token.size
        }
        val skorTerbaik = skor.maxOfOrNull { it.second } ?: 0.0
        val terbaik = skor.firstOrNull { it.second == skorTerbaik }?.first
        if (terbaik == null || skorTerbaik < AMBANG_SKOOR) {
            return null to "tolak: skor $skorTerbaik di bawah ambang $AMBANG_SKOOR" +
                (terbaik?.let { " (terbaik: ${it.commonName})" } ?: " (tanpa kandidat)")
        }
        // Seri = ambigu: menangkan stok internal, catat di alasan.
        val unggul = skor.filter { it.second == skorTerbaik }.map { it.first }
        val dipilih = unggul.firstOrNull { it.isInternalInventory } ?: unggul.first()
        val ambigu = if (unggul.size > 1) " (ambigu ${unggul.size} kandidat)" else ""
        return HasilCocok(plant = dipilih, confidence = confidence) to
            "cocok: ${dipilih.commonName} skor $skorTerbaik$ambigu"
    }
}
