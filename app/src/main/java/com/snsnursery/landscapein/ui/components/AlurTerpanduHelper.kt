package com.snsnursery.landscapein.ui.components

import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.LandscapeViewModel

/**
 * Alur terpandu 5 langkah yang ringkas agar pengguna pemula maupun mitra
 * selalu melihat posisi langkah aktif dan ajakan berikutnya tanpa menu bertumpuk.
 * Semua teks bersih Bahasa Indonesia (memenuhi aturan StudioTeks).
 */
enum class LangkahTerpandu(
    val nomor: Int,
    val judul: String,
    val ajakan: String
) {
    FOTO_INSPIRASI(
        nomor = 1,
        judul = "Foto dan Inspirasi",
        ajakan = "Pilih foto lahan dan inspirasi gaya taman"
    ),
    RENDER_EDIT(
        nomor = 2,
        judul = "Render dan Edit",
        ajakan = "Buat visual taman lalu ketuk tanaman untuk edit"
    ),
    IDENTIFIKASI(
        nomor = 3,
        judul = "Identifikasi Tanaman",
        ajakan = "Periksa jenis tanaman dan jumlah kebutuhan"
    ),
    KANVAS_AR(
        nomor = 4,
        judul = "Kanvas, Denah, dan AR",
        ajakan = "Atur posisi di kanvas 2.5D atau pratinjau AR"
    ),
    RAB_KIRIM(
        nomor = 5,
        judul = "RAB dan Kirim",
        ajakan = "Tinjau estimasi biaya lalu kirim PDF ke WhatsApp"
    )
}

object AlurTerpanduHelper {

    fun tentukanLangkahAktif(state: LandscapeUiState): LangkahTerpandu {
        val fotoAda = state.backgroundType != "kosong" &&
            (state.backgroundType != "custom" || state.customImageUri != null || state.fotoLahanPath != null)
        return when {
            !fotoAda -> LangkahTerpandu.FOTO_INSPIRASI
            !state.renderDisetujui && !state.renderInlineDisetujui -> LangkahTerpandu.RENDER_EDIT
            state.identifikasi.isNotEmpty() && state.identifikasiTerkunci == null -> LangkahTerpandu.IDENTIFIKASI
            state.tabAktif == LandscapeViewModel.TAB_PENAWARAN ||
                state.showQuotationSheet ||
                state.showProposalDialog ||
                state.quotationSentAtMillis != null -> LangkahTerpandu.RAB_KIRIM
            state.placedElements.isEmpty() || state.tabAktif == LandscapeViewModel.TAB_KANVAS -> LangkahTerpandu.KANVAS_AR
            else -> LangkahTerpandu.RAB_KIRIM
        }
    }
}
