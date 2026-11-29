package com.snsnursery.landscapein.ui.denah

import kotlin.math.abs

/**
 * R6 — Mapper koordinat murni (tanpa Android/ARCore, 100% teruji JVM).
 *
 * Tiga ruang koordinat:
 * - Denah: meter, origin sudut kiri atas lahan ([DenahPoint]).
 * - Kanvas: piksel tampilan editor/kanvas 2.5D (origin kiri atas).
 * - AR: meter dunia nyata, origin di tengah lahan (x kanan, z bawah lahan).
 *
 * Round-trip dijamin: denah -> kanvas -> denah dan denah -> AR -> denah
 * kembali ke titik asal dalam toleransi float (lihat DenahMapperTest).
 */
object MapperKoordinat {

    /** Denah (meter) ke kanvas (piksel). */
    fun denahKeKanvas(
        titik: DenahPoint,
        lebarSiteMeter: Float,
        tinggiSiteMeter: Float,
        lebarKanvasPx: Float,
        tinggiKanvasPx: Float,
    ): Pair<Float, Float> {
        if (lebarSiteMeter <= 0f || tinggiSiteMeter <= 0f) return 0f to 0f
        val px = (titik.xMeter / lebarSiteMeter) * lebarKanvasPx
        val py = (titik.yMeter / tinggiSiteMeter) * tinggiKanvasPx
        return px to py
    }

    /** Kanvas (piksel) ke denah (meter), dijepit ke dalam lahan. */
    fun kanvasKeDenah(
        px: Float,
        py: Float,
        lebarSiteMeter: Float,
        tinggiSiteMeter: Float,
        lebarKanvasPx: Float,
        tinggiKanvasPx: Float,
    ): DenahPoint {
        if (lebarSiteMeter <= 0f || tinggiSiteMeter <= 0f) return DenahPoint()
        if (lebarKanvasPx <= 0f || tinggiKanvasPx <= 0f) return DenahPoint()
        return DenahPoint(
            xMeter = ((px / lebarKanvasPx) * lebarSiteMeter).coerceIn(0f, lebarSiteMeter),
            yMeter = ((py / tinggiKanvasPx) * tinggiSiteMeter).coerceIn(0f, tinggiSiteMeter),
        )
    }

    /** Denah (meter) ke rasio kanvas 2.5D 0..1 (kompatibel PlacedElement). */
    fun denahKeRasio(titik: DenahPoint, site: DenahSite): Pair<Float, Float> {
        if (site.lebarMeter <= 0f || site.tinggiMeter <= 0f) return 0.5f to 0.5f
        return (titik.xMeter / site.lebarMeter).coerceIn(0f, 1f) to
            (titik.yMeter / site.tinggiMeter).coerceIn(0f, 1f)
    }

    /** Rasio kanvas 2.5D 0..1 ke denah (meter). */
    fun rasioKeDenah(xRatio: Float, yRatio: Float, site: DenahSite): DenahPoint =
        DenahPoint(
            xMeter = (xRatio.coerceIn(0f, 1f) * site.lebarMeter),
            yMeter = (yRatio.coerceIn(0f, 1f) * site.tinggiMeter),
        )

    /**
     * Denah (meter) ke pose AR (meter dunia): tengah lahan sebagai origin.
     * Sumbu x = kanan, sumbu z = bawah lahan (bidang tanah, y dunia = 0).
     */
    fun denahKeAr(titik: DenahPoint, site: DenahSite): ArPoseMeter =
        ArPoseMeter(
            xMeter = titik.xMeter - site.lebarMeter / 2f,
            zMeter = titik.yMeter - site.tinggiMeter / 2f,
        )

    /** Pose AR (meter dunia) ke denah (meter), dijepit ke dalam lahan. */
    fun arKeDenah(pose: ArPoseMeter, site: DenahSite): DenahPoint =
        DenahPoint(
            xMeter = (pose.xMeter + site.lebarMeter / 2f).coerceIn(0f, site.lebarMeter),
            yMeter = (pose.zMeter + site.tinggiMeter / 2f).coerceIn(0f, site.tinggiMeter),
        )

    /**
     * Luas polygon (m2) via shoelace. Kurang dari 3 titik = 0.
     * Tanda diabaikan (nilai mutlak) agar urutan sudut bebas.
     */
    fun polygonLuas(polygon: List<DenahPoint>): Float {
        if (polygon.size < 3) return 0f
        var jumlah = 0f
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            jumlah += (a.xMeter * b.yMeter) - (b.xMeter * a.yMeter)
        }
        return abs(jumlah) / 2f
    }

    /** Keliling polygon (meter). Kurang dari 2 titik = 0. */
    fun polygonKeliling(polygon: List<DenahPoint>): Float {
        if (polygon.size < 2) return 0f
        var jumlah = 0f
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            val dx = a.xMeter - b.xMeter
            val dy = a.yMeter - b.yMeter
            jumlah += kotlin.math.sqrt(dx * dx + dy * dy)
        }
        return jumlah
    }

    /**
     * Snap titik ke dinding terdekat bila dalam [ambangMeter].
     * Tanpa dinding / di luar ambang = titik apa adanya.
     */
    fun snapKeDinding(
        titik: DenahPoint,
        dinding: List<DenahDinding>,
        ambangMeter: Float = 0.3f,
    ): DenahPoint {
        if (dinding.isEmpty() || ambangMeter <= 0f) return titik
        var terbaik: DenahPoint? = null
        var jarakTerbaik = ambangMeter
        for (segmen in dinding) {
            val proyeksi = proyeksiKeSegmen(titik, segmen.dari, segmen.ke)
            val dx = titik.xMeter - proyeksi.xMeter
            val dy = titik.yMeter - proyeksi.yMeter
            val jarak = kotlin.math.sqrt(dx * dx + dy * dy)
            if (jarak <= jarakTerbaik) {
                jarakTerbaik = jarak
                terbaik = proyeksi
            }
        }
        return terbaik ?: titik
    }

    /** Geser bed sejauh delta meter, dijepit ke dalam lahan. */
    fun geserBed(bed: DenahBed, dxMeter: Float, dyMeter: Float, site: DenahSite): DenahBed {
        if (bed.polygon.isEmpty()) return bed
        val minX = bed.polygon.minOf { it.xMeter }
        val minY = bed.polygon.minOf { it.yMeter }
        val maxX = bed.polygon.maxOf { it.xMeter }
        val maxY = bed.polygon.maxOf { it.yMeter }
        val dxJepit = dxMeter.coerceIn(-minX, site.lebarMeter - maxX)
        val dyJepit = dyMeter.coerceIn(-minY, site.tinggiMeter - maxY)
        return bed.copy(
            polygon = bed.polygon.map { DenahPoint(it.xMeter + dxJepit, it.yMeter + dyJepit) }
        )
    }

    /** Kotak batas polygon: (lebar, tinggi) dalam meter. Kosong = (0, 0). */
    fun ukuranBed(polygon: List<DenahPoint>): Pair<Float, Float> {
        if (polygon.isEmpty()) return 0f to 0f
        val minX = polygon.minOf { it.xMeter }
        val maxX = polygon.maxOf { it.xMeter }
        val minY = polygon.minOf { it.yMeter }
        val maxY = polygon.maxOf { it.yMeter }
        return (maxX - minX) to (maxY - minY)
    }

    private fun proyeksiKeSegmen(p: DenahPoint, a: DenahPoint, b: DenahPoint): DenahPoint {
        val abx = b.xMeter - a.xMeter
        val aby = b.yMeter - a.yMeter
        val panjangKuadrat = abx * abx + aby * aby
        if (panjangKuadrat <= 0f) return a
        val t = (((p.xMeter - a.xMeter) * abx + (p.yMeter - a.yMeter) * aby) / panjangKuadrat)
            .coerceIn(0f, 1f)
        return DenahPoint(a.xMeter + abx * t, a.yMeter + aby * t)
    }
}

/** Pose AR murni (meter dunia, tanpa dependensi ARCore agar teruji JVM). */
data class ArPoseMeter(
    val xMeter: Float = 0f,
    val zMeter: Float = 0f,
)
