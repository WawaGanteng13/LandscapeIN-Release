package com.snsnursery.landscapein.ai

import com.snsnursery.landscapein.R
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement

/**
 * Fase A: tanaman luar inventori via prompt.
 *
 * Gemini mengenali nama Latin dari prompt pengguna, lalu tawaran ini membuat
 * entri katalog eksternal sementara (stok 0, needsAdminQuote, masuk antrean
 * Sourcing Request) yang ikut RAB berlabel. TANPA scraping Google: hanya
 * pencocokan pola nama Latin offline + heuristik kategori dari kata kunci
 * prompt. Referensi visual berupa potongan prompt Inggris untuk render, bukan
 * unduhan gambar.
 *
 * Murni lokal: tanpa jaringan, tanpa kunci. R memakai drawable yang sudah ada
 * sebagai ikon fallback sehingga aman di Robolectric.
 */
object TanamanLuarPrompt {

    /**
     * Kata genus yang dikecualikan: kata umum Indonesia/Inggris di awal
     * kalimat yang polanya mirip binomial ("Halaman teduh", "Tambah rumput",
     * "golden hour"). Dibandingkan huruf-kecil semua.
     */
    val GENUS_ABAIKAN: Set<String> = setOf(
        "tambah", "tambahkan", "ganti", "gantikan", "ubah", "tukar", "tukarkan",
        "masukkan", "pasang", "taruh", "letakkan", "pindah", "hapus", "hapusan",
        "bersihkan", "reset", "kembali",
        "halaman", "taman", "rumput", "pohon", "tanaman", "bunga", "daun",
        "tanah", "media", "kompos", "pupuk", "batu", "koral", "lampu",
        "foto", "lahan", "gaya", "render", "desain", "kanvas", "denah",
        "pilih", "ketuk", "pasang", "upload", "unggah", "galeri", "contoh",
        "buat", "buatkan", "tolong", "mohon",
        "depan", "belakang", "samping", "kanan", "kiri", "tengah", "tengahnya",
        "atas", "bawah", "dalam", "luar", "tepi", "tepian", "pinggir", "sisi",
        "sudut", "baris", "jalur", "jalan", "setapak", "pagar", "dinding",
        "teras", "rumah", "cluster", "kolam", "pot",
        "halo", "hai", "selamat", "permisi", "terima", "kasih",
        "apa", "siapa", "kapan", "kenapa", "bagaimana", "berapa", "kabar",
        "teduh", "subur", "hijau", "merah", "kuning", "putih", "ungu", "hitam",
        "besar", "kecil", "rimbun", "lebat", "indah", "cantik", "asri",
        "sejuk", "tropis", "minimalis", "modern", "klasik", "kering",
        "dengan", "untuk", "yang", "dan", "dari", "pada", "agar", "supaya",
        "sangat", "lebih", "kurang", "juga", "atau", "serta", "memakai",
        "pakai", "area", "luas", "meter", "pagi", "siang", "sore", "malam",
        "senja", "hujan", "kemarau", "panas", "hidup", "stok", "harga",
        "biaya", "golden", "hour", "garden", "tropical", "resort", "villa",
        "landscape", "render", "preview", "follow", "following", "reference",
        "photo", "source", "keep", "preserve", "plot", "geometry", "camera",
        "angle", "photorealistic", "ultrarealistic", "close", "style",
        "lis", "paket", "polybag", "karung",
    )

    /**
     * Epitet yang dikecualikan: kata umum yang sering mengikuti kata benda
     * ("tepi jalan", "rumput hias", "lampu taman"). Dibandingkan huruf-kecil.
     */
    val SPESIES_ABAIKAN: Set<String> = setOf(
        "jalan", "setapak", "taman", "lahan", "rumah", "pagar", "kolam",
        "teras", "dinding", "pot", "polybag", "karung", "meter", "depan",
        "belakang", "samping", "tengah", "teduh", "subur", "hijau", "merah",
        "kuning", "putih", "hias", "mini", "kecil", "besar", "taman",
        "hour", "reference", "photo", "render", "style", "view",
        "apa", "kabar", "kasih",
    )

    /** Awalan id untuk entri sementara dari prompt. */
    const val AWALAN_ID_PROMPT = "ext-prompt-"

    /**
     * Deteksi nama Latin pertama yang valid pada prompt, atau null.
     * Pindai tiap pasangan kata bertetangga (genus + epithet) agar kandidat
     * yang valid tidak termakan kecocokan sebelumnya ("tambah plumeria rubra"
     * harus menemukan "plumeria rubra", bukan "rubra dekat"). Kandidat yang
     * genus/epitetnya masuk daftar abaikan dilewati ke pasangan berikutnya.
     */
    fun deteksiNamaLatin(prompt: String): String? {
        if (prompt.isBlank()) return null
        val kata = prompt.trim().split(Regex("\\s+"))
        for (i in 0 until kata.size - 1) {
            val genus = kata[i].filter { it.isLetter() }
            val spesies = kata[i + 1].filter { it.isLetter() || it == '-' }.trim('-')
            if (genus.length < 3 || !genus.all { it.isLetter() }) continue
            if (!Regex("^[a-z]{2,}(?:-[a-z]+)?$").matches(spesies)) continue
            if (genus.lowercase() in GENUS_ABAIKAN) continue
            if (spesies.lowercase() in SPESIES_ABAIKAN) continue
            return normalisasiNamaLatin("$genus $spesies")
        }
        return null
    }

    /** Normalisasi spasi + kapital genus: "  ophiopogon   japonicus " -> baku. */
    fun normalisasiNamaLatin(mentah: String): String {
        val bersih = mentah.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (bersih.isEmpty()) return ""
        return bersih.mapIndexed { i, kata ->
            if (i == 0) {
                kata.lowercase().replaceFirstChar { it.uppercase() }
            } else {
                kata.lowercase()
            }
        }.joinToString(" ")
    }

    /** Id katalog sementara yang stabil dari nama Latin. */
    fun idDariLatin(namaLatin: String): String {
        val slug = namaLatin.lowercase().map { c ->
            if (c.isLetterOrDigit()) c else '-'
        }.joinToString("").split(Regex("-+")).filter { it.isNotBlank() }
            .joinToString("-").ifBlank { "tanaman" }
        return "$AWALAN_ID_PROMPT$slug".take(64)
    }

    /**
     * Tebak kategori dari kata kunci prompt (heuristik offline). Default
     * perdu bila tidak ada petunjuk.
     */
    fun kategoriDariPrompt(prompt: String): PlantCategory {
        val q = prompt.lowercase()
        return when {
            q.contains("rumput") || q.contains("grass") || q.contains("mondo") ||
                q.contains("ground") || q.contains("kucai") || q.contains("karpet") -> PlantCategory.GROUND_COVER
            q.contains("pohon") || q.contains("tree") || q.contains("tabebuya") ||
                q.contains("ketapang") || q.contains("focal") -> PlantCategory.TREE_POHON
            q.contains("palem") || q.contains("palm") || q.contains("bonsai") ||
                q.contains("serut") || q.contains("sikas") || q.contains("kamboja") ||
                q.contains("fosil") -> PlantCategory.PALM_BONSAI
            q.contains("lampu") || q.contains("batu") || q.contains("koral") ||
                q.contains("stepping") || q.contains("paving") || q.contains("pijakan") -> PlantCategory.HARDSCAPE_LIGHTING
            else -> PlantCategory.SHRUB_PERDU
        }
    }

    fun spacingBawaan(kategori: PlantCategory): Int = when (kategori) {
        PlantCategory.GROUND_COVER -> 25
        PlantCategory.TREE_POHON -> 300
        PlantCategory.PALM_BONSAI -> 150
        PlantCategory.SHRUB_PERDU -> 40
        PlantCategory.HARDSCAPE_LIGHTING -> 0
    }

    fun densitasBawaan(kategori: PlantCategory): Int = when (kategori) {
        PlantCategory.GROUND_COVER -> 12
        PlantCategory.TREE_POHON -> 1
        PlantCategory.PALM_BONSAI -> 1
        PlantCategory.SHRUB_PERDU -> 4
        PlantCategory.HARDSCAPE_LIGHTING -> 2
    }

    /** Harga pasar Indonesia bawaan (IDR) bila AI tidak menyebut estimasi angka. */
    fun hargaPasarBawaan(kategori: PlantCategory): Long = when (kategori) {
        PlantCategory.GROUND_COVER -> 15_000L
        PlantCategory.SHRUB_PERDU -> 45_000L
        PlantCategory.TREE_POHON -> 450_000L
        PlantCategory.PALM_BONSAI -> 350_000L
        PlantCategory.HARDSCAPE_LIGHTING -> 120_000L
    }

    /** Ubah petunjuk kategori teks dari AI ke [PlantCategory], fallback heuristik. */
    fun parseKategoriHint(hint: String, fallbackTeks: String): PlantCategory {
        val h = hint.trim().uppercase()
        return when {
            h.contains("GROUND") -> PlantCategory.GROUND_COVER
            h.contains("TREE") || h.contains("POHON") -> PlantCategory.TREE_POHON
            h.contains("PALM") || h.contains("BONSAI") -> PlantCategory.PALM_BONSAI
            h.contains("HARDSCAPE") || h.contains("LIGHT") -> PlantCategory.HARDSCAPE_LIGHTING
            h.contains("SHRUB") || h.contains("PERDU") -> PlantCategory.SHRUB_PERDU
            else -> kategoriDariPrompt(fallbackTeks)
        }
    }

    private val KATA_KUNCI_TAMAN: Set<String> = setOf(
        "monstera", "pakis", "bambu", "bunga", "anggrek", "bougenville", "bugenvil",
        "agave", "philodendron", "calathea", "sirih", "melati", "mawar", "sakura",
        "cemara", "pinus", "beringin", "ketapang", "palem", "palm", "kamboja",
        "kaktus", "sukulen", "lumut", "rumput", "pohon", "semak", "perdu",
        "kolam", "batu", "lampu", "koral", "andesit", "teras", "pot",
        "fern", "moss", "ivy", "tree", "shrub", "flower", "stone", "lamp",
        "gravel", "bamboo", "bonsai", "heliconia", "caladium", "keladi",
        "sansevieria", "teratai", "lotus", "lavender", "rosemary", "zaitun",
        "olive", "asoka", "soka", "pinang", "pandan", "dracaena", "yucca",
        "sikas", "adenium", "anthurium", "anturium", "alocasia", "begonia",
        "lantana", "bromelia", "ficus", "tabebuya", "pule", "kenanga",
        "gardenia", "hydrangea", "hortensia", "krokot", "pacar", "puring",
        "hanjuang", "drasena", "kucai", "peperomia", "pisang", "calisia"
    )

    /** True bila nama menyebut elemen/tanaman taman nyata (Indonesia atau Inggris). */
    fun dikenaliSebagaiElemenTaman(nama: String): Boolean {
        val token = nama.lowercase().split(Regex("[^a-z]+")).filter { it.length >= 3 }
        return token.any { it in KATA_KUNCI_TAMAN }
    }

    /**
     * Buat entri katalog eksternal sementara: stok 0, needsAdminQuote true,
     * isInternal false. Tanpa harga (0) sehingga RAB menandainya menunggu
     * harga admin. Tanpa unduhan gambar apa pun.
     */
    fun buatEntriSementara(
        namaLatinInput: String,
        promptAsal: String = "",
        namaUmum: String? = null,
    ): PlantItem {
        val latin = normalisasiNamaLatin(namaLatinInput)
        val kategori = kategoriDariPrompt("$promptAsal $namaUmum $latin")
        val umum = namaUmum?.trim().takeUnless { it.isNullOrBlank() } ?: latin
        return PlantItem(
            id = idDariLatin(latin),
            botanicalName = latin,
            commonName = umum,
            category = kategori,
            priceIdr = 0L,
            currentStock = 0,
            densityPerSqm = densitasBawaan(kategori),
            spacingCm = spacingBawaan(kategori),
            sunlight = SunlightRequirement.PARTIAL_SHADE,
            floweringNotes = "Spesies luar inventori dari prompt",
            description = "Entri sementara dari prompt ($latin). Stok 0, " +
                "menunggu harga admin. Tanpa scraping, dibuat lokal dari prompt.",
            drawableResId = R.drawable.ic_plant_rombusa_mini,
            realPhotoResId = null,
            imageUrl = null,
            sampleCalculationTip = "Spesies luar inventori: menunggu penawaran admin",
            isInternalInventory = false,
            needsAdminQuote = true,
            externalSourceNote = "Entri sementara dari prompt, stok 0, " +
                "masuk antrean Sourcing Request admin SNS Nursery.",
        )
    }

    /**
     * Entri hasil desain AI luar katalog dengan harga pasar tentatif sehingga
     * langsung masuk total RAB tentatif menyesuaikan desain impian klien.
     */
    fun buatEntriTentatifAi(
        namaUmumInput: String,
        namaLatinInput: String = "",
        kategoriHint: String = "",
        estimasiHargaIdr: Long = 0L,
    ): PlantItem {
        val umum = namaUmumInput.trim().ifBlank { namaLatinInput.trim() }
        val latin = normalisasiNamaLatin(namaLatinInput).ifBlank {
            deteksiNamaLatin(umum) ?: umum
        }
        val kategori = parseKategoriHint(kategoriHint, "$umum $latin")
        val harga = if (estimasiHargaIdr > 0L) estimasiHargaIdr else hargaPasarBawaan(kategori)
        return PlantItem(
            id = idDariLatin(if (latin.isNotBlank()) latin else umum),
            botanicalName = latin,
            commonName = umum,
            category = kategori,
            priceIdr = harga,
            currentStock = 0,
            densityPerSqm = densitasBawaan(kategori),
            spacingCm = spacingBawaan(kategori),
            sunlight = SunlightRequirement.PARTIAL_SHADE,
            floweringNotes = "Tanaman hasil desain AI (estimasi tentatif)",
            description = "Tanaman dari visualisasi desain impian AI ($umum). " +
                "Harga bersifat tentatif menyesuaikan ukuran bibit dan survei lokasi.",
            drawableResId = R.drawable.ic_plant_rombusa_mini,
            realPhotoResId = null,
            imageUrl = null,
            sampleCalculationTip = "Estimasi harga tentatif berdasarkan desain taman AI",
            isInternalInventory = false,
            needsAdminQuote = false,
            externalSourceNote = "Harga tentatif desain AI (di luar stok katalog utama), " +
                "menyesuaikan desain impian klien dan hasil survei.",
        )
    }

    /**
     * Potongan prompt Inggris untuk referensi visual tanaman luar inventori.
     * Dipakai sebagai catatan render/gambar acuan, bukan unduhan.
     */
    fun bangunPromptVisual(namaLatin: String): String {
        val latin = normalisasiNamaLatin(namaLatin)
        return "Close-up reference planting of $latin, healthy nursery specimen " +
            "in polybag on neutral background, natural daylight, ultra-detailed " +
            "foliage, no people, no text, no watermark."
    }
}
