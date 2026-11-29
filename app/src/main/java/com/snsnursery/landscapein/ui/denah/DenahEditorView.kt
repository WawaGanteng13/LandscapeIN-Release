package com.snsnursery.landscapein.ui.denah

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import kotlin.math.roundToInt

/**
 * R6 — Editor denah 2D top-down: bed/polygon bisa drag, ukuran meter,
 * snap ke dinding, di atas store G2 yang sama (ViewModel tunggal).
 *
 * - Seret badan bed = pindah; seret gagang sudut = ubah bentuk (snap dinding).
 * - Ketuk area kosong = tandai target reticle AR ([onTapSite]).
 * - Tanpa AR ([arTersedia] = false) editor manual tetap penuh (pola G4).
 */
@Composable
fun DenahEditorView(
    site: DenahSite,
    selectedBedId: String?,
    arTersedia: Boolean,
    targetReticle: DenahPoint?,
    onSelectBed: (String?) -> Unit,
    onMoveBed: (bedId: String, dxMeter: Float, dyMeter: Float) -> Unit,
    onMoveVertex: (bedId: String, vertexIndex: Int, titik: DenahPoint) -> Unit,
    onTapSite: (DenahPoint) -> Unit,
    onAddBed: () -> Unit,
    onDeleteBed: (bedId: String) -> Unit,
    onApplyArea: (luasM2: Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalLuasBed = remember(site.beds) {
        site.beds.sumOf { MapperKoordinat.polygonLuas(it.polygon).toDouble() }.toFloat()
    }
    val modeLabel = remember(arTersedia) {
        if (arTersedia) "Mode hibrida: denah, kanvas, dan AR saling terhubung"
        else "Mode manual penuh: AR tidak tersedia, denah tetap lengkap"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF4F6F2))
            .testTag("denah_editor"),
    ) {
        // Bilah atas: judul + ukuran + tutup.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Denah Lahan ${formatMeter(site.lebarMeter)} x ${formatMeter(site.tinggiMeter)} m",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = modeLabel,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier.height(38.dp).testTag("denah_tutup_btn"),
            ) {
                Icon(Icons.Default.Close, contentDescription = "Tutup denah", modifier = Modifier.width(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tutup", fontSize = 12.sp)
            }
        }

        // Area gambar: grid meter + dinding + bed + penanda.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            val siteKini by rememberUpdatedState(site)
            var targetSeret by remember { mutableStateOf<TargetSeret?>(null) }
            val padPxFloat = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() }
            val batasW = constraints.maxWidth.toFloat()
            val batasH = constraints.maxHeight.toFloat()
            // Konversi denah (meter) ke piksel area gambar.
            fun skalaDanAsal(lebarPx: Float, tinggiPx: Float): Triple<Float, Float, Float> {
                val pad = padPxFloat
                val s = minOf(
                    (lebarPx - pad * 2f) / siteKini.lebarMeter.coerceAtLeast(0.1f),
                    (tinggiPx - pad * 2f) / siteKini.tinggiMeter.coerceAtLeast(0.1f),
                ).coerceAtLeast(1f)
                val ox = (lebarPx - siteKini.lebarMeter * s) / 2f
                val oy = (tinggiPx - siteKini.tinggiMeter * s) / 2f
                return Triple(s, ox, oy)
            }
            fun kePx(titik: DenahPoint, s: Float, ox: Float, oy: Float): Offset =
                Offset(ox + titik.xMeter * s, oy + titik.yMeter * s)
            fun keMeter(offset: Offset, s: Float, ox: Float, oy: Float): DenahPoint =
                DenahPoint(
                    xMeter = ((offset.x - ox) / s).coerceIn(0f, siteKini.lebarMeter),
                    yMeter = ((offset.y - oy) / s).coerceIn(0f, siteKini.tinggiMeter),
                )

            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val (s, ox, oy) = skalaDanAsal(w, h)
                                    targetSeret = cariTargetSeret(siteKini, offset, s, ox, oy)
                                    targetSeret?.let { onSelectBed(it.bedId) }
                                },
                                onDrag = { change, jumlah ->
                                    change.consume()
                                    val target = targetSeret ?: return@detectDragGestures
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val (s, _, _) = skalaDanAsal(w, h)
                                    target.akumulasi += jumlah
                                    if (target.vertexIndex == null) {
                                        onMoveBed(target.bedId, jumlah.x / s, jumlah.y / s)
                                    } else {
                                        val mentah = DenahPoint(
                                            xMeter = target.awal.xMeter + target.akumulasi.x / s,
                                            yMeter = target.awal.yMeter + target.akumulasi.y / s,
                                        )
                                        val terjepit = DenahPoint(
                                            mentah.xMeter.coerceIn(0f, siteKini.lebarMeter),
                                            mentah.yMeter.coerceIn(0f, siteKini.tinggiMeter),
                                        )
                                        onMoveVertex(
                                            target.bedId,
                                            target.vertexIndex,
                                            MapperKoordinat.snapKeDinding(terjepit, siteKini.dinding),
                                        )
                                    }
                                },
                                onDragEnd = { targetSeret = null },
                                onDragCancel = { targetSeret = null },
                            )
                        }
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val (s, ox, oy) = skalaDanAsal(w, h)
                                val bedKena = siteKini.beds.lastOrNull { bed ->
                                    titikDiDalamPolygon(keMeter(offset, s, ox, oy), bed.polygon)
                                }
                                if (bedKena != null) {
                                    onSelectBed(bedKena.id)
                                } else {
                                    onSelectBed(null)
                                    onTapSite(keMeter(offset, s, ox, oy))
                                }
                            }
                        }
                        .testTag("denah_kanvas"),
                ) {
                    val (s, ox, oy) = skalaDanAsal(size.width, size.height)
                    val hijau = Color(0xFF1B4D3E)
                    val hijauMuda = Color(0xFFC8E6C9)
                    val abuGrid = Color(0xFFD5DBD5)
                    val abuDinding = Color(0xFF424242)

                    // Grid 1 meter.
                    var gx = 0f
                    while (gx <= siteKini.lebarMeter + 0.001f) {
                        val x = ox + gx * s
                        drawLine(abuGrid, Offset(x, oy), Offset(x, oy + siteKini.tinggiMeter * s), 1f)
                        gx += 1f
                    }
                    var gy = 0f
                    while (gy <= siteKini.tinggiMeter + 0.001f) {
                        val y = oy + gy * s
                        drawLine(abuGrid, Offset(ox, y), Offset(ox + siteKini.lebarMeter * s, y), 1f)
                        gy += 1f
                    }

                    // Bed + gagang sudut + label ukuran.
                    siteKini.beds.forEach { bed ->
                        if (bed.polygon.size >= 3) {
                            val path = Path()
                            bed.polygon.forEachIndexed { i, titik ->
                                val p = kePx(titik, s, ox, oy)
                                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                            }
                            path.close()
                            val terpilih = bed.id == selectedBedId
                            drawPath(path, hijauMuda)
                            drawPath(path, hijau, style = Stroke(width = if (terpilih) 4f else 2.5f))
                            bed.polygon.forEach { titik ->
                                val p = kePx(titik, s, ox, oy)
                                drawCircle(Color.White, 9f, p)
                                drawCircle(hijau, 9f, p, style = Stroke(width = 2.5f))
                            }
                        }
                    }

                    // Dinding tebal.
                    siteKini.dinding.forEach { segmen ->
                        drawLine(
                            abuDinding,
                            kePx(segmen.dari, s, ox, oy),
                            kePx(segmen.ke, s, ox, oy),
                            strokeWidth = 6f,
                        )
                    }

                    // Bingkai lahan.
                    drawRect(
                        hijau,
                        topLeft = Offset(ox, oy),
                        size = androidx.compose.ui.geometry.Size(
                            siteKini.lebarMeter * s,
                            siteKini.tinggiMeter * s,
                        ),
                        style = Stroke(width = 3f),
                    )

                    // Penanda tanam dari AR.
                    siteKini.penandaTanam.forEach { titik ->
                        val p = kePx(titik, s, ox, oy)
                        drawCircle(hijau, 7f, p)
                        drawCircle(Color.White, 7f, p, style = Stroke(width = 2f))
                    }

                    // Target reticle dari tap denah.
                    targetReticle?.let { titik ->
                        val p = kePx(titik, s, ox, oy)
                        drawCircle(Color(0xFF0288D1), 12f, p, style = Stroke(width = 3f))
                        drawLine(Color(0xFF0288D1), Offset(p.x - 18f, p.y), Offset(p.x + 18f, p.y), 3f)
                        drawLine(Color(0xFF0288D1), Offset(p.x, p.y - 18f), Offset(p.x, p.y + 18f), 3f)
                    }
                }

                // Label bed sebagai overlay (posisi tengah polygon).
                site.beds.forEach { bed ->
                    if (bed.polygon.size >= 3) {
                        val tengahX = bed.polygon.map { it.xMeter }.average().toFloat()
                        val tengahY = bed.polygon.map { it.yMeter }.average().toFloat()
                        val (lebarBed, tinggiBed) = MapperKoordinat.ukuranBed(bed.polygon)
                        val luas = MapperKoordinat.polygonLuas(bed.polygon)
                        // Konversi manual di overlay: butuh ukuran box; pakai
                        // BoxWithConstraints di luar via constraints.
                        val label = "${bed.nama}: ${formatMeter(lebarBed)} x ${formatMeter(tinggiBed)} m, ${formatMeter(luas)} m2"
                        Surface(
                            shape = RoundedCornerShape(AppCornerRadius),
                            color = if (bed.id == selectedBedId) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset {
                                    val sc = minOf(
                                        (batasW - padPxFloat * 2f) / site.lebarMeter.coerceAtLeast(0.1f),
                                        (batasH - padPxFloat * 2f) / site.tinggiMeter.coerceAtLeast(0.1f),
                                    ).coerceAtLeast(1f)
                                    val ox2 = (batasW - site.lebarMeter * sc) / 2f
                                    val oy2 = (batasH - site.tinggiMeter * sc) / 2f
                                    IntOffset(
                                        (ox2 + tengahX * sc).roundToInt(),
                                        (oy2 + tengahY * sc).roundToInt(),
                                    )
                                }
                                .testTag("denah_label_${bed.id}"),
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (bed.id == selectedBedId) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Info bed terpilih + target reticle.
        val bedTerpilih = remember(site.beds, selectedBedId) {
            site.beds.find { it.id == selectedBedId }
        }
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    text = if (bedTerpilih != null) {
                        val (lb, tb) = MapperKoordinat.ukuranBed(bedTerpilih.polygon)
                        val luas = MapperKoordinat.polygonLuas(bedTerpilih.polygon)
                        "Terpilih ${bedTerpilih.nama}: ${formatMeter(lb)} x ${formatMeter(tb)} m, luas ${formatMeter(luas)} m2. Seret badan untuk pindah, seret titik sudut untuk ubah bentuk."
                    } else {
                        "Ketuk bed untuk memilih. Ketuk area kosong untuk menandai target reticle AR."
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = DenahArBridge.labelTargetReticle(targetReticle),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Total luas bed: ${formatMeter(totalLuasBed)} m2",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Baris aksi.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onAddBed,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.height(42.dp).testTag("denah_tambah_bed_btn"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.width(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tambah bed", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (bedTerpilih != null) {
                OutlinedButton(
                    onClick = { onDeleteBed(bedTerpilih.id) },
                    modifier = Modifier.height(42.dp).testTag("denah_hapus_bed_btn"),
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.width(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hapus ${bedTerpilih.nama}", fontSize = 12.sp)
                }
            }
            Button(
                onClick = { onApplyArea(totalLuasBed) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.height(42.dp).testTag("denah_terapkan_luas_btn"),
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.width(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Terapkan ${formatMeter(totalLuasBed)} m2 ke kalkulasi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Target seret aktif: badan bed (vertexIndex null) atau satu sudut. */
private data class TargetSeret(
    val bedId: String,
    val vertexIndex: Int?,
    val awal: DenahPoint,
    var akumulasi: Offset = Offset.Zero,
)

private fun cariTargetSeret(
    site: DenahSite,
    offsetPx: Offset,
    skala: Float,
    ox: Float,
    oy: Float,
    ambangPx: Float = 28f,
): TargetSeret? {
    fun kePx(titik: DenahPoint): Offset = Offset(ox + titik.xMeter * skala, oy + titik.yMeter * skala)
    // Gagang sudut dulu (paling atas).
    site.beds.forEach { bed ->
        bed.polygon.forEachIndexed { i, titik ->
            val p = kePx(titik)
            val dx = offsetPx.x - p.x
            val dy = offsetPx.y - p.y
            if (dx * dx + dy * dy <= ambangPx * ambangPx) {
                return TargetSeret(bed.id, i, titik)
            }
        }
    }
    // Badan bed (polygon teratas dulu).
    site.beds.reversed().forEach { bed ->
        val meter = DenahPoint(
            ((offsetPx.x - ox) / skala).coerceIn(0f, site.lebarMeter),
            ((offsetPx.y - oy) / skala).coerceIn(0f, site.tinggiMeter),
        )
        if (titikDiDalamPolygon(meter, bed.polygon)) {
            return TargetSeret(bedId = bed.id, vertexIndex = null, awal = meter)
        }
    }
    return null
}

/** Uji titik di dalam polygon (ray casting, presisi meter). */
internal fun titikDiDalamPolygon(titik: DenahPoint, polygon: List<DenahPoint>): Boolean {
    if (polygon.size < 3) return false
    var diDalam = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
        val a = polygon[i]
        val b = polygon[j]
        if ((a.yMeter > titik.yMeter) != (b.yMeter > titik.yMeter)) {
            val xPotong = (b.xMeter - a.xMeter) * (titik.yMeter - a.yMeter) /
                (b.yMeter - a.yMeter) + a.xMeter
            if (titik.xMeter < xPotong) diDalam = !diDalam
        }
        j = i
    }
    return diDalam
}

private fun formatMeter(nilai: Float): String = String.format("%.1f", nilai)
