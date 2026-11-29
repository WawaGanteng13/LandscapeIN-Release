package com.snsnursery.landscapein.data.repository

import com.snsnursery.landscapein.R
import com.snsnursery.landscapein.data.model.ClimateFilter
import com.snsnursery.landscapein.data.model.CommunityPost
import com.snsnursery.landscapein.data.model.EnvironmentType
import com.snsnursery.landscapein.data.model.GardenStyleTemplate
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.QuotationItem
import com.snsnursery.landscapein.data.model.QuotationSummary
import com.snsnursery.landscapein.data.model.SourcingRequest
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.data.model.WaterRequirement
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class SnsNurseryRepository {

    // MODE 1: PROPRIETARY INTERNAL DATABASE (SNS NURSERY FIXED PRICING & VERIFIED INVENTORY)
    private val internalInventory = mutableListOf(
        PlantItem(
            id = "sns-gc-001",
            botanicalName = "Arachis pintoi",
            commonName = "Kacang Hias (Pinto Peanut)",
            category = PlantCategory.GROUND_COVER,
            priceIdr = 7500L,
            currentStock = 850,
            densityPerSqm = 20, // 20 pcs per m2 -> 4-5 m2 = 80-100 pcs
            spacingCm = 20,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Berbunga kuning cerah sepanjang tahun",
            description = "Penutup tanah legum premium pengikat nitrogen. Tahan panas terik, minim gulma, dan berbunga kuning keemasan setiap pagi.",
            drawableResId = R.drawable.ic_plant_arachis_pintoi,
            realPhotoResId = R.drawable.real_arachis_pintoi,
            sampleCalculationTip = "Kebutuhan standar: 80 - 100 pcs untuk lahan 4 - 5 m² (jarak tanam 20 cm)",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-gc-002",
            botanicalName = "Axonopus compressus cv. dwarf",
            commonName = "Rumput Gajah Mini",
            category = PlantCategory.GROUND_COVER,
            priceIdr = 35000L, // per m2 slab
            currentStock = 1200,
            densityPerSqm = 1,
            spacingCm = 0,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.MODERATE,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = false,
            floweringNotes = "Karpet hijau pekat lembut",
            description = "Rumput taman terpopuler untuk rumah modern minimalis. Tekstur daun pendek, padat, dan tidak cepat memanjang.",
            drawableResId = R.drawable.ic_plant_rumput_gajah,
            realPhotoResId = R.drawable.real_rumput_gajah,
            sampleCalculationTip = "Kebutuhan: 1 slab m² per 1 m² area tanam bersih",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-tr-001",
            botanicalName = "Terminalia mantaly",
            commonName = "Ketapang Kencana Pagoda",
            category = PlantCategory.TREE_POHON,
            priceIdr = 1750000L,
            currentStock = 24,
            densityPerSqm = 1,
            spacingCm = 350,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Tajuk bertingkat arsitektural",
            description = "Pohon peneduh tropis dengan tajuk mendatar bertingkat menyerupai pagoda. Sangat anggun untuk halaman depan modern.",
            drawableResId = R.drawable.ic_plant_ketapang_kencana,
            realPhotoResId = R.drawable.real_ketapang_kencana,
            sampleCalculationTip = "Focal point: 1-2 pohon untuk halaman depan 20 - 50 m²",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-tr-002",
            botanicalName = "Handroanthus chrysotrichus",
            commonName = "Tabebuya Kuning",
            category = PlantCategory.TREE_POHON,
            priceIdr = 1450000L,
            currentStock = 18,
            densityPerSqm = 1,
            spacingCm = 300,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Bunga terompet kuning serentak di akhir kemarau",
            description = "Pohon sakura tropis berdaun rimbun dan berbunga kuning spektakuler. Tahan kekeringan dan tahan panas terik perkotaan.",
            drawableResId = R.drawable.ic_plant_tabebuya,
            realPhotoResId = R.drawable.real_tabebuya,
            sampleCalculationTip = "Focal tree: 1 pohon di sudut pandang utama taman",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-sh-001",
            botanicalName = "Syzygium myrtifolium",
            commonName = "Pucuk Merah",
            category = PlantCategory.SHRUB_PERDU,
            priceIdr = 38000L,
            currentStock = 420,
            densityPerSqm = 4,
            spacingCm = 40,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.MODERATE,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Pucuk daun muda merah menyala",
            description = "Semak tegak yang sangat populer sebagai pagar hidup atau aksen pembatas dinding. Warna pucuk merah semakin pekat di bawah matahari penuh.",
            drawableResId = R.drawable.ic_plant_pucuk_merah,
            realPhotoResId = R.drawable.real_pucuk_merah,
            sampleCalculationTip = "Untuk pagar pembatas: 2-3 bibit per meter lari",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-pl-001",
            botanicalName = "Plumeria rubra (Fossil Trunk)",
            commonName = "Kamboja Fosil Eksotis",
            category = PlantCategory.PALM_BONSAI,
            priceIdr = 3500000L,
            currentStock = 12,
            densityPerSqm = 1,
            spacingCm = 200,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Bunga harum putih-kuning klasik",
            description = "Kamboja fosil berusia puluhan tahun dengan lekukan batang bernilai seni tinggi. Cocok untuk taman villa resort tropis.",
            drawableResId = R.drawable.ic_plant_kamboja_fosil,
            realPhotoResId = R.drawable.real_kamboja_fosil,
            sampleCalculationTip = "Aksen utama: 1 pohon di atas gundukan rumput / batu koral",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-pl-002",
            botanicalName = "Cyrtostachys renda",
            commonName = "Palem Merah",
            category = PlantCategory.PALM_BONSAI,
            priceIdr = 650000L,
            currentStock = 35,
            densityPerSqm = 1,
            spacingCm = 150,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.HIGH,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = false,
            floweringNotes = "Pelepah merah cerah mencolok",
            description = "Palem rumpun endemik dengan pelepah merah darah mengkilap. Memberikan kesan mewah dan tropis pada sudut taman dan kolam.",
            drawableResId = R.drawable.ic_plant_palem_merah,
            realPhotoResId = R.drawable.real_palem_merah,
            sampleCalculationTip = "1-2 rumpun untuk sudut dinding atau samping gerbang",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-sh-002",
            botanicalName = "Tabernaemontana corymbosa",
            commonName = "Rombusa Mini",
            category = PlantCategory.SHRUB_PERDU,
            priceIdr = 15000L,
            currentStock = 310,
            densityPerSqm = 9,
            spacingCm = 30,
            sunlight = SunlightRequirement.PARTIAL_SHADE,
            waterNeed = WaterRequirement.MODERATE,
            environment = EnvironmentType.VERSATILE,
            droughtTolerant = true,
            floweringNotes = "Bunga putih bintang wangi lembut",
            description = "Semak bulat kompak dengan daun hijau mengkilap dan bunga putih mungil. Rapi untuk pembatas jalan setapak dan border taman.",
            drawableResId = R.drawable.ic_plant_rombusa_mini,
            realPhotoResId = R.drawable.real_pucuk_merah,
            sampleCalculationTip = "Kebutuhan border: 9 pcs per 1 m² atau 3 pcs per meter lari",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-sh-003",
            botanicalName = "Chlorophytum comosum",
            commonName = "Lili Paris Variegata",
            category = PlantCategory.SHRUB_PERDU,
            priceIdr = 12000L,
            currentStock = 280,
            densityPerSqm = 12,
            spacingCm = 25,
            sunlight = SunlightRequirement.SHADE,
            waterNeed = WaterRequirement.MODERATE,
            environment = EnvironmentType.INDOOR_SEMI,
            droughtTolerant = false,
            floweringNotes = "Pita daun hijau bergaris putih krem",
            description = "Tanaman pembatas tepian dengan daun melengkung pita segar. Memberikan kontras terang pada batas taman dan pot semi-indoor.",
            drawableResId = R.drawable.ic_plant_lili_paris,
            realPhotoResId = R.drawable.real_arachis_pintoi,
            sampleCalculationTip = "Kebutuhan tepian: 4 pcs per meter lari",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-hd-001",
            botanicalName = "Spotlight Warm White 12W IP65",
            commonName = "Lampu Sorot Taman LED",
            category = PlantCategory.HARDSCAPE_LIGHTING,
            priceIdr = 185000L,
            currentStock = 150,
            densityPerSqm = 1,
            spacingCm = 250,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Suhu warna 3000K Warm Gold",
            description = "Lampu tembak lanskap tahan cuaca untuk menyorot batang pohon, kamboja fosil, atau dinding tekstur di malam hari.",
            drawableResId = R.drawable.ic_plant_lampu_taman,
            realPhotoResId = R.drawable.real_lampu_taman,
            sampleCalculationTip = "1 unit per pohon utama atau 1 unit tiap 3 meter dinding",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-hd-002",
            botanicalName = "Batu Koral Alor Putih (20kg)",
            commonName = "Batu Koral Putih Mulsa",
            category = PlantCategory.HARDSCAPE_LIGHTING,
            priceIdr = 65000L,
            currentStock = 220,
            densityPerSqm = 2,
            spacingCm = 0,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Batu alam bulat licin putih gading",
            description = "Batu koral mulsa penutup tanah kering di sekitar stepping stone dan bawah pohon fosil. Menjaga kelembapan dan mencegah lumut.",
            drawableResId = R.drawable.ic_plant_batu_koral,
            sampleCalculationTip = "Kebutuhan: 1,5 - 2 karung untuk 1 m² tebal 3 cm",
            isInternalInventory = true,
            needsAdminQuote = false
        ),
        PlantItem(
            id = "sns-hd-003",
            botanicalName = "Batu Andesit Bakar 30x60 cm",
            commonName = "Stepping Stone Andesit",
            category = PlantCategory.HARDSCAPE_LIGHTING,
            priceIdr = 75000L,
            currentStock = 180,
            densityPerSqm = 3,
            spacingCm = 40,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Permukaan bakar anti-selip abu alami",
            description = "Pijakan kaki alami untuk melintasi rumput atau taburan batu koral. Alur visual elegan tanpa merusak rumput.",
            drawableResId = R.drawable.ic_plant_stepping_stone,
            sampleCalculationTip = "Kebutuhan: 1 keping tiap langkah (jarak as 50-60 cm)",
            isInternalInventory = true,
            needsAdminQuote = false
        )
    )

    // MODE 2: EXTERNAL SPECIES CATALOG (REFERENSI GOOGLE & EXTERNAL SPECIES - SOURCING REQUEST)
    private val externalSpeciesCatalog = mutableListOf(
        PlantItem(
            id = "ext-sp-001",
            botanicalName = "Streblus asper (Bonsai)",
            commonName = "Bonsai Serut Taman",
            category = PlantCategory.PALM_BONSAI,
            priceIdr = 0L, // Belum ada harga tetap - Menunggu Penawaran Admin
            currentStock = 0,
            densityPerSqm = 1,
            spacingCm = 200,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Karakter batang berlekuk klasik",
            description = "Pohon bonsai serut endemik berkarakter kuat untuk taman bergaya Jepang atau tropis kontemporer. Memerlukan penawaran khusus.",
            drawableResId = R.drawable.ic_plant_kamboja_fosil,
            sampleCalculationTip = "Focal plant bernilai seni tinggi",
            isInternalInventory = false,
            needsAdminQuote = true,
            externalSourceNote = "Spesies referensi eksternal. Otomatis masuk antrean Sourcing Request admin SNS Nursery."
        ),
        PlantItem(
            id = "ext-sp-002",
            botanicalName = "Cycas revoluta",
            commonName = "Pakis Haji / Palem Sikas",
            category = PlantCategory.PALM_BONSAI,
            priceIdr = 0L,
            currentStock = 0,
            densityPerSqm = 1,
            spacingCm = 150,
            sunlight = SunlightRequirement.FULL_SUN,
            waterNeed = WaterRequirement.LOW,
            environment = EnvironmentType.OUTDOOR,
            droughtTolerant = true,
            floweringNotes = "Daun kaku simetris purba",
            description = "Tanaman prasejarah dengan formasi daun melingkar sempurna. Pertumbuhan lambat dan bernilai investasi tinggi.",
            drawableResId = R.drawable.ic_plant_palem_merah,
            sampleCalculationTip = "Aksen soliter di sudut taman kering",
            isInternalInventory = false,
            needsAdminQuote = true,
            externalSourceNote = "Spesies luar stok internal. Masuk Sourcing Request verifikasi nursery mitra."
        ),
        PlantItem(
            id = "ext-sp-003",
            botanicalName = "Philodendron bipinnatifidum",
            commonName = "Philodendron Selloum (Jari)",
            category = PlantCategory.SHRUB_PERDU,
            priceIdr = 0L,
            currentStock = 0,
            densityPerSqm = 2,
            spacingCm = 80,
            sunlight = SunlightRequirement.PARTIAL_SHADE,
            waterNeed = WaterRequirement.HIGH,
            environment = EnvironmentType.INDOOR_SEMI,
            droughtTolerant = false,
            floweringNotes = "Daun menjari besar rimbun",
            description = "Aroid tropis eksotis berdaun lebar mengkilap untuk sudut teduh dekat dinding atau inner courtyard berkanopi.",
            drawableResId = R.drawable.ic_plant_rombusa_mini,
            sampleCalculationTip = "Kebutuhan: 2-3 rumpun per area teduh",
            isInternalInventory = false,
            needsAdminQuote = true,
            externalSourceNote = "Pengadaan khusus via jaringan petani tanaman koleksi SNS."
        ),
        PlantItem(
            id = "ext-sp-004",
            botanicalName = "Dypsis lutescens",
            commonName = "Palem Kuning Tropis",
            category = PlantCategory.PALM_BONSAI,
            priceIdr = 0L,
            currentStock = 0,
            densityPerSqm = 1,
            spacingCm = 120,
            sunlight = SunlightRequirement.PARTIAL_SHADE,
            waterNeed = WaterRequirement.MODERATE,
            environment = EnvironmentType.VERSATILE,
            droughtTolerant = true,
            floweringNotes = "Rumpun batang kekuningan lembut",
            description = "Palem rumpun sejuk yang sangat efektif mereduksi panas dinding dan menyaring debu perkotaan.",
            drawableResId = R.drawable.ic_plant_palem_merah,
            sampleCalculationTip = "Pembatas perimeter dinding pagar",
            isInternalInventory = false,
            needsAdminQuote = true,
            externalSourceNote = "Pemesanan via petani mitra Bogor & Sukabumi."
        ),
        // U3: Rumput Kucai (mondo grass) sebagai pembeda Rumput Gajah Mini.
        // Daunnya rumpun sempit melengkung hijau tua, bukan karpet selebar
        // Axonopus compressus. Item EKSTERNAL via pola sourcing: tanpa harga
        // dan stok karangan (price 0, stok 0, needsAdminQuote true).
        PlantItem(
            id = "ext-sp-005",
            botanicalName = "Ophiopogon japonicus",
            commonName = "Rumput Kucai (Mondo Grass)",
            category = PlantCategory.GROUND_COVER,
            priceIdr = 0L,
            currentStock = 0,
            densityPerSqm = 12,
            spacingCm = 25,
            sunlight = SunlightRequirement.PARTIAL_SHADE,
            waterNeed = WaterRequirement.MODERATE,
            environment = EnvironmentType.VERSATILE,
            droughtTolerant = false,
            floweringNotes = "Rumpun hijau tua melengkung, bunga ungu kecil",
            description = "Rumput hias rumpun berdaun pita sempit hijau tua untuk lis tepian stepping stone dan bawah pohon. Berbeda dari Rumput Gajah Mini yang berdaun pendek melebar seperti karpet.",
            drawableResId = R.drawable.ic_plant_rumput_gajah,
            realPhotoResId = null,
            sampleCalculationTip = "Kebutuhan lis tepian: 12 rumpun per 1 m2",
            isInternalInventory = false,
            needsAdminQuote = true,
            externalSourceNote = "Spesies referensi eksternal. Otomatis masuk antrean Sourcing Request admin SNS Nursery."
        )
    )

    // SOURCING REQUESTS STORE (Untuk Business Admin SNS Nursery & SaaS Tenants)
    private val sourcingRequests = mutableListOf(
        SourcingRequest(
            id = "SR-2026-081",
            speciesName = "Bonsai Serut Taman",
            botanicalName = "Streblus asper",
            clientName = "Bpk. Hendra Gunawan",
            clientPhone = "0812-9876-5432",
            quantityRequested = 1,
            status = "MENUNGGU_REVIEW_ADMIN",
            quotedPriceIdr = 0L,
            requestDate = "09 Nov 2026"
        ),
        SourcingRequest(
            id = "SR-2026-079",
            speciesName = "Pakis Haji Sikas",
            botanicalName = "Cycas revoluta",
            clientName = "Ibu Maya Santoso",
            clientPhone = "0811-2345-6789",
            quantityRequested = 2,
            status = "DISETUJUI_DENGAN_HARGA",
            quotedPriceIdr = 1850000L,
            requestDate = "07 Nov 2026"
        )
    )

    // STYLE MATCHING TEMPLATES
    private val styleTemplates = listOf(
        GardenStyleTemplate(
            id = "style_zen",
            name = "Japanese Zen Garden",
            subtitle = "Ketenangan Alami & Garis Minimalis",
            description = "Kombinasi batu koral mulsa, stepping stone andesit teratur, kamboja fosil berkarakter, dan lampu sorot warm.",
            colorAccentHex = 0xFF6C757D,
            recommendedPlantIds = listOf("sns-pl-001", "sns-hd-002", "sns-hd-003", "sns-hd-001", "sns-sh-003"),
            defaultGroundCoverId = "sns-hd-002",
            defaultFocalTreeId = "sns-pl-001"
        ),
        GardenStyleTemplate(
            id = "style_tropical",
            name = "Tropical Villa Resort",
            subtitle = "Lush Hijau, Palem & Bunga Harum",
            description = "Sentuhan resort Bali dengan rumput gajah mini, palem merah, kamboja fosil harum, dan rombusa berbunga bintang.",
            colorAccentHex = 0xFF2D6A4F,
            recommendedPlantIds = listOf("sns-gc-002", "sns-pl-002", "sns-pl-001", "sns-sh-002", "sns-hd-001"),
            defaultGroundCoverId = "sns-gc-002",
            defaultFocalTreeId = "sns-pl-001"
        ),
        GardenStyleTemplate(
            id = "style_modern",
            name = "Modern Architectural Minimalist",
            subtitle = "Karpet Kuning Arachis & Pagoda Bertingkat",
            description = "Desain kontemporer tajam dengan Arachis pintoi, tajuk bertingkat Ketapang Kencana, dan aksen Pucuk Merah rapi.",
            colorAccentHex = 0xFF1B4D3E,
            recommendedPlantIds = listOf("sns-gc-001", "sns-tr-001", "sns-sh-001", "sns-hd-001"),
            defaultGroundCoverId = "sns-gc-001",
            defaultFocalTreeId = "sns-tr-001"
        ),
        GardenStyleTemplate(
            id = "style_mediterranean",
            name = "Mediterranean Xeric Garden",
            subtitle = "Hemat Air, Tahan Panas & Tabebuya",
            description = "Taman tahan kemarau perkotaan dengan Tabebuya Kuning sakura tropis, batu koral, dan Arachis pintoi legum.",
            colorAccentHex = 0xFFBC6C25,
            recommendedPlantIds = listOf("sns-tr-002", "sns-gc-001", "sns-sh-001", "sns-hd-002"),
            defaultGroundCoverId = "sns-gc-001",
            defaultFocalTreeId = "sns-tr-002"
        )
    )

    // COMMUNITY GALLERY POSTS (PRE-MODERATED, NO FREE-FORM TEXT INPUT TO PREVENT CONTACT SHARING)
    private val communityPosts = mutableListOf(
        CommunityPost(
            id = "post-001",
            title = "Taman Depan Modern Cluster Pine Forest",
            designerName = "Reza Pratama",
            companyBadge = "LandscapeIN",
            styleName = "Modern Architectural Minimalist",
            areaSqm = 12.0f,
            backgroundType = "modern_front",
            plantNames = listOf("Arachis pintoi", "Ketapang Kencana", "Pucuk Merah", "Spotlight LED 3000K"),
            likesCount = 142,
            datePosted = "2 hari yang lalu",
            userReaction = "Inspiratif",
            preApprovedComments = listOf(
                "Komposisi tanaman sangat proporsional dengan fasad rumah",
                "Pilihan ground cover Arachis pintoi membuat halaman cerah",
                "Pencahayaan malam sangat mewah dan dramatis"
            )
        ),
        CommunityPost(
            id = "post-002",
            title = "Inner Courtyard Villa Seminyak Sanctuary",
            designerName = "Bima Arch-Landscape",
            companyBadge = "Mitra SaaS Kontraktor",
            styleName = "Tropical Villa Resort",
            areaSqm = 16.5f,
            backgroundType = "tropical_patio",
            plantNames = listOf("Kamboja Fosil", "Palem Merah", "Rumput Gajah Mini", "Batu Koral Putih"),
            likesCount = 98,
            datePosted = "5 hari yang lalu",
            userReaction = null,
            preApprovedComments = listOf(
                "Nuansa resort tropis sangat terasa alami",
                "Gradasi batu koral dan rumput sangat bersih",
                "Karakter batang kamboja fosil sangat eksotis"
            )
        ),
        CommunityPost(
            id = "post-003",
            title = "Zen Dry Garden Sudut Rooftop Cafe",
            designerName = "SNS Studio Tim Bandung",
            companyBadge = "LandscapeIN",
            styleName = "Japanese Zen Garden",
            areaSqm = 8.0f,
            backgroundType = "modern_front",
            plantNames = listOf("Kamboja Fosil", "Stepping Stone Andesit", "Batu Koral Alor", "Lili Paris"),
            likesCount = 76,
            datePosted = "1 minggu yang lalu",
            userReaction = null,
            preApprovedComments = listOf(
                "Pola stepping stone sangat rapi dan fungsional",
                "Taman hemat air yang sangat mudah dirawat"
            )
        )
    )

    // API METHODS

    fun getAllInternalPlants(): List<PlantItem> = internalInventory

    fun getAllExternalSpecies(): List<PlantItem> = externalSpeciesCatalog

    fun getAllPlants(): List<PlantItem> = internalInventory + externalSpeciesCatalog

    fun getPlantById(id: String): PlantItem? {
        return internalInventory.find { it.id == id } ?: externalSpeciesCatalog.find { it.id == id }
    }

    fun getStyleTemplates(): List<GardenStyleTemplate> = styleTemplates

    fun getCommunityPosts(): List<CommunityPost> = communityPosts

    fun getSourcingRequests(): List<SourcingRequest> = sourcingRequests

    fun addSourcingRequest(
        species: PlantItem,
        clientName: String,
        clientPhone: String,
        qty: Int
    ): SourcingRequest {
        val newReq = SourcingRequest(
            id = "SR-${UUID.randomUUID().toString().take(6).uppercase()}",
            speciesName = species.commonName,
            botanicalName = species.botanicalName,
            clientName = clientName,
            clientPhone = clientPhone,
            quantityRequested = max(1, qty),
            status = "MENUNGGU_REVIEW_ADMIN",
            quotedPriceIdr = 0L,
            requestDate = "Hari ini"
        )
        sourcingRequests.add(0, newReq)
        return newReq
    }

    fun updateSourcingRequestStatus(requestId: String, newStatus: String, quotedPrice: Long = 0L) {
        val idx = sourcingRequests.indexOfFirst { it.id == requestId }
        if (idx != -1) {
            val req = sourcingRequests[idx]
            sourcingRequests[idx] = req.copy(status = newStatus, quotedPriceIdr = quotedPrice)
        }
    }

    fun updateInternalPrice(plantId: String, newPriceIdr: Long, newStock: Int) {
        val idx = internalInventory.indexOfFirst { it.id == plantId }
        if (idx != -1) {
            val old = internalInventory[idx]
            internalInventory[idx] = old.copy(priceIdr = newPriceIdr, currentStock = newStock)
        }
    }

    /**
     * Fase A: daftarkan entri sementara tanaman luar inventori dari prompt
     * (stok 0, needsAdminQuote). Idempotent per id: id yang sudah ada
     * (internal maupun eksternal) dikembalikan apa adanya agar tidak ganda.
     */
    fun daftarkanTanamanLuarSementara(plant: PlantItem): PlantItem {
        val ada = getPlantById(plant.id)
        if (ada != null) return ada
        externalSpeciesCatalog.add(plant)
        return plant
    }

    /**
     * Daftarkan atau perbarui tanaman hasil identifikasi desain AI (di luar
     * katalog internal) agar harga tentatifnya terbaca di RAB, kanvas, dan proposal.
     */
    fun upsertTanamanAi(plant: PlantItem): PlantItem {
        val internal = internalInventory.find { it.id == plant.id }
        if (internal != null) return internal
        val idx = externalSpeciesCatalog.indexOfFirst { it.id == plant.id }
        if (idx != -1) {
            externalSpeciesCatalog[idx] = plant
        } else {
            externalSpeciesCatalog.add(plant)
        }
        return plant
    }

    fun reactToCommunityPost(postId: String, reaction: String) {
        val idx = communityPosts.indexOfFirst { it.id == postId }
        if (idx != -1) {
            val post = communityPosts[idx]
            val isSame = post.userReaction == reaction
            communityPosts[idx] = post.copy(
                userReaction = if (isSame) null else reaction,
                likesCount = if (isSame) post.likesCount - 1 else post.likesCount + 1
            )
        }
    }

    fun addPreApprovedComment(postId: String, comment: String) {
        val idx = communityPosts.indexOfFirst { it.id == postId }
        if (idx != -1) {
            val post = communityPosts[idx]
            communityPosts[idx] = post.copy(
                preApprovedComments = post.preApprovedComments + comment
            )
        }
    }

    fun filterPlants(
        isInternalOnly: Boolean = true,
        category: PlantCategory? = null,
        climateFilter: ClimateFilter = ClimateFilter.ALL,
        environmentFilter: EnvironmentType? = null,
        searchQuery: String = ""
    ): List<PlantItem> {
        val baseList = if (isInternalOnly) internalInventory else externalSpeciesCatalog
        return baseList.filter { plant ->
            val matchesCategory = category == null || plant.category == category
            val matchesEnvironment = environmentFilter == null || plant.environment == environmentFilter || plant.environment == EnvironmentType.VERSATILE
            val matchesClimate = when (climateFilter) {
                ClimateFilter.ALL -> true
                ClimateFilter.FULL_SUN -> plant.sunlight == SunlightRequirement.FULL_SUN
                ClimateFilter.PARTIAL_SHADE -> plant.sunlight == SunlightRequirement.PARTIAL_SHADE || plant.sunlight == SunlightRequirement.SHADE
                ClimateFilter.DROUGHT_TOLERANT -> plant.droughtTolerant
            }
            val matchesQuery = searchQuery.isBlank() ||
                plant.botanicalName.contains(searchQuery, ignoreCase = true) ||
                plant.commonName.contains(searchQuery, ignoreCase = true) ||
                plant.description.contains(searchQuery, ignoreCase = true)

            matchesCategory && matchesEnvironment && matchesClimate && matchesQuery
        }
    }

    fun calculateQuantityForArea(plant: PlantItem, areaSqm: Float): Int {
        val baseQuantity = (areaSqm * plant.densityPerSqm).roundToInt()
        return max(1, baseQuantity)
    }

    /**
     * Perhitungan RAB dengan dukungan harga katalog resmi maupun estimasi harga
     * pasar tentatif untuk tanaman hasil desain impian AI di luar katalog.
     * Item tanpa estimasi harga (needsAdminQuote = true atau priceIdr <= 0) tetap
     * ditandai `isSourcingRequest = true`.
     */
    fun calculateQuotation(
        placedElements: List<PlacedElement>,
        areaSqm: Float,
        includeInstallation: Boolean = true,
        includeSoilCompost: Boolean = true,
        includeDrainage: Boolean = true,
        tenantMarginMultiplier: Float = 1.0f,
        extraGroupedCounts: Map<String, Int> = emptyMap(),
        plantFallbackLookup: (String) -> PlantItem? = { null }
    ): QuotationSummary {
        val groupedCounts = mutableMapOf<String, Int>()
        val placedPlantFallback = mutableMapOf<String, PlantItem>()
        placedElements.forEach { element ->
            placedPlantFallback[element.plant.id] = element.plant
            val current = groupedCounts.getOrDefault(element.plant.id, 0)
            val multiplier = if (element.plant.category == PlantCategory.GROUND_COVER) {
                calculateQuantityForArea(element.plant, areaSqm * (0.4f * element.scale))
            } else {
                1
            }
            groupedCounts[element.plant.id] = current + multiplier
        }
        if (placedElements.isEmpty() && extraGroupedCounts.isNotEmpty()) {
            extraGroupedCounts.forEach { (plantId, qty) ->
                if (qty > 0) {
                    groupedCounts[plantId] = (groupedCounts[plantId] ?: 0) + qty
                }
            }
        }

        var pendingExternalCount = 0
        var tentativeAiCount = 0
        val items = groupedCounts.mapNotNull { (plantId, qty) ->
            val plant = getPlantById(plantId)
                ?: placedPlantFallback[plantId]
                ?: plantFallbackLookup(plantId)
                ?: return@mapNotNull null
            val isPendingPrice = plant.needsAdminQuote || plant.priceIdr <= 0L
            val isTentativeAi = !plant.isInternalInventory && !isPendingPrice
            if (isPendingPrice) {
                pendingExternalCount += qty
            }
            if (isTentativeAi) {
                tentativeAiCount += qty
            }
            val finalUnitPrice = if (isPendingPrice) 0L else (plant.priceIdr * tenantMarginMultiplier).toLong()
            QuotationItem(
                plant = plant,
                quantity = qty,
                unitPrice = finalUnitPrice,
                subtotal = finalUnitPrice * qty,
                isSourcingRequest = isPendingPrice,
                isAiTentative = isTentativeAi
            )
        }

        val totalPlantCost = items.sumOf { it.subtotal }
        val laborRatePerSqm = (45000L * tenantMarginMultiplier).toLong()
        val soilCompostRatePerSqm = (35000L * tenantMarginMultiplier).toLong()
        val drainageRatePerSqm = (25000L * tenantMarginMultiplier).toLong()

        val effectiveArea = max(2f, areaSqm)
        val installationLaborCost = if (includeInstallation) (effectiveArea * laborRatePerSqm).toLong() else 0L
        val soilAndCompostCost = if (includeSoilCompost) (effectiveArea * soilCompostRatePerSqm).toLong() else 0L
        val drainageLayerCost = if (includeDrainage) (effectiveArea * drainageRatePerSqm).toLong() else 0L

        val grandTotal = totalPlantCost + installationLaborCost + soilAndCompostCost + drainageLayerCost
        val estimatedDays = max(1, (effectiveArea / 10f).roundToInt() + 1)

        return QuotationSummary(
            items = items,
            totalPlantCost = totalPlantCost,
            installationLaborCost = installationLaborCost,
            soilAndCompostCost = soilAndCompostCost,
            drainageLayerCost = drainageLayerCost,
            grandTotal = grandTotal,
            estimatedDays = estimatedDays,
            pendingExternalItemsCount = pendingExternalCount,
            tentativeAiItemsCount = tentativeAiCount
        )
    }
}
