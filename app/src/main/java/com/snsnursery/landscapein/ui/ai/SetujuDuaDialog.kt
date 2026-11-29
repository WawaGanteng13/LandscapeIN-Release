package com.snsnursery.landscapein.ui.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace

/**
 * Fase 2 SETUJU-2: dialog konfirmasi identifikasi pasca-render.
 * Daftar spesies + estimasi, coret yang salah via sakelar, Setuju
 * menerapkan ke kanvas, Batal menutup tanpa mengubah apa pun.
 * Bahasa Indonesia, tanpa em-dash, token AppSpace/AppCornerRadius.
 */
@Composable
fun SetujuDuaDialog(
    identifikasi: List<IdentifikasiCocok.HasilCocok>,
    dikecualikan: Set<Int>,
    estimasi: Long,
    // U3 revisi: harga cache BUKAN final. True = baris + estimasi
    // bertanda menunggu harga admin. Goal path tidak diblokir.
    hargaPending: Boolean = false,
    onAlihkan: (Int) -> Unit,
    onSetuju: () -> Unit,
    onBatal: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onBatal,
        confirmButton = {
            TextButton(
                onClick = onSetuju,
                modifier = Modifier.testTag("setuju2_btn")
            ) {
                Text("Setuju", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onBatal,
                modifier = Modifier.testTag("setuju2_batal_btn")
            ) {
                Text("Batal", fontSize = 14.sp)
            }
        },
        title = {
            Column {
                Text(
                    text = "Hasil identifikasi",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${identifikasi.size} tanaman dikenali. Coret yang salah.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpace.S6)
            ) {
                identifikasi.forEachIndexed { indeks, hasil ->
                    val disertakan = indeks !in dikecualikan
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setuju2_baris_$indeks")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hasil.plant.commonName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(hasil.confidence * 100).toInt()}% yakin. " +
                                    when {
                                        hasil.plant.needsAdminQuote || hasil.plant.priceIdr <= 0 ->
                                            "Menunggu harga admin"
                                        !hasil.plant.isInternalInventory ->
                                            rupiah(hasil.plant.priceIdr) + " (estimasi tentatif AI)"
                                        else ->
                                            rupiah(hasil.plant.priceIdr) + " (menunggu konfirmasi admin)"
                                    },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(AppSpace.S8))
                        Switch(
                            checked = disertakan,
                            onCheckedChange = { onAlihkan(indeks) },
                            modifier = Modifier.testTag("setuju2_coret_$indeks")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(AppSpace.S6))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setuju2_estimasi")
                ) {
                    val adaTentatifAi = identifikasi.indices.any { idx ->
                        idx !in dikecualikan && !identifikasi[idx].plant.isInternalInventory &&
                            !identifikasi[idx].plant.needsAdminQuote && identifikasi[idx].plant.priceIdr > 0L
                    }
                    Text(
                        text = when {
                            hargaPending -> "Estimasi menunggu harga admin"
                            adaTentatifAi -> "Estimasi tentatif"
                            else -> "Estimasi"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        // U3 revisi: angka cache tampil hanya bila tidak pending.
                        text = if (hargaPending) "-" else rupiah(estimasi),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(AppCornerRadius),
        modifier = modifier.testTag("setuju2_dialog")
    )
}

private fun rupiah(nilai: Long): String = "Rp" + "%,d".format(nilai).replace(',', '.')
