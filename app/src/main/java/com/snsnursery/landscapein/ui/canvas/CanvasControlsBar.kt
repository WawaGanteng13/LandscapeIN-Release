package com.snsnursery.landscapein.ui.canvas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.theme.AppCornerRadius

/**
 * Bilah kanvas dua tingkat: baris utama berisi dua aksi yang paling sering
 * dipakai (tambah tanaman, lihat biaya), baris kedua berisi alat bantu
 * yang bisa digeser. Semua testTag lama dipertahankan.
 */
@Composable
fun CanvasControlsBar(
    uiState: LandscapeUiState,
    onOpenCatalog: () -> Unit,
    onOpenStyles: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenDenah: () -> Unit,
    onOpenQuotation: () -> Unit,
    onRunAiAnalysis: () -> Unit,
    onToggleAr: () -> Unit,
    onToggleGrid: () -> Unit,
    onUploadYardPhoto: () -> Unit,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
    // Fase A: toggle kanvas hidup (parallax sensor, persiapan 3D).
    kanvasHidupAktif: Boolean = false,
    onToggleKanvasHidup: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("canvas_controls_bar")
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)) {
            // Baris utama: tambah tanaman dan lihat biaya.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenCatalog,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("open_catalog_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah Tanaman", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onOpenQuotation,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("open_quotation_button")
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Rp ${String.format("%,d", uiState.quotationSummary?.grandTotal ?: 0L)}",
                        style = com.snsnursery.landscapein.ui.theme.StudioMonoStyle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Baris alat bantu: geser menyamping bila layar sempit.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Grid bantu
                FilterChip(
                    selected = uiState.showPerspectiveGrid,
                    onClick = onToggleGrid,
                    leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Grid Bantu", fontSize = 11.sp) },
                    modifier = Modifier.height(32.dp)
                )

                // Fase A: kanvas hidup (parallax sensor, persiapan 3D)
                FilterChip(
                    selected = kanvasHidupAktif,
                    onClick = onToggleKanvasHidup,
                    leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Kanvas Hidup", fontSize = 11.sp) },
                    modifier = Modifier.height(32.dp).testTag("toggle_kanvas_hidup_chip")
                )

                // Foto langsung dari kamera
                FilterChip(
                    selected = false,
                    onClick = onOpenCamera,
                    leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary) },
                    label = { Text("Ambil Foto", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.height(32.dp).testTag("open_camera_chip")
                )
                // Unggah foto dari galeri
                FilterChip(
                    selected = uiState.backgroundType == "custom",
                    onClick = onUploadYardPhoto,
                    leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary) },
                    label = { Text("Galeri HP", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    modifier = Modifier.height(32.dp)
                )

                // Kalkulator luas
                FilterChip(
                    selected = false,
                    onClick = onOpenCalculator,
                    leadingIcon = { Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("${uiState.yardAreaSqm} m2", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.height(32.dp).testTag("open_calculator_button")
                )

                // Analisis lahan
                FilterChip(
                    selected = false,
                    onClick = onRunAiAnalysis,
                    leadingIcon = { Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Analisis", fontSize = 11.sp) },
                    modifier = Modifier.height(32.dp).testTag("run_ai_analysis_button")
                )

                // Gaya taman
                FilterChip(
                    selected = false,
                    onClick = onOpenStyles,
                    leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Gaya", fontSize = 11.sp) },
                    modifier = Modifier.height(32.dp).testTag("open_styles_button")
                )

                // R6: editor denah 2D dua arah dengan AR
                FilterChip(
                    selected = false,
                    onClick = onOpenDenah,
                    leadingIcon = { Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = {
                        Text(
                            "Denah ${String.format("%.0f", uiState.denahSite.lebarMeter)}x${String.format("%.0f", uiState.denahSite.tinggiMeter)} m",
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.height(32.dp).testTag("open_denah_button")
                )

                // Pratinjau kamera
                FilterChip(
                    selected = uiState.isArCameraMode,
                    onClick = onToggleAr,
                    leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text(if (uiState.isArCameraMode) "AR Aktif" else "Lihat AR", fontSize = 11.sp) },
                    modifier = Modifier.height(32.dp)
                )
            }
        }
    }
}
