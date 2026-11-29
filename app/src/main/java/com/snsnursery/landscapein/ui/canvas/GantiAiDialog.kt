package com.snsnursery.landscapein.ui.canvas

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * Konfirmasi ganti-via-AI (§3): "ganti A jadi B?" sebelum panggilan
 * inpainting. Murni presentasi; orkestrasi milik pemanggil.
 */
@Composable
fun GantiAiDialog(
    namaA: String,
    namaB: String,
    onKonfirmasi: () -> Unit,
    onBatal: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onBatal,
        modifier = modifier.testTag("ganti_ai_dialog"),
        title = { Text("Ganti tanaman via AI?") },
        text = {
            Text(
                "Ganti \"$namaA\" menjadi \"$namaB\" pada gambar render? " +
                    "Area tanaman lama digambar ulang AI mengikuti foto " +
                    "referensi katalog; bagian lain gambar tidak berubah."
            )
        },
        confirmButton = {
            TextButton(
                onClick = onKonfirmasi,
                modifier = Modifier.testTag("ganti_ai_konfirmasi")
            ) {
                Text("Ganti via AI")
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) {
                Text("Batal")
            }
        }
    )
}
