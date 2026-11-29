package com.snsnursery.landscapein.ui.ai

import com.snsnursery.landscapein.data.model.PlacedElement
import kotlin.math.abs

/**
 * Fase A: kanvas hidup (persiapan 3D).
 *
 * Parallax sensor rotation-vector di kanvas 2.5D: tiap tanaman bergeser
 * mengikuti kemiringan perangkat dengan faktor kedalaman per lapisan (zIndex),
 * throttle ~30Hz, berhenti saat perangkat diam, dan ada toggle. Struktur data
 * [SceneNode3D] disiapkan agar bisa dipakai ulang renderer 3D nanti
 * (id + posisi rasio + z + faktor kedalaman + skala + rotasi).
 *
 * Murni Kotlin/JVM: tanpa Android, tanpa jaringan, tanpa kunci. Semua string
 * memakai tanda hubung biasa (-) dan tanpa em-dash.
 */
data class SceneNode3D(
    val id: String,
    val xRatio: Float,
    val yRatio: Float,
    /** Kedalaman lapisan untuk renderer 3D nanti (zIndex x 0,5). */
    val z: Float,
    val faktorKedalaman: Float,
    val skala: Float,
    val rotasi: Float,
)

object KanvasHidup {

    /** Throttle parallax agar hemat baterai: satu kirim per 33 ms (~30Hz). */
    const val THROTTLE_MS = 33L

    /** Amplitudo geser maksimum pada lapisan terdepan (dp). */
    const val AMPLITUDO_MAKS_DP = 14f

    /** Ambang diam (radian): di bawah ini perangkat dianggap tidak bergerak. */
    const val AMBANG_DIAM_RAD = 0.0025f

    /**
     * Faktor kedalaman per lapisan kanvas 2.5D: latar (0) bergerak paling
     * sedikit, depan (2) paling jauh. zIndex dijepit ke 0..2.
     */
    fun faktorKedalaman(zIndex: Int): Float = when (zIndex.coerceIn(0, 2)) {
        0 -> 0.35f
        1 -> 0.65f
        else -> 1f
    }

    /**
     * Geser parallax (dp) dari pitch/roll sensor untuk satu faktor kedalaman.
     * Roll ke kanan menggeser lapisan ke kiri (x negatif) agar terasa hidup;
     * pitch ke depan menggeser ke bawah (y positif). Dijepit ke amplitudo.
     */
    fun offsetParallax(
        pitchRad: Float,
        rollRad: Float,
        faktorKedalaman: Float,
    ): Pair<Float, Float> {
        val f = faktorKedalaman.coerceIn(0f, 1f)
        val x = (-rollRad * AMPLITUDO_MAKS_DP * f)
            .coerceIn(-AMPLITUDO_MAKS_DP, AMPLITUDO_MAKS_DP)
        val y = (pitchRad * AMPLITUDO_MAKS_DP * f)
            .coerceIn(-AMPLITUDO_MAKS_DP, AMPLITUDO_MAKS_DP)
        val bersihX = if (x.isFinite()) x else 0f
        val bersihY = if (y.isFinite()) y else 0f
        return bersihX to bersihY
    }

    /** True bila sudah lewat masa throttle sejak kirim terakhir. */
    fun bolehKirim(
        sekarangMs: Long,
        terakhirMs: Long,
        throttleMs: Long = THROTTLE_MS,
    ): Boolean = (sekarangMs - terakhirMs) >= throttleMs

    /**
     * True bila perangkat masih bergerak (delta pitch/roll di atas ambang).
     * Bila false, pemanggil berhenti mengirim offset (hemat baterai).
     */
    fun masihBergerak(
        deltaPitchRad: Float,
        deltaRollRad: Float,
        ambangRad: Float = AMBANG_DIAM_RAD,
    ): Boolean =
        (abs(deltaPitchRad) > ambangRad) || (abs(deltaRollRad) > ambangRad)

    /**
     * Petakan elemen kanvas 2.5D ke scene siap-3D: posisi rasio, z dari
     * zIndex, faktor kedalaman, skala, dan rotasi. Renderer 3D nanti tinggal
     * memakai daftar ini tanpa membaca ulang state Compose.
     */
    fun keSceneSiap3D(elements: List<PlacedElement>): List<SceneNode3D> =
        elements.map { el ->
            SceneNode3D(
                id = el.id,
                xRatio = el.xRatio,
                yRatio = el.yRatio,
                z = el.zIndex.coerceIn(0, 2) * 0.5f,
                faktorKedalaman = faktorKedalaman(el.zIndex),
                skala = el.scale,
                rotasi = el.rotation,
            )
        }
}
