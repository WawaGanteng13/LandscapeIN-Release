package com.snsnursery.landscapein.ui.canvas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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

/** Langkah tombol +/- skala grup. */
const val LANGKAH_SKALA_GRUP = 0.15f

/**
 * Panel grup D5+: jumlah terpilih + ganti via chat prompt + ubah ukuran
 * grup bersama + nudge pindah bersama + hapus + kunci + bubar.
 * Murni presentasi; logika milik ViewModel.
 */
@Composable
fun PanelGrup(
    jumlah: Int,
    onNudge: (Float, Float) -> Unit,
    onHapus: () -> Unit,
    onKunci: () -> Unit,
    onBubar: () -> Unit,
    modifier: Modifier = Modifier,
    rataSkala: Float = 1f,
    onUbahSkalaGrup: (Float) -> Unit = {},
    onGantiPromptGrup: (() -> Unit)? = null,
    onPilihSemua: (() -> Unit)? = null,
    totalElemen: Int = jumlah
) {
    val skalaTerjepit = rataSkala.coerceIn(0.4f, 2.8f)

    Column(modifier = modifier.testTag("panel_grup")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$jumlah dipilih",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Seret di kanvas untuk geser grup bersama",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onPilihSemua != null && jumlah < totalElemen) {
                    OutlinedButton(
                        onClick = onPilihSemua,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("grup_pilih_semua_button")
                    ) {
                        Text("Pilih semua", fontSize = 10.sp)
                    }
                }
                if (onGantiPromptGrup != null) {
                    Button(
                        onClick = onGantiPromptGrup,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("grup_ganti_prompt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Ganti grup via prompt AI",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Prompt AI", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Kontrol ubah ukuran (skala) seluruh grup terpilih
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("grup_skala_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Skala: ${(skalaTerjepit * 100).toInt()}%",
                fontSize = 11.sp,
                modifier = Modifier.width(68.dp)
            )
            IconButton(
                onClick = { onUbahSkalaGrup((skalaTerjepit - LANGKAH_SKALA_GRUP).coerceIn(0.4f, 2.8f)) },
                modifier = Modifier
                    .size(28.dp)
                    .testTag("grup_skala_kecil")
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Perkecil grup",
                    modifier = Modifier.size(16.dp)
                )
            }
            Slider(
                value = skalaTerjepit,
                onValueChange = { onUbahSkalaGrup(it) },
                valueRange = 0.4f..2.8f,
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("grup_skala_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            IconButton(
                onClick = { onUbahSkalaGrup((skalaTerjepit + LANGKAH_SKALA_GRUP).coerceIn(0.4f, 2.8f)) },
                modifier = Modifier
                    .size(28.dp)
                    .testTag("grup_skala_besar")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Perbesar grup",
                    modifier = Modifier.size(16.dp)
                )
            }
        }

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
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Kunci", fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onHapus,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Hapus", fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onBubar,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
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
