package com.snsnursery.landscapein.ui.denah

/**
 * R6 — Jembatan dua arah denah dan AR (murni, tanpa ARCore/Compose).
 *
 * - Place di AR ([titikDenahDariPoseAr]) memunculkan titik di denah.
 * - Tap di denah ([poseArDariDenah]) memunculkan reticle AR.
 * - Tap-to-measure AR ([polygonDariHasilUkur]) menjadi polygon + luas
 *   yang mengalir ke kalkulasi R1 via `setYardAreaSqm`.
 * - Tanpa AR ([arTersedia] = false) denah manual tetap penuh (pola G4).
 */
object DenahArBridge {

    /**
     * Pose tap/place AR (meter dunia, x dan z dari `hitPose.translation`)
     * menjadi titik denah (meter lahan, dijepit ke dalam site).
     */
    fun titikDenahDariPoseAr(poseXMeter: Float, poseZMeter: Float, site: DenahSite): DenahPoint =
        MapperKoordinat.arKeDenah(ArPoseMeter(poseXMeter, poseZMeter), site)

    /** Tap denah menjadi target reticle AR (meter dunia dari tengah lahan). */
    fun poseArDariDenah(titik: DenahPoint, site: DenahSite): ArPoseMeter =
        MapperKoordinat.denahKeAr(titik, site)

    /**
     * Hasil tap-to-measure AR menjadi polygon denah + luas (m2).
     * Kurang dari 3 titik = polygon kosong + luas 0 (belum valid).
     */
    fun polygonDariHasilUkur(
        poseList: List<ArPoseMeter>,
        site: DenahSite,
    ): Pair<List<DenahPoint>, Float> {
        if (poseList.size < 3) return emptyList<DenahPoint>() to 0f
        val polygon = poseList.map { MapperKoordinat.arKeDenah(it, site) }
        return polygon to MapperKoordinat.polygonLuas(polygon)
    }

    /** Label status AR untuk layar (tanpa em-dash). */
    fun labelTargetReticle(titik: DenahPoint?): String =
        if (titik == null) {
            "Ketuk denah untuk menandai target reticle AR"
        } else {
            "Target reticle AR: ${formatMeter(titik.xMeter)}, ${formatMeter(titik.yMeter)} dari sudut lahan"
        }

    /** Label progres ukur AR (tanpa em-dash). */
    fun labelProgresUkur(jumlahTitik: Int, luasM2: Float): String =
        if (jumlahTitik < 3) {
            "Titik ukur $jumlahTitik/3: tambah ${3 - jumlahTitik} titik lagi"
        } else {
            "Ukur $jumlahTitik titik: ${formatMeter(luasM2)} m2, ketuk Selesai untuk menerapkan"
        }

    /** Keputusan fallback denah manual bila AR tak tersedia (pola G4). */
    fun modeDenah(arTersedia: Boolean): DenahArMode =
        if (arTersedia) DenahArMode.HIBRIDA else DenahArMode.MANUAL_PENUH

    private fun formatMeter(nilai: Float): String = String.format("%.1f", nilai)
}

/** Mode kerja denah: hibrida AR atau manual penuh tanpa AR. */
enum class DenahArMode {
    HIBRIDA,
    MANUAL_PENUH,
}
