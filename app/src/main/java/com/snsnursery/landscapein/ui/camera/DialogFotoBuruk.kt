package com.snsnursery.landscapein.ui.camera

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ui.ai.FotoCheck

/**
 * Fase 2 gerbang foto: dialog jujur saat foto ditolak kualitasnya.
 * Ambil ulang kembali ke kamera; Pakai saja menerima apa adanya.
 * Bahasa Indonesia, tanpa em-dash.
 */
@Composable
fun DialogFotoBuruk(
    hasil: FotoCheck.Hasil,
    onAmbilUlang: () -> Unit,
    onPakaiSaja: () -> Unit,
    modifier: Modifier = Modifier
) {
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
        dismissButton = {
            TextButton(
                onClick = onPakaiSaja,
                modifier = Modifier.testTag("foto_buruk_pakai_btn")
            ) {
                Text("Pakai saja", fontSize = 14.sp)
            }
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
            Text(
                text = FotoCheck.pesan(hasil),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        modifier = modifier.testTag("dialog_foto_buruk")
    )
}
