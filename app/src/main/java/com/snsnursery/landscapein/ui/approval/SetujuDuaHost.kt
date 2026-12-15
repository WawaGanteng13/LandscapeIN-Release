package com.snsnursery.landscapein.ui.approval

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace

/**
 * Lane 4: satu permukaan SETUJU-2 untuk dua pemanggil. Mode DIALOG tampil
 * sebagai dialog (pengganti [SetujuDuaDialog]), mode KARTU sebagai kartu
 * inline chat (pengganti [KartuSetujuDua]). Satu kontrak tag dan state
 * [SetujuDuaState] di dua mode.
 */
enum class SetujuDuaMode { DIALOG, KARTU }

@Composable
fun SetujuDuaHost(
    mode: SetujuDuaMode,
    state: SetujuDuaState,
    onAlihkan: (Int) -> Unit,
    onSetuju: () -> Unit,
    onBatal: () -> Unit = {},
    jumlah: (Int) -> Int = { SetujuDuaStateMachine.jumlahUntuk(state, it) },
    onUbahJumlah: (Int, Int) -> Unit = { _, _ -> },
    kandidatGanti: List<PlantItem> = emptyList(),
    onGantiSpesies: (Int, PlantItem) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    when (mode) {
        SetujuDuaMode.DIALOG -> AlertDialog(
            onDismissRequest = onBatal,
            confirmButton = {
                TextButton(
                    onClick = onSetuju,
                    modifier = Modifier.testTag("setuju2_btn")
                ) {
                    Text(
                        if (state.disetujui) "Lihat 2.5D" else "Setuju",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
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
                        text = "${state.daftar.size} tanaman dikenali. Coret yang salah.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                // Dialog memberi batas tinggi sehingga panel boleh scroll
                // di sini; mode KARTU tidak scroll sendiri (induk chat yang
                // scroll) agar tak kena batas infinity LazyColumn.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    SetujuDuaPanel(
                        state = state,
                        onAlihkan = onAlihkan,
                        jumlah = jumlah,
                        onUbahJumlah = onUbahJumlah,
                        kandidatGanti = kandidatGanti,
                        onGantiSpesies = onGantiSpesies
                    )
                }
            },
            shape = RoundedCornerShape(AppCornerRadius),
            modifier = modifier.testTag("setuju2_host")
        )
        SetujuDuaMode.KARTU -> Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(AppCornerRadius),
            modifier = modifier
                .fillMaxWidth()
                .testTag("setuju2_host")
        ) {
            Column(modifier = Modifier.padding(AppSpace.S12)) {
                Text(
                    text = if (state.disetujui) {
                        "${state.daftar.size} tanaman dikonfirmasi"
                    } else {
                        "${state.daftar.size} tanaman dikenali. Coret yang salah."
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(AppSpace.S6))
                SetujuDuaPanel(
                    state = state,
                    onAlihkan = onAlihkan,
                    jumlah = jumlah,
                    onUbahJumlah = onUbahJumlah,
                    kandidatGanti = kandidatGanti,
                    onGantiSpesies = onGantiSpesies
                )
                Spacer(modifier = Modifier.height(AppSpace.S6))
                TextButton(
                    onClick = onSetuju,
                    modifier = Modifier.testTag("setuju2_btn")
                ) {
                    Text(
                        if (state.disetujui) "Lihat 2.5D" else "Setuju",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Isi bersama dua mode: daftar baris + estimasi satu mesin hitung.
 * Tag baris dan tombol mengikuti kontrak dialog lama agar satu
 * permukaan bisa menggantikan dua composable lama.
 */
@Composable
fun SetujuDuaPanel(
    state: SetujuDuaState,
    onAlihkan: (Int) -> Unit,
    jumlah: (Int) -> Int = { SetujuDuaStateMachine.jumlahUntuk(state, it) },
    onUbahJumlah: (Int, Int) -> Unit = { _, _ -> },
    kandidatGanti: List<PlantItem> = emptyList(),
    onGantiSpesies: (Int, PlantItem) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val estimasi = SetujuDuaStateMachine.estimasi(state)
    val pending = SetujuDuaStateMachine.hargaPending(state)
    var gantiIndeks by remember { mutableStateOf<Int?>(null) }
    val ganti = gantiIndeks
    val adaTentatifAi = state.daftar.indices.any { idx ->
        idx !in state.dikecualikan && !state.daftar[idx].plant.isInternalInventory &&
            !state.daftar[idx].plant.needsAdminQuote && state.daftar[idx].plant.priceIdr > 0L
    }
    // Akar panel TANPA scroll: aman ditanam di LazyColumn chat (mode
    // KARTU) maupun dibungkus scroll dialog (mode DIALOG, lihat pemanggil).
    Column(
        modifier = modifier
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpace.S6)
    ) {
        state.daftar.forEachIndexed { indeks, hasil ->
            val disertakan = indeks !in state.dikecualikan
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
                            } + " x${jumlah(indeks)}",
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
            // U5: ubah jumlah + ganti spesies per baris (kontrak kartu lama,
            // tag disatukan ke setuju2_* agar satu permukaan dua pemanggil).
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.S6),
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = { onUbahJumlah(indeks, jumlah(indeks) - 1) },
                    modifier = Modifier.testTag("setuju2_kurang_$indeks")
                ) {
                    Text("-", fontSize = 14.sp)
                }
                Text(
                    text = "${jumlah(indeks)} tanaman",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("setuju2_jumlah_$indeks")
                )
                TextButton(
                    onClick = { onUbahJumlah(indeks, jumlah(indeks) + 1) },
                    modifier = Modifier.testTag("setuju2_tambah_$indeks")
                ) {
                    Text("+", fontSize = 14.sp)
                }
                if (kandidatGanti.isNotEmpty()) {
                    TextButton(
                        onClick = { gantiIndeks = indeks },
                        modifier = Modifier.testTag("setuju2_ganti_$indeks")
                    ) {
                        Text("Ganti", fontSize = 11.sp)
                    }
                }
            }
        }
        // Panel pilih kandidat ganti (satu baris terbuka dalam satu waktu).
        if (ganti != null && kandidatGanti.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setuju2_kandidat")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ganti baris ${ganti + 1} dengan:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { gantiIndeks = null },
                        modifier = Modifier.testTag("setuju2_kandidat_tutup")
                    ) {
                        Text("Tutup", fontSize = 12.sp)
                    }
                }
                kandidatGanti.take(8).forEach { kandidat ->
                    OutlinedButton(
                        onClick = {
                            onGantiSpesies(ganti, kandidat)
                            gantiIndeks = null
                        },
                        modifier = Modifier.testTag("setuju2_kandidat_${kandidat.id}")
                    ) {
                        Text(kandidat.commonName, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(AppSpace.S6))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setuju2_estimasi")
        ) {
            Text(
                text = when {
                    pending -> "Estimasi menunggu harga admin"
                    adaTentatifAi -> "Estimasi tentatif"
                    else -> "Estimasi"
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (pending) "-" else rupiah(estimasi),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun rupiah(nilai: Long): String = "Rp " + "%,d".format(nilai)
