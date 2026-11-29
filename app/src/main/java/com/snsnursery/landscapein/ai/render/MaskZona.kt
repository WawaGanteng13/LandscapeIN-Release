package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import android.graphics.Color
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam

/**
 * F3-a mask zona: polygon/bbox menjadi mask biner per zona + dilasi
 * morfologi + overlap bawah painter. Murni JVM (setPixel), teruji.
 *
 * Berbagi kontrak dengan Ganti-AI tanpa duplikasi: dilasi memakai
 * [MaskGanti.dilasiUntukLebar], feather/compositing memakai
 * [KompositRevisi.gabung]. Geometri cacat = mask hitam jujur (bukan
 * jepit karangan), meniru aturan F1-bbox.
 */
object MaskZona {

    /**
     * Raster polygon rasio menjadi mask [w]x[h]: putih di dalam,
     * hitam di luar, lalu dilasi [dilasiPx]. Kurang 3 titik = hitam.
     */
    fun rasterPolygon(
        w: Int,
        h: Int,
        polygon: List<TitikAreaTanam>,
        dilasiPx: Int
    ): Bitmap {
        val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        if (polygon.size >= 3) {
            val px = FloatArray(polygon.size) { i -> polygon[i].xRatio * w }
            val py = FloatArray(polygon.size) { i -> polygon[i].yRatio * h }
            for (y in 0 until h) {
                for (x in 0 until w) {
                    if (diDalam(x + 0.5f, y + 0.5f, px, py)) {
                        mask.setPixel(x, y, Color.WHITE)
                    } else {
                        mask.setPixel(x, y, Color.BLACK)
                    }
                }
            }
        } else {
            mask.eraseColor(Color.BLACK)
        }
        return dilasi(mask, dilasiPx)
    }

    /**
     * Raster bbox integer 0-1000 [yMin,xMin,yMax,xMax] (skala F1)
     * menjadi mask [w]x[h] + dilasi. Cacat = hitam jujur.
     */
    fun rasterBbox(
        w: Int,
        h: Int,
        xMin: Int,
        yMin: Int,
        xMax: Int,
        yMax: Int,
        dilasiPx: Int
    ): Bitmap {
        val valid = xMin in 0..1000 && yMin in 0..1000 &&
            xMax in 0..1000 && yMax in 0..1000 &&
            xMin < xMax && yMin < yMax
        if (!valid) {
            val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            mask.eraseColor(Color.BLACK)
            return mask
        }
        return rasterPolygon(
            w, h,
            listOf(
                TitikAreaTanam(xMin / 1000f, yMin / 1000f),
                TitikAreaTanam(xMax / 1000f, yMin / 1000f),
                TitikAreaTanam(xMax / 1000f, yMax / 1000f),
                TitikAreaTanam(xMin / 1000f, yMax / 1000f)
            ),
            dilasiPx
        )
    }

    /**
     * Perluas putih [mask] sejauh [radiusPx] (4-tetangga per iterasi).
     * Radius <= 0 = mask apa adanya.
     */
    fun dilasi(mask: Bitmap, radiusPx: Int): Bitmap {
        if (radiusPx <= 0) return mask
        val w = mask.width
        val h = mask.height
        var kini = mask
        repeat(radiusPx) {
            val berikut = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val putih = Color.red(kini.getPixel(x, y)) > 127 ||
                        (x > 0 && Color.red(kini.getPixel(x - 1, y)) > 127) ||
                        (x < w - 1 && Color.red(kini.getPixel(x + 1, y)) > 127) ||
                        (y > 0 && Color.red(kini.getPixel(x, y - 1)) > 127) ||
                        (y < h - 1 && Color.red(kini.getPixel(x, y + 1)) > 127)
                    berikut.setPixel(x, y, if (putih) Color.WHITE else Color.BLACK)
                }
            }
            kini = berikut
        }
        return kini
    }

    /**
     * Overlap painter (§5): salinan [mask] + pita putih di bawah zona
     * setinggi [fraksi] x tinggi zona (0.15-0.20), selebar rentang-x
     * polygon. Menutup sambungan tahap sebelum vs sesudah.
     */
    fun overlapBawah(
        mask: Bitmap,
        polygon: List<TitikAreaTanam>,
        w: Int,
        h: Int,
        fraksi: Float
    ): Bitmap {
        val keluar = mask.copy(Bitmap.Config.ARGB_8888, true)
        if (polygon.size < 3) return keluar
        val x0 = (polygon.minOf { it.xRatio } * w).toInt().coerceIn(0, w)
        val x1 = (polygon.maxOf { it.xRatio } * w).toInt().coerceIn(0, w)
        val yBawah = (polygon.maxOf { it.yRatio } * h).toInt()
        val tinggi = ((polygon.maxOf { it.yRatio } - polygon.minOf { it.yRatio }) * h)
        val pita = (tinggi * fraksi).toInt().coerceAtLeast(0)
        for (y in yBawah until (yBawah + pita).coerceAtMost(h)) {
            for (x in x0 until x1) {
                keluar.setPixel(x, y, Color.WHITE)
            }
        }
        return keluar
    }

    /** Ray-casting: true bila titik di dalam polygon. Dipakai EstimasiTanam. */
    internal fun diDalam(x: Float, y: Float, px: FloatArray, py: FloatArray): Boolean {
        var dalam = false
        var j = px.size - 1
        for (i in px.indices) {
            if ((py[i] > y) != (py[j] > y) &&
                x < (px[j] - px[i]) * (y - py[i]) / (py[j] - py[i]) + px[i]
            ) {
                dalam = !dalam
            }
            j = i
        }
        return dalam
    }
}
