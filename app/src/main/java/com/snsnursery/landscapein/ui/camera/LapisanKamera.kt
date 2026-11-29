package com.snsnursery.landscapein.ui.camera

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * T2 fix — lapisan kamera sumber-tunggal: SATU flag [kameraAktif]
 * menggerakkan gerbang render DAN BackHandler. Menutup belahan lama
 * (remember lokal render vs flag UiState handler) yang membuat Back
 * ditelan tanpa efek lalu HOME. Konten kamera sebagai slot agar
 * wiring-nya teruji tanpa CameraX.
 */
@Composable
fun LapisanKamera(
    kameraAktif: Boolean,
    onKembali: () -> Unit,
    kontenKamera: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = kameraAktif, onBack = onKembali)
    if (kameraAktif) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("lapisan_kamera")
        ) {
            kontenKamera()
        }
    }
}
