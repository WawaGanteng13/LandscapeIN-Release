package com.snsnursery.landscapein.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.components.CareBadgesRow
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace

/**
 * Lembar aksi kontekstual di zona jempol saat pengguna mengetuk langsung
 * tanaman atau titik area di atas foto hasil render AI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTanamanTapSheet(
    hotspot: HotspotTanaman?,
    kandidatGanti: List<PlantItem>,
    onDismiss: () -> Unit,
    onGantiSpesies: (PlantItem) -> Unit,
    onGeserDiKanvas: () -> Unit,
    onUbahViaPerintah: (String) -> Unit,
    onHapusArea: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tampilkanKandidat by remember { mutableStateOf(false) }
    var perintahArea by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("edit_tanaman_tap_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpace.S16, vertical = AppSpace.S8),
            verticalArrangement = Arrangement.spacedBy(AppSpace.S10)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hotspot?.plant?.commonName ?: "Area Titik Terpilih",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (hotspot != null) {
                            "${hotspot.plant.botanicalName} · Ketuk aksi untuk mengubah area ini"
                        } else {
                            "Ubah atau tambahkan tanaman persis di titik yang kamu ketuk"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            if (hotspot != null) {
                CareBadgesRow(plant = hotspot.plant)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.S8)
            ) {
                Button(
                    onClick = { tampilkanKandidat = !tampilkanKandidat },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tap_edit_ganti_btn")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ganti Spesies", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (hotspot != null) {
                    OutlinedButton(
                        onClick = onGeserDiKanvas,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tap_edit_geser_btn")
                    ) {
                        Icon(Icons.Default.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Geser 2.5D", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (tampilkanKandidat && kandidatGanti.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(AppSpace.S10)) {
                        Text(
                            text = if (hotspot != null) "Pilih tanaman pengganti:" else "Pilih tanaman untuk titik ini:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpace.S8),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(kandidatGanti.take(10)) { kandidat ->
                                FilterChip(
                                    selected = hotspot?.plant?.id == kandidat.id,
                                    onClick = { onGantiSpesies(kandidat) },
                                    label = {
                                        Text(
                                            text = kandidat.commonName,
                                            fontSize = 11.sp
                                        )
                                    },
                                    modifier = Modifier.testTag("tap_edit_kandidat_${kandidat.id}")
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.S8)
            ) {
                OutlinedTextField(
                    value = perintahArea,
                    onValueChange = { perintahArea = it },
                    placeholder = {
                        Text("Ubah area ini (mis. buat lebih rimbun)...", fontSize = 12.sp)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(AppCornerRadius),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tap_edit_perintah_input")
                )
                Button(
                    onClick = { onUbahViaPerintah(perintahArea.trim()) },
                    enabled = perintahArea.trim().length >= 3,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("tap_edit_perintah_kirim_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Terapkan perubahan area", modifier = Modifier.size(18.dp))
                }
            }

            OutlinedButton(
                onClick = onHapusArea,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(bottom = AppSpace.S4)
                    .testTag("tap_edit_hapus_btn")
            ) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Hapus Tanaman dari Area Ini",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(AppSpace.S8))
        }
    }
}
