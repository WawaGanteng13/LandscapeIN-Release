package com.snsnursery.landscapein.ui.chat

import android.graphics.Bitmap
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.ai.render.MaskGanti
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import kotlin.math.abs

/**
 * Titik temu tap-to-select di atas foto hasil render AI.
 * Mendukung bbox hasil deteksi AI (0..1000) maupun fallback dari posisi elemen 2.5D.
 */
data class HotspotTanaman(
    val idKunci: String,
    val identifikasiIndeks: Int?,
    val placedElementId: String?,
    val plant: PlantItem,
    val namaDeteksi: String,
    val bbox: IdentifikasiCocok.Bbox,
    val dariDeteksiAi: Boolean
)

/**
 * Satu entri tumpukan Undo/Redo revisi gambar di chat.
 */
data class SnapshotRevisiRender(
    val bitmap: Bitmap,
    val templateId: String,
    val label: String,
    val identifikasi: List<IdentifikasiCocok.HasilCocok> = emptyList(),
    val placedElements: List<PlacedElement> = emptyList()
)

object TapEditRenderHelper {

    /**
     * Bangun daftar hotspot interaktif di atas foto render.
     * Prioritas 1: item identifikasi AI yang memiliki bbox nyata.
     * Prioritas 2: item identifikasi tanpa bbox dipetakan ke slot kisi atau placedElements.
     * Prioritas 3: placedElements di kanvas bila identifikasi kosong.
     */
    fun buatHotspots(
        identifikasi: List<IdentifikasiCocok.HasilCocok>,
        placedElements: List<PlacedElement>,
        dikecualikan: Set<Int> = emptySet()
    ): List<HotspotTanaman> {
        val hasil = mutableListOf<HotspotTanaman>()
        identifikasi.forEachIndexed { idx, cocok ->
            if (idx in dikecualikan) return@forEachIndexed
            val placed = placedElements.firstOrNull { it.plant.id == cocok.plant.id }
            val bbox = cocok.bbox ?: if (placed != null) {
                bboxDariPlaced(placed)
            } else {
                bboxFallbackIndeks(idx, identifikasi.size)
            }
            hasil += HotspotTanaman(
                idKunci = "id_${idx}_${cocok.plant.id}",
                identifikasiIndeks = idx,
                placedElementId = placed?.id,
                plant = cocok.plant,
                namaDeteksi = cocok.plant.commonName,
                bbox = bbox,
                dariDeteksiAi = cocok.bbox != null
            )
        }
        if (hasil.isEmpty() && placedElements.isNotEmpty()) {
            placedElements.forEach { el ->
                hasil += HotspotTanaman(
                    idKunci = "el_${el.id}",
                    identifikasiIndeks = null,
                    placedElementId = el.id,
                    plant = el.plant,
                    namaDeteksi = el.plant.commonName,
                    bbox = bboxDariPlaced(el),
                    dariDeteksiAi = false
                )
            }
        }
        return hasil
    }

    private fun bboxDariPlaced(el: PlacedElement): IdentifikasiCocok.Bbox {
        val setengah = when (el.plant.category) {
            PlantCategory.GROUND_COVER -> 140
            PlantCategory.TREE_POHON -> 150
            PlantCategory.PALM_BONSAI -> 140
            PlantCategory.SHRUB_PERDU -> 110
            PlantCategory.HARDSCAPE_LIGHTING -> 90
        }
        val cx = (el.xRatio * 1000f).toInt().coerceIn(80, 920)
        val cy = (el.yRatio * 1000f).toInt().coerceIn(80, 920)
        return IdentifikasiCocok.Bbox(
            xMin = (cx - setengah).coerceIn(0, 950),
            yMin = (cy - setengah).coerceIn(0, 950),
            xMax = (cx + setengah).coerceIn(50, 1000),
            yMax = (cy + setengah).coerceIn(50, 1000)
        )
    }

    private fun bboxFallbackIndeks(indeks: Int, total: Int): IdentifikasiCocok.Bbox {
        val kolom = total.coerceIn(1, 4)
        val lebarSlot = 900 / kolom
        val xCenter = 50 + lebarSlot / 2 + (indeks % kolom) * lebarSlot
        val baris = indeks / kolom
        val yCenter = (620 - baris * 180).coerceIn(220, 820)
        return IdentifikasiCocok.Bbox(
            xMin = (xCenter - 110).coerceIn(0, 920),
            yMin = (yCenter - 110).coerceIn(0, 920),
            xMax = (xCenter + 110).coerceIn(80, 1000),
            yMax = (yCenter + 110).coerceIn(80, 1000)
        )
    }

    /**
     * Cari hotspot yang terkena tap koordinat ternormalisasi `(0f..1f, 0f..1f)`.
     * Bila beberapa kotak bertumpuk, pilih kotak terkecil (atau yang terdekat tengahnya).
     */
    fun cariHotspotDiTap(
        tapXNorm: Float,
        tapYNorm: Float,
        hotspots: List<HotspotTanaman>,
        toleransi: Int = 35
    ): HotspotTanaman? {
        val tx = (tapXNorm.coerceIn(0f, 1f) * 1000f).toInt()
        val ty = (tapYNorm.coerceIn(0f, 1f) * 1000f).toInt()
        val kandidat = hotspots.filter { hs ->
            val b = hs.bbox
            tx in (b.xMin - toleransi)..(b.xMax + toleransi) &&
                ty in (b.yMin - toleransi)..(b.yMax + toleransi)
        }
        if (kandidat.isEmpty()) return null
        return kandidat.minByOrNull { hs ->
            val b = hs.bbox
            val area = ((b.xMax - b.xMin).coerceAtLeast(1)) * ((b.yMax - b.yMin).coerceAtLeast(1))
            val cx = (b.xMin + b.xMax) / 2
            val cy = (b.yMin + b.yMax) / 2
            val dist = abs(tx - cx) + abs(ty - cy)
            area.toLong() * 10L + dist.toLong()
        }
    }

    /**
     * Buat mask raster lokal untuk inpainting/revisi di area tanaman terpilih atau titik tap bebas.
     */
    fun buatMaskArea(
        lebar: Int,
        tinggi: Int,
        hotspot: HotspotTanaman?,
        tapNorm: Pair<Float, Float>?
    ): Bitmap {
        val kotak = if (hotspot != null) {
            val b = hotspot.bbox
            MaskGanti.Kotak(
                kiri = ((b.xMin / 1000f) * lebar).coerceIn(0f, (lebar - 2).toFloat()),
                atas = ((b.yMin / 1000f) * tinggi).coerceIn(0f, (tinggi - 2).toFloat()),
                kanan = ((b.xMax / 1000f) * lebar).coerceIn(2f, lebar.toFloat()),
                bawah = ((b.yMax / 1000f) * tinggi).coerceIn(2f, tinggi.toFloat())
            )
        } else {
            val tx = tapNorm?.first?.coerceIn(0.1f, 0.9f) ?: 0.5f
            val ty = tapNorm?.second?.coerceIn(0.1f, 0.9f) ?: 0.6f
            val halfW = (lebar * 0.14f).coerceAtLeast(24f)
            val halfH = (tinggi * 0.16f).coerceAtLeast(24f)
            val cx = tx * lebar
            val cy = ty * tinggi
            MaskGanti.Kotak(
                kiri = (cx - halfW).coerceIn(0f, (lebar - 2).toFloat()),
                atas = (cy - halfH).coerceIn(0f, (tinggi - 2).toFloat()),
                kanan = (cx + halfW).coerceIn(2f, lebar.toFloat()),
                bawah = (cy + halfH).coerceIn(2f, tinggi.toFloat())
            )
        }
        val dilasi = MaskGanti.dilasiUntukLebar(kotak.kanan - kotak.kiri)
        return MaskGanti.rasterMask(lebar, tinggi, kotak, dilasi)
    }
}
