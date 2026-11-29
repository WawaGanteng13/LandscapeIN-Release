package com.snsnursery.landscapein.ui.canvas

import com.snsnursery.landscapein.ai.TanamanLuarPrompt
import com.snsnursery.landscapein.data.model.PlantItem

/**
 * Mengurai chat prompt pengguna (mis. "ganti jadi palem kuning rimbun",
 * "ubah menjadi bougenville merah", atau "Monstera deliciosa") menjadi
 * [PlantItem] dari katalog internal bila cocok, atau entri tentatif AI
 * lewat [TanamanLuarPrompt.buatEntriTentatifAi] agar langsung masuk RAB.
 */
object PromptGantiTanamanHelper {

    private val KATA_PERINTAH = setOf(
        "ganti", "gantikan", "ubah", "ubahlah", "tukar", "tukarkan",
        "jadikan", "menjadi", "jadi", "dengan", "ke", "tolong", "mohon",
        "coba", "buat", "buatkan", "pasang", "pakai", "memakai", "pilih",
        "tanaman", "ini", "itu", "yang", "dipilih", "terpilih", "grup",
        "semua", "seluruh", "taman", "area", "bagian", "saja", "dong",
        "ya", "bisa", "lebih", "agak", "supaya", "agar", "untuk", "di",
        "replace", "change", "swap", "turn", "into", "with", "to", "the", "a", "an"
    )

    private val KATA_SIFAT_AKHIR = setOf(
        "rimbun", "lebat", "tinggi", "pendek", "besar", "kecil", "mini",
        "cerah", "indah", "cantik", "asri", "segar", "tropis", "minimalis",
        "modern", "natural", "alami", "rapi", "padat", "subur", "teduh",
        "banyak", "berbunga", "bunga", "warna", "warni"
    )

    /**
     * Pecah [prompt] menjadi [PlantItem] pengganti, atau `null` bila prompt kosong.
     */
    fun uraiTanamanDariPrompt(prompt: String, katalog: List<PlantItem>): PlantItem? {
        val mentah = prompt.trim()
        if (mentah.isBlank()) return null

        val lower = mentah.lowercase()
        val frasaBersih = bersihkanFrasa(mentah)
        val frasaLower = frasaBersih.lowercase()

        // 1. Cocokkan persis dengan nama umum atau nama botani katalog.
        katalog.firstOrNull { plant ->
            val common = plant.commonName.lowercase()
            val bot = plant.botanicalName.lowercase()
            common == lower || common == frasaLower || bot == lower || bot == frasaLower
        }?.let { return it }

        // 2. Cocokkan substring nama katalog yang paling spesifik (terpanjang).
        val cocokSubstring = katalog
            .filter { plant ->
                val common = plant.commonName.lowercase()
                val bot = plant.botanicalName.lowercase()
                (common.length >= 3 && (lower.contains(common) || frasaLower.contains(common))) ||
                    (bot.length >= 4 && (lower.contains(bot) || frasaLower.contains(bot)))
            }
            .maxByOrNull { maxOf(it.commonName.length, it.botanicalName.length) }
        if (cocokSubstring != null) return cocokSubstring

        // 3. Pencocokan token kata kunci terhadap nama katalog.
        val tokenPrompt = tokenSignifikan(frasaLower.ifBlank { lower })
        if (tokenPrompt.isNotEmpty()) {
            val kandidatTerbaik = katalog
                .map { plant ->
                    val tokenKatalog = tokenSignifikan("${plant.commonName} ${plant.botanicalName}".lowercase())
                    val irisan = tokenPrompt.intersect(tokenKatalog)
                    val skor = irisan.sumOf { it.length } + (irisan.size * 10)
                    Triple(plant, irisan.size, skor)
                }
                .filter { (_, jumlahCocok, _) -> jumlahCocok > 0 }
                .maxWithOrNull(compareBy<Triple<PlantItem, Int, Int>> { it.second }.thenBy { it.third })

            if (kandidatTerbaik != null) {
                val (plant, jumlahCocok, _) = kandidatTerbaik
                val tokenCommon = tokenSignifikan(plant.commonName.lowercase())
                val cocokPenuhNama = tokenCommon.isNotEmpty() && tokenCommon.all { it in tokenPrompt }
                val cocokTunggalKhas = jumlahCocok == 1 && tokenPrompt.size <= 2 &&
                    tokenCommon.any { it in tokenPrompt && it.length >= 5 }
                if (cocokPenuhNama || jumlahCocok >= 2 || cocokTunggalKhas) {
                    return plant
                }
            }
        }

        // 4. Fallback: tanaman luar katalog via TanamanLuarPrompt (harga tentatif RAB).
        val namaLatin = TanamanLuarPrompt.deteksiNamaLatin(mentah)
        val namaTanaman = bentukNamaTampil(frasaBersih.ifBlank { namaLatin ?: mentah })
        return TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = namaTanaman,
            namaLatinInput = namaLatin.orEmpty(),
            kategoriHint = mentah
        )
    }

    /** Saran prompt singkat untuk chip cepat di dialog ganti tanaman. */
    fun saranPromptCepat(katalog: List<PlantItem>): List<String> {
        val dariKatalog = katalog.take(3).map { "Ganti jadi ${it.commonName}" }
        val bawaan = listOf(
            "Ganti jadi Palem Kuning rimbun",
            "Ganti jadi Bougenville warna cerah",
            "Ganti jadi Kamboja Bali",
            "Ganti jadi Monstera tropis"
        )
        return (dariKatalog + bawaan).distinct().take(4)
    }

    internal fun bersihkanFrasa(prompt: String): String {
        val dibersihkan = prompt
            .replace(Regex("[^\\p{L}\\p{N}\\s-]"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val tanpaAwalan = dibersihkan.dropWhile { it.lowercase() in KATA_PERINTAH }
        val tanpaKataPerintah = (if (tanpaAwalan.isNotEmpty()) tanpaAwalan else dibersihkan)
            .filterNot { it.lowercase() in KATA_PERINTAH }

        val inti = tanpaKataPerintah.dropLastWhile {
            tanpaKataPerintah.size > 1 && it.lowercase() in KATA_SIFAT_AKHIR
        }
        return (if (inti.isNotEmpty()) inti else tanpaKataPerintah)
            .joinToString(" ")
            .take(48)
            .trim()
    }

    private fun tokenSignifikan(teks: String): Set<String> = teks
        .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
        .split(Regex("\\s+"))
        .map { it.trim().lowercase() }
        .filter { it.length >= 3 && it !in KATA_PERINTAH && it !in KATA_SIFAT_AKHIR }
        .toSet()

    private fun bentukNamaTampil(teks: String): String = teks
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .joinToString(" ") { kata ->
            kata.lowercase().replaceFirstChar { it.uppercase() }
        }
        .ifBlank { "Tanaman Pilihan AI" }
}
