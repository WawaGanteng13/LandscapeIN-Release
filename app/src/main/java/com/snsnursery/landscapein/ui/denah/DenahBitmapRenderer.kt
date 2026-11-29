package com.snsnursery.landscapein.ui.denah

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

/**
 * R6 — Render denah nyata ke Bitmap untuk seam halaman denah R5
 * ([tambahHalamanDenah][com.snsnursery.landscapein.ui.quotation.tambahHalamanDenah]).
 *
 * Digambar dengan android.graphics murni (tanpa Compose) agar bisa dipakai
 * dari dialog proposal dan teruji Robolectric via Bitmap nyata.
 */
object DenahBitmapRenderer {

    /**
     * Gambar [site] menjadi Bitmap: bingkai lahan, grid 1 meter, dinding,
     * bed terisi + label ukuran meter, dan penanda tanam AR.
     */
    fun renderDenahBitmap(
        site: DenahSite,
        lebarPx: Int = 595,
        tinggiPx: Int = 420,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(lebarPx, tinggiPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        gambarDenahKeKanvas(canvas, site, lebarPx.toFloat(), tinggiPx.toFloat())
        return bitmap
    }

    /**
     * Inti gambar denah ke [canvas] (dipisah agar teruji tanpa dokumen PDF).
     * Area gambar: margin + judul + area site yang diskala proporsional.
     */
    fun gambarDenahKeKanvas(
        canvas: Canvas,
        site: DenahSite,
        lebarPx: Float,
        tinggiPx: Float,
    ) {
        val hijau = Color.rgb(0x1B, 0x4D, 0x3E)
        val abu = Color.rgb(0x5F, 0x63, 0x68)
        fun paint(warna: Int, tebal: Float, gaya: Paint.Style = Paint.Style.STROKE): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = warna
                strokeWidth = tebal
                style = gaya
            }
        fun teks(ukuran: Float, tebal: Boolean, warna: Int): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = ukuran
                color = warna
                typeface = if (tebal) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            }

        canvas.drawColor(Color.WHITE)
        val margin = 24f
        canvas.drawText(
            "DENAH LAHAN ${formatMeter(site.lebarMeter)} x ${formatMeter(site.tinggiMeter)} M",
            margin, margin + 14f, teks(16f, true, hijau)
        )
        val areaAtas = margin + 28f
        val areaLebar = lebarPx - margin * 2f
        val areaTinggi = tinggiPx - areaAtas - margin - 20f
        if (areaLebar <= 0f || areaTinggi <= 0f) return
        val skala = minOf(
            areaLebar / site.lebarMeter.coerceAtLeast(0.1f),
            areaTinggi / site.tinggiMeter.coerceAtLeast(0.1f),
        )
        val gambarLebar = site.lebarMeter * skala
        val gambarTinggi = site.tinggiMeter * skala
        val kiri = margin + (areaLebar - gambarLebar) / 2f
        val atas = areaAtas + (areaTinggi - gambarTinggi) / 2f

        fun kePx(titik: DenahPoint): Pair<Float, Float> =
            (kiri + titik.xMeter * skala) to (atas + titik.yMeter * skala)

        // Grid 1 meter + label sumbu.
        var gx = 0f
        while (gx <= site.lebarMeter + 0.001f) {
            val x = kiri + gx * skala
            canvas.drawLine(x, atas, x, atas + gambarTinggi, paint(Color.rgb(0xE0, 0xE0, 0xE0), 1f))
            canvas.drawText("${gx.toInt()}m", x + 2f, atas + gambarTinggi + 14f, teks(10f, false, abu))
            gx += 1f
        }
        var gy = 0f
        while (gy <= site.tinggiMeter + 0.001f) {
            val y = atas + gy * skala
            canvas.drawLine(kiri, y, kiri + gambarLebar, y, paint(Color.rgb(0xE0, 0xE0, 0xE0), 1f))
            gy += 1f
        }

        // Bed: isi hijau muda + garis + label ukuran meter.
        site.beds.forEach { bed ->
            if (bed.polygon.size >= 3) {
                val path = android.graphics.Path()
                bed.polygon.forEachIndexed { i, titik ->
                    val (x, y) = kePx(titik)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, paint(Color.rgb(0xC8, 0xE6, 0xC9), 2f, Paint.Style.FILL))
                canvas.drawPath(path, paint(hijau, 2.5f))
                val (lebarBed, tinggiBed) = MapperKoordinat.ukuranBed(bed.polygon)
                val luas = MapperKoordinat.polygonLuas(bed.polygon)
                val tengah = DenahPoint(
                    bed.polygon.map { it.xMeter }.average().toFloat(),
                    bed.polygon.map { it.yMeter }.average().toFloat(),
                )
                val (tx, ty) = kePx(tengah)
                canvas.drawText(
                    "${bed.nama}: ${formatMeter(lebarBed)} x ${formatMeter(tinggiBed)} m",
                    tx, ty, teks(12f, true, hijau).apply { textAlign = Paint.Align.CENTER }
                )
                canvas.drawText(
                    "${formatMeter(luas)} m2",
                    tx, ty + 15f, teks(11f, false, hijau).apply { textAlign = Paint.Align.CENTER }
                )
            }
        }

        // Dinding: garis tebal abu tua.
        site.dinding.forEach { segmen ->
            val (x1, y1) = kePx(segmen.dari)
            val (x2, y2) = kePx(segmen.ke)
            canvas.drawLine(x1, y1, x2, y2, paint(Color.rgb(0x42, 0x42, 0x42), 5f))
        }

        // Bingkai lahan.
        canvas.drawRect(kiri, atas, kiri + gambarLebar, atas + gambarTinggi, paint(hijau, 3f))

        // Penanda tanam dari AR: titik hijau.
        site.penandaTanam.forEach { titik ->
            val (x, y) = kePx(titik)
            canvas.drawCircle(x, y, 7f, paint(hijau, 3f, Paint.Style.FILL))
            canvas.drawCircle(x, y, 10f, paint(Color.WHITE, 2f))
        }

        // Kaki: jumlah bed + penanda.
        canvas.drawText(
            "${site.beds.size} bed, ${site.penandaTanam.size} titik tanam AR",
            margin, tinggiPx - margin, teks(11f, false, abu)
        )
    }

    private fun formatMeter(nilai: Float): String = String.format("%.1f", nilai)
}
