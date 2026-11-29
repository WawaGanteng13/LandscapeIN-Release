package com.snsnursery.landscapein.ui.ai

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.snsnursery.landscapein.ui.theme.AppCornerRadius

/**
 * U5: tandai area tanam sendiri di atas pratinjau foto lahan.
 *
 * Overlay polygon di atas foto: seret badan untuk pindah, seret titik sudut
 * untuk ubah bentuk (pola gestur kanvas yang sama dengan editor denah).
 * Tanpa foto, tampilkan ajakan pasang foto dulu. Semua string UI tanpa
 * em-dash.
 */
@Composable
fun AreaTanamEditor(
    fotoUri: String?,
    polygon: List<TitikAreaTanam>,
    luasManualSqm: Float,
    luasEfektifSqm: Float?,
    onPolygonChange: (List<TitikAreaTanam>) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    // Studio satu window: true berarti konten dirender tanpa kartu
    // pembungkus agar menyatu dengan jendela foto induk.
    tanpaKartu: Boolean = false,
) {
    if (tanpaKartu) {
        IsiAreaTanamEditor(
            fotoUri = fotoUri,
            polygon = polygon,
            luasManualSqm = luasManualSqm,
            luasEfektifSqm = luasEfektifSqm,
            onPolygonChange = onPolygonChange,
            onReset = onReset,
            modifier = modifier.testTag("area_tanam_editor"),
        )
        return
    }
    Card(
        shape = RoundedCornerShape(AppCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("area_tanam_editor"),
    ) {
        IsiAreaTanamEditor(
            fotoUri = fotoUri,
            polygon = polygon,
            luasManualSqm = luasManualSqm,
            luasEfektifSqm = luasEfektifSqm,
            onPolygonChange = onPolygonChange,
            onReset = onReset,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun IsiAreaTanamEditor(
    fotoUri: String?,
    polygon: List<TitikAreaTanam>,
    luasManualSqm: Float,
    luasEfektifSqm: Float?,
    onPolygonChange: (List<TitikAreaTanam>) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
        Column(modifier = modifier) {
            Text(
                text = "Tandai area tanam",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = AreaTanamHelper.teksLuasArea(luasEfektifSqm, luasManualSqm),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("area_tanam_luas_text"),
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (fotoUri == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(AppCornerRadius),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Pasang foto lahan dulu untuk menandai area tanam.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                AreaTanamKanvas(
                    fotoUri = fotoUri,
                    polygon = polygon,
                    onPolygonChange = onPolygonChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onPolygonChange(AreaTanamHelper.persegiBawaan()) },
                    enabled = fotoUri != null && polygon.size < 3,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("area_tanam_tandai_btn"),
                ) {
                    Icon(Icons.Default.CropFree, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tandai area", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onReset,
                    enabled = polygon.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("area_tanam_reset_btn"),
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (polygon.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Seret badan untuk pindah, seret titik sudut untuk ubah bentuk.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
}

@Composable
private fun AreaTanamKanvas(
    fotoUri: String,
    polygon: List<TitikAreaTanam>,
    onPolygonChange: (List<TitikAreaTanam>) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val polygonKini by rememberUpdatedState(polygon)
        var targetSeret by remember { mutableStateOf<TargetSeretArea?>(null) }
        val lebarPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val tinggiPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        fun keRasio(offset: Offset): TitikAreaTanam = TitikAreaTanam(
            xRatio = (offset.x / lebarPx).coerceIn(0f, 1f),
            yRatio = (offset.y / tinggiPx).coerceIn(0f, 1f),
        )

        // Terapkan satu delta seret ke polygon (dipakai dari loop gestur
        // manual agar hanya seret pada target yang mengklaim sentuhan).
        fun terapkanDeltaSeret(target: TargetSeretArea, jumlah: Offset) {
            val kini = polygonKini
            if (target.vertexIndex == null) {
                // Seret badan: geser seluruh polygon sejauh
                // delta event ini, dijepit ke bingkai foto.
                if (kini.isEmpty()) return
                val minX = kini.minOf { it.xRatio }
                val maxX = kini.maxOf { it.xRatio }
                val minY = kini.minOf { it.yRatio }
                val maxY = kini.maxOf { it.yRatio }
                val dx = (jumlah.x / lebarPx)
                    .coerceIn(-minX, 1f - maxX)
                val dy = (jumlah.y / tinggiPx)
                    .coerceIn(-minY, 1f - maxY)
                onPolygonChange(
                    kini.map { titik ->
                        TitikAreaTanam(
                            (titik.xRatio + dx).coerceIn(0f, 1f),
                            (titik.yRatio + dy).coerceIn(0f, 1f),
                        )
                    },
                )
            } else {
                target.akumulasi += jumlah
                val awal = target.awal ?: return
                val ganti = keRasio(
                    Offset(
                        awal.xRatio * lebarPx + target.akumulasi.x,
                        awal.yRatio * tinggiPx + target.akumulasi.y,
                    ),
                )
                onPolygonChange(
                    kini.mapIndexed { i, titik ->
                        if (i == target.vertexIndex) ganti else titik
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(AppCornerRadius),
                ),
        ) {
            AsyncImage(
                model = Uri.parse(fotoUri),
                contentDescription = "Pratinjau foto lahan untuk area tanam",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        // Uji sentuh dulu: seret yang dimulai di luar titik
                        // sudut maupun badan polygon TIDAK mengklaim gesture
                        // agar daftar induk tetap bisa menggulir vertikal
                        // dari atas foto. Seret pada target tetap
                        // menggeser polygon seperti sebelumnya.
                        awaitEachGesture {
                            val turun = awaitFirstDown()
                            val target = cariTargetSeretArea(
                                polygonKini, turun.position, lebarPx, tinggiPx,
                            ) ?: return@awaitEachGesture
                            targetSeret = target
                            val lewati = awaitTouchSlopOrCancellation(turun.id) { change, _ ->
                                change.consume()
                            }
                            if (lewati == null) {
                                targetSeret = null
                                return@awaitEachGesture
                            }
                            var selesai = false
                            while (!selesai) {
                                val ev = awaitPointerEvent()
                                val change = ev.changes.firstOrNull { it.id == turun.id }
                                if (change == null || !change.pressed) {
                                    selesai = true
                                } else {
                                    val delta = change.position - change.previousPosition
                                    if (delta != Offset.Zero) {
                                        change.consume()
                                        terapkanDeltaSeret(target, delta)
                                    }
                                }
                                if (ev.changes.all { !it.pressed }) selesai = true
                            }
                            targetSeret = null
                        }
                    }
                    .testTag("area_tanam_kanvas"),
            ) {
                if (polygon.size >= 3) {
                    val path = Path()
                    polygon.forEachIndexed { i, titik ->
                        val p = Offset(titik.xRatio * size.width, titik.yRatio * size.height)
                        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    }
                    path.close()
                    drawPath(path, Color(0xFF1B4D3E).copy(alpha = 0.35f))
                    drawPath(path, Color(0xFFFFFFFF), style = Stroke(width = 3f))
                    polygon.forEach { titik ->
                        val p = Offset(titik.xRatio * size.width, titik.yRatio * size.height)
                        drawCircle(Color.White, 11f, p)
                        drawCircle(Color(0xFF1B4D3E), 11f, p, style = Stroke(width = 3f))
                    }
                }
            }
        }
    }
}

/** Target seret aktif: satu sudut (vertexIndex) atau badan polygon (null). */
private data class TargetSeretArea(
    val vertexIndex: Int?,
    val awal: TitikAreaTanam?,
    var akumulasi: Offset = Offset.Zero,
)

private fun cariTargetSeretArea(
    polygon: List<TitikAreaTanam>,
    offsetPx: Offset,
    lebarPx: Float,
    tinggiPx: Float,
    ambangPx: Float = 36f,
): TargetSeretArea? {
    polygon.forEachIndexed { i, titik ->
        val p = Offset(titik.xRatio * lebarPx, titik.yRatio * tinggiPx)
        val dx = offsetPx.x - p.x
        val dy = offsetPx.y - p.y
        if (dx * dx + dy * dy <= ambangPx * ambangPx) {
            return TargetSeretArea(vertexIndex = i, awal = titik)
        }
    }
    if (polygon.size >= 3) {
        val rasio = TitikAreaTanam(
            (offsetPx.x / lebarPx).coerceIn(0f, 1f),
            (offsetPx.y / tinggiPx).coerceIn(0f, 1f),
        )
        if (titikDiDalamRasio(rasio, polygon)) {
            return TargetSeretArea(vertexIndex = null, awal = null)
        }
    }
    return null
}

/** Uji titik di dalam polygon rasio (ray casting). */
internal fun titikDiDalamRasio(
    titik: TitikAreaTanam,
    polygon: List<TitikAreaTanam>,
): Boolean {
    if (polygon.size < 3) return false
    var diDalam = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
        val a = polygon[i]
        val b = polygon[j]
        if ((a.yRatio > titik.yRatio) != (b.yRatio > titik.yRatio)) {
            val xPotong = (b.xRatio - a.xRatio) * (titik.yRatio - a.yRatio) /
                (b.yRatio - a.yRatio) + a.xRatio
            if (titik.xRatio < xPotong) diDalam = !diDalam
        }
        j = i
    }
    return diDalam
}
