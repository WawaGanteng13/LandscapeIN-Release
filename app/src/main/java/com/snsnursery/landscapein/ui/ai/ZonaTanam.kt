package com.snsnursery.landscapein.ui.ai

import java.util.UUID
import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * Fase A: RAB polygon multi-zona.
 *
 * Perluasan AreaTanam satu polygon menjadi daftar zona berlabel guna
 * (tanam/rumput/paving/kolam). Luas efektif per zona = luas manual x fraksi
 * polygon zona. Jumlah tanaman memakai pola segitiga (bagi 0,866) dari
 * spacing katalog SNS; volume media = luas x tebal lapisan lalu konversi ke
 * karung; rumput dihitung per m2; edging dihitung per meter keliling.
 *
 * Murni Kotlin/JVM: tanpa Android, tanpa jaringan, tanpa kunci.
 * Semua string memakai tanda hubung biasa (-) dan tanpa em-dash.
 */
enum class GunaZona(val label: String) {
    TANAM("Tanam"),
    RUMPUT("Rumput"),
    PAVING("Paving"),
    KOLAM("Kolam");

    companion object {
        fun dariNama(nama: String?): GunaZona? {
            if (nama.isNullOrBlank()) return null
            return values().firstOrNull { it.label.equals(nama.trim(), ignoreCase = true) }
        }
    }
}

data class ZonaTanam(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Zona 1",
    val guna: GunaZona = GunaZona.TANAM,
    val polygon: List<TitikAreaTanam> = emptyList(),
    /** Id katalog SNS untuk zona TANAM (mis. "sns-gc-001"). Null = spacing bawaan. */
    val plantId: String? = null,
    /** Tebal media tanam override dalam cm. Null = tebal bawaan per guna. */
    val tebalMediaCm: Float? = null,
)

data class RabZonaItem(
    val zonaId: String,
    val labelZona: String,
    val guna: GunaZona,
    val luasSqm: Float,
    /** Jumlah tanaman (TANAM: pola segitiga, RUMPUT: slab per m2, lain: 0). */
    val jumlahTanaman: Int,
    val satuanTanaman: String,
    val volumeMediaM3: Float,
    val karungMedia: Int,
    val panjangEdgingM: Float,
    val biayaMaterial: Long,
    val catatan: String,
    /** True bila harga tanaman menunggu admin (stok 0, eksternal). */
    val menungguHargaAdmin: Boolean = false,
)

object RabZonaCalculator {

    /** Faktor pola tanam segitiga (sin 60 derajat). */
    const val SEGITIGA_SIN60 = 0.866f

    /** Tebal media tanam bawaan per guna (meter). Paving/kolam tidak memakai media. */
    const val TEBAL_TANAM_M = 0.08f
    const val TEBAL_RUMPUT_M = 0.05f

    /** Volume satu karung media (m3). */
    const val ISI_KARUNG_M3 = 0.05f

    /** Spacing bawaan (cm) bila zona TANAM tanpa plantId atau spacing tak dikenal. */
    const val SPACING_BAWAAN_CM = 30

    const val HARGA_RUMPUT_PER_M2 = 35_000L
    const val HARGA_PAVING_PER_M2 = 250_000L
    const val HARGA_KOLAM_PER_M2 = 500_000L
    const val HARGA_EDGING_PER_M = 45_000L
    const val HARGA_MEDIA_PER_KARUNG = 35_000L

    /** Keliling polygon dalam satuan rasio (0..1). Kurang dari 3 titik = 0. */
    fun kelilingRasio(polygon: List<TitikAreaTanam>): Float {
        if (polygon.size < 3) return 0f
        var jumlah = 0f
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            if (!a.xRatio.isFinite() || !a.yRatio.isFinite() ||
                !b.xRatio.isFinite() || !b.yRatio.isFinite()
            ) return 0f
            val dx = b.xRatio - a.xRatio
            val dy = b.yRatio - a.yRatio
            jumlah += sqrt(dx * dx + dy * dy)
        }
        return jumlah
    }

    /**
     * Keliling polygon dalam meter. Bingkai foto rasio 1x1 dipetakan ke lahan
     * persegi sisi akar(luas manual), jadi keliling meter = keliling rasio x
     * akar(luas manual). Asumsi didokumentasikan agar estimasi edging teruji.
     */
    fun kelilingMeter(polygon: List<TitikAreaTanam>, luasManualSqm: Float): Float {
        if (!luasManualSqm.isFinite() || luasManualSqm <= 0f) return 0f
        return kelilingRasio(polygon) * sqrt(luasManualSqm)
    }

    /** Luas efektif zona (m2) = luas manual x fraksi polygon. Null bila tak valid. */
    fun luasEfektifZona(polygon: List<TitikAreaTanam>, luasManualSqm: Float): Float? =
        AreaTanamHelper.luasEfektifSqm(polygon, luasManualSqm)

    /**
     * Jumlah tanaman pola segitiga: luas / (spacingM^2 x 0,866), dibulatkan ke
     * atas, minimal 1 bila luas positif. Spacing <= 0 berarti satuan per m2
     * (slab rumput): jumlah = ceil(luas).
     */
    fun jumlahTanamanSegitiga(luasZonaSqm: Float, spacingCm: Int): Int {
        if (!luasZonaSqm.isFinite() || luasZonaSqm <= 0f) return 0
        if (spacingCm <= 0) return ceil(luasZonaSqm).toInt().coerceAtLeast(1)
        val s = spacingCm / 100f
        if (s <= 0f) return ceil(luasZonaSqm).toInt().coerceAtLeast(1)
        return ceil(luasZonaSqm / (s * s * SEGITIGA_SIN60)).toInt().coerceAtLeast(1)
    }

    /** Tebal media (meter) per guna; override cm bila diisi dan positif. */
    fun tebalMediaM(guna: GunaZona, overrideCm: Float?): Float {
        if (overrideCm != null && overrideCm.isFinite() && overrideCm > 0f) {
            return (overrideCm / 100f).coerceIn(0f, 0.5f)
        }
        return when (guna) {
            GunaZona.TANAM -> TEBAL_TANAM_M
            GunaZona.RUMPUT -> TEBAL_RUMPUT_M
            GunaZona.PAVING -> 0f
            GunaZona.KOLAM -> 0f
        }
    }

    fun volumeMediaM3(luasZonaSqm: Float, tebalM: Float): Float {
        if (!luasZonaSqm.isFinite() || !tebalM.isFinite()) return 0f
        return (luasZonaSqm.coerceAtLeast(0f) * tebalM.coerceAtLeast(0f))
    }

    /** Konversi volume (m3) ke karung, dibulatkan ke atas. Volume <= 0 = 0. */
    fun karungMedia(volumeM3: Float, isiKarungM3: Float = ISI_KARUNG_M3): Int {
        if (!volumeM3.isFinite() || volumeM3 <= 0f) return 0
        if (!isiKarungM3.isFinite() || isiKarungM3 <= 0f) return 0
        return ceil(volumeM3 / isiKarungM3).toInt().coerceAtLeast(0)
    }

    /**
     * Hitung satu zona menjadi item RAB. Null bila polygon/luas tak valid.
     *
     * @param spacingCmResolver kembalikan spacing cm katalog untuk plantId, atau
     *   null bila tak dikenal (dipakai spacing bawaan 30 cm).
     * @param hargaSatuanResolver kembalikan harga satuan katalog untuk plantId,
     *   atau null/0 bila menunggu harga admin (tanaman luar inventori).
     */
    fun hitungZona(
        zona: ZonaTanam,
        luasManualSqm: Float,
        spacingCmResolver: (String) -> Int? = { null },
        hargaSatuanResolver: (String) -> Long? = { null },
    ): RabZonaItem? {
        val luas = luasEfektifZona(zona.polygon, luasManualSqm) ?: return null
        val edgingM = kelilingMeter(zona.polygon, luasManualSqm)
        val tebalM = tebalMediaM(zona.guna, zona.tebalMediaCm)
        val volumeM3 = volumeMediaM3(luas, tebalM)
        val karung = karungMedia(volumeM3)
        val biayaMedia = karung * HARGA_MEDIA_PER_KARUNG
        val biayaEdging = (edgingM * HARGA_EDGING_PER_M).toLong().coerceAtLeast(0L)

        return when (zona.guna) {
            GunaZona.TANAM -> {
                val spacing = zona.plantId?.let(spacingCmResolver) ?: SPACING_BAWAAN_CM
                val jumlah = jumlahTanamanSegitiga(luas, spacing)
                val hargaSatuan = zona.plantId?.let(hargaSatuanResolver) ?: 0L
                val biayaTanaman = (jumlah * hargaSatuan.coerceAtLeast(0L)).coerceAtLeast(0L)
                val menungguHarga = zona.plantId != null && hargaSatuan <= 0L
                RabZonaItem(
                    zonaId = zona.id,
                    labelZona = zona.label,
                    guna = zona.guna,
                    luasSqm = luas,
                    jumlahTanaman = jumlah,
                    satuanTanaman = "polybag",
                    volumeMediaM3 = volumeM3,
                    karungMedia = karung,
                    panjangEdgingM = edgingM,
                    biayaMaterial = biayaTanaman + biayaMedia + biayaEdging,
                    menungguHargaAdmin = menungguHarga,
                    catatan = if (menungguHarga) {
                        "Menunggu harga admin untuk ${zona.plantId}"
                    } else if (zona.plantId == null) {
                        "Spacing bawaan $SPACING_BAWAAN_CM cm (tanpa plantId)"
                    } else {
                        "Spacing $spacing cm pola segitiga"
                    },
                )
            }
            GunaZona.RUMPUT -> {
                val jumlah = ceil(luas).toInt().coerceAtLeast(1)
                val biayaRumput = (luas * HARGA_RUMPUT_PER_M2).toLong()
                RabZonaItem(
                    zonaId = zona.id,
                    labelZona = zona.label,
                    guna = zona.guna,
                    luasSqm = luas,
                    jumlahTanaman = jumlah,
                    satuanTanaman = "slab (m2)",
                    volumeMediaM3 = volumeM3,
                    karungMedia = karung,
                    panjangEdgingM = edgingM,
                    biayaMaterial = biayaRumput + biayaMedia + biayaEdging,
                    catatan = "Rumput per m2 + media ${String.format("%.2f", volumeM3)} m3",
                )
            }
            GunaZona.PAVING -> RabZonaItem(
                zonaId = zona.id,
                labelZona = zona.label,
                guna = zona.guna,
                luasSqm = luas,
                jumlahTanaman = 0,
                satuanTanaman = "-",
                volumeMediaM3 = 0f,
                karungMedia = 0,
                panjangEdgingM = edgingM,
                biayaMaterial = (luas * HARGA_PAVING_PER_M2).toLong() + biayaEdging,
                catatan = "Paving per m2, tanpa media tanam",
            )
            GunaZona.KOLAM -> RabZonaItem(
                zonaId = zona.id,
                labelZona = zona.label,
                guna = zona.guna,
                luasSqm = luas,
                jumlahTanaman = 0,
                satuanTanaman = "-",
                volumeMediaM3 = 0f,
                karungMedia = 0,
                panjangEdgingM = edgingM,
                biayaMaterial = (luas * HARGA_KOLAM_PER_M2).toLong() + biayaEdging,
                catatan = "Kolam per m2, tanpa media tanam",
            )
        }
    }

    /** Hitung semua zona; zona tak valid dilewati (tidak menggagalkan yang lain). */
    fun hitungSemua(
        zonas: List<ZonaTanam>,
        luasManualSqm: Float,
        spacingCmResolver: (String) -> Int? = { null },
        hargaSatuanResolver: (String) -> Long? = { null },
    ): List<RabZonaItem> = zonas.mapNotNull {
        hitungZona(it, luasManualSqm, spacingCmResolver, hargaSatuanResolver)
    }

    /** Satu baris RAB berlabel per zona, dipakai teks proposal dan PDF. */
    fun barisTeks(item: RabZonaItem): String {
        val luas = String.format("%.1f", item.luasSqm)
        val edging = String.format("%.1f", item.panjangEdgingM)
        val tanam = if (item.jumlahTanaman > 0) {
            "${item.jumlahTanaman} ${item.satuanTanaman}"
        } else {
            "tanpa tanaman"
        }
        val media = if (item.karungMedia > 0) {
            ", media ${String.format("%.2f", item.volumeMediaM3)} m3 (${item.karungMedia} karung)"
        } else {
            ""
        }
        val biaya = if (item.biayaMaterial > 0L) {
            val tunggu = if (item.menungguHargaAdmin) " (menunggu harga admin)" else ""
            " - Rp ${String.format("%,d", item.biayaMaterial)}$tunggu"
        } else {
            " - menunggu harga admin"
        }
        return "- [${item.guna.label}] ${item.labelZona}: $luas m2, $tanam$media, edging $edging m$biaya"
    }

    /** Gabungkan item RAB menjadi blok teks berlabel per zona. */
    fun buildRabTeks(items: List<RabZonaItem>): List<String> = items.map(::barisTeks)

    /** Total biaya material seluruh zona. */
    fun totalBiaya(items: List<RabZonaItem>): Long = items.sumOf { it.biayaMaterial }
}
