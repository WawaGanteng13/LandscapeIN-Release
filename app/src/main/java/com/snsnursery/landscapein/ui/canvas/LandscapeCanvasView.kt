package com.snsnursery.landscapein.ui.canvas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.snsnursery.landscapein.R
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.ai.KanvasHidup
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * U3: kanvas 2.5D selalu siang alami (overlay senja/malam dan filter musim
 * dihapus). Satu handler gesture per elemen menggabungkan ketuk dan seret
 * dalam satu `pointerInput` agar seret tidak macet karena konflik dua
 * detector. Elemen terkunci tidak bisa digeser maupun diskala.
 */
@Composable
fun LandscapeCanvasView(
    uiState: LandscapeUiState,
    onSelectElement: (String?) -> Unit,
    onUpdatePosition: (String, Float, Float) -> Unit,
    onUpdateScale: (String, Float) -> Unit,
    onUpdateRotation: (String, Float) -> Unit,
    onMoveLayer: (String, Boolean) -> Unit,
    onRemoveElement: (String) -> Unit,
    onRequestReplaceElement: (String) -> Unit,
    onToggleArMode: () -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleTambahSeleksi: (String) -> Unit,
    onSetModeGrup: (Boolean) -> Unit,
    onPindahGrup: (Float, Float) -> Unit,
    onHapusGrup: () -> Unit,
    onKunciGrup: () -> Unit,
    onBubarSeleksi: () -> Unit,
    modifier: Modifier = Modifier,
    // Fase A: kanvas hidup - offset parallax dasar (dp) dari sensor; tiap
    // lapisan dikali faktor kedalaman zIndex (persiapan renderer 3D).
    parallaxAktif: Boolean = false,
    parallaxXDp: Float = 0f,
    parallaxYDp: Float = 0f,
    onPilihSemua: () -> Unit = {},
    onUbahSkalaGrup: (Float) -> Unit = {},
    onRequestReplaceByPrompt: (Set<String>) -> Unit = {}
) {
    var showTransformPanel by remember { mutableStateOf(uiState.selectedIds.isNotEmpty()) }
    LaunchedEffect(uiState.selectedIds) {
        showTransformPanel = uiState.selectedIds.isNotEmpty()
    }
    val konteksKanvas = androidx.compose.ui.platform.LocalContext.current
    val sentuhan = LocalViewConfiguration.current
    val currentModeGrup by rememberUpdatedState(uiState.modeGrup)
    val currentSelectedIds by rememberUpdatedState(uiState.selectedIds)
    val currentOnSelectElement by rememberUpdatedState(onSelectElement)
    val currentOnToggleTambahSeleksi by rememberUpdatedState(onToggleTambahSeleksi)
    val currentOnUpdatePosition by rememberUpdatedState(onUpdatePosition)
    val currentOnPindahGrup by rememberUpdatedState(onPindahGrup)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F1713))
            .pointerInput(Unit) {
                detectTapGestures {
                    onSelectElement(null)
                    showTransformPanel = false
                }
            }
            .testTag("landscape_canvas_container")
    ) {
        val canvasWidthPx = constraints.maxWidth.toFloat()
        val canvasHeightPx = constraints.maxHeight.toFloat()

        // 1. Lapisan foto lahan milik pengguna. Tanpa foto contoh bawaan:
        // bila belum ada foto, tampilkan bidang netral (U3 empty state di
        // dalam kanvas; layar Render mengarahkan menambah foto dulu).
        val berkasSalinanKanvas = runCatching { com.snsnursery.landscapein.ui.session.FotoProyekStore.keFile(konteksKanvas, uiState.fotoLahanPath) }.getOrNull()
        val modelFotoKanvas = when {
            berkasSalinanKanvas != null -> android.net.Uri.fromFile(berkasSalinanKanvas).toString()
            uiState.customImageUri != null -> uiState.customImageUri
            else -> null
        }
        if (modelFotoKanvas != null) {
            AsyncImage(
                model = modelFotoKanvas,
                contentDescription = "Foto Lahan Klien",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (uiState.backgroundType == "tropical_patio" || uiState.backgroundType == "modern_front") {
            val bgRes = if (uiState.backgroundType == "tropical_patio") {
                R.drawable.yard_tropical_patio
            } else {
                R.drawable.yard_modern_front
            }
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = "Foto Lahan Siap Tanam",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("canvas_no_photo"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada foto lahan. Tambah lewat Foto Kamera Lahan atau Galeri HP.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        }

        // 2. Garis bantu bidang tanah dan grid kedalaman kanvas
        if (uiState.showPerspectiveGrid) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val horizonY = size.height * 0.42f
                val baselineY = size.height * 0.96f
                val gridColor = Color(0x5552B788)
                val dotEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

                // Perspective vanishing lines converging towards horizon
                val vanishingPointX = size.width * 0.5f
                val cols = 7
                for (i in 0..cols) {
                    val bottomX = size.width * (i.toFloat() / cols)
                    drawLine(
                        color = gridColor,
                        start = Offset(vanishingPointX + (bottomX - vanishingPointX) * 0.15f, horizonY),
                        end = Offset(bottomX, baselineY),
                        strokeWidth = 1.5f,
                        pathEffect = dotEffect
                    )
                }

                // Horizontal depth lines with perspective foreshortening
                val depthRatios = listOf(0.18f, 0.38f, 0.62f, 0.88f)
                depthRatios.forEach { ratio ->
                    val y = horizonY + (baselineY - horizonY) * ratio
                    val inset = (1f - ratio) * (size.width * 0.15f)
                    drawLine(
                        color = gridColor,
                        start = Offset(inset, y),
                        end = Offset(size.width - inset, y),
                        strokeWidth = 1.2f,
                        pathEffect = dotEffect
                    )
                }
            }
        }

        // 3. Pencahayaan siang alami (tetap; kontrol senja/malam dihapus U3).

        // 4. Placed Plant Elements (Sorted by Z-Index: 0 = Ground Cover, 1 = Midground, 2 = Foreground)
        val sortedElements = remember(uiState.placedElements) {
            uiState.placedElements.sortedBy { it.zIndex }
        }

        sortedElements.forEach { element ->
            val isSelected = uiState.selectedIds.contains(element.id)
            val sunAngleRad = Math.toRadians(uiState.sunAngleDeg.toDouble())
            val shadowOffsetDist = (18f * element.scale).coerceAtLeast(6f)
            val shadowOffsetX = (cos(sunAngleRad) * shadowOffsetDist).toFloat()
            val shadowOffsetY = (sin(sunAngleRad) * shadowOffsetDist).toFloat().coerceAtLeast(4f)

            // Calculate element base dimensions in DP
            val baseSizeDp = when (element.plant.category) {
                PlantCategory.GROUND_COVER -> 130.dp
                PlantCategory.TREE_POHON -> 145.dp
                PlantCategory.PALM_BONSAI -> 135.dp
                PlantCategory.SHRUB_PERDU -> 95.dp
                PlantCategory.HARDSCAPE_LIGHTING -> 80.dp
            }

            val scaledSizeDp = baseSizeDp * element.scale

            val currentElement by rememberUpdatedState(element)

            Box(
                modifier = Modifier
                    .offset {
                        // Fase A: parallax per lapisan bila kanvas hidup aktif.
                        val faktor = KanvasHidup.faktorKedalaman(element.zIndex)
                        val geserX = if (parallaxAktif) parallaxXDp.dp.toPx() * faktor else 0f
                        val geserY = if (parallaxAktif) parallaxYDp.dp.toPx() * faktor else 0f
                        val posX = (element.xRatio * canvasWidthPx) - ((scaledSizeDp.toPx()) / 2f) + geserX
                        val posY = (element.yRatio * canvasHeightPx) - ((scaledSizeDp.toPx()) / 2f) + geserY
                        IntOffset(posX.roundToInt(), posY.roundToInt())
                    }
                    .size(scaledSizeDp)
                    .pointerInput(element.id, canvasWidthPx, canvasHeightPx) {
                        // Satu detector per elemen yang membedakan ketuk vs seret:
                        // - Ketuk saat mode grup ON: tambah/hapus dari grup seleksi.
                        // - Ketuk saat mode grup OFF: pilih elemen tunggal.
                        // - Seret saat >1 terpilih & elemen bagian dari grup: geser seluruh grup!
                        // - Seret elemen tunggal tak terkunci: geser elemen tersebut.
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            var posX = currentElement.xRatio
                            var posY = currentElement.yRatio
                            var totalSeret = Offset.Zero
                            var menyeret = false
                            var seretGrup = false
                            var sudahPilihSaatSeret = false
                            var selesai = false
                            while (!selesai) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                if (change != null) {
                                    val jumlahSeret = change.position - change.previousPosition
                                    totalSeret += jumlahSeret
                                    if (!menyeret && totalSeret.getDistance() > sentuhan.touchSlop) {
                                        menyeret = true
                                        seretGrup = currentSelectedIds.size > 1 &&
                                            currentSelectedIds.contains(currentElement.id)
                                        if (!seretGrup && !currentSelectedIds.contains(currentElement.id)) {
                                            currentOnSelectElement(currentElement.id)
                                            sudahPilihSaatSeret = true
                                        }
                                        showTransformPanel = true
                                    }
                                    if (menyeret) {
                                        if (seretGrup) {
                                            change.consume()
                                            if (canvasWidthPx > 0f && canvasHeightPx > 0f) {
                                                currentOnPindahGrup(
                                                    jumlahSeret.x / canvasWidthPx,
                                                    jumlahSeret.y / canvasHeightPx
                                                )
                                            }
                                        } else if (!currentElement.isLocked) {
                                            change.consume()
                                            if (!sudahPilihSaatSeret && !currentSelectedIds.contains(currentElement.id)) {
                                                currentOnSelectElement(currentElement.id)
                                                sudahPilihSaatSeret = true
                                            }
                                            if (canvasWidthPx > 0f && canvasHeightPx > 0f) {
                                                posX += jumlahSeret.x / canvasWidthPx
                                                posY += jumlahSeret.y / canvasHeightPx
                                                currentOnUpdatePosition(currentElement.id, posX, posY)
                                            }
                                        }
                                    }
                                }
                                if (event.changes.all { !it.pressed }) selesai = true
                            }
                            if (!menyeret) {
                                if (currentModeGrup) {
                                    currentOnToggleTambahSeleksi(currentElement.id)
                                } else {
                                    currentOnSelectElement(currentElement.id)
                                }
                                showTransformPanel = true
                            }
                        }
                    }
                    .testTag("plant_element_${element.plant.id}")
            ) {
                // Realistic Drop Shadow Projected According to Sun Angle (siang)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = shadowOffsetX.dp, y = shadowOffsetY.dp)
                ) {
                    drawOval(
                        color = Color(0x000000).copy(alpha = 0.45f),
                        topLeft = Offset(size.width * 0.15f, size.height * 0.72f),
                        size = androidx.compose.ui.geometry.Size(size.width * 0.7f, size.height * 0.28f)
                    )
                }

                // Real Photographic 2.5D Cutout (Face-Me Component like SketchUp)
                val photoRes = element.plant.realPhotoResId
                if (element.customPhotoUri != null) {
                    AsyncImage(
                        model = element.customPhotoUri,
                        contentDescription = element.plant.commonName,
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(element.rotation),
                        contentScale = ContentScale.Fit
                    )
                } else if (!element.plant.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = element.plant.imageUrl,
                        contentDescription = element.plant.commonName,
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(element.rotation),
                        contentScale = ContentScale.Fit
                    )
                } else if (photoRes != null) {
                    Image(
                        painter = painterResource(id = photoRes),
                        contentDescription = element.plant.commonName,
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(element.rotation),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Image(
                        painter = painterResource(id = element.plant.drawableResId),
                        contentDescription = element.plant.commonName,
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(element.rotation),
                        contentScale = ContentScale.Fit
                    )
                }

                // Lencana kunci untuk elemen terkunci
                if (element.isLocked) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = (-4).dp, y = (-4).dp)
                            .testTag("element_locked_badge_${element.plant.id}")
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = "Terkunci",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(4.dp).size(12.dp)
                        )
                    }
                }

                // Penanda tanaman terpilih memakai aksen tunggal aplikasi
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(AppCornerRadius)
                            )
                    ) {
                        // Badge on Top Corner
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                        ) {
                            Text(
                                text = "L${element.zIndex + 1}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. AR Camera Mode Overlay (When activated)
        if (uiState.isArCameraMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x22000000))
            ) {
                // AR HUD Reticle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val reticleRadius = 40.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.8f),
                        radius = reticleRadius,
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.8f),
                        start = Offset(cx - reticleRadius - 15f, cy),
                        end = Offset(cx + reticleRadius + 15f, cy),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.8f),
                        start = Offset(cx, cy - reticleRadius - 15f),
                        end = Offset(cx, cy + reticleRadius + 15f),
                        strokeWidth = 2f
                    )
                }

                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Pratinjau kamera",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Pratinjau kamera: posisi tanaman hanya simulasi",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 5b. Bilah seleksi cepat di atas kanvas (Pilih Grup & Pilih Semua taman)
        if (uiState.placedElements.isNotEmpty() && !uiState.isArCameraMode) {
            Surface(
                shape = RoundedCornerShape(AppCornerRadius),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .testTag("canvas_selection_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = uiState.modeGrup,
                        onClick = { onSetModeGrup(!uiState.modeGrup) },
                        label = {
                            Text(
                                text = if (uiState.modeGrup) "Grup Aktif" else "Pilih Grup",
                                fontSize = 11.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = "Mode pilih grup",
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("canvas_mode_grup_chip")
                    )
                    FilterChip(
                        selected = uiState.selectedIds.size == uiState.placedElements.size &&
                            uiState.placedElements.size > 1,
                        onClick = onPilihSemua,
                        label = {
                            Text(
                                text = "Pilih Semua (${uiState.placedElements.size})",
                                fontSize = 11.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = "Pilih semua tanaman taman",
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("canvas_select_all_chip")
                    )
                }
            }
        }

        // 6. Selected Element Quick Floating Action Bar
        // D5: panel grup bila >1 terpilih (panel satuan menyusut).
        val grupTerpilih = remember(uiState.placedElements, uiState.selectedIds) {
            uiState.placedElements.filter { uiState.selectedIds.contains(it.id) }
        }
        val rataSkalaGrup = remember(grupTerpilih) {
            val terbuka = grupTerpilih.filterNot { it.isLocked }
            val sumber = if (terbuka.isNotEmpty()) terbuka else grupTerpilih
            if (sumber.isEmpty()) 1f else sumber.map { it.scale }.average().toFloat()
        }

        AnimatedVisibility(
            visible = uiState.selectedIds.size > 1 && showTransformPanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            Card(
                shape = RoundedCornerShape(AppCornerRadius),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .testTag("element_quick_actions")
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    PanelGrup(
                        jumlah = uiState.selectedIds.size,
                        onNudge = { dx, dy -> onPindahGrup(dx, dy) },
                        onHapus = onHapusGrup,
                        onKunci = onKunciGrup,
                        onBubar = onBubarSeleksi,
                        rataSkala = rataSkalaGrup,
                        onUbahSkalaGrup = onUbahSkalaGrup,
                        onGantiPromptGrup = { onRequestReplaceByPrompt(uiState.selectedIds) },
                        onPilihSemua = onPilihSemua,
                        totalElemen = uiState.placedElements.size
                    )
                }
            }
        }

        val selectedElement = uiState.placedElements.find { it.id == uiState.selectedElementId }
        AnimatedVisibility(
            visible = selectedElement != null && showTransformPanel && uiState.selectedIds.size <= 1,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            if (selectedElement != null) {
                Card(
                    shape = RoundedCornerShape(AppCornerRadius),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .testTag("element_quick_actions")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedElement.plant.commonName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${selectedElement.plant.botanicalName} • Layer ${selectedElement.zIndex + 1}" +
                                        (if (selectedElement.customPhotoUri != null) " • Objek Render AI" else "") +
                                        if (selectedElement.isLocked) " • Terkunci" else "",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // U3: toggle kunci pindah dan skala per elemen
                            IconButton(
                                onClick = { onToggleLock(selectedElement.id) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toggle_lock_button")
                            ) {
                                Icon(
                                    if (selectedElement.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = if (selectedElement.isLocked) "Buka kunci" else "Kunci",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Quick In-Painting Swap Button (Katalog)
                            Button(
                                onClick = { onRequestReplaceElement(selectedElement.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("in_painting_swap_button")
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Ganti Tanaman", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Ganti", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            // Ganti tanaman terpilih via chat prompt AI
                            OutlinedButton(
                                onClick = { onRequestReplaceByPrompt(setOf(selectedElement.id)) },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("single_ganti_prompt_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Ganti via prompt AI", modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Prompt", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            IconButton(
                                onClick = { onRemoveElement(selectedElement.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Hapus",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // D5: sakelar mode grup (tap = tambah vs tap = ganti).
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (uiState.modeGrup) "Mode grup: ON" else "Mode grup: OFF",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onSetModeGrup(!uiState.modeGrup) },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("mode_grup_toggle")
                            ) {
                                Text(
                                    if (uiState.modeGrup) "Selesai pilih" else "Pilih banyak",
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // D6: rotasi via jalur updateElementRotation yang ada.
                        BarisPutar(
                            rotasi = selectedElement.rotation,
                            terkunci = selectedElement.isLocked,
                            onPutar = { onUpdateRotation(selectedElement.id, it) }
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Scale and Layer Depth Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Skala: ${(selectedElement.scale * 100).toInt()}%",
                                fontSize = 11.sp,
                                modifier = Modifier.width(65.dp)
                            )
                            Slider(
                                value = selectedElement.scale.coerceIn(0.4f, 2.8f),
                                onValueChange = { onUpdateScale(selectedElement.id, it) },
                                valueRange = 0.4f..2.8f,
                                enabled = !selectedElement.isLocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .testTag("single_scale_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            // Layer Up / Down
                            IconButton(
                                onClick = { onMoveLayer(selectedElement.id, false) },
                                modifier = Modifier.size(28.dp),
                                enabled = selectedElement.zIndex > 0
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Layer Down", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onMoveLayer(selectedElement.id, true) },
                                modifier = Modifier.size(28.dp),
                                enabled = selectedElement.zIndex < 2
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Layer Up", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
