package com.snsnursery.landscapein.ui.camera

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ui.ai.FotoCheck
import com.snsnursery.landscapein.ui.ai.PeoplePhotoGate

/**
 * Lane 3 gerbang foto fail-closed: dialog jujur saat foto ditolak.
 *
 * Override "Pakai saja" HANYA untuk cacat kualitas (gelap, datar, buram).
 * Untuk orang dan gagal-deteksi tidak ada override: penggantinya arahan
 * blur/crop/ambil ulang. Bahasa Indonesia, tanpa em-dash.
 */
@Composable
fun DialogFotoBuruk(
    hasil: FotoCheck.Hasil,
    onAmbilUlang: () -> Unit,
    onPakaiSaja: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bisaOverride = PeoplePhotoGate.bolehOverride(hasil.alasan)
    AlertDialog(
        onDismissRequest = onAmbilUlang,
        confirmButton = {
            TextButton(
                onClick = onAmbilUlang,
                modifier = Modifier.testTag("foto_buruk_ulang_btn")
            ) {
                Text("Ambil ulang", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = if (bisaOverride) {
            {
                TextButton(
                    onClick = onPakaiSaja,
                    modifier = Modifier.testTag("foto_buruk_pakai_btn")
                ) {
                    Text("Pakai saja", fontSize = 14.sp)
                }
            }
        } else {
            null
        },
        title = {
            Text(
                text = "Foto kurang bagus",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column {
                Text(
                    text = FotoCheck.pesan(hasil),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!bisaOverride) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Alternatif: blur atau crop bagian orang, " +
                            "lalu pilih foto lagi.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("foto_buruk_remediasi")
                    )
                }
            }
        },
        modifier = modifier.testTag("dialog_foto_buruk")
    )
}
