package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import android.net.Uri
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository

/**
 * R3: gerbang katalog anti-halusinasi untuk visualisasi render.
 *
 * Sebelum render, cocokkan [RenderStyleTemplate.paletTanamanIds] template dan
 * peta jumlah R1 ([RenderRequest.jumlahTanaman]) ke [SnsNurseryRepository].
 * Spesies tak dikenal TIDAK dirender diam-diam: validasi mengembalikan
 * [RenderResult.Gagal] berbahasa Indonesia yang mengarahkan ke alur
 * Sourcing Request yang sudah ada (katalog mode eksternal + admin).
 *
 * Murni lokal: hanya lookup repositori, tanpa jaringan dan tanpa kunci.
 * Perilaku backend sukses tidak berubah: bila semua id dikenal, pemanggil
 * mendelegasikan ke backend apa adanya lewat [renderTervalidasi].
 *
 * Semua string UI di sini memakai tanda hubung biasa (-) dan
 * TIDAK memakai em-dash.
 */
object RenderCatalogGate {

    /**
     * Status stok satu spesies untuk ringkasan di dialog konfirmasi R1.
     *
     * @param dikenal false bila id tidak ada di katalog mana pun.
     * @param perluSourcing true bila butuh alur Sourcing Request
     *   (spesies eksternal atau stok kurang dari jumlah diminta).
     */
    data class StatusStokTanaman(
        val plantId: String,
        val namaUmum: String,
        val diminta: Int,
        val stok: Int,
        val tersedia: Boolean,
        val perluSourcing: Boolean,
        val dikenal: Boolean
    )

    /**
     * Cari id asing: id di palet template atau peta jumlah yang tidak ada
     * di katalog [repository] (internal maupun eksternal).
     * Template tak dikenal dilaporkan sebagai satu id berupa templateId,
     * KECUALI mode ikut-referensi (tanpa palet, hanya jumlah yang diperiksa).
     */
    fun cariIdAsing(
        templateId: String,
        jumlahTanaman: Map<String, Int>,
        repository: SnsNurseryRepository
    ): List<String> {
        if (RenderStyleTemplates.isIkutReferensi(templateId)) {
            return jumlahTanaman.keys.filter { id -> repository.getPlantById(id) == null }
        }
        val template = RenderStyleTemplates.byId(templateId)
            ?: return listOf(templateId)
        val kandidat = LinkedHashSet<String>()
        kandidat.addAll(template.paletTanamanIds)
        kandidat.addAll(jumlahTanaman.keys)
        return kandidat.filter { id -> repository.getPlantById(id) == null }
    }

    /** Overload untuk [RenderRequest] langsung. */
    fun cariIdAsing(
        request: RenderRequest,
        repository: SnsNurseryRepository
    ): List<String> = cariIdAsing(request.templateId, request.jumlahTanaman, repository)

    /**
     * Validasi katalog sebelum render. Kembalikan null bila lolos
     * (semua id dikenal), atau [RenderResult.Gagal] berpesan bila ada
     * spesies asing atau gaya tak dikenal. Mode ikut-referensi tidak punya
     * palet template sehingga hanya jumlah tanaman yang diperiksa.
     * Tidak memanggil jaringan.
     */
    fun validasi(
        request: RenderRequest,
        repository: SnsNurseryRepository
    ): RenderResult.Gagal? {
        if (RenderStyleTemplates.isIkutReferensi(request.templateId)) {
            val asing = request.jumlahTanaman.keys.filter { id ->
                repository.getPlantById(id) == null
            }
            if (asing.isEmpty()) return null
            return RenderResult.Gagal(pesanSpesiesAsing(asing))
        }
        val template = RenderStyleTemplates.byId(request.templateId)
            ?: return RenderResult.Gagal(
                "Gaya '${request.templateId}' tidak dikenal. Pilih ulang gaya render."
            )
        val asing = LinkedHashSet<String>()
        template.paletTanamanIds.forEach { id ->
            if (repository.getPlantById(id) == null) asing.add(id)
        }
        request.jumlahTanaman.keys.forEach { id ->
            if (repository.getPlantById(id) == null) asing.add(id)
        }
        if (asing.isEmpty()) return null
        return RenderResult.Gagal(pesanSpesiesAsing(asing.toList()))
    }

    /**
     * Render lewat [backend] hanya bila [validasi] lolos. Bila ada spesies
     * asing, kembalikan Gagal tanpa memanggil backend sama sekali
     * (tanpa jaringan, tanpa memakai kuota).
     */
    suspend fun renderTervalidasi(
        backend: AiRenderBackend,
        request: RenderRequest,
        repository: SnsNurseryRepository
    ): RenderResult = validasi(request, repository) ?: backend.render(request)

    /**
     * Lane 4: validasi daftar id spesies terkait revisi/tap-edit. Kembalikan
     * null bila lolos (semua id ada di katalog atau daftar kosong), atau
     * [RenderResult.Gagal] berpesan bila ada id asing. Murni lookup lokal.
     */
    fun validasiIds(
        idsTerkait: List<String>,
        repository: SnsNurseryRepository
    ): RenderResult.Gagal? {
        val asing = idsTerkait.distinct().filter { id ->
            repository.getPlantById(id) == null
        }
        if (asing.isEmpty()) return null
        return RenderResult.Gagal(pesanSpesiesAsing(asing))
    }

    /**
     * Lane 4: revisi lanjutan lewat [backend] hanya bila [validasiIds] lolos.
     * Id asing diblokir sebelum backend (tanpa jaringan, tanpa kuota).
     * Daftar kosong = lolos seperti perilaku lama.
     */
    suspend fun renderLanjutanTervalidasi(
        backend: AiRenderBackend,
        gambarDasar: Bitmap,
        fotoReferensi: Uri?,
        instruksi: String,
        idsTerkait: List<String>,
        repository: SnsNurseryRepository
    ): RenderResult = validasiIds(idsTerkait, repository)
        ?: backend.renderLanjutan(
            gambarDasar = gambarDasar,
            fotoReferensi = fotoReferensi,
            instruksi = instruksi
        )

    /**
     * Lane 4: ganti-via-AI lewat [backend] hanya bila [validasiIds] lolos.
     */
    suspend fun renderGantiTervalidasi(
        backend: AiRenderBackend,
        request: GantiRequest,
        idsTerkait: List<String>,
        repository: SnsNurseryRepository
    ): RenderResult = validasiIds(idsTerkait, repository)
        ?: backend.renderGanti(request)

    /**
     * Pesan Gagal untuk spesies asing: menyebut id asing dan mengarahkan
     * ke alur Sourcing Request yang sudah ada. Tanpa em-dash.
     */
    fun pesanSpesiesAsing(idAsing: List<String>): String {
        val daftar = idAsing.take(5).joinToString(", ")
        val tambahan = if (idAsing.size > 5) " dan ${idAsing.size - 5} lainnya" else ""
        return "Spesies ($daftar$tambahan) belum ada di katalog SNS Nursery " +
            "sehingga tidak divisualkan agar tidak menghalusinasi stok. " +
            "Ajukan lewat Sourcing Request di katalog untuk verifikasi admin " +
            "sebelum render ulang."
    }

    /**
     * Ringkasan ketersediaan stok untuk dialog konfirmasi R1.
     * Id tak dikenal tetap dicatat dengan dikenal = false agar dialog
     * tidak menampilkannya diam-diam sebagai tersedia.
     */
    fun ringkasanStok(
        jumlahTanaman: Map<String, Int>,
        repository: SnsNurseryRepository
    ): List<StatusStokTanaman> {
        return jumlahTanaman.map { (id, diminta) ->
            val plant = repository.getPlantById(id)
            if (plant == null) {
                StatusStokTanaman(
                    plantId = id,
                    namaUmum = id,
                    diminta = diminta,
                    stok = 0,
                    tersedia = false,
                    perluSourcing = true,
                    dikenal = false
                )
            } else {
                val butuhSourcing = plant.needsAdminQuote ||
                    !plant.isInternalInventory ||
                    plant.currentStock < diminta
                StatusStokTanaman(
                    plantId = plant.id,
                    namaUmum = plant.commonName,
                    diminta = diminta,
                    stok = plant.currentStock,
                    tersedia = plant.currentStock >= diminta &&
                        plant.isInternalInventory &&
                        !plant.needsAdminQuote,
                    perluSourcing = butuhSourcing,
                    dikenal = true
                )
            }
        }
    }

    /** Satu baris status per spesies, tanpa em-dash. */
    fun formatStatus(status: StatusStokTanaman): String = when {
        !status.dikenal ->
            "${status.namaUmum}: butuh ${status.diminta}, tidak dikenal di katalog - ajukan Sourcing Request"
        status.perluSourcing && status.stok <= 0 ->
            "${status.namaUmum}: butuh ${status.diminta}, stok kosong - perlu Sourcing Request"
        status.perluSourcing ->
            "${status.namaUmum}: butuh ${status.diminta}, stok ${status.stok} - stok terbatas, perlu Sourcing Request bila kurang"
        status.tersedia ->
            "${status.namaUmum}: butuh ${status.diminta}, stok ${status.stok} - tersedia"
        else ->
            "${status.namaUmum}: butuh ${status.diminta}, stok ${status.stok} - stok terbatas"
    }

    /**
     * Satu kalimat ringkasan untuk header dialog.
     * Contoh: "Stok katalog: 3 dari 4 jenis tersedia".
     */
    fun formatRingkasan(daftar: List<StatusStokTanaman>): String {
        if (daftar.isEmpty()) return "Stok katalog: belum ada tanaman pada gaya ini"
        val tersedia = daftar.count { it.tersedia }
        return "Stok katalog: $tersedia dari ${daftar.size} jenis tersedia di stok internal"
    }
}
