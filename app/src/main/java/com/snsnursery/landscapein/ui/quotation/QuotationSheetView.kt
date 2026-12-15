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
    onProposalSent: () -> Unit = {},
    // Lane 4: item RAB zona untuk seksi zona panel (default kosong = perilaku lama).
    zoneItems: List<com.snsnursery.landscapein.ui.ai.RabZonaItem> = emptyList()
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
                        text = "${uiState.tenantCompanyName}, luas area: ${QuotationCalculator.formatLuasDuaDesimal(uiState.luasKalkulasiSqm)} m2 (${uiState.experienceMode.label})",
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
                uiState.placedElements.isEmpty() && quotation.items.isEmpty() && zoneItems.isEmpty() -> {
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
                    // Lane 4: satu panel untuk dua host (sheet + tab).
                    QuotationPanel(
                        summary = quotation,
                        luasSqm = uiState.luasKalkulasiSqm,
                        isMitra = isMitra,
                        includeInstallationLabor = uiState.includeInstallationLabor,
                        includeSoilCompost = uiState.includeSoilCompost,
                        includeDrainageLayer = uiState.includeDrainageLayer,
                        onToggleLabor = onToggleLabor,
                        onToggleSoilCompost = onToggleSoilCompost,
                        onToggleDrainage = onToggleDrainage,
                        zoneItems = zoneItems,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Total dan aksi selalu tampil saat ada ringkasan dan isi
            if (quotation != null && (uiState.placedElements.isNotEmpty() || quotation.items.isNotEmpty() || zoneItems.isNotEmpty())) {
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Lane 4: angka total tampil satu kali di QuotationPanel di atas.
                        Text(
                            text = "Pengerjaan: ${quotation.estimatedDays} hari",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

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
