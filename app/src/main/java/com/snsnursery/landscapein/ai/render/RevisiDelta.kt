package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap

/**
 * Konsistensi revisi — pilihan gambar dasar: render-terakhir-yang
 * disetujui bila ada, else null (= pemanggil render ulang dari foto
 * awal, perilaku lama). Murni JVM, teruji.
 */
object RevisiDelta {

    /** Rencana revisi: base + instruksi final + mask opsional. */
    data class Rencana(
        val dasar: Bitmap,
        val instruksi: String,
        /** Mask area revisi; null = seluruh gambar (lihat peringatan). */
        val mask: Bitmap? = null
    )

    /** Peringatan jujur saat revisi tanpa tandai area. */
    const val PERINGATAN_TANPA_MASK =
        "Revisi seluruh gambar (tanpa tandai area) - bagian lain bisa ikut berubah."

    /**
     * Susun rencana revisi; null bila belum ada render disetujui
     * atau instruksi kosong (= pemanggil render ulang dari foto).
     */
    fun rencanakan(bitmapDisetujui: Bitmap?, revisi: String): Rencana? {
        val dasar = bitmapDisetujui ?: return null
        val bersih = revisi.trim()
        if (bersih.isEmpty()) return null
        return Rencana(dasar, bersih)
    }

    /**
     * Asesmen-2: rencana + mask dari polygon tandai (reuse MaskZona +
     * dilasi §3). Polygon <3 titik = mask null (pemanggil tampilkan
     * [PERINGATAN_TANPA_MASK], perilaku full-image lama).
     */
    fun rencanakanBermask(
        bitmapDisetujui: Bitmap?,
        revisi: String,
        polygon: List<com.snsnursery.landscapein.ui.ai.TitikAreaTanam>
    ): Rencana? {
        val dasar = bitmapDisetujui ?: return null
        val bersih = revisi.trim()
        if (bersih.isEmpty()) return null
        if (polygon.size < 3) return Rencana(dasar, bersih, null)
        val lebarPx = (polygon.maxOf { it.xRatio } - polygon.minOf { it.xRatio }) * dasar.width
        val mask = MaskZona.rasterPolygon(
            dasar.width, dasar.height, polygon,
            MaskGanti.dilasiUntukLebar(lebarPx)
        )
        return Rencana(dasar, bersih, mask)
    }
}
