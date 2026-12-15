package com.snsnursery.landscapein.ui.quotation

/**
 * Lane 5 — Status pengiriman proposal yang jujur.
 *
 * Badge "Terkirim" tampil HANYA pada [ProposalDeliveryState.TERKIRIM],
 * yaitu setelah delivery-receipt sukses. Intent terkirim (WhatsApp terbuka
 * lewat intent) BELUM berarti diterima, jadi tidak memicu badge.
 */
enum class ProposalDeliveryState {
    /** Baru disiapkan, belum ada intent keluar. */
    DISIAPKAN,

    /** Intent berhasil diluncurkan, menunggu receipt. Bukan bukti terkirim. */
    INTENT_TERKIRIM,

    /** Receipt sukses setelah intent. Satu-satunya status ber-badge. */
    TERKIRIM,

    /** Intent gagal diluncurkan atau receipt gagal. */
    GAGAL
}

data class ProposalDelivery(
    val proposalId: String,
    val state: ProposalDeliveryState = ProposalDeliveryState.DISIAPKAN,
    val percobaan: Int = 0,
    val pesanTerakhir: String = ""
) {
    /** Badge "Terkirim" hanya untuk [ProposalDeliveryState.TERKIRIM]. */
    fun badgeTerkirimTampil(): Boolean = state == ProposalDeliveryState.TERKIRIM
}

/**
 * Mesin status pengiriman proposal. Murni JVM agar teruji unit.
 *
 * Aturan fail-closed: klaim receipt sukses tanpa intent yang sukses
 * diabaikan (status tidak berubah, badge tidak tampil).
 */
object ProposalDeliveryTracker {

    fun catatIntentTerkirim(
        d: ProposalDelivery,
        intentBerhasilDiluncurkan: Boolean
    ): ProposalDelivery = if (intentBerhasilDiluncurkan) {
        d.copy(state = ProposalDeliveryState.INTENT_TERKIRIM, percobaan = d.percobaan + 1)
    } else {
        d.copy(
            state = ProposalDeliveryState.GAGAL,
            percobaan = d.percobaan + 1,
            pesanTerakhir = "Intent WhatsApp gagal diluncurkan. Coba lagi."
        )
    }

    fun catatReceipt(
        d: ProposalDelivery,
        receiptSukses: Boolean,
        pesan: String = ""
    ): ProposalDelivery {
        if (receiptSukses) {
            // Tanpa intent sukses, klaim terkirim DITOLAK diam-diam.
            if (d.state != ProposalDeliveryState.INTENT_TERKIRIM) return d
            return d.copy(state = ProposalDeliveryState.TERKIRIM, pesanTerakhir = pesan)
        }
        return d.copy(
            state = ProposalDeliveryState.GAGAL,
            pesanTerakhir = pesan.ifBlank { "Delivery receipt gagal. Proposal belum tentu diterima." }
        )
    }
}
