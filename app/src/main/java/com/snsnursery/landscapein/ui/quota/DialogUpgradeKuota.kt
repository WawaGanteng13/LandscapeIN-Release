package com.snsnursery.landscapein.ui.quota

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.snsnursery.landscapein.auth.QuotaPolicy
import com.snsnursery.landscapein.auth.TierKuota

/**
 * Lane 2 — Dialog upgrade kuota (fail-closed).
 *
 * Klien TIDAK menghitung atau meloloskan jatah: dialog ini hanya menampilkan
 * sisa (dari server atau cache lokal) + ajakan upgrade. Tanpa em-dash.
 */
@Composable
fun DialogUpgradeKuota(
    tier: TierKuota,
    sisaHarian: Int,
    sisaBulanan: Int,
    onTutup: () -> Unit,
    onHubungiAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val batas = QuotaPolicy.batasUntuk(tier)
    val namaTier = if (tier == TierKuota.STARTER) "Starter" else "Pro"
    AlertDialog(
        onDismissRequest = onTutup,
        title = {
            Text(
                "Kuota render habis",
                modifier = Modifier.testTag("kuota_dialog_judul")
            )
        },
        text = {
            Column(modifier = modifier.fillMaxWidth()) {
                Text(
                    "Paket $namaTier: sisa $sisaHarian dari ${batas.harian} " +
                        "hari ini, sisa $sisaBulanan dari ${batas.bulanan} bulan ini.",
                    fontSize = 13.sp,
                    modifier = Modifier.testTag("kuota_dialog_sisa")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    QuotaPolicy.pesanButuhUpgrade(tier),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onHubungiAdmin,
                modifier = Modifier.testTag("kuota_dialog_hubungi")
            ) {
                Text("Hubungi Admin")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onTutup,
                modifier = Modifier.testTag("kuota_dialog_tutup")
            ) {
                Text("Tutup")
            }
        },
        modifier = Modifier.testTag("kuota_dialog_upgrade")
    )
}
