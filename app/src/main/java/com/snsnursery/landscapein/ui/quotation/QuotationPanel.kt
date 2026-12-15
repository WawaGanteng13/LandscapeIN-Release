package com.snsnursery.landscapein.ui.quotation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.data.model.QuotationSummary
import com.snsnursery.landscapein.ui.ai.RabZonaItem

/**
 * Lane 4: satu panel quotation untuk dua host ([QuotationSheetView] dan
 * tab ringkasan). Satu store [QuotationSummary] dirender identik: total,
 * luas dua desimal, baris tanaman, opsi pekerjaan, dan seksi zona.
 *
 * Tanpa Android framework selain Compose; tanpa jaringan.
 */
@Composable
fun QuotationPanel(
    summary: QuotationSummary,
    luasSqm: Float,
    isMitra: Boolean = false,
    includeInstallationLabor: Boolean = true,
    includeSoilCompost: Boolean = true,
    includeDrainageLayer: Boolean = true,
    onToggleLabor: (Boolean) -> Unit = {},
    onToggleSoilCompost: (Boolean) -> Unit = {},
    onToggleDrainage: (Boolean) -> Unit = {},
    zoneItems: List<RabZonaItem> = emptyList(),
    modifier: Modifier = Modifier
) {
    val adaTentatifAi = summary.tentativeAiItemsCount > 0
    // Satu LazyColumn sebagai root (tanpa Column pembungkus): struktur yang
    // terbukti idle-friendly di sheet (lihat diagnosis CUJ2 — Column(weight)
    // bersarang di atas LazyColumn membuat waitForIdle berputar tanpa henti
    // di Robolectric). Ringkasan total jadi item pertama daftar.
    LazyColumn(
        modifier = modifier.testTag("quotation_items_list"),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Column {
                Text(
                    text = when {
                        adaTentatifAi -> "ESTIMASI TENTATIF DESAIN AI:"
                        isMitra -> "TOTAL ESTIMASI PROYEK (8 KOMPONEN):"
                        else -> "ESTIMASI PAKET TAMAN:"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Rp ${String.format("%,d", summary.grandTotal)}",
                    style = com.snsnursery.landscapein.ui.theme.StudioMonoStyle,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Luas lahan: ${QuotationCalculator.formatLuasDuaDesimal(luasSqm)} m2, " +
                        "${summary.items.size} jenis tanaman, perkiraan ${summary.estimatedDays} hari kerja",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
        item {
            Text(
                text = if (isMitra) "Rincian tanaman dan elemen" else "Tanaman pilihan untuk taman Anda",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        items(summary.items) { item ->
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
        if (zoneItems.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "RAB zona tanam (${zoneItems.size} zona)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            items(zoneItems) { zona ->
                val menunggu = zona.menungguHargaAdmin || zona.biayaMaterial <= 0L
                val tanam = if (zona.jumlahTanaman > 0) {
                    "${zona.jumlahTanaman} ${zona.satuanTanaman}"
                } else {
                    "tanpa tanaman"
                }
                QuotationItemRow(
                    name = "[${zona.guna.label}] ${zona.labelZona}",
                    detail = "${QuotationCalculator.formatLuasDuaDesimal(zona.luasSqm)} m2, $tanam",
                    priceText = if (menunggu) {
                        "Menunggu harga admin"
                    } else {
                        "Rp ${String.format("%,d", zona.biayaMaterial)}"
                    },
                    isPending = menunggu
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
            item {
                QuotationItemRow(
                    name = "Subtotal zona tanam",
                    detail = "Masuk grandTotal di atas",
                    priceText = "Rp ${String.format("%,d", summary.zoneTotal)}",
                    isPending = false
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
        }
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isMitra) "Pekerjaan dan material dasar (8 komponen)" else "Paket pengerjaan dan media tanam",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            QuotationOptionRow(
                title = "Jasa tanam dan perapihan",
                subtitle = if (isMitra) "Rp 45.000 / m2, garansi hidup 30 hari" else "Sudah termasuk penataan dan garansi 30 hari",
                cost = summary.installationLaborCost,
                checked = includeInstallationLabor,
                onCheckedChange = onToggleLabor
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            if (isMitra) {
                QuotationOptionRow(
                    title = "Tanah subur dan kompos matang",
                    subtitle = "Rp 35.000 / m2, tebal 5 sampai 8 cm",
                    cost = summary.soilAndCompostCost,
                    checked = includeSoilCompost,
                    onCheckedChange = onToggleSoilCompost
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                QuotationOptionRow(
                    title = "Pasir dan lapisan drainase",
                    subtitle = "Rp 25.000 / m2, ijuk dan pasir urug",
                    cost = summary.drainageLayerCost,
                    checked = includeDrainageLayer,
                    onCheckedChange = onToggleDrainage
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            } else {
                val biayaMediaDanDrainase = summary.soilAndCompostCost + summary.drainageLayerCost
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
