package com.snsnursery.landscapein.ui.ai

/**
 * Fase A: aturan sirkulasi.
 *
 * Zona tangga/pintu/jalur adalah larangan tanam (pelajaran kasus teras Wawa):
 * render prompt wajib menjaga area itu tetap bisa dilewati, dan validasi
 * 2.5D menolak penempatan elemen yang menghalangi jalan.
 *
 * Murni Kotlin/JVM: tanpa Android, tanpa jaringan, tanpa kunci.
 * Semua string memakai tanda hubung biasa (-) dan tanpa em-dash.
 */
enum class JenisLarangan(val label: String) {
    TANGGA("tangga"),
    PINTU("pintu"),
    JALUR("jalur"),
}

data class ZonaLarangan(
    val id: String,
    val label: String,
    val jenis: JenisLarangan,
    val polygon: List<TitikAreaTanam> = emptyList(),
)

sealed interface HasilSirkulasi {
    /** Penempatan lolos: di luar semua zona larangan. */
    data object Lolos : HasilSirkulasi

    /** Penempatan ditolak: [alasan] layak tampil langsung ke pengguna. */
    data class Ditolak(val alasan: String) : HasilSirkulasi
}

object AturanSirkulasi {

    /** Uji titik rasio di dalam polygon rasio (ray casting). */
    fun titikDiDalam(polygon: List<TitikAreaTanam>, x: Float, y: Float): Boolean {
        if (polygon.size < 3) return false
        var diDalam = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[j]
            if (!a.xRatio.isFinite() || !a.yRatio.isFinite() ||
                !b.xRatio.isFinite() || !b.yRatio.isFinite()
            ) return false
            if ((a.yRatio > y) != (b.yRatio > y)) {
                val xPotong = (b.xRatio - a.xRatio) * (y - a.yRatio) /
                    (b.yRatio - a.yRatio) + a.xRatio
                if (x < xPotong) diDalam = !diDalam
            }
            j = i
        }
        return diDalam
    }

    /**
     * Validasi penempatan kanvas 2.5D: tolak bila titik rasio masuk zona
     * larangan pertama yang cocok. Koordinat non-finite ikut ditolak agar
     * tidak lolos diam-diam.
     */
    fun validasiPenempatan(
        xRatio: Float,
        yRatio: Float,
        larangan: List<ZonaLarangan>,
    ): HasilSirkulasi {
        if (!xRatio.isFinite() || !yRatio.isFinite()) {
            return HasilSirkulasi.Ditolak(
                "Posisi tanaman tidak valid. Geser lagi ke area tanam.",
            )
        }
        val kena = larangan.firstOrNull { zona ->
            titikDiDalam(zona.polygon, xRatio, yRatio)
        }
        if (kena == null) return HasilSirkulasi.Lolos
        return HasilSirkulasi.Ditolak(
            "Jangan menutupi ${kena.label}. " +
                "Geser tanaman keluar dari area ${kena.jenis.label} agar tetap bisa dilewati.",
        )
    }

    /**
     * Tambahkan instruksi sirkulasi ke prompt render Inggris agar model
     * menjaga area tangga/pintu/jalur tetap bisa dilewati. Daftar kosong =
     * prompt dikembalikan apa adanya.
     */
    fun tambahInstruksiSirkulasi(
        promptInggris: String,
        labelZona: List<String>,
    ): String {
        if (labelZona.isEmpty()) return promptInggris
        val daftar = labelZona.map { it.trim() }.filter { it.isNotBlank() }.take(5)
        if (daftar.isEmpty()) return promptInggris
        return "$promptInggris Keep these circulation areas strictly clear of " +
            "plants and objects: ${daftar.joinToString(", ")} " +
            "(stairs, doors and pathways must stay passable)."
    }

    /**
     * Zona larangan bawaan dari pelajaran kasus teras Wawa: tangga teras
     * kanan, pintu utama tengah-atas, dan jalur jalan bawah. Disengaja tidak
     * menabrak slot tanam bawaan template agar desain bawaan tetap lolos.
     */
    fun zonaTerasWawaBawaan(): List<ZonaLarangan> = listOf(
        ZonaLarangan(
            id = "larangan-tangga",
            label = "tangga teras",
            jenis = JenisLarangan.TANGGA,
            polygon = listOf(
                TitikAreaTanam(0.86f, 0.35f),
                TitikAreaTanam(1.00f, 0.35f),
                TitikAreaTanam(1.00f, 0.95f),
                TitikAreaTanam(0.86f, 0.95f),
            ),
        ),
        ZonaLarangan(
            id = "larangan-pintu",
            label = "pintu utama",
            jenis = JenisLarangan.PINTU,
            polygon = listOf(
                TitikAreaTanam(0.40f, 0.02f),
                TitikAreaTanam(0.60f, 0.02f),
                TitikAreaTanam(0.60f, 0.30f),
                TitikAreaTanam(0.40f, 0.30f),
            ),
        ),
        ZonaLarangan(
            id = "larangan-jalur",
            label = "jalur jalan teras",
            jenis = JenisLarangan.JALUR,
            polygon = listOf(
                TitikAreaTanam(0.00f, 0.88f),
                TitikAreaTanam(0.86f, 0.88f),
                TitikAreaTanam(0.86f, 1.00f),
                TitikAreaTanam(0.00f, 1.00f),
            ),
        ),
    )
}
