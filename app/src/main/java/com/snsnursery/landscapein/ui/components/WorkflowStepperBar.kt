package com.snsnursery.landscapein.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.StudioMonoStyle

data class WorkflowStepItem(
    val stepNumber: Int,
    val title: String,
    val shortLabel: String
)

/**
 * Peta langkah lama 1 sampai 10 ke tahap baru, agar pemanggil lama yang
 * memakai nomor langkah tetap berjalan. Jangan dipakai untuk tampilan baru.
 */
val WORKFLOW_STEPS = listOf(
    WorkflowStepItem(1, "1. Peran dan Profil", "Peran"),
    WorkflowStepItem(2, "2. Foto Lahan", "Lahan"),
    WorkflowStepItem(3, "3. Analisis Lahan", "Analisis"),
    WorkflowStepItem(4, "4. Gaya Lanskap", "Gaya"),
    WorkflowStepItem(5, "5. Pilih Tanaman", "Katalog"),
    WorkflowStepItem(6, "6. Kanvas Pratinjau", "Kanvas"),
    WorkflowStepItem(7, "7. Pratinjau Kamera", "Kamera"),
    WorkflowStepItem(8, "8. Hitung Biaya", "Biaya"),
    WorkflowStepItem(9, "9. Permintaan Khusus", "Sourcing"),
    WorkflowStepItem(10, "10. Konsultasi", "Konsultasi")
)

/**
 * Satu tahap studio: label ringkas Indonesia plus nomor langkah lama yang
 * dibuka saat tahap diketuk.
 */
data class TahapStudio(
    val nomor: Int,
    val label: String,
    val langkahLama: Int,
)

val TAHAP_STUDIO = listOf(
    TahapStudio(1, "Foto", 2),
    TahapStudio(2, "Rancang", 6),
    TahapStudio(3, "Wujudkan", 8),
)

/** Petakan nomor langkah lama 1..10 ke nomor tahap studio 1..3. Peta kompat, jangan dipakai tampilan baru. */
/** U1: entri tampil memakai nomor tahap studio (1..3). */
fun tahapUntukTampil(langkah: Int): Int = tahapDariLangkah(langkah.coerceIn(1, 10))
fun tahapDariLangkah(langkah: Int): Int = when (langkah) {
    in 1..2 -> 1
    in 3..7 -> 2
    else -> 3
}

/**
 * Bilah alur tiga tahap gaya Figma: label langkah tanpa pil, dengan bilah
 * progres di bawah (segmen aktif tebal hijau, sisanya rel tipis).
 * TestTag dipertahankan: workflow_stepper_bar dan step_chip_1..3.
 */
@Composable
fun WorkflowStepperBar(
    currentStep: Int,
    onStepSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    // 0.5d: centang hijau hanya bila tahap benar terjadi (bukan posisi nomor).
    // Default false menjaga kompatibilitas pemanggil lama/test.
    tahapSelesai: (Int) -> Boolean = { false },
    // U1: callback nomor tahap (1..3). Null = peta ke langkah lama.
    onTahapSelected: ((Int) -> Unit)? = null,
    // Alur terpandu 5 langkah yang ringkas di bawah progres 3 tahap.
    langkahAktif: LangkahTerpandu? = null
) {
    val tahapAktif = tahapUntukTampil(currentStep)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxWidth()
            .testTag("workflow_stepper_bar")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TAHAP_STUDIO.forEach { tahap ->
                        val sedangAktif = tahap.nomor == tahapAktif
                        val selesai = tahapSelesai(tahap.nomor)

                        Surface(
                            onClick = {
                                val pilihTahap = onTahapSelected
                                if (pilihTahap != null) pilihTahap(tahap.nomor)
                                else onStepSelected(tahap.langkahLama)
                            },
                            color = Color.Transparent,
                            modifier = Modifier.testTag("step_chip_${tahap.nomor}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selesai || !sedangAktif) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selesai) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.Transparent
                                        },
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.size(16.dp)
                                        ) {
                                            if (selesai) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selesai",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = "${tahap.nomor}",
                                                    style = StudioMonoStyle,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "${tahap.nomor}",
                                        style = StudioMonoStyle,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Text(
                                    text = tahap.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (sedangAktif) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sedangAktif) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    TAHAP_STUDIO.forEach { tahap ->
                        val sedangAktif = tahap.nomor == tahapAktif
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(AppCornerRadius),
                                color = if (sedangAktif) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                                    .height(if (sedangAktif) 2.5.dp else 1.dp)
                            ) {}
                        }
                    }
                }

                if (langkahAktif != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alur_terpandu_indikator")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Langkah ${langkahAktif.nomor}/5 · ${langkahAktif.judul}",
                                style = StudioMonoStyle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = langkahAktif.ajakan,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}
