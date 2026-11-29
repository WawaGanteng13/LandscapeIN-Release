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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dialog ganti tanaman atau grup terpilih melalui perintah chat prompt.
 * Mendukung penggantian satu tanaman maupun seluruh grup terpilih sekaligus.
 */
@Composable
fun GantiPromptDialog(
    namaTarget: List<String>,
    saranCepat: List<String>,
    sedangMemproses: Boolean = false,
    onKirimPrompt: (String) -> Unit,
    onBatal: () -> Unit,
    onBukaKatalog: (() -> Unit)? = null
) {
    var promptTeks by rememberSaveable { mutableStateOf("") }
    val jumlah = namaTarget.size.coerceAtLeast(1)
    val judul = if (jumlah > 1) "Ganti Grup via Chat" else "Ganti Tanaman via Chat"
    val ringkasanTarget = if (jumlah == 1) {
        "Target: ${namaTarget.firstOrNull().orEmpty().ifBlank { "1 tanaman terpilih" }}"
    } else {
        val contoh = namaTarget.distinct().take(2).joinToString(", ")
        "Target: $jumlah tanaman terpilih ($contoh)"
    }

    AlertDialog(
        onDismissRequest = { if (!sedangMemproses) onBatal() },
        modifier = Modifier.testTag("ganti_prompt_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Ganti via prompt AI",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = judul,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ringkasanTarget,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = promptTeks,
                    onValueChange = { promptTeks = it },
                    enabled = !sedangMemproses,
                    label = { Text("Tulis perintah ganti tanaman") },
                    placeholder = { Text("Contoh: ganti jadi palem kuning rimbun") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ganti_prompt_input")
                )

                if (saranCepat.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Saran cepat:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        saranCepat.forEachIndexed { indeks, saran ->
                            SuggestionChip(
                                onClick = { if (!sedangMemproses) promptTeks = saran },
                                label = { Text(saran, fontSize = 11.sp) },
                                modifier = Modifier.testTag("ganti_prompt_chip_$indeks")
                            )
                        }
                    }
                }

                if (sedangMemproses) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Memproses penggantian tanaman dengan AI...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (onBukaKatalog != null && !sedangMemproses) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onBukaKatalog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ganti_prompt_buka_katalog")
                    ) {
                        Text("Atau pilih langsung dari katalog", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onKirimPrompt(promptTeks.trim()) },
                enabled = promptTeks.isNotBlank() && !sedangMemproses,
                modifier = Modifier.testTag("ganti_prompt_kirim")
            ) {
                Text("Terapkan Prompt")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onBatal,
                enabled = !sedangMemproses,
                modifier = Modifier.testTag("ganti_prompt_batal")
            ) {
                Text("Batal")
            }
        }
    )
}
