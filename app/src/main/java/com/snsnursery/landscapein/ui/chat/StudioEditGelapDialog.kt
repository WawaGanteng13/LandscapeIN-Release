package com.snsnursery.landscapein.ui.chat

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.snsnursery.landscapein.ui.ai.BeforeAfterSlider
import com.snsnursery.landscapein.ui.theme.AppSpace
import com.snsnursery.landscapein.ui.theme.StudioGelapTheme
import com.snsnursery.landscapein.ui.theme.StudioMonoStyle

/**
 * Mode Studio Gelap layar penuh untuk mengedit foto hasil AI secara presisi.
 * Menggunakan permukaan obsidian gelap dengan bingkai seleksi tanaman hijau
 * menyala, kontrol Urung/Ulangi, pembanding Sebelum/Sesudah, dan tap langsung.
 */
@Composable
fun StudioEditGelapDialog(
    bitmap: Bitmap,
    namaGaya: String,
    sebelumBitmap: Bitmap?,
    hotspots: List<HotspotTanaman>,
    selectedHotspotId: String?,
    bisaUndo: Boolean,
    bisaRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTapFoto: (tapXNorm: Float, tapYNorm: Float, hotspot: HotspotTanaman?) -> Unit,
    onPilihHotspotChip: (HotspotTanaman) -> Unit,
    onTutup: () -> Unit
) {
    var modeBandingkan by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onTutup,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StudioGelapTheme {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("studio_edit_gelap_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    // Bilah atas mengambang studio gelap
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = onTutup,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("studio_gelap_tutup")
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Keluar Studio Gelap",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Studio Edit Gelap",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = namaGaya,
                                        style = StudioMonoStyle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = onUndo,
                                    enabled = bisaUndo,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("studio_gelap_undo")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = "Urung",
                                        tint = if (bisaUndo) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = onRedo,
                                    enabled = bisaRedo,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("studio_gelap_redo")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Redo,
                                        contentDescription = "Ulangi",
                                        tint = if (bisaRedo) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        }
                                    )
                                }
                                Button(
                                    onClick = onTutup,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("studio_gelap_selesai")
                                ) {
                                    Text("Selesai", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Kanvas foto utama
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(AppSpace.S12),
                        contentAlignment = Alignment.Center
                    ) {
                        if (modeBandingkan && sebelumBitmap != null) {
                            BeforeAfterSlider(
                                sebelum = sebelumBitmap,
                                sesudah = bitmap,
                                labelSesudah = namaGaya,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val accentColor = MaterialTheme.colorScheme.primary
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Foto studio edit gelap",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(hotspots) {
                                            detectTapGestures { offset ->
                                                val xNorm = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                val yNorm = (offset.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                val cocok = TapEditRenderHelper.cariHotspotDiTap(xNorm, yNorm, hotspots)
                                                onTapFoto(xNorm, yNorm, cocok)
                                            }
                                        }
                                        .testTag("studio_gelap_foto")
                                )

                                if (hotspots.isNotEmpty()) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        hotspots.forEach { hs ->
                                            val isSelected = hs.idKunci == selectedHotspotId
                                            val left = (hs.bbox.xMin / 1000f) * size.width
                                            val top = (hs.bbox.yMin / 1000f) * size.height
                                            val w = ((hs.bbox.xMax - hs.bbox.xMin) / 1000f) * size.width
                                            val h = ((hs.bbox.yMax - hs.bbox.yMin) / 1000f) * size.height
                                            drawRoundRect(
                                                color = if (isSelected) accentColor else Color.White.copy(alpha = 0.78f),
                                                topLeft = Offset(left, top),
                                                size = Size(w.coerceAtLeast(22f), h.coerceAtLeast(22f)),
                                                cornerRadius = CornerRadius(12f, 12f),
                                                style = Stroke(
                                                    width = if (isSelected) 5.5f else 2.5f,
                                                    pathEffect = if (isSelected) null else PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bilah bawah mengambang: chip tanaman terdeteksi + bandingkan
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.TouchApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Ketuk tanaman di foto untuk ganti, geser, atau hapus",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (sebelumBitmap != null) {
                                    FilterChip(
                                        selected = modeBandingkan,
                                        onClick = { modeBandingkan = !modeBandingkan },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Compare,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        label = {
                                            Text("Bandingkan", fontSize = 11.sp)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .testTag("studio_gelap_bandingkan")
                                    )
                                }
                            }

                            if (hotspots.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    hotspots.forEach { hs ->
                                        FilterChip(
                                            selected = hs.idKunci == selectedHotspotId,
                                            onClick = { onPilihHotspotChip(hs) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            },
                                            label = {
                                                Text(hs.plant.commonName, fontSize = 11.sp)
                                            },
                                            modifier = Modifier.height(30.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
