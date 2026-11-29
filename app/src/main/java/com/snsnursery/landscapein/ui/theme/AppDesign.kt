package com.snsnursery.landscapein.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * House system LandscapeIN: Material3 Expressive, satu-satunya gaya visual aplikasi.
 * Satu aksen (hijau SNS dari [MaterialTheme.colorScheme.primary]), satu radius
 * ([AppCornerRadius]) untuk semua kartu, dialog, dan banner, satu skala jarak
 * ([AppSpace]) untuk semua celah tata letak. Ikon hanya dari Material Icons,
 * tanpa emoji. Daftar data memakai baris dan pemisah, kartu hanya untuk
 * widget ringkasan. Spesifikasi lengkap: docs/DESIGN_SYSTEM.md.
 */
val AppCornerRadius = 16.dp
val AppScreenPadding = 16.dp
val AppContentSpacing = 12.dp

/**
 * Penjaga bahasa antarmuka: semua teks user berbahasa Indonesia, tanpa
 * strip panjang (em dash) dan tanpa campuran Inggris. [rapikan] dipakai
 * komponen studio baru agar string dinamis tetap bersih.
 */
object StudioTeks {
    private val kataAsing = listOf(
        "upload", "download", "submit", "loading", "error", "success",
        "cancel", "delete", "save", "share", "retry", "search", "filter",
        "setting", "settings", "sourcing", "preview",
    )

    /** Ganti strip panjang/sedang dengan koma agar kalimat tetap rapi. */
    fun rapikan(teks: String): String =
        teks.replace(Regex("\\s*[\u2014\u2013]\\s*"), ", ").trim()

    /** Benar bila tak ada strip panjang dan tak ada kata Inggris umum. */
    fun bersih(teks: String): Boolean {
        if (teks.contains("—") || teks.contains("–")) return false
        val kata = teks.lowercase().split(Regex("[^a-z]+")).toSet()
        return kataAsing.none { it in kata }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun InfoBanner(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(AppCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("info_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpace.S12, vertical = AppSpace.S10),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(AppSpace.S8))
            Text(
                text = message,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.width(AppSpace.S8))
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Lencana angka presisi memakai JetBrains Mono ala Linear/Notion.
 */
@Composable
fun MonoMetricBadge(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = StudioMonoStyle,
            fontSize = 11.sp,
            color = if (highlighted) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Label selalu di atas input. [errorText] tampil di bawah input saat validasi
 * submit gagal. Isi input milik pemanggil sehingga tidak hilang saat gagal.
 */
@Composable
fun LabeledField(
    label: String,
    errorText: String?,
    modifier: Modifier = Modifier,
    input: @Composable () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(AppSpace.S4))
        input()
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(AppSpace.S4))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(AppSpace.S4))
                Text(
                    text = errorText,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun LoadingState(
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpace.S32)
            .testTag("state_loading"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(AppSpace.S12))
        Text(
            text = message,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    // UI-refresh: nama aset ilustrasi (AsetUi.*) atau null = ikon lama.
    ilustrasi: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpace.S32, horizontal = AppSpace.S16)
            .testTag("state_empty"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (ilustrasi != null) {
            IlustrasiKosong(nama = ilustrasi)
        } else {
            Surface(
                shape = RoundedCornerShape(AppCornerRadius),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("state_empty_ikon")
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(AppSpace.S12))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(AppSpace.S4))
        Text(
            text = message,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
        Spacer(modifier = Modifier.height(AppSpace.S14))
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(actionLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    judul: String = "Tidak dapat memuat data"
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpace.S32, horizontal = AppSpace.S16)
            .testTag("state_error"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(AppCornerRadius),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.size(56.dp)
        ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(AppSpace.S12))
        Text(
            text = judul,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(AppSpace.S4))
        Text(
            text = message,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
        Spacer(modifier = Modifier.height(AppSpace.S14))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(AppSpace.S6))
            Text("Coba lagi", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SuccessTick(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(AppCornerRadius),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpace.S12, vertical = AppSpace.S10),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(AppSpace.S8))
            Text(
                text = message,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
