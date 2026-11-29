package com.snsnursery.landscapein.ai.render

/**
 * Satu gaya taman untuk fondasi render AI (bagian tak terblokir G1a).
 *
 * [promptRenderInggris] dioptimalkan untuk image-gen: selalu ultrarealistik dan
 * selalu memerintahkan model menjaga (preserve) geometri lahan, batas, jalur,
 * dan sudut pandang foto sumber. Setiap spesies ditulis bersama nama Latin dan
 * ciri pembedanya agar model tidak menukar spesies mirip (mis. Rumput Gajah
 * Mini Axonopus compressus yang berdaun pendek melebar seperti karpet dengan
 * Rumput Kucai Ophiopogon japonicus yang berumpun pita sempit hijau tua).
 * [paletTanamanIds] hanya berisi id spesies dari katalog
 * [com.snsnursery.landscapein.data.repository.SnsNurseryRepository] (internal maupun sourcing
 * eksternal) agar hasil render bisa dipetakan ke tanaman yang benar-benar dijual.
 *
 * @param biayaMinPerM2Idr estimasi bawah biaya tanam per m2 (IDR, tanpa jasa).
 * @param biayaMaksPerM2Idr estimasi atas biaya tanam per m2 (IDR, tanpa jasa).
 */
data class RenderStyleTemplate(
    val id: String,
    val namaIndonesia: String,
    val promptRenderInggris: String,
    val paletTanamanIds: List<String>,
    val biayaMinPerM2Idr: Long,
    val biayaMaksPerM2Idr: Long,
    val judulHasil: String = "",
    val subJudulHasil: String = ""
) {
    /** Kisaran biaya dalam format Indonesia, mis. "Rp 250 rb - Rp 450 rb/m2". */
    fun formatKisaranBiaya(): String =
        "Rp ${singkat(biayaMinPerM2Idr)} - Rp ${singkat(biayaMaksPerM2Idr)}/m2"

    private fun singkat(nilai: Long): String = when {
        nilai >= 1_000_000L && nilai % 1_000_000L == 0L -> "${nilai / 1_000_000} jt"
        nilai >= 1_000L && nilai % 1_000L == 0L -> "${nilai / 1_000} rb"
        else -> "%,d".format(nilai)
    }
}

/**
 * Paket data 8 gaya render. Single source of truth di kode; cermin JSON-nya
 * ada di `assets/render_templates.json` (seed untuk backend kelak).
 */
object RenderStyleTemplates {

    val ALL: List<RenderStyleTemplate> = listOf(
        RenderStyleTemplate(
            id = "minimalis",
            namaIndonesia = "Minimalis",
            promptRenderInggris = "Photorealistic ultrarealistic architectural garden visualization, preserve the exact plot geometry, boundaries, pathways and camera perspective of the source yard photo. Restyle planting as a minimalist tropical garden: flat low groundcover lawn, one sculptural tiered-canopy tree, one crisp hedge line, single warm garden uplight. Clean concrete edges, bright natural daylight, ultra-detailed foliage, no people, no text, no watermark.",
            paletTanamanIds = listOf("sns-gc-001", "sns-tr-001", "sns-sh-001", "sns-hd-001"),
            biayaMinPerM2Idr = 250_000L,
            biayaMaksPerM2Idr = 450_000L,
            judulHasil = "Rapi, lega, dan modern.",
            subJudulHasil = "Garis bersih dengan perawatan ringan."
        ),
        RenderStyleTemplate(
            id = "zen_jepang",
            namaIndonesia = "Zen Jepang",
            promptRenderInggris = "Photorealistic ultrarealistic Japanese zen garden render, preserve the exact plot geometry, walls, stepping path alignment and camera perspective of the source yard photo. Raked pale gravel with wavy rake lines, one gnarled old trunk as focal point, dark stepping stones in a staggered line, soft garden spotlights, edging tufts of dark arching grass. Overcast soft daylight, calm, ultra-detailed stone texture, no people, no text, no watermark.",
            paletTanamanIds = listOf("sns-pl-001", "sns-hd-002", "sns-hd-003", "sns-hd-001", "sns-sh-003", "ext-sp-005"),
            biayaMinPerM2Idr = 350_000L,
            biayaMaksPerM2Idr = 600_000L,
            judulHasil = "Tenang ala taman Jepang.",
            subJudulHasil = "Batu, kerikil, dan hijau seimbang."
        ),
        RenderStyleTemplate(
            id = "tropis_bali",
            namaIndonesia = "Tropis Bali",
            promptRenderInggris = "Photorealistic ultrarealistic Balinese resort garden render, preserve the exact plot geometry, boundaries and camera perspective of the source yard photo. Lush short-grass carpet, tall colorful palms at the corners, fragrant flowering cluster, white-blooming border shrubs, dark edging grass along the path, hidden warm garden uplights. Humid golden-hour glow, layered tropical foliage, no people, no text, no watermark.",
            paletTanamanIds = listOf("sns-gc-002", "sns-pl-002", "sns-pl-001", "sns-sh-002", "sns-hd-001", "ext-sp-005"),
            biayaMinPerM2Idr = 300_000L,
            biayaMaksPerM2Idr = 550_000L,
            judulHasil = "Taman tropis, versi ruangmu.",
            subJudulHasil = "Teduh, rimbun, dan mudah dirawat."
        ),
        RenderStyleTemplate(
            id = "jungle",
            namaIndonesia = "Jungle",
            promptRenderInggris = "Photorealistic ultrarealistic dense urban jungle garden render, preserve the exact plot geometry, walls and camera perspective of the source yard photo. Overlapping layers of tall palms, glossy shrubs, white-blooming mounds, striped arching ribbons, dark grass floor clumps beside bright carpet patches, foliage slightly overgrowing the edges. Dappled daylight through leaves, rich greens, high detail, no people, no text, no watermark.",
            paletTanamanIds = listOf("sns-pl-002", "sns-sh-001", "sns-sh-002", "sns-sh-003", "sns-gc-002", "ext-sp-005"),
            biayaMinPerM2Idr = 200_000L,
            biayaMaksPerM2Idr = 400_000L,
            judulHasil = "Hutan kota di halamanmu.",
            subJudulHasil = "Rimbun maksimal, teduh alami."
        ),
        RenderStyleTemplate(
            id = "mediterania",
            namaIndonesia = "Mediterania",
            promptRenderInggris = "Photorealistic ultrarealistic Mediterranean garden render, preserve the exact plot geometry, boundaries and camera perspective of the source yard photo. Golden flowering tree as focal point, drought-tolerant flowering groundcover, clipped shrub accents, pale gravel mulch beds. Hot dry-season sunlight, dusty warm tones, crisp shadows, no people, no text, no watermark.",
            paletTanamanIds = listOf("sns-tr-002", "sns-gc-001", "sns-sh-001", "sns-hd-002"),
            biayaMinPerM2Idr = 275_000L,
            biayaMaksPerM2Idr = 500_000L,
            judulHasil = "Hangat gaya Mediterania.",
            subJudulHasil = "Tahan panas, hemat air."
        ),
        RenderStyleTemplate(
            id = "modern_villa",
            namaIndonesia = "Modern Villa",
            promptRenderInggris = "Photorealistic ultrarealistic modern villa landscape render, preserve the exact plot geometry, facade lines, driveway edges and camera perspective of the source yard photo. Geometric grass panels edged with dark grass lines, symmetrical tiered-canopy trees, razor-trimmed hedges, fragrant flowering cluster flanking the entry, stone stepping slabs, recessed warm wall washers. Blue-hour evening light with landscape lighting on, luxurious, ultra-detailed, no people, no text, no watermark.",
            paletTanamanIds = listOf("sns-gc-002", "sns-tr-001", "sns-sh-001", "sns-hd-001", "sns-hd-003", "ext-sp-005", "sns-pl-001"),
            biayaMinPerM2Idr = 400_000L,
            biayaMaksPerM2Idr = 750_000L,
            judulHasil = "Mewah gaya vila modern.",
            subJudulHasil = "Simetris, terang, berkelas."
        ),
        RenderStyleTemplate(
            id = "kering_xeric",
            namaIndonesia = "Kering Xeric",
            promptRenderInggris = "Photorealistic ultrarealistic xeric drought-tolerant garden render, preserve the exact plot geometry, boundaries and camera perspective of the source yard photo. Flowering tree, sparse flowering groundcover patches, wide pale gravel fields, stepping stones, single warm garden spotlight. Harsh midday sun, water-wise, minimalist desert-tropical mix, no people, no text, no watermark.",
            paletTanamanIds = listOf("sns-tr-002", "sns-gc-001", "sns-hd-002", "sns-hd-003", "sns-hd-001"),
            biayaMinPerM2Idr = 150_000L,
            biayaMaksPerM2Idr = 300_000L,
            judulHasil = "Cantik tanpa banyak air.",
            subJudulHasil = "Hemat air, tetap hijau."
        ),
        RenderStyleTemplate(
            id = "kampung_asri",
            namaIndonesia = "Kampung Asri",
            promptRenderInggris = "Photorealistic ultrarealistic lush Indonesian village courtyard garden render, preserve the exact plot geometry, house walls and camera perspective of the source yard photo. Flowering golden tree, beloved village flowering tree near the terrace, yellow-flowering carpet, friendly shrubs and white-blooming bushes, dark edging grass along the terrace path, pale gravel sweep near the terrace. Soft morning light, nostalgic, lived-in, ultra-detailed, no people, no text, no watermark.",
            paletTanamanIds = listOf("sns-gc-001", "sns-tr-002", "sns-sh-001", "sns-sh-002", "sns-hd-002", "ext-sp-005", "sns-pl-001"),
            biayaMinPerM2Idr = 125_000L,
            biayaMaksPerM2Idr = 250_000L,
            judulHasil = "Asri khas kampung halaman.",
            subJudulHasil = "Akrab, rindang, penuh kenangan."
        )
    )

    /** Cari template berdasarkan id, atau null bila tidak dikenal. */
    fun byId(id: String): RenderStyleTemplate? = ALL.find { it.id == id }

    /**
     * Fase A: id khusus ikut-referensi. Bukan bagian paket 8 gaya (galeri
     * tetap 8 + tile upload), melainkan mode render yang mengikuti foto
     * referensi tanpa template eksplisit.
     */
    const val ID_IKUT_REFERENSI = "ikut-referensi"
    const val NAMA_IKUT_REFERENSI = "Ikut Referensi"

    /** True bila [id] adalah mode ikut-referensi. */
    fun isIkutReferensi(id: String?): Boolean = id == ID_IKUT_REFERENSI

    /** Kisaran biaya ikut-referensi: jujur mengikuti referensi, bukan angka. */
    fun kisaranIkutReferensi(): String = "Kisaran biaya mengikuti referensi"

    /**
     * Prompt Inggris ikut-referensi: terapkan gaya/material referensi ke
     * geometri lahan sumber yang wajib dijaga. Tanpa em-dash.
     */
    fun promptIkutReferensi(): String =
        "Photorealistic ultrarealistic garden visualization that follows the attached reference photo. " +
            "Apply the planting style, materials, colors and mood of the reference photo to the source yard, " +
            "while preserving the exact plot geometry, boundaries, pathways and camera perspective of the source yard photo. " +
            "Use natural daylight that matches the source photo, ultra-detailed foliage, " +
            "no people, no text, no watermark."
}
