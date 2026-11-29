package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Konsistensi revisi — komposit hemat di sisi app. Tanpa mask =
 * teruskan revisi apa adanya. Dengan mask = blend feather agar revisi
 * area tak merusak bagian lain. Murni JVM, teruji.
 *
 * Catatan: belum ada pemanggil bermask (sumber mask = T5); util ini
 * fondasi siap-pakai + titik cantol terdokumentasi.
 */
object KompositRevisi {

    /** Ambang beda luma rerata untuk deteksi tone bergeser. */
    const val AMBANG_TONE = 0.08f

    /**
     * Gabung [revisi] ke [dasar] mengikuti [mask] (putih = pakai revisi)
     * dengan feather [featherPx] (§3: 6-10px). Beda dimensi atau tanpa
     * mask = kembalikan revisi apa adanya.
     */
    fun gabung(dasar: Bitmap, revisi: Bitmap, mask: Bitmap?, featherPx: Int = 8): Bitmap {
        if (mask == null) return revisi
        if (dasar.width != revisi.width || dasar.height != revisi.height) return revisi
        if (mask.width != dasar.width || mask.height != dasar.height) return revisi
        val w = dasar.width
        val h = dasar.height
        val alpha = FloatArray(w * h) { i ->
            Color.red(mask.getPixel(i % w, i / w)) / 255f
        }
        val halus = buramKotak(alpha, w, h, max(1, featherPx / 2))
        val keluar = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val a = halus[y * w + x]
                val d = dasar.getPixel(x, y)
                val r = revisi.getPixel(x, y)
                keluar.setPixel(
                    x, y,
                    Color.rgb(
                        (Color.red(d) * (1f - a) + Color.red(r) * a).toInt(),
                        (Color.green(d) * (1f - a) + Color.green(r) * a).toInt(),
                        (Color.blue(d) * (1f - a) + Color.blue(r) * a).toInt()
                    )
                )
            }
        }
        return keluar
    }

    /**
     * True bila tone global bergeser: selisih luma rerata > ambang.
     * Pemanggil: JANGAN tampilkan output mentah bila true.
     */
    fun toneBergeser(dasar: Bitmap, revisi: Bitmap, ambang: Float = AMBANG_TONE): Boolean {
        if (dasar.width != revisi.width || dasar.height != revisi.height) return true
        var jumlah = 0.0
        var n = 0
        // Sampel tiap piksel ke-4 agar murah di foto besar.
        for (y in 0 until dasar.height step 4) {
            for (x in 0 until dasar.width step 4) {
                jumlah += luma(revisi.getPixel(x, y)) - luma(dasar.getPixel(x, y))
                n++
            }
        }
        if (n == 0) return true
        return abs(jumlah / n) > ambang
    }

    private fun luma(piksel: Int): Double =
        (0.299 * Color.red(piksel) + 0.587 * Color.green(piksel) + 0.114 * Color.blue(piksel)) / 255.0

    /** Blur kotak separable 1 pass, tepi replikasi. */
    private fun buramKotak(masuk: FloatArray, w: Int, h: Int, radius: Int): FloatArray {
        if (radius <= 0) return masuk
        val tmp = FloatArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var jumlah = 0f
                var hitung = 0
                for (dx in -radius..radius) {
                    jumlah += masuk[y * w + min(max(x + dx, 0), w - 1)]
                    hitung++
                }
                tmp[y * w + x] = jumlah / hitung
            }
        }
        val keluar = FloatArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var jumlah = 0f
                var hitung = 0
                for (dy in -radius..radius) {
                    jumlah += tmp[min(max(y + dy, 0), h - 1) * w + x]
                    hitung++
                }
                keluar[y * w + x] = jumlah / hitung
            }
        }
        return keluar
    }
}
