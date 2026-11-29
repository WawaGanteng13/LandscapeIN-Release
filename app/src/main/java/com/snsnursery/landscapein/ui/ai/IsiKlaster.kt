package com.snsnursery.landscapein.ui.ai

import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.PlantCategory
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Isi-klaster: 1 box hamparan (groundcover) menjadi N sprite ubin.
 * Murni JVM, teruji. Aturan: N dari luas box x bedeng / spacing,
 * ubin grid + jitter seed-tetap, geometri tile REUSE PenempatanBbox
 * (pseudo-box per tile) tanpa duplikasi logika.
 */
object IsiKlaster {

    /** Batas atas sprite per box agar kanvas tak macet. */
    const val MAKS_ISI = 40

    /** Jarak tanam bawaan bila katalog 0 (cm). */
    const val SPACING_BAWAAN_CM = 25

    /** Seed jitter ubin: deterministik antar run. */
    const val SEED_TETAP = 7L

    /** Fraksi luas box terhadap kanvas 0-1000. */
    fun fraksiBox(box: IdentifikasiCocok.Bbox): Float {
        val w = (box.xMax - box.xMin).coerceAtLeast(0)
        val h = (box.yMax - box.yMin).coerceAtLeast(0)
        return (w.toFloat() * h.toFloat()) / 1_000_000f
    }

    /** Total luas hamparan m2 dari daftar box. */
    fun luasHamparan(boxes: List<IdentifikasiCocok.Bbox>, luasBedengM2: Float): Float =
        boxes.sumOf { fraksiBox(it).toDouble() }.toFloat() * luasBedengM2

    /**
     * N unit = luas / spacing^2, dijepit 1..MAKS. Tak pernah 0
     * untuk box valid; spacing katalog <= 0 memakai bawaan.
     */
    fun hitungJumlah(box: IdentifikasiCocok.Bbox, luasBedengM2: Float, spacingCm: Int): Int {
        val spacing = if (spacingCm > 0) spacingCm else SPACING_BAWAAN_CM
        val perUnit = (spacing / 100f) * (spacing / 100f)
        val luas = fraksiBox(box) * luasBedengM2
        return kotlin.math.round(luas / perUnit).toInt().coerceIn(1, MAKS_ISI)
    }

    /**
     * Ubin N tile dalam [box]: grid + jitter seed-tetap, jangkar
     * bawah-tengah per sub-sel, skala + z via PenempatanBbox.
     */
    fun ubin(
        box: IdentifikasiCocok.Bbox,
        jumlah: Int,
        kategori: PlantCategory
    ): List<PenempatanBbox.Penempatan> {
        if (jumlah <= 0) return emptyList()
        val w = (box.xMax - box.xMin).coerceAtLeast(1).toFloat()
        val h = (box.yMax - box.yMin).coerceAtLeast(1).toFloat()
        val cols = ceil(sqrt(jumlah.toFloat())).toInt().coerceAtLeast(1)
        val rows = ceil(jumlah.toFloat() / cols).toInt().coerceAtLeast(1)
        val cellW = w / cols
        val cellH = h / rows
        val rng = Random(SEED_TETAP)
        val acuan = PenempatanBbox.ukuranDasarDp(kategori) / PenempatanBbox.LEBAR_KANVAS_ACUAN_DP
        val pseudo = (0 until jumlah).map { i ->
            val jx = (rng.nextFloat() - 0.5f) * 0.4f * cellW
            val jy = (rng.nextFloat() - 0.5f) * 0.4f * cellH
            val cx = box.xMin + ((i % cols) + 0.5f) * cellW + jx
            val bawah = box.yMin + ((i / cols) + 1) * cellH + jy
            // Skala tile dari lebar sel (sama yang dipakai PenempatanBbox).
            val skala = ((cellW / 1000f) / acuan)
                .coerceIn(PenempatanBbox.SKALA_MIN, PenempatanBbox.SKALA_MAKS)
            // Jangkar bawah-tengah: tengah = bawah - setengah tinggi sprite.
            val setengahTinggi = skala * PenempatanBbox.ukuranDasarDp(kategori) /
                PenempatanBbox.LEBAR_KANVAS_ACUAN_DP * 1000f / 2f
            val cy = (bawah - setengahTinggi)
                .coerceIn(box.yMin + cellH / 4f, box.yMax - cellH / 4f)
            val cxC = cx.coerceIn(box.xMin + cellW / 4f, box.xMax - cellW / 4f)
            val hw = cellW / 2f
            val hh = cellH / 2f
            PenempatanBbox.Masukan(
                kategori,
                IdentifikasiCocok.Bbox(
                    (cxC - hw).toInt(), (cy - hh).toInt(),
                    (cxC + hw).toInt(), (cy + hh).toInt()
                )
            )
        }
        // Pseudo-box selalu ada: saring null agar tipe non-null.
        return PenempatanBbox.tempatkan(pseudo).filterNotNull()
    }

    /** Total luas hamparan per id tanaman dari item klaster ber-bbox. */
    fun areaPerId(
        items: List<IdentifikasiCocok.HasilCocok>,
        luasBedengM2: Float
    ): Map<String, Float> =
        items.filter { it.klaster && it.bbox != null }
            .groupBy { it.plant.id }
            .mapValues { (_, daftar) ->
                luasHamparan(daftar.mapNotNull { it.bbox }, luasBedengM2)
            }

    /** Sufiks label jujur: "(hamparan ±X m2)". */
    fun labelHamparan(luasM2: Float): String =
        String.format(Locale.US, "(hamparan ±%.1f m2)", luasM2)
}
