package com.snsnursery.landscapein.ui.quotation

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.snsnursery.landscapein.R
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.denah.DenahBitmapRenderer
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProposalExportDialog(
    uiState: LandscapeUiState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    // Fase A: baris RAB otomatis berlabel per zona (dari ViewModel).
    rabZonaTeks: List<String> = emptyList(),
    onProposalSent: () -> Unit = {}
) {
    val context = LocalContext.current
    val quotation = uiState.quotationSummary
    val todayLabel = remember {
        SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(Date())
    }
    // G3 — nomor runut dari ViewModel/DataStore, fallback turunan waktu bila kosong.
    val nowMillis = remember { System.currentTimeMillis() }
    val fallbackNumber = remember {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        buildProposalNumber(year, proposalSequenceFromTimestamp(nowMillis))
    }
    val proposalNumber = uiState.proposalNumber.ifBlank { fallbackNumber }
    val commercials = remember(quotation) {
        computeProposalCommercials(quotation?.grandTotal ?: 0L)
    }
    val validUntilMillis = remember(nowMillis) {
        addDaysToMillis(nowMillis, PROPOSAL_VALIDITY_DAYS)
    }
    val validUntilLabel = remember(validUntilMillis) {
        formatProposalDate(validUntilMillis)
    }
    // R5 — visual proposal dari URI R4: foto lahan sebagai Sebelum,
    // PNG render lampiran sebagai Sesudah. Bitmap dimuat untuk PDF,
    // pratinjau memakai AsyncImage langsung dari URI yang sama.
    val berkasSalinanProposal = runCatching { com.snsnursery.landscapein.ui.session.FotoProyekStore.keFile(context, uiState.fotoLahanPath) }.getOrNull()
    val fotoLahanUriString = (if (berkasSalinanProposal != null) android.net.Uri.fromFile(berkasSalinanProposal).toString() else uiState.customImageUri)
    val renderLampiranUriString = uiState.renderLampiranUri
    var bmpSebelum by remember(fotoLahanUriString) { mutableStateOf<Bitmap?>(null) }
    var bmpSesudah by remember(renderLampiranUriString) { mutableStateOf<Bitmap?>(null) }
    // R6: render denah nyata dari store denah untuk seam halaman denah R5.
    // Dirender ulang tiap site berubah; dilepas saat dialog ditutup.
    val bmpDenah = remember(uiState.denahSite) {
        runCatching { DenahBitmapRenderer.renderDenahBitmap(uiState.denahSite) }.getOrNull()
    }
    androidx.compose.runtime.DisposableEffect(bmpDenah) {
        onDispose { bmpDenah?.takeIf { !it.isRecycled }?.recycle() }
    }
    LaunchedEffect(fotoLahanUriString) {
        bmpSebelum = withContext(Dispatchers.IO) {
            muatBitmapVisual(context, fotoLahanUriString)
        }
    }
    LaunchedEffect(renderLampiranUriString) {
        bmpSesudah = withContext(Dispatchers.IO) {
            muatBitmapVisual(context, renderLampiranUriString)
        }
    }
    val termin = remember(commercials) { computeTerminSchedule(commercials) }
    val scope = rememberCoroutineScope()
    var isWorking by remember { mutableStateOf(false) }
    fun buildInput(): ProposalPdfInput =
        uiState.toProposalPdfInput(proposalNumber, nowMillis, validUntilMillis, commercials)
            .copy(rabZonaTeks = rabZonaTeks)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(AppCornerRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .testTag("proposal_export_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Bilah atas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Dokumen Proposal",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.quotationSentAtMillis != null) {
                            Surface(
                                shape = RoundedCornerShape(AppCornerRadius),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.testTag("proposal_status_terkirim")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Terkirim",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Lembar proposal
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(AppCornerRadius),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Kop
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(AppCornerRadius),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_sns_logo),
                                            contentDescription = "Logo",
                                            modifier = Modifier.padding(4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = uiState.tenantCompanyName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Arsitektur Lanskap dan Nursery",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "PROPOSAL SNS",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = proposalNumber,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = todayLabel,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }

                        // Info klien
                        item {
                            Surface(
                                shape = RoundedCornerShape(AppCornerRadius),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "INFO KLIEN DAN LOKASI",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Nama: ${uiState.clientName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Kontak: ${uiState.clientPhone}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Alamat: ${uiState.projectAddress}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Luas area: ${String.format("%.1f", uiState.luasKalkulasiSqm)} m2",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // R5 — visual sebelum/sesudah dari URI R4
                        item {
                            Column(modifier = Modifier.testTag("proposal_visual_section")) {
                                Text(
                                    text = "VISUAL SEBELUM DAN SESUDAH",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ProposalVisualCell(
                                        label = "Sebelum: foto lahan",
                                        uriString = fotoLahanUriString,
                                        testTag = "proposal_visual_sebelum",
                                        modifier = Modifier.weight(1f)
                                    )
                                    ProposalVisualCell(
                                        label = "Sesudah: hasil render",
                                        uriString = renderLampiranUriString,
                                        testTag = "proposal_visual_sesudah",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (renderLampiranUriString.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Belum ada visual render. Lampirkan dari layar analisis AI agar proposal memuat halaman visual.",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Start
                                    )
                                }
                            }
                        }

                        // R6: pratinjau denah nyata (halaman denah PDF memakai bitmap sama).
                        item {
                            Column(modifier = Modifier.testTag("proposal_denah_section")) {
                                Text(
                                    text = "DENAH DESAIN",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val denah = bmpDenah
                                if (denah != null) {
                                    Image(
                                        bitmap = denah.asImageBitmap(),
                                        contentDescription = "Denah lahan ${uiState.denahSite.lebarMeter} x ${uiState.denahSite.tinggiMeter} meter",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(AppCornerRadius))
                                    )
                                } else {
                                    Text(
                                        text = "Denah belum tersedia di perangkat ini.",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Judul tabel
                        item {
                            Text(
                                text = "RINCIAN MATERIAL DAN TANAMAN",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Baris item
                        if (quotation != null) {
                            items(quotation.items) { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.plant.commonName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${item.quantity} unit @ Rp ${String.format("%,d", item.unitPrice)}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (item.isSourcingRequest) "Menunggu harga admin" else "Rp ${String.format("%,d", item.subtotal)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.isSourcingRequest) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }
                        }

                        // Fase A: RAB otomatis berlabel per zona (multi-zona).
                        if (rabZonaTeks.isNotEmpty()) {
                            item {
                                Text(
                                    text = "RAB ZONA OTOMATIS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                rabZonaTeks.forEach { baris ->
                                    Text(
                                        text = baris,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Baris jasa dan material
                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            if (uiState.includeInstallationLabor) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Jasa tanam dan penataan", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Rp ${String.format("%,d", quotation?.installationLaborCost ?: 0L)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            if (uiState.includeSoilCompost) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Tanah subur dan kompos", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Rp ${String.format("%,d", quotation?.soilAndCompostCost ?: 0L)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            if (uiState.includeDrainageLayer) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Drainase dan pasir urug", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Rp ${String.format("%,d", quotation?.drainageLayerCost ?: 0L)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        // Kotak total
                        item {
                            Surface(
                                shape = RoundedCornerShape(AppCornerRadius),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("TOTAL INVESTASI", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text("Garansi hidup bibit 30 hari", fontSize = 9.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Text(
                                        text = "Rp ${String.format("%,d", quotation?.grandTotal ?: 0L)}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        // Rincian komersial: PPN, materai, DP, masa berlaku
                        item {
                            Surface(
                                shape = RoundedCornerShape(AppCornerRadius),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "RINCIAN KOMERSIAL",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("PPN 11%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text(formatRupiah(commercials.ppnAmount), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Materai", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text(formatRupiah(commercials.materaiAmount), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Total + pajak", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(formatRupiah(commercials.grandTotalWithTax), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("DP 30% (Termin 1)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text(formatRupiah(termin.termin1Dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Termin 2 (progress 50%)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text(formatRupiah(termin.termin2Progress), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Pelunasan (serah terima)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text(formatRupiah(termin.pelunasanSerahTerima), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Masa berlaku hingga $validUntilLabel",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Tanda tangan
                        item {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Disetujui klien,", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(30.dp))
                                    Text("(${uiState.clientName})", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Konsultan lanskap,", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(30.dp))
                                    Text("(Tim SNS Nursery)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tombol utama: Kirim PDF ke WhatsApp + Bagikan / Cetak
                Button(
                    onClick = {
                        if (isWorking) return@Button
                        isWorking = true
                        scope.launch {
                            val sent = kirimProposalPdfKeWhatsapp(
                                context = context,
                                uiState = uiState,
                                rabZonaTeks = rabZonaTeks,
                                bmpSebelum = bmpSebelum,
                                bmpSesudah = bmpSesudah,
                                bmpDenah = bmpDenah
                            )
                            isWorking = false
                            if (sent) {
                                onProposalSent()
                            }
                        }
                    },
                    enabled = !isWorking,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("proposal_kirim_wa_btn")
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isWorking) "Menyiapkan PDF..." else "Kirim PDF ke WhatsApp",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Baris bagikan dan cetak
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            // G3: render PDF → simpan via MediaStore → bagikan via FileProvider
                            // (content:// + FLAG_GRANT_READ_URI_PERMISSION) ke WhatsApp/Drive.
                            if (isWorking) return@OutlinedButton
                            isWorking = true
                            scope.launch {
                                val input = buildInput()
                                val uri = withContext(Dispatchers.IO) {
                                    generateAndSaveProposalPdf(context, input, bmpSebelum, bmpSesudah, bmpDenah)
                                }
                                isWorking = false
                                if (uri != null) {
                                    Toast.makeText(
                                        context,
                                        "PDF tersimpan, pilih WhatsApp/Drive untuk berbagi",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    shareProposalPdf(
                                        context,
                                        uri,
                                        "Proposal Lanskap SNS - ${uiState.clientName}",
                                        buildProposalText(input)
                                    )
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Gagal membuat PDF, bagikan teks sebagai gantinya",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Proposal Lanskap SNS - ${uiState.clientName}")
                                        putExtra(Intent.EXTRA_TEXT, buildProposalText(input))
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Proposal"))
                                }
                            }
                        },
                        enabled = !isWorking,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isWorking) "Menyiapkan..." else "Bagikan", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            // G3: jalur cetak resmi via PrintManager/PrintedPdfDocument.
                            if (!isWorking) printProposalPdf(context, buildInput(), bmpSebelum, bmpSesudah, bmpDenah)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cetak", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * R5 — sel pratinjau visual proposal dari URI R4. Menampilkan gambar via
 * Coil bila URI ada, atau kotak info bila belum ada lampiran.
 */
@Composable
private fun ProposalVisualCell(
    label: String,
    uriString: String?,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.testTag(testTag)) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (uriString.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(AppCornerRadius),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Text(
                        text = "Belum ada gambar",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            AsyncImage(
                model = uriString,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(AppCornerRadius))
            )
        }
    }
}
