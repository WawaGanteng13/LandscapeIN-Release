package com.snsnursery.landscapein.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ui.StatusTahapZona

/**
 * F3-UI dialog orkestrasi tahap zona: daftar zona terurut + tombol
 * render-per-tahap + progres + batal. Murni presentasi; eksekusi
 * milik pemanggil ([PelukisBertahap] + Job korutin).
 */
@Composable
fun DialogTahapZona(
    daftar: List<StatusTahapZona>,
    berjalan: Boolean,
    selesai: Int,
    total: Int,
    onRenderSampai: (Int) -> Unit,
    onRenderSemua: () -> Unit,
    onBatal: () -> Unit,
    onTutup: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onTutup,
        modifier = modifier.testTag("dialog_tahap_zona"),
        title = { Text("Render per zona") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "$selesai / $total tahap selesai",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { selesai.toFloat() / total.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                daftar.forEachIndexed { indeks, baris ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = baris.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = labelStatus(baris.status),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onRenderSampai(indeks) },
                            enabled = !berjalan,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 8.dp, vertical = 2.dp
                            ),
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("tahap_render_$indeks")
                        ) {
                            Text("Render", fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    onClick = onBatal,
                    enabled = berjalan,
                    modifier = Modifier.testTag("tahap_batal")
                ) {
                    Text("Batal")
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(
                    onClick = onRenderSemua,
                    enabled = !berjalan,
                    modifier = Modifier.testTag("tahap_semua")
                ) {
                    Text("Render semua")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onTutup) {
                Text("Tutup")
            }
        }
    )
}

private fun labelStatus(status: StatusTahapZona.Status): String = when (status) {
    StatusTahapZona.Status.MENUNGGU -> "Menunggu"
    StatusTahapZona.Status.BERJALAN -> "Berjalan"
    StatusTahapZona.Status.SELESAI -> "Selesai"
    StatusTahapZona.Status.GAGAL -> "Gagal"
    StatusTahapZona.Status.DILEWATI -> "Dilewati"
}
