package com.snsnursery.landscapein.ui.quotation

import com.snsnursery.landscapein.data.model.QuotationSummary
import com.snsnursery.landscapein.ui.LandscapeUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * G3 — Logika komersial proposal murni JVM (tanpa dependensi Android):
 * PPN, materai, DP/termin, masa berlaku, dan nomor proposal runut.
 * Dipakai dialog pratinjau, renderer PDF, dan uji unit.
 */
const val PROPOSAL_PPN_RATE = 0.11
const val PROPOSAL_MATERAI_THRESHOLD = 5_000_000L
const val PROPOSAL_MATERAI_AMOUNT = 10_000L
const val PROPOSAL_DP_RATE = 0.3
const val PROPOSAL_TERMIN2_RATE = 0.5
const val PROPOSAL_VALIDITY_DAYS = 14

data class ProposalCommercials(
    val baseTotal: Long,
    val ppnAmount: Long,
    val materaiAmount: Long,
    val grandTotalWithTax: Long,
    val dpAmount: Long,
    val remainingAmount: Long
)

/** Rincian termin dari total berpajak: DP 30% + Termin 2 50% + pelunasan. */
data class TerminSchedule(
    val termin1Dp: Long,
    val termin2Progress: Long,
    val pelunasanSerahTerima: Long
)

/** Hitung PPN 11% + materai Rp10rb (bila subtotal+PPN >= Rp5jt) + DP 30%. */
fun computeProposalCommercials(
    baseTotal: Long,
    ppnRate: Double = PROPOSAL_PPN_RATE,
    dpRate: Double = PROPOSAL_DP_RATE
): ProposalCommercials {
    val safeBase = maxOf(0L, baseTotal)
    val ppn = (safeBase * ppnRate).toLong()
    val materai = if (safeBase + ppn >= PROPOSAL_MATERAI_THRESHOLD) PROPOSAL_MATERAI_AMOUNT else 0L
    val total = safeBase + ppn + materai
    val dp = (total * dpRate).toLong()
    return ProposalCommercials(
        baseTotal = safeBase,
        ppnAmount = ppn,
        materaiAmount = materai,
        grandTotalWithTax = total,
        dpAmount = dp,
        remainingAmount = total - dp
    )
}

/** Hitung jadwal termin dari total berpajak: DP + Termin 2 + pelunasan = total. */
fun computeTerminSchedule(
    commercials: ProposalCommercials,
    termin2Rate: Double = PROPOSAL_TERMIN2_RATE
): TerminSchedule {
    val total = maxOf(0L, commercials.grandTotalWithTax)
    val termin2 = (total * termin2Rate).toLong()
    val dp = commercials.dpAmount.coerceIn(0L, total)
    return TerminSchedule(
        termin1Dp = dp,
        termin2Progress = termin2.coerceIn(0L, maxOf(0L, total - dp)),
        pelunasanSerahTerima = maxOf(0L, total - dp - termin2)
    )
}

/** Nomor runut proposal: `SNS-2026-0007` (sequence 1..9999, di-nol-kiri 4 digit). */
fun buildProposalNumber(year: Int, sequence: Int): String {
    val seq = sequence.coerceIn(1, 9999)
    return "SNS-$year-${seq.toString().padStart(4, '0')}"
}

/**
 * Sequence 1000..9999 turunan waktu — dipakai sebagai fallback bila
 * DataStore belum memberi nomor runut (mis. ViewModel tanpa prefs).
 */
fun proposalSequenceFromTimestamp(nowMillis: Long): Int =
    ((nowMillis / 1000) % 9000).toInt() + 1000

fun buildProposalFileName(proposalNumber: String): String {
    val safe = proposalNumber.trim().replace(Regex("[^A-Za-z0-9-_]"), "-")
    return "$safe.pdf"
}

fun formatProposalDate(millis: Long): String =
    SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(Date(millis))

fun addDaysToMillis(millis: Long, days: Int): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.add(Calendar.DAY_OF_YEAR, days)
    return cal.timeInMillis
}

fun formatRupiah(value: Long): String =
    "Rp " + String.format(Locale("id", "ID"), "%,d", value)

/** Masukan lintas-lapisan untuk pratinjau, PDF, cetak, dan bagikan. */
data class ProposalPdfInput(
    val proposalNumber: String,
    val proposalDateMillis: Long,
    val validUntilMillis: Long,
    val companyName: String,
    val clientName: String,
    val clientPhone: String,
    val projectAddress: String,
    val yardAreaSqm: Float,
    val summary: QuotationSummary?,
    val commercials: ProposalCommercials,
    // Fase A: baris RAB otomatis berlabel per zona (multi-zona). Kosong =
    // proposal tanpa bagian zona (kompatibel dengan pemanggil lama).
    val rabZonaTeks: List<String> = emptyList()
)

fun LandscapeUiState.toProposalPdfInput(
    proposalNumber: String,
    dateMillis: Long,
    validUntilMillis: Long,
    commercials: ProposalCommercials
): ProposalPdfInput = ProposalPdfInput(
    proposalNumber = proposalNumber,
    proposalDateMillis = dateMillis,
    validUntilMillis = validUntilMillis,
    companyName = tenantCompanyName,
    clientName = clientName,
    clientPhone = clientPhone,
    projectAddress = projectAddress,
    yardAreaSqm = luasKalkulasiSqm,
    summary = quotationSummary,
    commercials = commercials
)

/**
 * Versi teks proposal — dipakai sebagai fallback bila PDF gagal dibuat,
 * dan sebagai acuan uji "isi PDF" (renderer menggambar baris yang sama).
 */
fun buildProposalText(input: ProposalPdfInput): String {
    val sb = StringBuilder()
    sb.appendLine("PROPOSAL ${input.proposalNumber} - ${input.companyName}")
    sb.appendLine("Arsitektur Lanskap dan Nursery")
    sb.appendLine("Tanggal: ${formatProposalDate(input.proposalDateMillis)}")
    sb.appendLine("Berlaku hingga: ${formatProposalDate(input.validUntilMillis)}")
    sb.appendLine()
    sb.appendLine("Klien: ${input.clientName} (${input.clientPhone})")
    sb.appendLine("Lokasi: ${input.projectAddress}")
    sb.appendLine("Luas area: ${input.yardAreaSqm} m2")
    sb.appendLine()
    sb.appendLine("RINCIAN MATERIAL DAN TANAMAN:")
    val summary = input.summary
    if (summary == null || summary.items.isEmpty()) {
        sb.appendLine("- (belum ada item)")
    } else {
        summary.items.forEach { item ->
            when {
                item.isSourcingRequest ->
                    sb.appendLine("- ${item.plant.commonName}: ${item.quantity} unit - Menunggu harga admin")
                item.isAiTentative ->
                    sb.appendLine("- ${item.plant.commonName}: ${item.quantity} x ${formatRupiah(item.unitPrice)} = ${formatRupiah(item.subtotal)} (estimasi tentatif AI)")
                else ->
                    sb.appendLine("- ${item.plant.commonName}: ${item.quantity} x ${formatRupiah(item.unitPrice)} = ${formatRupiah(item.subtotal)}")
            }
        }
        if (input.summary.tentativeAiItemsCount > 0) {
            sb.appendLine("Catatan: Harga tanaman desain AI bersifat tentatif menyesuaikan desain impian dan survei lapangan.")
        }
        if (input.summary.pendingExternalItemsCount > 0) {
            sb.appendLine("Catatan: ${input.summary.pendingExternalItemsCount} item menunggu harga admin, belum masuk total.")
        }
    }
    // Fase A: RAB otomatis berlabel per zona (multi-zona polygon).
    if (input.rabZonaTeks.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("RAB ZONA OTOMATIS:")
        input.rabZonaTeks.forEach { sb.appendLine(it) }
    }
    sb.appendLine()
    sb.appendLine("Subtotal: ${formatRupiah(input.commercials.baseTotal)}")
    sb.appendLine("PPN 11%: ${formatRupiah(input.commercials.ppnAmount)}")
    sb.appendLine("Materai: ${formatRupiah(input.commercials.materaiAmount)}")
    sb.appendLine("TOTAL INVESTASI: ${formatRupiah(input.commercials.grandTotalWithTax)}")
    sb.appendLine("DP 30% (Termin 1, tanda jadi): ${formatRupiah(input.commercials.dpAmount)} - Sisa pelunasan: ${formatRupiah(input.commercials.remainingAmount)}")
    val termin = computeTerminSchedule(input.commercials)
    sb.appendLine("Termin 2 (progress tanam 50%): ${formatRupiah(termin.termin2Progress)}")
    sb.appendLine("Pelunasan (serah terima): ${formatRupiah(termin.pelunasanSerahTerima)}")
    sb.appendLine("Garansi hidup bibit 30 hari.")
    sb.appendLine()
    sb.appendLine("Disetujui klien, (${input.clientName})")
    sb.appendLine("Konsultan lanskap, (Tim ${input.companyName})")
    return sb.toString()
}
