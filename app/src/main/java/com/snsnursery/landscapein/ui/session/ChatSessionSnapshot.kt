package com.snsnursery.landscapein.ui.session

import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaTanam

/**
 * 0.5a — Potret sesi chat yang selamat dari buka-tutup aplikasi
 * (temuan E2E Muse #1). Hanya data ringan; bitmap/foto besar
 * disimpan sebagai URI/path, bukan byte.
 *
 * T3 — Riwayat render ikut selamat via [daftarRenderTersimpan]: metadata
 * ringan (foto, template, nama PNG); bitmap PNG dibaca dari
 * [RenderPngStore] saat restore, bukan dari snapshot.
 */
data class ChatSessionSnapshot(
    val keinginan: String = "",
    val templateIdPilih: String? = null,
    val referensiUri: String? = null,
    val fotoUri: String? = null,
    // Picker-bind: path salinan milik aplikasi (relatif filesDir).
    // Default null = kompatibel dengan snapshot lama.
    val fotoPath: String? = null,
    val backgroundType: String = "kosong",
    val polygonAreaTanam: List<TitikAreaTanam> = emptyList(),
    val renderDisetujui: Boolean = false,
    val workflowStep: Int = 6,
    val yardAreaSqm: Float = 8.5f,
    val placedElements: List<PlacedElement> = emptyList(),
    val daftarZonaTanam: List<ZonaTanam> = emptyList(),
    val daftarRenderTersimpan: List<RenderTersimpan> = emptyList()
)

/**
 * T3 — Satu turn render yang tersimpan: metadata + nama file PNG.
 * Bitmap dibaca dari [RenderPngStore] via [namaPng] saat restore.
 */
data class RenderTersimpan(
    val fotoLahan: String = "",
    val templateId: String = "",
    val namaPng: String = ""
)
