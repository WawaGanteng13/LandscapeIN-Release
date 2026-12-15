package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.quotation.ProposalDelivery
import com.snsnursery.landscapein.ui.quotation.ProposalDeliveryState
import com.snsnursery.landscapein.ui.quotation.ProposalDeliveryTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane 5 RED — Badge "Terkirim" jujur: muncul HANYA setelah delivery-receipt
 * sukses, BUKAN saat intent terkirim.
 *
 * Kontrak: intent terkirim (WhatsApp terbuka) belum berarti diterima;
 * badge tampil hanya pada status TERKIRIM yang berasal dari receipt sukses
 * setelah intent. Intent gagal tidak memicu badge apa pun.
 */
class ProposalDeliveryBadgeTest {

    private fun baru() = ProposalDelivery(proposalId = "id-uji-1")

    @Test
    fun `badge terkirim hanya setelah receipt sukses`() {
        var d = baru()
        assertFalse(d.badgeTerkirimTampil())
        d = ProposalDeliveryTracker.catatIntentTerkirim(d, intentBerhasilDiluncurkan = true)
        assertFalse("intent terkirim belum boleh memicu badge", d.badgeTerkirimTampil())
        d = ProposalDeliveryTracker.catatReceipt(d, receiptSukses = true)
        assertEquals(ProposalDeliveryState.TERKIRIM, d.state)
        assertTrue(d.badgeTerkirimTampil())
    }

    @Test
    fun `intent gagal tidak memicu badge`() {
        var d = baru()
        d = ProposalDeliveryTracker.catatIntentTerkirim(d, intentBerhasilDiluncurkan = false)
        assertEquals(ProposalDeliveryState.GAGAL, d.state)
        assertFalse(d.badgeTerkirimTampil())
        // Receipt yang datang belakangan tanpa intent sukses tetap tidak memicu badge.
        d = ProposalDeliveryTracker.catatReceipt(d, receiptSukses = true)
        assertFalse(d.badgeTerkirimTampil())
    }

    @Test
    fun `intent terkirim belum memicu badge`() {
        val d = ProposalDeliveryTracker.catatIntentTerkirim(baru(), intentBerhasilDiluncurkan = true)
        assertEquals(ProposalDeliveryState.INTENT_TERKIRIM, d.state)
        assertFalse(d.badgeTerkirimTampil())
    }

    @Test
    fun `receipt gagal memadamkan harapan badge`() {
        var d = ProposalDeliveryTracker.catatIntentTerkirim(baru(), intentBerhasilDiluncurkan = true)
        d = ProposalDeliveryTracker.catatReceipt(d, receiptSukses = false, pesan = "pengiriman gagal")
        assertEquals(ProposalDeliveryState.GAGAL, d.state)
        assertFalse(d.badgeTerkirimTampil())
        assertTrue(d.pesanTerakhir.isNotBlank())
    }

    @Test
    fun `receipt tanpa intent ditolak fail-closed`() {
        // Tanpa intent yang sukses, klaim receipt sukses tidak bisa menandai terkirim.
        val d = ProposalDeliveryTracker.catatReceipt(baru(), receiptSukses = true)
        assertFalse(d.badgeTerkirimTampil())
        assertEquals(ProposalDeliveryState.DISIAPKAN, d.state)
    }

    @Test
    fun `coba lagi setelah gagal bisa terkirim`() {
        var d = ProposalDeliveryTracker.catatIntentTerkirim(baru(), intentBerhasilDiluncurkan = false)
        assertEquals(1, d.percobaan)
        d = ProposalDeliveryTracker.catatIntentTerkirim(d, intentBerhasilDiluncurkan = true)
        assertEquals(2, d.percobaan)
        d = ProposalDeliveryTracker.catatReceipt(d, receiptSukses = true)
        assertTrue(d.badgeTerkirimTampil())
    }
}
