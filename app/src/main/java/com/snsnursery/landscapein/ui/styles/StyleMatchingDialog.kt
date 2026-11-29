package com.snsnursery.landscapein.ui.styles

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snsnursery.landscapein.data.model.GardenStyleTemplate
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.EmptyState
import com.snsnursery.landscapein.ui.theme.InfoBanner

@Composable
fun StyleMatchingDialog(
    uiState: LandscapeUiState,
    onDismiss: () -> Unit,
    onApplyStyle: (GardenStyleTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(AppCornerRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("style_matching_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Judul
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Palette,
                                    contentDescription = "Gaya taman",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Gaya dan Palet Tanaman",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pilih paket gaya siap tanam",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // UI-refresh: latar adaptif gaya aktif (fallback aman).
                com.snsnursery.landscapein.ui.theme.LatarGaya(
                    styleId = uiState.activeStyleTemplate?.id,
                    tag = "style_latar_aktif",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Penjelasan cara kerja
                InfoBanner(
                    message = "Setiap gaya berisi kombinasi penutup tanah, pohon peneduh, dan lampu yang mengikuti proporsi taman tropis."
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Daftar gaya sebagai baris
                if (uiState.styleTemplates.isEmpty()) {
                    EmptyState(
                        title = "Belum ada paket gaya",
                        message = "Paket gaya belum tersedia. Tutup dialog ini dan lanjutkan merancang manual di kanvas.",
                        actionLabel = "Tutup",
                        onAction = onDismiss
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(uiState.styleTemplates) { template ->
                            val isSelected = uiState.activeStyleTemplate?.id == template.id

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onApplyStyle(template) }
                                    .padding(vertical = 10.dp)
                                    .testTag("style_item_${template.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val thumbGaya = com.snsnursery.landscapein.ui.theme.AsetUi.thumbUntukGaya(template.id)
                                if (thumbGaya != null) {
                                    com.snsnursery.landscapein.ui.theme.GambarAset(
                                        nama = thumbGaya,
                                        tag = "style_thumb_${template.id}",
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(template.colorAccentHex),
                                    modifier = Modifier.size(12.dp)
                                ) {}
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = template.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = template.subtitle,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = template.description,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 13.sp
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Terpilih",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}
