package com.snsnursery.landscapein.ui.chat

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ai.render.RenderUiState
import com.snsnursery.landscapein.ui.ai.BeforeAfterSlider
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace
import com.snsnursery.landscapein.ui.theme.ErrorState
import com.snsnursery.landscapein.ui.theme.LoadingState
import com.snsnursery.landscapein.ui.theme.MonoMetricBadge
import com.snsnursery.landscapein.ui.theme.SnsBadgeText
import com.snsnursery.landscapein.ui.theme.StudioTeks

/**
 * Gelembung hasil AI di dalam chat, dilengkapi:
 * - Tap langsung di atas foto untuk memilih dan mengedit tanaman/area
 * - Urung / Ulangi (Undo / Redo) non-destruktif
 * - Pembanding Sebelum / Sesudah (BeforeAfterSlider)
 * Bahasa Indonesia, tanpa em-dash, semua tag uji lama dipertahankan.
 */
@Composable
fun ChatBubbleHasil(
    status: RenderUiState,
    namaGaya: String,
    revisi: String,
    onRevisiChange: (String) -> Unit,
    onKirimRevisi: () -> Unit,
    onSetuju: () -> Unit,
    onCobaLagi: () -> Unit,
    modifier: Modifier = Modifier,
    onBatal: (() -> Unit)? = null,
    nomorDesain: Int = 1,
    disetujui: Boolean = false,
    judulHasil: String = "",
    subJudulHasil: String = "",
    hotspots: List<HotspotTanaman> = emptyList(),
    selectedHotspotId: String? = null,
    onTapFoto: ((tapXNorm: Float, tapYNorm: Float, hotspot: HotspotTanaman?) -> Unit)? = null,
    sebelumBitmap: Bitmap? = null,
    bisaUndo: Boolean = false,
    bisaRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onBukaStudioGelap: (() -> Unit)? = null,
    // Lane 2: sisa kuota untuk dialog upgrade (fail-closed hanya tampil sisa + dialog).
    tierKuota: com.snsnursery.landscapein.auth.TierKuota =
        com.snsnursery.landscapein.auth.TierKuota.STARTER,
    sisaHarian: Int = 0,
    sisaBulanan: Int = 0,
    onHubungiAdmin: (() -> Unit)? = null
) {
    var modeBandingkan by remember { mutableStateOf(false) }
    var tampilkanDialogKuota by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(AppCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_bubble_hasil")
    ) {
        Column(modifier = Modifier.padding(AppSpace.S12)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                MonoMetricBadge(
                    text = String.format("%02d", nomorDesain),
                    highlighted = disetujui
                )
                Spacer(modifier = Modifier.width(AppSpace.S8))
                Text(
                    text = StudioTeks.rapikan(
                        "Desain %02d - %s".format(nomorDesain, namaGaya)
                    ),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_hasil_judul")
                )
                if (disetujui) {
                    Text(
                        text = "Disetujui",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = SnsBadgeText
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppSpace.S8))

            when (status) {
                is RenderUiState.Idle -> {
                    Text(
                        text = "Tekan Buat Taman untuk melihat hasil di sini.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is RenderUiState.Memuat -> {
                    LoadingState(message = "Merender dengan AI, mohon tunggu...")
                }
                is RenderUiState.Sukses -> {
                    if (modeBandingkan) {
                        BeforeAfterSlider(
                            sebelum = sebelumBitmap,
                            sesudah = status.bitmap,
                            labelSesudah = status.label,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        val primaryColor = MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(AppSpace.S32 * 7)
                                .clip(RoundedCornerShape(AppCornerRadius))
                        ) {
                            Image(
                                bitmap = status.bitmap.asImageBitmap(),
                                contentDescription = "Hasil taman ${status.namaTemplate}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(hotspots, onTapFoto) {
                                        if (onTapFoto != null) {
                                            detectTapGestures { offset ->
                                                val xNorm = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                val yNorm = (offset.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                val cocok = TapEditRenderHelper.cariHotspotDiTap(xNorm, yNorm, hotspots)
                                                onTapFoto(xNorm, yNorm, cocok)
                                            }
                                        }
                                    }
                                    .testTag("chat_hasil_foto")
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
                                            color = if (isSelected) primaryColor else Color.White.copy(alpha = 0.72f),
                                            topLeft = Offset(left, top),
                                            size = Size(w.coerceAtLeast(18f), h.coerceAtLeast(18f)),
                                            cornerRadius = CornerRadius(12f, 12f),
                                            style = Stroke(
                                                width = if (isSelected) 5f else 2.5f,
                                                pathEffect = if (isSelected) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                            )
                                        )
                                    }
                                }
                            }

                            if (onTapFoto != null) {
                                Surface(
                                    shape = RoundedCornerShape(AppCornerRadius),
                                    color = Color.Black.copy(alpha = 0.62f),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(AppSpace.S8)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.TouchApp,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Ketuk tanaman di foto untuk ganti atau geser",
                                            fontSize = 10.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Baris kontrol cepat: Studio Gelap, Bandingkan, Urung, Ulangi
                    if (onBukaStudioGelap != null || bisaUndo || bisaRedo || sebelumBitmap != null) {
                        Spacer(modifier = Modifier.height(AppSpace.S6))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpace.S6),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onBukaStudioGelap != null) {
                                FilterChip(
                                    selected = false,
                                    onClick = onBukaStudioGelap,
                                    leadingIcon = {
                                        Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text("Studio Gelap", fontSize = 11.sp) },
                                    modifier = Modifier.testTag("buka_studio_gelap_btn")
                                )
                            }
                            if (sebelumBitmap != null) {
                                FilterChip(
                                    selected = modeBandingkan,
                                    onClick = { modeBandingkan = !modeBandingkan },
                                    leadingIcon = {
                                        Icon(Icons.Default.Compare, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text("Bandingkan", fontSize = 11.sp) },
                                    modifier = Modifier.testTag("chat_before_after_toggle")
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = onUndo,
                                enabled = bisaUndo,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("chat_undo_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Urungkan perubahan",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onRedo,
                                enabled = bisaRedo,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("chat_redo_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Redo,
                                    contentDescription = "Ulangi perubahan",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(AppSpace.S8))
                    Text(
                        text = StudioTeks.rapikan(
                            judulHasil.ifBlank { "Taman $namaGaya, versi ruangmu." }
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (subJudulHasil.isNotBlank()) {
                        Text(
                            text = StudioTeks.rapikan(subJudulHasil),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(AppSpace.S10))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpace.S8),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onSetuju,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(AppSpace.S24),
                            modifier = Modifier
                                .weight(1f)
                                .height(AppSpace.S32 + AppSpace.S12)
                                .testTag("chat_setuju_btn")
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(AppSpace.S16)
                            )
                            Spacer(modifier = Modifier.width(AppSpace.S6))
                            Text("Setuju", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        TextField(
                            value = revisi,
                            onValueChange = onRevisiChange,
                            label = {
                                Text("Revisi", fontSize = 12.sp)
                            },
                            placeholder = {
                                Text("Tulis perubahan...", fontSize = 11.sp)
                            },
                            textStyle = TextStyle(fontSize = 12.sp),
                            singleLine = true,
                            shape = RoundedCornerShape(AppCornerRadius),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = onKirimRevisi,
                                    enabled = revisi.trim().isNotEmpty(),
                                    modifier = Modifier.testTag("chat_revisi_kirim_btn")
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "Kirim revisi",
                                        tint = if (revisi.trim().isNotEmpty()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(AppSpace.S16)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(2f)
                                .testTag("chat_revisi_input")
                        )
                    }
                }
                is RenderUiState.Gagal -> {
                    ErrorState(
                        judul = "Render gagal",
                        message = StudioTeks.rapikan(status.pesan),
                        onRetry = onCobaLagi
                    )
                }
                is RenderUiState.KuotaHabis -> {
                    ErrorStateTanpaAksi(
                        judul = "Kuota habis",
                        message = status.pesan
                    )
                    Spacer(modifier = Modifier.height(AppSpace.S8))
                    OutlinedButton(
                        onClick = { tampilkanDialogKuota = true },
                        modifier = Modifier.testTag("chat_kuota_btn_upgrade")
                    ) {
                        Text("Lihat Sisa & Upgrade", fontSize = 12.sp)
                    }
                    if (tampilkanDialogKuota) {
                        com.snsnursery.landscapein.ui.quota.DialogUpgradeKuota(
                            tier = tierKuota,
                            sisaHarian = sisaHarian,
                            sisaBulanan = sisaBulanan,
                            onTutup = { tampilkanDialogKuota = false },
                            onHubungiAdmin = {
                                tampilkanDialogKuota = false
                                onHubungiAdmin?.invoke()
                            }
                        )
                    }
                }
            }

            if (status is RenderUiState.Memuat) {
                Spacer(modifier = Modifier.height(AppSpace.S4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tetap di layar ini, hasil tampil otomatis.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (onBatal != null) {
                        Spacer(modifier = Modifier.width(AppSpace.S8))
                        OutlinedButton(
                            onClick = onBatal,
                            contentPadding = PaddingValues(
                                horizontal = AppSpace.S12,
                                vertical = AppSpace.S4
                            ),
                            modifier = Modifier.testTag("chat_batal_btn")
                        ) {
                            Text("Batalkan", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorStateTanpaAksi(
    judul: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpace.S32, horizontal = AppSpace.S16)
            .testTag("state_error"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(AppCornerRadius),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(AppSpace.S12))
        Text(
            text = judul,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(AppSpace.S4))
        Text(
            text = message,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
    }
}
