package com.snsnursery.landscapein.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ui.ai.IsiKlaster
import com.snsnursery.landscapein.ui.ai.PreRenderChip
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace
import com.snsnursery.landscapein.ui.theme.StudioTeks

/**
 * Panel kebutuhan read-only di dalam chat.
 * Baris jenis x jumlah dari palet template x luas efektif, lalu tombol
 * Lihat 2.5D ke kanvas existing. Bukan editor, tanpa chip ubah jumlah.
 * Bahasa Indonesia, tanpa em-dash.
 */
@Composable
fun ChatPanelKebutuhan(
    kebutuhan: List<PreRenderChip>,
    luasEfektifSqm: Float?,
    luasManualSqm: Float,
    onLihatKanvas: () -> Unit,
    modifier: Modifier = Modifier,
    // 0.5c: satuan per baris ("tanaman" vs "unit"); default aman untuk pratinjau.
    satuanUntuk: (plantId: String) -> String = { "tanaman" },
    // Kunci AI: true = angka masih estimasi template, tombol kanvas dikunci.
    identifikasiBerjalan: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_panel_kebutuhan")
    ) {
        Column(modifier = Modifier.padding(AppSpace.S12)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Kebutuhan taman",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Hanya baca",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(AppSpace.S4))
            val luasTeks = if (luasEfektifSqm != null) {
                "Luas area tanam ${String.format("%.1f", luasEfektifSqm)} m2 dari " +
                    "${String.format("%.1f", luasManualSqm)} m2 foto."
            } else {
                "Luas lahan ${String.format("%.1f", luasManualSqm)} m2."
            }
            Text(
                text = StudioTeks.rapikan(luasTeks),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("chat_kebutuhan_luas")
            )
            Spacer(modifier = Modifier.height(AppSpace.S8))

            if (kebutuhan.isEmpty()) {
                Text(
                    text = "Kebutuhan mengikuti foto referensi.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier.testTag("chat_kebutuhan_daftar"),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.S2)
                ) {
                    kebutuhan.forEach { chip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = AppSpace.S4)
                                .testTag("chat_kebutuhan_baris_${chip.plantId}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = StudioTeks.rapikan(chip.namaUmum),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${chip.jumlah} ${satuanUntuk(chip.plantId)}" +
                                    (chip.klasterM2?.let {
                                        " ${IsiKlaster.labelHamparan(it)}"
                                    } ?: "") +
                                    // Hitungan-ganda: baris bukan-AI berlabel jujur.
                                    if (chip.sumber == com.snsnursery.landscapein.ui.ai.SumberKebutuhan.ESTIMASI) " (estimasi)" else "",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (identifikasiBerjalan) {
                Text(
                    text = "AI sedang mengidentifikasi tanaman. Angka kebutuhan akan diperbarui.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("chat_kebutuhan_mengidentifikasi")
                )
                Spacer(modifier = Modifier.height(AppSpace.S6))
            }
            Spacer(modifier = Modifier.height(AppSpace.S10))
            OutlinedButton(
                onClick = onLihatKanvas,
                enabled = !identifikasiBerjalan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppSpace.S32 + AppSpace.S14)
                    .testTag("chat_lihat_kanvas_btn")
            ) {
                Icon(
                    Icons.Default.ArrowOutward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(AppSpace.S6))
                Text("Lihat 2.5D", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Kartu RAB + CTA Kirim via WhatsApp gaya Figma.
 * Kartu: Estimasi RAB + total di kanan, rincian Tanaman dan material
 * serta Jasa penataan. Tombol primer hijau penuh.
 */
@Composable
fun ChatKirimWaCta(
    total: Long,
    biayaMaterial: Long,
    biayaJasa: Long,
    onKirimWa: () -> Unit,
    modifier: Modifier = Modifier,
    // 0.5b: penjelas asal angka ("Estimasi awal kebutuhan" vs total kanvas final).
    subjudul: String? = null
) {
    fun rupiah(nilai: Long): String = "Rp" + "%,d".format(nilai).replace(',', '.')

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(AppCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chat_wa_ringkasan")
        ) {
            Column(modifier = Modifier.padding(AppSpace.S12)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isTentatif = subjudul?.contains("tentatif", ignoreCase = true) == true
                    Text(
                        text = if (isTentatif) "Estimasi RAB (Tentatif)" else "Estimasi RAB",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = rupiah(total),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (subjudul != null) {
                    Text(
                        text = subjudul,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("chat_wa_ringkasan_sumber")
                    )
                    Spacer(modifier = Modifier.height(AppSpace.S4))
                }
                Spacer(modifier = Modifier.height(AppSpace.S4))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tanaman dan material",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = rupiah(biayaMaterial),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Jasa penataan",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = rupiah(biayaJasa),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(AppSpace.S8))
        Button(
            onClick = onKirimWa,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(AppSpace.S32 + AppSpace.S24)
                .testTag("chat_kirim_wa_btn")
        ) {
            Icon(
                Icons.Default.Send,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(AppSpace.S8))
            Text("Kirim via WhatsApp", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}
