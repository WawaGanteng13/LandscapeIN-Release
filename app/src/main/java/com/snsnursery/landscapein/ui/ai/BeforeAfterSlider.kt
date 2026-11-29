package com.snsnursery.landscapein.ui.ai

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ui.theme.AppCornerRadius

/**
 * R4: pembanding sebelum/sesudah untuk foto lahan vs hasil render.
 *
 * Kiri menampilkan foto lahan ([sebelum], null bila tidak bisa dimuat),
 * kanan menampilkan hasil render ([sesudah]) yang terpotong mengikuti
 * [Slider]. Label sesudah memakai label jujur dari backend (mock vs AI)
 * yang sudah dibersihkan dari em-dash oleh [RenderExportHelper].
 */
@Composable
fun BeforeAfterSlider(
    sebelum: Bitmap?,
    sesudah: Bitmap,
    labelSesudah: String,
    modifier: Modifier = Modifier
) {
    var posisi by remember { mutableStateOf(0.5f) }
    val labelBersih = remember(labelSesudah) { RenderExportHelper.sanitasiLabel(labelSesudah) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(AppCornerRadius))
                .testTag("before_after_frame")
        ) {
            val lebarMaks = maxWidth
            // Lapisan dasar: foto lahan sebelum render.
            if (sebelum != null) {
                Image(
                    bitmap = sebelum.asImageBitmap(),
                    contentDescription = "Foto lahan sebelum render",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("before_after_before_image")
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = "Foto lahan tidak dapat dimuat di perangkat ini",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            // Lapisan atas: hasil render, lebar mengikuti posisi slider dari kanan.
            Image(
                bitmap = sesudah.asImageBitmap(),
                contentDescription = "Hasil render sesudah: $labelBersih",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(lebarMaks * hitungFraksiTampil(posisi))
                    .fillMaxHeight()
                    .align(Alignment.CenterEnd)
                    .testTag("before_after_after_image")
            )
            // Garis batas posisi slider.
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                    .align(Alignment.Center)
                    .offset(x = lebarMaks * hitungFraksiTampil(posisi) - lebarMaks / 2)
            )
        }

        Slider(
            value = posisi,
            onValueChange = { posisi = it },
            valueRange = 0f..1f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("before_after_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Sebelum: foto lahan",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Sesudah: $labelBersih",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** Jepit posisi slider ke rentang 0 sampai 1 (dipakai layout + uji unit). */
fun hitungFraksiTampil(posisi: Float): Float = posisi.coerceIn(0f, 1f)
