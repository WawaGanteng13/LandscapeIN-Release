package com.snsnursery.landscapein.ui.quotation

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * G3 — Jalur resmi proposal PDF:
 * - Cetak: `PrintManager` + `PrintDocumentAdapter` (render ulang via [renderProposalInto]).
 * - Simpan: tulis berkas via MediaStore Downloads (scoped storage, API 29+;
 *   pra-29 ke external-files lalu dibagikan sebagai `content://`).
 * - Bagikan: `FileProvider` (`content://`, `FLAG_GRANT_READ_URI_PERMISSION`)
 *   ke WhatsApp/Drive lewat chooser.
 */

/** Render proposal menjadi byte PDF A4; null bila gagal atau kosong. */
fun renderProposalPdfBytes(
    context: Context,
    input: ProposalPdfInput,
    visualSebelum: Bitmap? = null,
    visualSesudah: Bitmap? = null,
    bitmapDenah: Bitmap? = null
): ByteArray? = runCatching {
    val document = renderProposalPdf(
        context.applicationContext,
        input,
        visualSebelum,
        visualSesudah,
        bitmapDenah
    )
    try {
        java.io.ByteArrayOutputStream().use { baos ->
            document.writeTo(baos)
            baos.toByteArray().takeIf { it.isNotEmpty() }
        }
    } finally {
        document.close()
    }
}.getOrNull()

/** Render lalu simpan PDF ke FileProvider cache (plus salinan Downloads); kembalikan Uri `content://` atau null bila gagal. */
suspend fun generateAndSaveProposalPdf(
    context: Context,
    input: ProposalPdfInput,
    visualSebelum: Bitmap? = null,
    visualSesudah: Bitmap? = null,
    bitmapDenah: Bitmap? = null,
    pdfBytesRenderer: (Context, ProposalPdfInput, Bitmap?, Bitmap?, Bitmap?) -> ByteArray? = ::renderProposalPdfBytes
): android.net.Uri? = withContext(Dispatchers.IO) {
    val fileName = buildProposalFileName(input.proposalNumber)
    val bytes = runCatching {
        pdfBytesRenderer(context.applicationContext, input, visualSebelum, visualSesudah, bitmapDenah)
    }.getOrNull() ?: return@withContext null
    if (bytes.isEmpty()) return@withContext null

    // Simpan salinan ke Downloads (API 29+) atau Documents agar pengguna punya arsip permanen.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/SNSLandscape")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val mediaUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (mediaUri != null) {
                resolver.openOutputStream(mediaUri)?.use { out -> out.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(mediaUri, values, null, null)
            }
        }
    } else {
        runCatching {
            val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: context.filesDir
            if (!docsDir.exists()) docsDir.mkdirs()
            FileOutputStream(File(docsDir, fileName)).use { out -> out.write(bytes) }
        }
    }

    // Selalu kembalikan content:// FileProvider (res/xml/filepaths.xml -> proposal_cache)
    // agar lampiran PDF di WhatsApp/chooser selalu mendapat izin baca URI yang sah.
    runCatching {
        val cacheDir = File(context.cacheDir, "proposals").apply { if (!exists()) mkdirs() }
        val cacheFile = File(cacheDir, fileName)
        FileOutputStream(cacheFile).use { out -> out.write(bytes) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
    }.getOrNull()
}

/** Bagikan PDF via chooser (WhatsApp/Drive/...) dengan izin baca URI. */
fun shareProposalPdf(
    context: Context,
    uri: android.net.Uri,
    subject: String,
    text: String
) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Proposal PDF"))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak ada aplikasi berbagi PDF.", Toast.LENGTH_LONG).show()
    }
}

/** Cetak proposal lewat `PrintManager`; tampilkan Toast bila gagal dijadwalkan. */
fun printProposalPdf(
    context: Context,
    input: ProposalPdfInput,
    visualSebelum: Bitmap? = null,
    visualSesudah: Bitmap? = null,
    bitmapDenah: Bitmap? = null
) {
    try {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "Proposal ${input.proposalNumber}"
        printManager.print(jobName, object : PrintDocumentAdapter() {
            private var pdfDocument: PrintedPdfDocument? = null
            private var pageCount = 0

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                pdfDocument?.close()
                val fresh = PrintedPdfDocument(context.applicationContext, newAttributes)
                val (w, h) = mediaSizeToPoints(newAttributes.mediaSize)
                pageCount = renderProposalInto(
                    fresh, context.applicationContext, input, w, h,
                    visualSebelum, visualSesudah, bitmapDenah
                )
                pdfDocument = fresh
                if (pageCount > 0) {
                    callback?.onLayoutFinished(
                        PrintDocumentInfo.Builder(jobName)
                            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                            .setPageCount(pageCount)
                            .build(),
                        newAttributes != oldAttributes
                    )
                } else {
                    callback?.onLayoutFailed("Gagal menyusun halaman proposal.")
                }
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination?.fileDescriptor).use { out ->
                        pdfDocument?.writeTo(out)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }

            override fun onFinish() {
                pdfDocument?.close()
                pdfDocument = null
            }
        }, null)
    } catch (e: Exception) {
        Toast.makeText(context, "Cetak gagal dijadwalkan: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

/**
 * Buat berkas PDF proposal lengkap (sebelum/sesudah, denah, RAB per zona) lalu
 * kirim langsung ke WhatsApp (atau chooser bila WhatsApp belum terpasang).
 */
suspend fun kirimProposalPdfKeWhatsapp(
    context: Context,
    uiState: com.snsnursery.landscapein.ui.LandscapeUiState,
    rabZonaTeks: List<String> = emptyList(),
    bmpSebelum: Bitmap? = null,
    bmpSesudah: Bitmap? = null,
    bmpDenah: Bitmap? = null,
    pdfBytesRenderer: (Context, ProposalPdfInput, Bitmap?, Bitmap?, Bitmap?) -> ByteArray? = ::renderProposalPdfBytes
): Boolean {
    val nowMillis = System.currentTimeMillis()
    val fallbackNumber = buildProposalNumber(
        java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
        proposalSequenceFromTimestamp(nowMillis)
    )
    val proposalNumber = uiState.proposalNumber.ifBlank { fallbackNumber }
    val commercials = computeProposalCommercials(uiState.quotationSummary?.grandTotal ?: 0L)
    val validUntilMillis = addDaysToMillis(nowMillis, PROPOSAL_VALIDITY_DAYS)
    val input = uiState.toProposalPdfInput(proposalNumber, nowMillis, validUntilMillis, commercials)
        .copy(rabZonaTeks = rabZonaTeks)

    val loaded = withContext(Dispatchers.IO) {
        val berkasLahan = runCatching {
            com.snsnursery.landscapein.ui.session.FotoProyekStore.keFile(context, uiState.fotoLahanPath)
        }.getOrNull()
        val uriLahan = if (berkasLahan != null) {
            android.net.Uri.fromFile(berkasLahan).toString()
        } else {
            uiState.customImageUri
        }
        val sblm = bmpSebelum ?: muatBitmapVisual(context, uriLahan)
        val ssdh = bmpSesudah ?: muatBitmapVisual(context, uiState.renderLampiranUri)
        val generatedDenah = if (bmpDenah == null) {
            runCatching {
                com.snsnursery.landscapein.ui.denah.DenahBitmapRenderer.renderDenahBitmap(uiState.denahSite)
            }.getOrNull()
        } else null
        Triple(sblm, ssdh, generatedDenah)
    }

    val finalDenah = bmpDenah ?: loaded.third
    return try {
        val uri = generateAndSaveProposalPdf(
            context = context,
            input = input,
            visualSebelum = loaded.first,
            visualSesudah = loaded.second,
            bitmapDenah = finalDenah,
            pdfBytesRenderer = pdfBytesRenderer
        )
        val text = buildProposalText(input)
        val subject = "Proposal Lanskap SNS - ${uiState.clientName}"
        if (uri != null) {
            com.snsnursery.landscapein.ui.consult.WhatsappHelper.sharePdfToWhatsapp(
                context = context,
                pdfUri = uri,
                subject = subject,
                message = text
            )
        } else {
            com.snsnursery.landscapein.ui.consult.WhatsappHelper.openWhatsappConsult(
                context = context,
                csNumberRaw = uiState.csWhatsappNumber,
                message = text
            )
        }
    } finally {
        loaded.third?.takeIf { !it.isRecycled }?.recycle()
    }
}

