package com.snsnursery.landscapein.ai.render

/**
 * Status UI bagian pratinjau render di [com.snsnursery.landscapein.ui.ai.AiSiteAnalysisDialog].
 * Matriks lengkap: diam, memuat, sukses, gagal, kuota habis.
 */
sealed interface RenderUiState {
    /** Belum ada render; tampilkan ajakan memilih gaya + tombol Render. */
    data object Idle : RenderUiState

    /** Render berjalan; tampilkan indikator muat. */
    data object Memuat : RenderUiState

    /** Render berhasil; tampilkan bitmap + label. */
    data class Sukses(
        val templateId: String,
        val namaTemplate: String,
        val label: String,
        val bitmap: android.graphics.Bitmap
    ) : RenderUiState

    /** Render gagal; tampilkan pesan + tombol coba lagi. */
    data class Gagal(val pesan: String) : RenderUiState

    /** Kuota habis; [pesan] dari backend diteruskan apa adanya ke UI. */
    data class KuotaHabis(val pesan: String) : RenderUiState
}

/** Petakan hasil backend ke status UI. */
fun RenderResult.keUiState(): RenderUiState = when (this) {
    is RenderResult.Sukses -> RenderUiState.Sukses(
        templateId = templateId,
        namaTemplate = RenderStyleTemplates.byId(templateId)?.namaIndonesia ?: templateId,
        label = label,
        bitmap = bitmap
    )
    is RenderResult.Gagal -> RenderUiState.Gagal(pesan)
    is RenderResult.KuotaHabis -> RenderUiState.KuotaHabis(pesan)
}

/** Pesan jatah harian habis (satu sumber, dipakai UI + test). */
const val PESAN_KUOTA_HABIS =
    "Kuota pratinjau render habis. Coba lagi besok atau hubungi admin SNS Nursery."

/** Pesan batas laju sesaat: boleh coba lagi segera, bukan besok. */
const val PESAN_BATAS_LAJU =
    "Server AI sedang sibuk, coba lagi beberapa saat."

/** Pesan kuota mock habis: reset saat sesi dimulai ulang, bukan besok. */
const val PESAN_KUOTA_MOCK_HABIS =
    "Kuota pratinjau mock habis. Mulai ulang sesi untuk isi ulang."
