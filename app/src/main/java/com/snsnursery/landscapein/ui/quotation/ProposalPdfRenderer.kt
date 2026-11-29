package com.snsnursery.landscapein.ui.quotation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.pdf.PrintedPdfDocument
import com.snsnursery.landscapein.R

/**
 * R5 — Renderer proposal PDF A4: kop + logo `ic_sns_logo`, halaman visual
 * sebelum/sesudah (bitmap dari URI R4), tabel item dari
 * [QuotationSummary][com.snsnursery.landscapein.data.model.QuotationSummary], baris komersial
 * N5 (PPN/materai/DP/termin/masa berlaku/nomor runut), blok tanda tangan,
 * dan seam halaman denah untuk R6 ([tambahHalamanDenah]).
 *
 * Isi yang digambar identik dengan [buildProposalText] agar pratinjau,
 * PDF, dan teks fallback selalu konsisten.
 */
private const val PAGE_W = 595 // A4 @72dpi, portrait
private const val PAGE_H = 842
private const val MARGIN = 40f
private const val CONTENT_W = PAGE_W - 80f

fun renderProposalPdf(
    context: Context,
    input: ProposalPdfInput,
    visualSebelum: Bitmap? = null,
    visualSesudah: Bitmap? = null,
    bitmapDenah: Bitmap? = null
): PrintedPdfDocument {
    val attrs = PrintAttributes.Builder()
        .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
        .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
        .build()
    val document = PrintedPdfDocument(context, attrs)
    renderProposalInto(document, context, input, PAGE_W, PAGE_H, visualSebelum, visualSesudah, bitmapDenah)
    return document
}

fun mediaSizeToPoints(mediaSize: PrintAttributes.MediaSize?): Pair<Int, Int> {
    val size = mediaSize ?: PrintAttributes.MediaSize.ISO_A4
    val w = (size.widthMils * 72 / 1000).toInt().coerceIn(200, 2000)
    val h = (size.heightMils * 72 / 1000).toInt().coerceIn(200, 2000)
    return w to h
}

/**
 * R5 — Muat bitmap visual proposal dari [uriString] (foto lahan R4 atau PNG
 * render lampiran R4). Null bila URI kosong, mock, atau tidak terbaca;
 * pemanggil menampilkan halaman visual apa adanya tanpa placeholder gambar.
 */
fun muatBitmapVisual(context: Context, uriString: String?, sisiMaks: Int = 1024): Bitmap? {
    if (uriString.isNullOrBlank()) return null
    return runCatching {
        val uri = Uri.parse(uriString)
        val resolver = context.contentResolver
        val batas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, batas) }
        if (batas.outWidth <= 0 || batas.outHeight <= 0) return@runCatching null
        var sampel = 1
        while (maxOf(batas.outWidth, batas.outHeight) / sampel > sisiMaks && sampel < 16) sampel *= 2
        val opsi = BitmapFactory.Options().apply { inSampleSize = sampel }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opsi) }
    }.getOrNull()
}

/**
 * R5 — Skala proporsional agar gambar muat di area tanpa distorsi.
 * Kembalikan 0 bila ukuran sumber atau area tidak valid.
 */
fun hitungSkalaMuat(
    lebarSumber: Int,
    tinggiSumber: Int,
    lebarArea: Float,
    tinggiArea: Float
): Float {
    if (lebarSumber <= 0 || tinggiSumber <= 0 || lebarArea <= 0f || tinggiArea <= 0f) return 0f
    return minOf(lebarArea / lebarSumber, tinggiArea / tinggiSumber)
}

/**
 * R5 — Isi halaman denah (judul + bitmap + kaki) yang digambar ke [canvas].
 * Inti gambar dari [tambahHalamanDenah]; dipisah agar logika gambar teruji
 * tanpa dokumen PDF framework.
 */
fun gambarIsiHalamanDenah(
    canvas: Canvas,
    bitmapDenah: Bitmap,
    pageW: Int,
    pageH: Int,
    teksKaki: String
) {
    val primary = Color.rgb(0x1B, 0x4D, 0x3E)
    val gray = Color.rgb(0x5F, 0x63, 0x68)
    fun paint(size: Float, bold: Boolean, color: Int, align: Paint.Align = Paint.Align.LEFT): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        }
    val section = paint(10f, true, primary)
    val small = paint(8.5f, false, gray)
    val footer = paint(8f, false, gray, Paint.Align.CENTER)

    var y = MARGIN
    canvas.drawText("DENAH DESAIN", MARGIN, y, section)
    y += 14f
    canvas.drawText("Denah hasil perancangan mengikuti gambar di bawah.", MARGIN, y, small)
    y += 16f

    val areaH = pageH - y - 60f
    val skala = hitungSkalaMuat(bitmapDenah.width, bitmapDenah.height, CONTENT_W, areaH)
    if (skala > 0f) {
        val dw = bitmapDenah.width * skala
        val dh = bitmapDenah.height * skala
        val kiri = MARGIN + (CONTENT_W - dw) / 2f
        val tujuan = android.graphics.RectF(kiri, y, kiri + dw, y + dh)
        canvas.drawBitmap(bitmapDenah, null, tujuan, Paint(Paint.FILTER_BITMAP_FLAG))
    }
    canvas.drawText(teksKaki, pageW / 2f, (pageH - 28).toFloat(), footer)
}

/**
 * R5 — Abstraksi halaman dokumen agar alur gambar proposal teruji tanpa
 * framework PDF. Produksi memakai [PdfSink], uji memakai sink palsu.
 */
interface ProposalPageSink {
    fun bukaHalaman(pageW: Int, pageH: Int, nomor: Int): Canvas
    fun tutupHalaman()
    val jumlahHalaman: Int
}

/** Sink produksi: bungkus [PdfDocument] (termasuk `PrintedPdfDocument`). */
class PdfSink(private val document: PdfDocument) : ProposalPageSink {
    private var halamanKini: PdfDocument.Page? = null
    private var jumlah = 0
    override fun bukaHalaman(pageW: Int, pageH: Int, nomor: Int): Canvas {
        val page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, nomor).create())
        halamanKini = page
        return page.canvas
    }
    override fun tutupHalaman() {
        halamanKini?.let { document.finishPage(it) }
        halamanKini = null
        jumlah++
    }
    override val jumlahHalaman: Int get() = jumlah
}

/**
 * R5 — Inti seam denah ke sink (dipakai dokumen produksi maupun uji).
 * Kembalikan 1 (satu halaman ditambahkan).
 */
fun tambahHalamanDenahKeSink(
    sink: ProposalPageSink,
    bitmapDenah: Bitmap,
    pageW: Int = PAGE_W,
    pageH: Int = PAGE_H,
    kakiHalaman: String? = null
): Int {
    val nomor = sink.jumlahHalaman
    val canvas = sink.bukaHalaman(pageW, pageH, nomor)
    gambarIsiHalamanDenah(
        canvas,
        bitmapDenah,
        pageW,
        pageH,
        kakiHalaman ?: "Denah desain - halaman ${nomor + 1}"
    )
    sink.tutupHalaman()
    return 1
}

/**
 * R5 — Seam halaman denah untuk R6: gambar satu halaman penuh berisi
 * [bitmapDenah] (data nyata dari kanvas denah R6) di akhir dokumen.
 * Menerima [PdfDocument] agar bisa dipakai dari dokumen cetak maupun uji.
 * Kembalikan 1 (satu halaman ditambahkan).
 */
fun tambahHalamanDenah(
    document: PdfDocument,
    bitmapDenah: Bitmap,
    pageW: Int = PAGE_W,
    pageH: Int = PAGE_H,
    kakiHalaman: String? = null
): Int = tambahHalamanDenahKeSink(PdfSink(document), bitmapDenah, pageW, pageH, kakiHalaman)

/** Gambar seluruh halaman ke [document]; kembalikan jumlah halaman. */
fun renderProposalInto(
    document: PrintedPdfDocument,
    context: Context,
    input: ProposalPdfInput,
    pageW: Int = PAGE_W,
    pageH: Int = PAGE_H,
    visualSebelum: Bitmap? = null,
    visualSesudah: Bitmap? = null,
    bitmapDenah: Bitmap? = null
): Int = gambarProposal(
    PdfSink(document), context, input, pageW, pageH,
    visualSebelum, visualSesudah, bitmapDenah
)

/**
 * R5 — Inti gambar proposal ke [ProposalPageSink] agar alur halaman teruji
 * tanpa dokumen PDF framework. Kembalikan jumlah halaman yang digambar.
 */
fun gambarProposal(
    sink: ProposalPageSink,
    context: Context,
    input: ProposalPdfInput,
    pageW: Int = PAGE_W,
    pageH: Int = PAGE_H,
    visualSebelum: Bitmap? = null,
    visualSesudah: Bitmap? = null,
    bitmapDenah: Bitmap? = null
): Int {
    val primary = Color.rgb(0x1B, 0x4D, 0x3E)
    val gray = Color.rgb(0x5F, 0x63, 0x68)
    val lightBox = Color.rgb(0xF1, 0xF3, 0xF4)

    fun paint(size: Float, bold: Boolean, color: Int, align: Paint.Align = Paint.Align.LEFT): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        }

    val title = paint(16f, true, primary)
    val subtitle = paint(9f, false, gray)
    val headRight = paint(12f, true, primary, Paint.Align.RIGHT)
    val headRightSmall = paint(9f, false, gray, Paint.Align.RIGHT)
    val section = paint(10f, true, primary)
    val body = paint(10f, false, Color.BLACK)
    val bodyBold = paint(10f, true, Color.BLACK)
    val small = paint(8.5f, false, gray)
    val smallBold = paint(8.5f, true, Color.BLACK)
    val right = paint(10f, false, Color.BLACK, Paint.Align.RIGHT)
    val rightBold = paint(10f, true, primary, Paint.Align.RIGHT)
    val totalStyle = paint(14f, true, primary)
    val footer = paint(8f, false, gray, Paint.Align.CENTER)

    var pageIndex = 0
    var canvas: Canvas = sink.bukaHalaman(pageW, pageH, pageIndex)
    var y = MARGIN

    fun drawFooter() {
        canvas.drawText(
            "Halaman ${pageIndex + 1} - ${input.companyName} - ${input.proposalNumber}",
            pageW / 2f,
            (pageH - 28).toFloat(),
            footer
        )
    }

    fun finishPage() {
        drawFooter()
        sink.tutupHalaman()
    }

    fun need(h: Float) {
        if (y + h > pageH - 60) {
            finishPage()
            pageIndex++
            canvas = sink.bukaHalaman(pageW, pageH, pageIndex)
            y = MARGIN
        }
    }

    fun rule() {
        need(14f)
        val p = Paint().apply { color = primary; strokeWidth = 1.5f }
        canvas.drawLine(MARGIN, y, pageW - MARGIN, y, p)
        y += 12f
    }

    /** Gambar satu bitmap visual proporsional selebar konten; kembalikan tinggi pakai. */
    fun drawVisualBitmap(bitmap: Bitmap, tinggiMaks: Float): Float {
        if (bitmap.width <= 0 || bitmap.height <= 0) return 0f
        val skala = hitungSkalaMuat(bitmap.width, bitmap.height, CONTENT_W, tinggiMaks)
        if (skala <= 0f) return 0f
        val dw = bitmap.width * skala
        val dh = bitmap.height * skala
        val kiri = MARGIN + (CONTENT_W - dw) / 2f
        val tujuan = android.graphics.RectF(kiri, y, kiri + dw, y + dh)
        canvas.drawBitmap(bitmap, null, tujuan, Paint(Paint.FILTER_BITMAP_FLAG))
        return dh
    }

    // ---- R5: halaman visual sebelum/sesudah (hanya bila minimal satu ada) ----
    if (visualSebelum != null || visualSesudah != null) {
        canvas.drawText("VISUAL SEBELUM DAN SESUDAH", MARGIN, y, section)
        y += 14f
        if (visualSebelum != null) {
            need(30f)
            canvas.drawText("Sebelum: foto lahan", MARGIN, y, smallBold)
            y += 6f
            need(120f)
            y += drawVisualBitmap(visualSebelum, 220f) + 10f
        } else {
            need(16f)
            canvas.drawText("Sebelum: foto lahan tidak tersedia di perangkat ini", MARGIN, y, small)
            y += 14f
        }
        if (visualSesudah != null) {
            need(30f)
            canvas.drawText("Sesudah: hasil render terlampir", MARGIN, y, smallBold)
            y += 6f
            need(120f)
            y += drawVisualBitmap(visualSesudah, 220f) + 10f
        } else {
            need(16f)
            canvas.drawText("Sesudah: visual render belum dilampirkan dari layar analisis", MARGIN, y, small)
            y += 14f
        }
        finishPage()
        pageIndex++
        canvas = sink.bukaHalaman(pageW, pageH, pageIndex)
        y = MARGIN
    }

    // ---- Kop: logo + nama perusahaan | nomor + tanggal ----
    need(60f)
    val logo = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_sns_logo)
    }.getOrNull()
    if (logo != null) {
        val scaled = Bitmap.createScaledBitmap(logo, 44, 44, true)
        canvas.drawBitmap(scaled, MARGIN, y, null)
        if (scaled != logo) logo.recycle()
    } else {
        canvas.drawText("SNS", MARGIN, y + 20f, title)
    }
    canvas.drawText(input.companyName, MARGIN + 54f, y + 18f, title)
    canvas.drawText("Arsitektur Lanskap dan Nursery", MARGIN + 54f, y + 32f, subtitle)
    canvas.drawText("PROPOSAL SNS", (pageW - MARGIN), y + 14f, headRight)
    canvas.drawText(input.proposalNumber, (pageW - MARGIN), y + 27f, headRightSmall)
    canvas.drawText(formatProposalDate(input.proposalDateMillis), (pageW - MARGIN), y + 39f, headRightSmall)
    y += 56f
    rule()

    // ---- Info klien ----
    need(72f)
    val boxTop = y
    val boxPaint = Paint().apply { color = lightBox }
    val borderPaint = Paint().apply { color = gray; style = Paint.Style.STROKE; strokeWidth = 1f }
    y += 76f
    canvas.drawRect(MARGIN, boxTop, pageW - MARGIN, y, boxPaint)
    canvas.drawRect(MARGIN, boxTop, pageW - MARGIN, y, borderPaint)
    canvas.drawText("INFO KLIEN DAN LOKASI", MARGIN + 8f, boxTop + 14f, section)
    canvas.drawText("Nama: ${input.clientName}", MARGIN + 8f, boxTop + 28f, body)
    canvas.drawText("Kontak: ${input.clientPhone}", MARGIN + 8f, boxTop + 41f, body)
    canvas.drawText("Alamat: ${input.projectAddress}", MARGIN + 8f, boxTop + 54f, body)
    canvas.drawText("Luas area: ${String.format(java.util.Locale.US, "%.1f", input.yardAreaSqm)} m2", MARGIN + 8f, boxTop + 67f, bodyBold)
    y += 10f

    // ---- Tabel item ----
    need(20f)
    canvas.drawText("RINCIAN MATERIAL DAN TANAMAN", MARGIN, y, section)
    y += 14f
    val summary = input.summary
    if (summary == null || summary.items.isEmpty()) {
        need(16f)
        canvas.drawText("(belum ada item)", MARGIN, y, small)
        y += 14f
    } else {
        summary.items.forEach { item ->
            need(30f)
            canvas.drawText(item.plant.commonName, MARGIN, y, bodyBold)
            val rightText = if (item.isSourcingRequest) "Menunggu harga admin" else formatRupiah(item.subtotal)
            canvas.drawText(rightText, pageW - MARGIN, y, right)
            y += 12f
            canvas.drawText(
                "${item.quantity} unit @ ${formatRupiah(item.unitPrice)}",
                MARGIN,
                y,
                small
            )
            y += 14f
        }
        if (summary.pendingExternalItemsCount > 0) {
            need(16f)
            canvas.drawText(
                "Catatan: ${summary.pendingExternalItemsCount} item menunggu harga admin, belum masuk total.",
                MARGIN,
                y,
                small
            )
            y += 14f
        }
    }

    // Fase A: RAB otomatis berlabel per zona (multi-zona polygon), bungkus baris tanpa terpotong.
    if (input.rabZonaTeks.isNotEmpty()) {
        need(20f)
        canvas.drawText("RAB ZONA OTOMATIS", MARGIN, y, section)
        y += 14f
        input.rabZonaTeks.forEach { baris ->
            wrapPdfLine(baris, maxChars = 84).forEach { potongan ->
                need(14f)
                canvas.drawText(potongan, MARGIN, y, small)
                y += 13f
            }
        }
    }

    // ---- Jasa dan material dasar ----
    need(16f)
    canvas.drawText("PEKERJAAN DAN MATERIAL DASAR", MARGIN, y, section)
    y += 13f
    fun costRow(label: String, cost: Long) {
        need(15f)
        canvas.drawText(label, MARGIN, y, body)
        canvas.drawText(formatRupiah(cost), pageW - MARGIN, y, right)
        y += 14f
    }
    if (input.summary != null) {
        // Tampilkan sesuai toggle terakhir via biaya nol = tidak diambil.
        if (input.summary.installationLaborCost > 0) costRow("Jasa tanam dan penataan", summary!!.installationLaborCost)
        if (input.summary.soilAndCompostCost > 0) costRow("Tanah subur dan kompos", summary!!.soilAndCompostCost)
        if (input.summary.drainageLayerCost > 0) costRow("Drainase dan pasir urug", summary!!.drainageLayerCost)
    }

    // ---- Blok komersial N5: subtotal, PPN, materai, total, DP/termin, masa berlaku ----
    need(140f)
    y += 4f
    val c = input.commercials
    val termin = computeTerminSchedule(c)
    canvas.drawText("Subtotal", MARGIN, y, body)
    canvas.drawText(formatRupiah(c.baseTotal), pageW - MARGIN, y, right)
    y += 14f
    canvas.drawText("PPN 11%", MARGIN, y, body)
    canvas.drawText(formatRupiah(c.ppnAmount), pageW - MARGIN, y, right)
    y += 14f
    canvas.drawText("Materai", MARGIN, y, body)
    canvas.drawText(formatRupiah(c.materaiAmount), pageW - MARGIN, y, right)
    y += 16f
    canvas.drawText("TOTAL INVESTASI", MARGIN, y, bodyBold)
    canvas.drawText(formatRupiah(c.grandTotalWithTax), pageW - MARGIN, y, totalStyle.apply { textAlign = Paint.Align.RIGHT })
    y += 14f
    canvas.drawText("DP 30% / Termin 1 (tanda jadi)", MARGIN, y, smallBold)
    canvas.drawText(formatRupiah(termin.termin1Dp), pageW - MARGIN, y, right)
    y += 13f
    canvas.drawText("Termin 2 (progress tanam 50%)", MARGIN, y, small)
    canvas.drawText(formatRupiah(termin.termin2Progress), pageW - MARGIN, y, right)
    y += 13f
    canvas.drawText("Pelunasan (serah terima)", MARGIN, y, small)
    canvas.drawText(formatRupiah(termin.pelunasanSerahTerima), pageW - MARGIN, y, right)
    y += 13f
    canvas.drawText("Masa berlaku: hingga ${formatProposalDate(input.validUntilMillis)} (14 hari)", MARGIN, y, small)
    y += 12f
    canvas.drawText("Garansi hidup bibit 30 hari.", MARGIN, y, small)
    y += 18f

    // ---- Blok tanda tangan ----
    need(80f)
    val leftX = MARGIN + CONTENT_W * 0.22f
    val rightX = MARGIN + CONTENT_W * 0.78f
    canvas.drawText("Disetujui klien,", leftX, y, small.apply { textAlign = Paint.Align.CENTER })
    canvas.drawText("Konsultan lanskap,", rightX, y, paint(8.5f, false, gray, Paint.Align.CENTER))
    y += 36f
    canvas.drawText("(${input.clientName})", leftX, y, smallBold.apply { textAlign = Paint.Align.CENTER })
    canvas.drawText("(Tim ${input.companyName})", rightX, y, paint(8.5f, true, Color.BLACK, Paint.Align.CENTER))
    y += 14f

    finishPage()

    // ---- R6 seam: halaman denah di akhir bila bitmap tersedia ----
    if (bitmapDenah != null) {
        tambahHalamanDenahKeSink(
            sink,
            bitmapDenah,
            pageW,
            pageH,
            "Denah desain - ${input.companyName} - ${input.proposalNumber}"
        )
    }
    return sink.jumlahHalaman
}

internal fun wrapPdfLine(text: String, maxChars: Int = 84): List<String> {
    if (text.length <= maxChars) return listOf(text)
    val lines = mutableListOf<String>()
    var remaining = text.trim()
    while (remaining.length > maxChars) {
        val slice = remaining.substring(0, maxChars)
        val breakIdx = slice.lastIndexOf(' ').takeIf { it > maxChars / 2 } ?: maxChars
        lines.add(remaining.substring(0, breakIdx).trimEnd())
        remaining = remaining.substring(breakIdx).trimStart()
    }
    if (remaining.isNotEmpty()) lines.add(remaining)
    return lines
}

