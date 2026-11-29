package com.snsnursery.landscapein.ui.consult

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.LabeledField

@Composable
fun ConsultNowDialog(
    uiState: LandscapeUiState,
    onDismiss: () -> Unit,
    onUpdateClient: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(uiState.clientName) }
    var phone by remember { mutableStateOf(uiState.clientPhone) }
    var address by remember { mutableStateOf(uiState.projectAddress) }
    var notes by remember { mutableStateOf(uiState.clientNotes) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var addressError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(AppCornerRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("consult_now_dialog")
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
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.SupportAgent,
                                    contentDescription = "Konsultasi",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Konsultasi Langsung",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Terhubung dengan tim SNS Nursery",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Ringkasan desain yang diajukan
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Ringkasan desain:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val jumlahTanaman = if (uiState.placedElements.isNotEmpty()) {
                            uiState.placedElements.size
                        } else {
                            uiState.quotationSummary?.items?.sumOf { it.quantity } ?: 0
                        }
                        Text(
                            text = "Luas lahan ${String.format("%.1f", uiState.luasKalkulasiSqm)} m2, $jumlahTanaman tanaman, estimasi Rp ${String.format("%,d", uiState.quotationSummary?.grandTotal ?: 0L)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Formulir, label di atas tiap kolom
                LabeledField(label = "Nama lengkap", errorText = nameError) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; nameError = null },
                        placeholder = { Text("Contoh: Sinta Prabowo", fontSize = 12.sp) },
                        singleLine = true,
                        isError = nameError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LabeledField(label = "Nomor WhatsApp", errorText = phoneError) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; phoneError = null },
                        placeholder = { Text("Contoh: 0812-3456-7890", fontSize = 12.sp) },
                        singleLine = true,
                        isError = phoneError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LabeledField(label = "Alamat lahan", errorText = addressError) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it; addressError = null },
                        placeholder = { Text("Contoh: Jl. Melati No. 8, BSD", fontSize = 12.sp) },
                        singleLine = true,
                        isError = addressError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LabeledField(label = "Catatan kebutuhan (opsional)", errorText = null) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("Contoh: ingin banyak peneduh", fontSize = 12.sp) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Kirim lewat WhatsApp setelah validasi
                Button(
                    onClick = {
                        var valid = true
                        if (name.trim().length < 3) {
                            nameError = "Isi nama minimal 3 huruf."
                            valid = false
                        }
                        if (phone.filter { it.isDigit() }.length < 9) {
                            phoneError = "Isi nomor HP yang valid, minimal 9 digit."
                            valid = false
                        }
                        if (address.trim().length < 10) {
                            addressError = "Isi alamat lahan dengan jelas, minimal 10 huruf."
                            valid = false
                        }
                        if (!valid) return@Button
                        onUpdateClient(name, phone, address, notes)
                        // G5: nomor CS dari DataStore (bukan hardcoded), format kanonis wa.me
                        // + try/catch + cek WhatsApp terinstal + fallback chooser (di helper).
                        val csNumber = uiState.csWhatsappNumber.ifBlank {
                            UserPrefsRepository.DEFAULT_CS_WHATSAPP
                        }
                        val message = "Halo Tim SNS Nursery Landscape,\n\nSaya ingin berkonsultasi mengenai desain lanskap:\n" +
                                "Nama: $name\n" +
                                "Kontak: $phone\n" +
                                "Lokasi: $address\n" +
                                "Luas Lahan: ${String.format("%.1f", uiState.luasKalkulasiSqm)} m2\n" +
                                "Estimasi Biaya Desain: Rp ${String.format("%,d", uiState.quotationSummary?.grandTotal ?: 0L)}\n" +
                                "Catatan: $notes\n\nMohon informasi jadwal survei lahan dan penawaran resminya. Terima kasih!"

                        WhatsappHelper.openWhatsappConsult(context, csNumber, message)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_consultation_btn")
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kirim via WhatsApp", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
