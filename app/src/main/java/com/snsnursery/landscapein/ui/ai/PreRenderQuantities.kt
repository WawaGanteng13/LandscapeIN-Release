package com.snsnursery.landscapein.ui.ai

import android.net.Uri
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository

/**
 * R1, chat-first pra-render: satu chip per tanaman dengan jumlah yang bisa diubah.
 *
 * Jumlah awal dihitung dari [SnsNurseryRepository.calculateQuantityForArea]
 * memakai palet [com.snsnursery.landscapein.ai.render.RenderStyleTemplates] dan luas lahan pengguna.
 * Jumlah final dari chip diteruskan ke [RenderRequest.jumlahTanaman] lewat
 * [PreRenderQuantities.keRenderRequest], sehingga request render selalu
 * memakai angka yang dikonfirmasi pengguna.
 *
 * Dipakai langkah Kebutuhan alur chat (read-only setelah Setuju). Tanpa
 * em-dash, Bahasa Indonesia.
 */
/** Sumber angka chip: AI (terlihat di render) vs ESTIMASI (luas). */
enum class SumberKebutuhan {
    AI, ESTIMASI
}

data class PreRenderChip(
    val plantId: String,
    val namaUmum: String,
    val jumlah: Int,
    /** Isi-klaster: luas hamparan m2 bila baris ini dari box klaster. */
    val klasterM2: Float? = null,
    /** Hitungan-ganda: asal angka untuk label panel. */
    val sumber: SumberKebutuhan = SumberKebutuhan.ESTIMASI
)

object PreRenderQuantities {

    /** Batas chip agar tetap masuk akal di UI dan quotation. */
    const val JUMLAH_MIN = 1
    const val JUMLAH_MAKS = 9999

    /**
     * Bangun chip awal dari palet template dan luas lahan.
     * Memakai [SnsNurseryRepository.calculateQuantityForArea] per spesies.
     * Mode ikut-referensi tidak punya palet sehingga kembali daftar kosong.
     */
    fun awal(
        repository: SnsNurseryRepository,
        templateId: String,
        areaSqm: Float
    ): List<PreRenderChip> {
        if (com.snsnursery.landscapein.ai.render.RenderStyleTemplates.isIkutReferensi(templateId)) return emptyList()
        val template = com.snsnursery.landscapein.ai.render.RenderStyleTemplates.byId(templateId)
            ?: com.snsnursery.landscapein.ai.render.RenderStyleTemplates.ALL.first()
        return template.paletTanamanIds.mapNotNull { id ->
            val plant = repository.getPlantById(id) ?: return@mapNotNull null
            val jumlah = repository.calculateQuantityForArea(plant, areaSqm)
            PreRenderChip(
                plantId = plant.id,
                namaUmum = plant.commonName,
                jumlah = jumlah.coerceIn(JUMLAH_MIN, JUMLAH_MAKS)
            )
        }
    }

    /** Kembalikan daftar baru dengan satu chip diubah (dijepit 1 sampai 9999). */
    fun ubah(
        chips: List<PreRenderChip>,
        plantId: String,
        jumlahBaru: Int
    ): List<PreRenderChip> {
        val jepit = jumlahBaru.coerceIn(JUMLAH_MIN, JUMLAH_MAKS)
        return chips.map { chip ->
            if (chip.plantId == plantId) chip.copy(jumlah = jepit) else chip
        }
    }

    fun keMap(chips: List<PreRenderChip>): Map<String, Int> =
        chips.associate { it.plantId to it.jumlah }

    /**
     * Peta id -> jumlah hasil identifikasi AI menjadi chip kebutuhan untuk
     * panel chat + RAB. Id tanpa nama dilewati, jumlah dijepit 1 sampai 9999.
     */
    fun dariPeta(
        jumlah: Map<String, Int>,
        namaUntuk: (plantId: String) -> String?
    ): List<PreRenderChip> =
        jumlah.mapNotNull { (id, jml) ->
            val nama = namaUntuk(id) ?: return@mapNotNull null
            PreRenderChip(
                plantId = id,
                namaUmum = nama,
                jumlah = jml.coerceIn(JUMLAH_MIN, JUMLAH_MAKS),
                sumber = SumberKebutuhan.AI
            )
        }

    /**
     * Hitungan-ganda: gabung kunci AI dengan chips user. Spesies cocok =
     * angka AI menang; spesies user yang tak dikenali AI bertahan dengan
     * angka konfirmasi + sumber ESTIMASI (tak hilang diam-diam).
     */
    fun gabung(
        terkunci: Map<String, Int>,
        chipsUser: List<PreRenderChip>,
        namaUntuk: (plantId: String) -> String?
    ): List<PreRenderChip> {
        if (terkunci.isEmpty()) return chipsUser
        val ai = dariPeta(terkunci, namaUntuk)
        val idAi = ai.map { it.plantId }.toSet()
        return ai + chipsUser.filterNot { idAi.contains(it.plantId) }
    }

    /**
     * 0.5b — Satu-satunya jalan menghitung estimasi kebutuhan:
     * jumlah x harga resmi per id. Id tak dikenal = Rp0 (bukan rusak).
     * Dipakai kartu chat (dari kebutuhan) agar selaras dengan pil kanvas
     * (dari elemen terpasang) untuk input yang setara.
     */
    fun estimasi(chips: List<PreRenderChip>, hargaSatuan: (plantId: String) -> Long): Long =
        chips.sumOf { chip -> hargaSatuan(chip.plantId) * chip.jumlah.coerceAtLeast(0) }

    /**
     * Gabung deskripsi chat dengan ringkasan jumlah untuk [RenderRequest.catatan].
     * Format memakai pemisah titik koma agar mudah dibaca backend dan pengguna.
     */
    fun keCatatan(
        deskripsi: String,
        chips: List<PreRenderChip>
    ): String {
        val dasar = deskripsi.trim().take(500)
        if (chips.isEmpty()) return dasar
        val ringkas = chips.joinToString("; ") { "${it.namaUmum} x${it.jumlah}" }.take(500)
        // Slot-temp: spesies <= 5 unit dapat slot bernomor kiri-ke-kanan.
        val slot = chips.mapNotNull {
            com.snsnursery.landscapein.ai.render.SlotTanam.barisSlot(it.namaUmum, it.jumlah)
        }.takeIf { it.isNotEmpty() }?.joinToString("; ")?.take(500)
        val jumlah = if (slot == null) {
            "Jumlah tanaman: $ringkas"
        } else {
            "Jumlah tanaman: $ringkas | $slot"
        }
        return if (dasar.isEmpty()) {
            jumlah
        } else {
            "$dasar | $jumlah"
        }
    }

    /** Bangun [RenderRequest] dari jumlah final chip. */
    fun keRenderRequest(
        fotoLahan: Uri,
        templateId: String,
        deskripsi: String,
        chips: List<PreRenderChip>,
        fotoInspirasi: Uri? = null
    ): RenderRequest = RenderRequest(
        fotoLahan = fotoLahan,
        fotoInspirasi = fotoInspirasi,
        templateId = templateId,
        catatan = keCatatan(deskripsi, chips),
        jumlahTanaman = keMap(chips)
    )
}
