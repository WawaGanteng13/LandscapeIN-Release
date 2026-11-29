package com.snsnursery.landscapein.ui.canvas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Langkah geser nudge grup dalam rasio kanvas. */
const val LANGKAH_NUDGE_GRUP = 0.02f

/**
 * Panel grup minimal D5: jumlah terpilih + nudge pindah bersama +
 * hapus + kunci + bubar. Murni presentasi; logika milik ViewModel.
 */
@Composable
fun PanelGrup(
    jumlah: Int,
    onNudge: (Float, Float) -> Unit,
    onHapus: () -> Unit,
    onKunci: () -> Unit,
    onBubar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.testTag("panel_grup")) {
        Text(
            text = "$jumlah dipilih",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onNudge(-LANGKAH_NUDGE_GRUP, 0f) },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("grup_nudge_kiri")
                ) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Geser kiri")
                }
                IconButton(
                    onClick = { onNudge(LANGKAH_NUDGE_GRUP, 0f) },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("grup_nudge_kanan")
                ) {
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Geser kanan")
                }
                IconButton(
                    onClick = { onNudge(0f, -LANGKAH_NUDGE_GRUP) },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("grup_nudge_atas")
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Geser atas")
                }
                IconButton(
                    onClick = { onNudge(0f, LANGKAH_NUDGE_GRUP) },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("grup_nudge_bawah")
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Geser bawah")
                }
            }
            Row {
                OutlinedButton(
                    onClick = onKunci,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 8.dp, vertical = 4.dp
                    ),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Kunci", fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onHapus,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 8.dp, vertical = 4.dp
                    ),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Hapus", fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onBubar,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 8.dp, vertical = 4.dp
                    ),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Bubar", fontSize = 11.sp)
                }
            }
        }
    }
}

/**
 * Baris rotasi D6: label derajat + slider 0-360 ke jalur
 * updateElementRotation yang ADA. RAB tak tersentuh.
 */
@Composable
fun BarisPutar(
    rotasi: Float,
    terkunci: Boolean,
    onPutar: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Putar: ${rotasi.toInt()}°",
            fontSize = 11.sp,
            modifier = Modifier.width(75.dp)
        )
        Slider(
            value = rotasi.coerceIn(0f, 360f),
            onValueChange = { onPutar(it) },
            valueRange = 0f..360f,
            enabled = !terkunci,
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .testTag("baris_putar_slider")
        )
    }
}
