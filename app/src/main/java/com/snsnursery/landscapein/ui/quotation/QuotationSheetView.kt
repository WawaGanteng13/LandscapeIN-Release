package com.snsnursery.landscapein.ui.quotation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.data.model.ExperienceMode
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AsetUi
import com.snsnursery.landscapein.ui.theme.EmptyState
import com.snsnursery.landscapein.ui.theme.ErrorState
import com.snsnursery.landscapein.ui.theme.InfoBanner
import com.snsnursery.landscapein.ui.theme.LoadingState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotationSheetView(
    uiState: LandscapeUiState,
    onDismiss: () -> Unit,
    onToggleLabor: (Boolean) -> Unit,
    onToggleSoilCompost: (Boolean) -> Unit,
    onToggleDrainage: (Boolean) -> Unit,
    onOpenProposalDialog: () -> Unit,
    onConsultNow: () -> Unit,
    modifier: Modifier = Modifier,
    onBrowseCatalog: () -> Unit = {},
    onRetryQuotation: () -> Unit = {},
    rabZonaTeks: List<String> = emptyList(),
    onProposalSent: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val quotation = uiState.quotationSummary
    val isMitra = uiState.experienceMode == ExperienceMode.MITRA
    var sedangKirimWa by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("quotation_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .padding(horizontal = 16.dp)
        ) {
            // Judul
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMitra) "Kalibrasi RAB dan Penawaran Mitra" else "Ringkasan Biaya Taman Anda",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${uiState.tenantCompanyName}, luas area: ${String.format("%.1f", uiState.luasKalkulasiSqm)} m2 (${uiState.experienceMode.label})",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            if (uiState.quotationSentAtMillis != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_penawaran_terkirim")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Penawaran Terkirim lewat WhatsApp",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Penjelasan sumber harga (tentatif desain AI vs daftar resmi)
            val adaTentatifAi = (quotation?.tentativeAiItemsCount ?: 0) > 0
            InfoBanner(
                message = when {
                    adaTentatifAi ->
                        "Harga bersifat tentatif menyesuaikan tanaman hasil desain impian AI dan akan dipastikan saat survei lapangan."
                    isMitra ->
                        "Harga memakai daftar resmi SNS Nursery, siap disesuaikan komponen teknis proyek."
                    else ->
                        "Harga memakai daftar resmi SNS Nursery dengan garansi tanaman 30 hari."
                }
            )

            // Peringatan item eksternal yang menunggu harga admin
            if (quotation != null && quotation.pendingExternalItemsCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ada ${quotation.pendingExternalItemsCount} item menunggu harga admin. Total di bawah belum termasuk item itu.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                quotation == null -> {
                    LoadingState(message = "Menghitung estimasi biaya...")
                }
                uiState.placedElements.isEmpty() && quotation.items.isEmpty() -> {
                    EmptyState(
                        title = "Belum ada tanaman terpilih",
                        ilustrasi = AsetUi.EMPTY_RAB,
                        message = "Tambahkan tanaman atau setujui identifikasi AI dulu agar rincian biaya bisa dihitung.",
                        actionLabel = "Buka katalog",
                        onAction = {
                            onDismiss()
                            onBrowseCatalog()
                        }
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quotation_items_list"),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        // Rincian tanaman sebagai baris
                        item {
                            Text(
                                text = if (isMitra) "Rincian tanaman dan elemen" else "Tanaman pilihan untuk taman Anda",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        items(quotation.items) { item ->
                            val labelTentatif = if (item.isAiTentative) ", estimasi tentatif AI" else ""
                            QuotationItemRow(
                                name = item.plant.commonName,
                                detail = if (isMitra) {
                                    "${item.quantity} unit @ Rp ${String.format("%,d", item.unitPrice)} (${item.plant.botanicalName})$labelTentatif"
                                } else {
                                    "${item.quantity} unit, perawatan ${item.plant.waterNeed.label.lowercase()}$labelTentatif"
                                },
                                priceText = if (item.isSourcingRequest) {
                                    "Menunggu harga admin"
                                } else {
                                    "Rp ${String.format("%,d", item.subtotal)}"
                                },
                                isPending = item.isSourcingRequest
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        }

                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isMitra) "Pekerjaan dan material dasar (8 komponen)" else "Paket pengerjaan dan media tanam",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Opsi pekerjaan: Pemula cukup ringkas jasa tanam; Mitra lihat seluruh rincian teknis per m2
                        item {
                            QuotationOptionRow(
                                title = "Jasa tanam dan perapihan",
                                subtitle = if (isMitra) "Rp 45.000 / m2, garansi hidup 30 hari" else "Sudah termasuk penataan dan garansi 30 hari",
                                cost = quotation.installationLaborCost,
                                checked = uiState.includeInstallationLabor,
                                onCheckedChange = onToggleLabor
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            if (isMitra) {
                                QuotationOptionRow(
                                    title = "Tanah subur dan kompos matang",
                                    subtitle = "Rp 35.000 / m2, tebal 5 sampai 8 cm",
                                    cost = quotation.soilAndCompostCost,
                                    checked = uiState.includeSoilCompost,
                                    onCheckedChange = onToggleSoilCompost
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                QuotationOptionRow(
                                    title = "Pasir dan lapisan drainase",
                                    subtitle = "Rp 25.000 / m2, ijuk dan pasir urug",
                                    cost = quotation.drainageLayerCost,
                                    checked = uiState.includeDrainageLayer,
                                    onCheckedChange = onToggleDrainage
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            } else {
                                val biayaMediaDanDrainase = quotation.soilAndCompostCost + quotation.drainageLayerCost
                                QuotationItemRow(
                                    name = "Media tanam subur dan drainase",
                                    detail = "Paket dasar agar akar sehat dan tidak tergenang",
                                    priceText = "Rp ${String.format("%,d", biayaMediaDanDrainase)}",
                                    isPending = false
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }

            // Total dan aksi selalu tampil saat ada ringkasan dan isi
            if (quotation != null && (uiState.placedElements.isNotEmpty() || quotation.items.isNotEmpty())) {
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (adaTentatifAi) "Total estimasi tentatif" else "Total estimasi",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Rp ${String.format("%,d", quotation.grandTotal)}",
                                    style = com.snsnursery.landscapein.ui.theme.StudioMonoStyle,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = "Pengerjaan: ${quotation.estimatedDays} hari",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                if (sedangKirimWa) return@Button
                                sedangKirimWa = true
                                scope.launch {
                                    val terkirim = kirimProposalPdfKeWhatsapp(
                                        context = context,
                                        uiState = uiState,
                                        rabZonaTeks = rabZonaTeks
                                    )
                                    sedangKirimWa = false
                                    if (terkirim) onProposalSent()
                                }
                            },
                            enabled = !sedangKirimWa,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("kirim_pdf_wa_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (sedangKirimWa) "Menyiapkan PDF..." else "Kirim PDF ke WhatsApp",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenProposalDialog,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("export_proposal_btn")
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Proposal PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = onConsultNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("consult_now_btn")
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Konsultasi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (quotation == null) {
                ErrorState(
                    judul = "Ringkasan belum tersedia",
                    message = "Ringkasan belum tersedia. Muat ulang untuk menghitung kembali.",
                    onRetry = onRetryQuotation
                )
            }
        }
    }
}

@Composable
fun QuotationItemRow(
    name: String,
    detail: String,
    priceText: String,
    isPending: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = priceText,
            style = com.snsnursery.landscapein.ui.theme.StudioMonoStyle,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isPending) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            }
        )
    }
}

@Composable
fun QuotationOptionRow(
    title: String,
    subtitle: String,
    cost: Long,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$subtitle, Rp ${String.format("%,d", cost)}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
            )
        )
    }
}
