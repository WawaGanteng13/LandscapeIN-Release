package com.snsnursery.landscapein.ui.chat

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.components.CareBadgesRow
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace

/**
 * Chat terpadu Opsi A: kartu SETUJU-2 inline di alur chat (ganti dialog).
 * Satu sumber kebenaran: daftar + coretan dari UiState via callback.
 * Expandable: ringkas = hitungan + estimasi + tombol; bentang = daftar.
 */
@Composable
fun KartuSetujuDua(
    identifikasi: List<IdentifikasiCocok.HasilCocok>,
    dikecualikan: Set<Int>,
    estimasi: Long,
    // U3 revisi: harga cache BUKAN final. True = semua baris bertanda
    // menunggu + header estimasi pending. Goal path tidak diblokir.
    hargaPending: Boolean = false,
    onAlihkan: (Int) -> Unit,
    onSetuju: () -> Unit,
    onLihatKanvas: () -> Unit,
    disetujui: Boolean = false,
    // Tes boleh membuka rincian langsung tanpa ketuk.
    bentangAwal: Boolean = false,
    // U5: jumlah manual per baris + ganti spesies dari kandidat.
    jumlah: (Int) -> Int = { 1 },
    onUbahJumlah: (Int, Int) -> Unit = { _, _ -> },
    kandidatGanti: List<PlantItem> = emptyList(),
    onGantiSpesies: (Int, PlantItem) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var bentang by remember { mutableStateOf(bentangAwal) }
    var gantiIndeks by remember { mutableStateOf<Int?>(null) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(AppCornerRadius),
        modifier = modifier
            .fillMaxWidth()
            .testTag("kartu_setuju2")
    ) {
        Column(modifier = Modifier.padding(AppSpace.S12)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (disetujui) {
                        "${identifikasi.size} tanaman dikonfirmasi"
                    } else {
                        "${identifikasi.size} tanaman dikenali. Coret yang salah."
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { bentang = !bentang },
                    modifier = Modifier.testTag("kartu_setuju2_bentang")
                ) {
                    Text(if (bentang) "Tutup" else "Rincian")
                }
            }
            Spacer(modifier = Modifier.height(AppSpace.S6))
            val adaItemTentatifAi = identifikasi.indices.any { idx ->
                idx !in dikecualikan && !identifikasi[idx].plant.isInternalInventory &&
                    !identifikasi[idx].plant.needsAdminQuote && identifikasi[idx].plant.priceIdr > 0L
            }
            Text(
                // U3 revisi + desain AI tentatif: estimasi tampil sebagai angka tentatif bila berharga.
                text = when {
                    hargaPending -> "Estimasi menunggu harga admin"
                    adaItemTentatifAi -> "Estimasi tentatif Rp ${String.format("%,d", estimasi)}"
                    else -> "Estimasi Rp ${String.format("%,d", estimasi)}"
                },
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // U5: daftar kandidat ganti spesies ditempatkan di bagian atas rincian agar selalu mudah dijangkau.
            val ganti = gantiIndeks
            if (bentang && ganti != null && kandidatGanti.isNotEmpty()) {
                Spacer(modifier = Modifier.height(AppSpace.S6))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kartu_setuju2_kandidat")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ganti baris ${ganti + 1} dengan:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { gantiIndeks = null },
                            modifier = Modifier.testTag("kartu_setuju2_kandidat_tutup")
                        ) {
                            Text("Tutup", fontSize = 12.sp)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(AppSpace.S6)
                    ) {
                        kandidatGanti.take(8).forEach { kandidat ->
                            OutlinedButton(
                                onClick = {
                                    onGantiSpesies(ganti, kandidat)
                                    gantiIndeks = null
                                },
                                modifier = Modifier.testTag("kartu_setuju2_kandidat_${kandidat.id}")
                            ) {
                                Text(kandidat.commonName, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            if (bentang) {
                Spacer(modifier = Modifier.height(AppSpace.S6))
                identifikasi.forEachIndexed { i, h ->
                    val mati = i in dikecualikan
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kartu_setuju2_item_$i"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = h.plant.commonName,
                                fontSize = 12.sp,
                                color = if (mati) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            // U3 revisi: harga cache BUKAN final. Ada harga
                            // = menunggu konfirmasi admin; kosong/eksternal
                            // = menunggu update harga. Stok cache tampil
                            // apa adanya; goal path tidak diblokir.
                            Text(
                                text = when {
                                    h.plant.needsAdminQuote || h.plant.priceIdr <= 0 ->
                                        "Menunggu harga admin, Stok " + h.plant.currentStock
                                    !h.plant.isInternalInventory ->
                                        "Rp " + String.format("%,d", h.plant.priceIdr) +
                                            " (estimasi tentatif desain AI)"
                                    else ->
                                        "Rp " + String.format("%,d", h.plant.priceIdr) +
                                            " (menunggu konfirmasi admin), Stok " + h.plant.currentStock
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CareBadgesRow(plant = h.plant)
                            // U5: ubah jumlah + ganti spesies per baris.
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpace.S6)
                            ) {
                                TextButton(
                                    onClick = { onUbahJumlah(i, jumlah(i) - 1) },
                                    modifier = Modifier.testTag("kartu_setuju2_kurang_$i")
                                ) {
                                    Text("-", fontSize = 14.sp)
                                }
                                Text(
                                    text = "${jumlah(i)} tanaman",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("kartu_setuju2_jumlah_$i")
                                )
                                TextButton(
                                    onClick = { onUbahJumlah(i, jumlah(i) + 1) },
                                    modifier = Modifier.testTag("kartu_setuju2_tambah_$i")
                                ) {
                                    Text("+", fontSize = 14.sp)
                                }
                                if (kandidatGanti.isNotEmpty()) {
                                    TextButton(
                                        onClick = { gantiIndeks = i },
                                        modifier = Modifier.testTag("kartu_setuju2_ganti_$i")
                                    ) {
                                        Text("Ganti", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        Switch(
                            checked = !mati,
                            onCheckedChange = { onAlihkan(i) },
                            modifier = Modifier.testTag("kartu_setuju2_coret_$i")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(AppSpace.S6))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.S6)
            ) {
                if (!disetujui) {
                    Button(
                        onClick = onSetuju,
                        modifier = Modifier.testTag("kartu_setuju2_btn")
                    ) {
                        Text("Setuju")
                    }
                } else {
                    Button(
                        onClick = onLihatKanvas,
                        modifier = Modifier.testTag("kartu_setuju2_kanvas")
                    ) {
                        Text("Lihat 2.5D")
                    }
                }
            }
        }
    }
}
