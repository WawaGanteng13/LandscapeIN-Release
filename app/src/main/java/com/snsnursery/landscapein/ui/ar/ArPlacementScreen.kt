package com.snsnursery.landscapein.ui.ar

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.denah.ArPoseMeter
import com.snsnursery.landscapein.ui.denah.DenahArBridge
import com.snsnursery.landscapein.ui.denah.DenahPoint
import com.snsnursery.landscapein.ui.denah.DenahSite
import com.snsnursery.landscapein.ui.denah.siteDenahBawaan
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.google.ar.core.Anchor
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.SessionUnsupportedException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableSdkTooOldException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException
import com.google.ar.core.exceptions.UnsupportedConfigurationException
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.rememberARCameraStream
import io.github.sceneview.math.Position
import io.github.sceneview.math.Size
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberOnGestureListener
import kotlinx.coroutines.delay

/**
 * G4 — Layar AR nyata pengganti HUD palsu (SceneView 3.6.2 + ARCore).
 *
 * Alur: cek [ArCoreApk.checkAvailability] → bila [ArSupportStatus.SUPPORTED] buka
 * [ARSceneView] (plane detection + anchors + depth occlusion + light estimation
 * bawaan, Instant Placement untuk tap-cepat); bila tidak, degradasi mulus ke
 * kanvas 2.5D foto lewat [onClose] + pesan alasan.
 *
 * Penempatan: tanaman katalog sebagai model GLB skala nyata bila slot
 * `assets/models/ar/<file>.glb` tersedia, else fallback billboard PNG
 * (`realPhotoResId`) yang sudah ada — lihat [ArPlantCatalog].
 *
 * Tidak menyentuh Gemini/AI, PDF, WA, Room, atau visual layar lain.
 */
private data class ArPlacedNode(
    val anchor: Anchor,
    val plant: PlantItem,
    val asset: ArPlantAsset,
)

@Composable
fun ArPlacementScreen(
    availablePlants: List<PlantItem>,
    onClose: () -> Unit,
    onApplyToCanvas: (List<PlantItem>) -> Unit,
    modifier: Modifier = Modifier,
    // R6: jembatan dua arah denah dan AR. Place memunculkan titik di denah
    // (onPlaceKeDenah), tap denah menandai reticle (reticleDariDenah),
    // tap-to-measure menjadi polygon + luas ke kalkulasi R1.
    reticleDariDenah: DenahPoint? = null,
    siteDenah: DenahSite = siteDenahBawaan(),
    onPlaceKeDenah: (DenahPoint) -> Unit = {},
    titikUkurAr: List<ArPoseMeter> = emptyList(),
    onTambahTitikUkur: (ArPoseMeter) -> Unit = {},
    onHapusTitikUkur: () -> Unit = {},
    onSelesaikanUkur: () -> Float = { 0f },
) {
    val context = LocalContext.current

    var supportStatus by remember { mutableStateOf<ArSupportStatus?>(null) }
    var fallbackReason by remember { mutableStateOf<ArFallbackReason?>(null) }
    var selectedPlant by remember(availablePlants) {
        mutableStateOf(availablePlants.firstOrNull())
    }
    val placedNodes = remember { mutableStateListOf<ArPlacedNode>() }

    // Pemeriksaan ketersediaan ARCore (async — awalnya transient, polling hingga final).
    LaunchedEffect(Unit) {
        if (!ArCorePreflight.canQueryArCore(context)) {
            supportStatus = ArSupportStatus.UNSUPPORTED
            fallbackReason = if (ArCorePreflight.isEmulator()) {
                ArFallbackReason.NOT_SUPPORTED
            } else {
                ArFallbackReason.NOT_INSTALLED
            }
            return@LaunchedEffect
        }
        val apk = ArCoreApk.getInstance()
        repeat(12) {
            val availability = runCatching { apk.checkAvailability(context) }.getOrNull()
            if (availability == null) {
                supportStatus = ArSupportStatus.UNSUPPORTED
                fallbackReason = ArFallbackReason.SESSION_UNAVAILABLE
                return@LaunchedEffect
            }
            val status = ArAvailabilityMapper.fromArCoreFlags(
                isSupported = availability.isSupported,
                isTransient = availability.isTransient,
            )
            supportStatus = status
            if (status != ArSupportStatus.TRANSIENT_CHECKING) return@LaunchedEffect
            delay(500)
        }
        // Masih transient setelah ~6 detik → anggap tak tersedia, degradasi mulus.
        if (supportStatus == ArSupportStatus.TRANSIENT_CHECKING) {
            supportStatus = ArSupportStatus.UNSUPPORTED
            fallbackReason = ArFallbackReason.SESSION_UNAVAILABLE
        }
    }

    val decision = supportStatus?.let(ArAvailabilityMapper::decide)
        ?: ArModeDecision.CheckingAvailability

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F1713))
            .testTag("ar_placement_screen"),
    ) {
        when (decision) {
            is ArModeDecision.UseArScene -> {
                ArSceneContent(
                    availablePlants = availablePlants,
                    selectedPlant = selectedPlant,
                    onSelectPlant = { selectedPlant = it },
                    placedNodes = placedNodes,
                    reticleDariDenah = reticleDariDenah,
                    siteDenah = siteDenah,
                    titikUkurAr = titikUkurAr,
                    onTambahTitikUkur = onTambahTitikUkur,
                    onHapusTitikUkur = onHapusTitikUkur,
                    onSelesaikanUkur = onSelesaikanUkur,
                    onFallback = { reason ->
                        fallbackReason = reason
                        supportStatus = ArSupportStatus.UNSUPPORTED
                    },
                    onPlaceAtReticle = { hit ->
                        val plant = selectedPlant
                        if (plant != null) {
                            runCatching { hit.createAnchor() }.getOrNull()?.let { anchor ->
                                placedNodes.add(
                                    ArPlacedNode(
                                        anchor = anchor,
                                        plant = plant,
                                        asset = ArPlantCatalog.assetFor(plant),
                                    ),
                                )
                            }
                        }
                        // R6: place AR memunculkan titik di denah (meter lahan).
                        poseDariHit(hit)?.let { pose ->
                            onPlaceKeDenah(DenahArBridge.titikDenahDariPoseAr(pose.xMeter, pose.zMeter, siteDenah))
                        }
                    },
                    onUndoLast = {
                        placedNodes.removeLastOrNull()?.anchor?.detach()
                    },
                    onClearAll = {
                        placedNodes.forEach { runCatching { it.anchor.detach() } }
                        placedNodes.clear()
                    },
                    onClose = onClose,
                    onApplyToCanvas = { onApplyToCanvas(placedNodes.map { it.plant }) },
                )
            }

            is ArModeDecision.CheckingAvailability -> {
                ArStatusMessage(
                    title = "Memeriksa dukungan AR...",
                    message = "Memastikan Play Services for AR siap di perangkat ini.",
                    showProgress = true,
                    onClose = onClose,
                )
            }

            is ArModeDecision.FallbackPhotoCanvas -> {
                ArStatusMessage(
                    title = "AR tidak tersedia - memakai kanvas foto",
                    message = (fallbackReason ?: decision.reason).toUserMessage(),
                    showProgress = false,
                    onClose = onClose,
                )
            }
        }
    }
}

@Composable
private fun ArSceneContent(
    availablePlants: List<PlantItem>,
    selectedPlant: PlantItem?,
    onSelectPlant: (PlantItem) -> Unit,
    placedNodes: SnapshotStateList<ArPlacedNode>,
    onFallback: (ArFallbackReason) -> Unit,
    onPlaceAtReticle: (HitResult) -> Unit,
    onUndoLast: () -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit,
    onApplyToCanvas: () -> Unit,
    modifier: Modifier = Modifier,
    reticleDariDenah: DenahPoint? = null,
    siteDenah: DenahSite = siteDenahBawaan(),
    titikUkurAr: List<ArPoseMeter> = emptyList(),
    onTambahTitikUkur: (ArPoseMeter) -> Unit = {},
    onHapusTitikUkur: () -> Unit = {},
    onSelesaikanUkur: () -> Float = { 0f },
) {
    var reticleHit by remember { mutableStateOf<HitResult?>(null) }
    var modeUkur by remember { mutableStateOf(false) }
    var trackingHint by remember { mutableStateOf("Arahkan kamera ke lantai/tanah hingga grid bidang muncul") }
    var tampilkanHintAwal by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(5000)
        tampilkanHintAwal = false
    }
    LaunchedEffect(reticleHit != null) {
        if (reticleHit != null) {
            tampilkanHintAwal = false
        }
    }

    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val cameraStream = rememberARCameraStream(materialLoader)

    // Depth occlusion: oklusi realistis oleh furnitur/dinding nyata.
    // Support-gated — perangkat tanpa Depth otomatis memakai DISABLED.
    SideEffect { cameraStream.isDepthOcclusionEnabled = true }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("ar_scene_content"),
    ) {
        val centerXPx = constraints.maxWidth / 2f
        val centerYPx = constraints.maxHeight / 2f

        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            materialLoader = materialLoader,
            cameraStream = cameraStream,
            // Plane detection (lantai & dinding), depth occlusion, Instant
            // Placement tap-cepat, dan estimasi cahaya lingkungan — tanpa
            // Geospatial (butuh Cloud API key + VPS — sengaja tidak diaktifkan).
            sessionConfiguration = { session, config ->
                config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                config.depthMode = if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                    Config.DepthMode.AUTOMATIC
                } else {
                    Config.DepthMode.DISABLED
                }
                config.instantPlacementMode = Config.InstantPlacementMode.LOCAL_Y_UP
                config.lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR
            },
            planeRenderer = true,
            onSessionFailed = { exception ->
                onFallback(exception.toFallbackReason())
            },
            onSessionUpdated = { _, _ -> },
            onGestureListener = rememberOnGestureListener(
                onSingleTapConfirmed = { _, _ ->
                    reticleHit?.let(onPlaceAtReticle)
                },
            ),
        ) {
            // Kursor penempatan di tengah layar: hit-test tiap frame, auto-hide
            // bila tak ada bidang (anak tidak dirender saat hit null).
            HitResultNode(
                hitTest = { frame ->
                    frame.hitTest(centerXPx, centerYPx)
                        .firstOrNull { hit ->
                            val trackable = hit.trackable
                            trackable is Plane &&
                                trackable.trackingState == TrackingState.TRACKING &&
                                trackable.type == Plane.Type.HORIZONTAL_UPWARD_FACING
                        }
                        ?.also { hit ->
                            reticleHit = hit
                            trackingHint =
                                "Bidang terkunci, ketuk untuk menanam " +
                                (selectedPlant?.commonName ?: "tanaman")
                        }
                        ?: run {
                            reticleHit = null
                            trackingHint = "Arahkan kamera ke lantai/tanah hingga grid bidang muncul"
                            null
                        }
                },
            ) {
                // Cakram penanda tipis di atas permukaan (cyan semi-transparan).
                val reticleMaterial = remember(materialLoader) {
                    materialLoader.createColorInstance(0x6600BCD4)
                }
                DisposableEffect(materialLoader, reticleMaterial) {
                    onDispose { materialLoader.destroyMaterialInstance(reticleMaterial) }
                }
                CylinderNode(
                    radius = 0.07f,
                    height = 0.002f,
                    sideCount = 32,
                    materialInstance = reticleMaterial,
                )
            }

            // Tanaman yang sudah di-anchor: GLB skala nyata bila tersedia,
            // else billboard PNG fallback.
            placedNodes.forEach { placed ->
                key(placed.anchor) {
                    val modelInstance = rememberModelInstance(
                        modelLoader,
                        placed.asset.glbAssetPath,
                    )
                    AnchorNode(anchor = placed.anchor) {
                        if (modelInstance != null) {
                            ModelNode(
                                modelInstance = modelInstance,
                                scaleToUnits = placed.asset.realWorldHeightMeters,
                                centerOrigin = Position(x = 0f, y = -1f, z = 0f),
                            )
                        } else {
                            ArBillboardFallback(asset = placed.asset)
                        }
                    }
                }
            }
        }

        // Penanda bidik tengah layar berbasis status tracking (terkunci = hijau primer, mencari = putih)
        val reticleTerkunci = reticleHit != null
        val warnaReticle = if (reticleTerkunci) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f)
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp)
                .testTag("ar_center_reticle")
        ) {
            val radius = size.minDimension / 2f
            drawCircle(
                color = warnaReticle,
                radius = radius,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (reticleTerkunci) 3.dp.toPx() else 2.dp.toPx())
            )
            drawCircle(
                color = warnaReticle,
                radius = if (reticleTerkunci) 4.dp.toPx() else 2.5.dp.toPx()
            )
        }

        // Bar atas: kembali + status tracking + aksi hapus + panduan awal 5 detik.
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 12.dp, start = 12.dp, end = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier.testTag("ar_back_button").clickable(onClick = onClose),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Kembali ke kanvas",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kanvas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "$trackingHint (${placedNodes.size} tertanam)",
                            fontSize = 11.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        // R6: tap denah memunculkan reticle AR (target meter lahan).
                        if (reticleDariDenah != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = DenahArBridge.labelTargetReticle(reticleDariDenah),
                                fontSize = 10.sp,
                                color = Color(0xFF80DEEA),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                if (placedNodes.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onUndoLast,
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(AppCornerRadius))
                            .testTag("ar_undo_button"),
                    ) {
                        Icon(Icons.Default.Undo, contentDescription = "Urungkan terakhir", tint = Color.White)
                    }
                }
            }

            AnimatedVisibility(
                visible = tampilkanHintAwal,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("ar_onboarding_hint")
                ) {
                    Text(
                        text = "Gerakkan kamera perlahan ke permukaan tanah atau teras agar titik penanaman mengunci otomatis.",
                        fontSize = 11.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Bar bawah: katalog + tanam + terapkan.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("ar_plant_picker"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availablePlants.forEach { plant ->
                    val isSelected = plant.id == selectedPlant?.id
                    Card(
                        shape = RoundedCornerShape(AppCornerRadius),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        ),
                        modifier = Modifier
                            .width(132.dp)
                            .testTag("ar_plant_chip_${plant.id}")
                            .clickable { onSelectPlant(plant) },
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            val photo = plant.realPhotoResId
                            if (photo != null) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(id = photo),
                                    contentDescription = plant.commonName,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(AppCornerRadius)),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                AsyncImage(
                                    model = plant.imageUrl ?: plant.drawableResId,
                                    contentDescription = plant.commonName,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(AppCornerRadius)),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = plant.commonName,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // R6: tap-to-measure AR menjadi polygon + luas ke kalkulasi R1.
            val (ukurPolygon, ukurLuas) = remember(titikUkurAr, siteDenah) {
                DenahArBridge.polygonDariHasilUkur(titikUkurAr, siteDenah)
            }
            if (modeUkur) {
                Text(
                    text = DenahArBridge.labelProgresUkur(titikUkurAr.size, ukurLuas),
                    fontSize = 11.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ar_measure_progress"),
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { reticleHit?.let(onPlaceAtReticle) },
                    enabled = reticleHit != null && selectedPlant != null && !modeUkur,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    shape = RoundedCornerShape(AppCornerRadius),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("ar_place_button"),
                ) {
                    Icon(Icons.Default.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (reticleHit != null && selectedPlant != null) {
                            "Tanam ${selectedPlant.commonName} di Sini"
                        } else {
                            "Tanam di Sini"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (placedNodes.isNotEmpty() && !modeUkur) {
                    OutlinedButton(
                        onClick = onApplyToCanvas,
                        shape = RoundedCornerShape(AppCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("ar_apply_to_canvas_button"),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Terapkan ${placedNodes.size} ke kanvas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Baris ukur: mulai, tambah titik, hapus titik, selesai.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { modeUkur = !modeUkur },
                    shape = RoundedCornerShape(AppCornerRadius),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("ar_measure_toggle_button"),
                ) {
                    Text(
                        if (modeUkur) "Tutup ukur" else "Ukur lahan",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (modeUkur) {
                    OutlinedButton(
                        onClick = {
                            reticleHit?.let { hit ->
                                poseDariHit(hit)?.let(onTambahTitikUkur)
                            }
                        },
                        enabled = reticleHit != null,
                        shape = RoundedCornerShape(AppCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("ar_measure_add_button"),
                    ) {
                        Text("Titik ${titikUkurAr.size + 1}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (modeUkur && titikUkurAr.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onHapusTitikUkur,
                        shape = RoundedCornerShape(AppCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("ar_measure_undo_button"),
                    ) {
                        Text("Hapus titik", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            onSelesaikanUkur()
                            modeUkur = false
                        },
                        enabled = ukurPolygon.size >= 3,
                        shape = RoundedCornerShape(AppCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("ar_measure_done_button"),
                    ) {
                        Text("Selesai ukur", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (placedNodes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onClearAll,
                    shape = RoundedCornerShape(AppCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag("ar_clear_all_button"),
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hapus semua", fontSize = 11.sp)
                }
            }
        }
    }
}

/**
 * Billboard PNG fallback: quad tegak setinggi dunia nyata dari drawable
 * `real_*`, dipakai bila slot GLB belum dikapalkan / gagal dimuat.
 *
 * Receiver [io.github.sceneview.NodeScope] agar bisa dipanggil dari dalam
 * `AnchorNode { ... }` (yang juga ber-receiver NodeScope pewaris SceneScope).
 */
@Composable
private fun io.github.sceneview.NodeScope.ArBillboardFallback(
    asset: ArPlantAsset,
) {
    val context = LocalContext.current
    val quadSize = remember(asset) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, asset.fallbackDrawableRes, bounds)
        val aspect = if (bounds.outHeight > 0) {
            bounds.outWidth.toFloat() / bounds.outHeight.toFloat()
        } else {
            1f
        }
        Size(asset.realWorldHeightMeters * aspect, asset.realWorldHeightMeters)
    }
    ImageNode(
        imageResId = asset.fallbackDrawableRes,
        size = quadSize,
    )
}

@Composable
private fun ArStatusMessage(
    title: String,
    message: String,
    showProgress: Boolean,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = RoundedCornerShape(AppCornerRadius),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            ),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .testTag("ar_status_card"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showProgress) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("ar_status_progress"),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(AppCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("ar_status_back_button"),
                ) {
                    Text("Kembali ke kanvas 2.5D foto", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * R6 — Ambil pose meter dunia dari HitResult ARCore (translation x, z).
 * Null bila pose tak terbaca; pemanggil tetap menanam anchor seperti biasa.
 */
internal fun poseDariHit(hit: HitResult): ArPoseMeter? = runCatching {
    val t = hit.hitPose.translation
    ArPoseMeter(xMeter = t[0], zMeter = t[2])
}.getOrNull()

/**
 * Petakan kegagalan sesi ARCore (raw Exception dari SceneView 3.x) ke alasan
 * degradasi — untuk pesan UI "kembali ke kanvas 2.5D foto".
 */
internal fun Exception.toFallbackReason(): ArFallbackReason = when (this) {
    is UnavailableArcoreNotInstalledException,
    is UnavailableApkTooOldException,
    is UnavailableUserDeclinedInstallationException,
    -> ArFallbackReason.NOT_INSTALLED

    is UnavailableDeviceNotCompatibleException,
    is SessionUnsupportedException,
    is UnsupportedConfigurationException,
    is UnavailableSdkTooOldException,
    -> ArFallbackReason.NOT_SUPPORTED

    else -> ArFallbackReason.SESSION_UNAVAILABLE
}

internal fun ArFallbackReason.toUserMessage(): String = when (this) {
    ArFallbackReason.NOT_SUPPORTED ->
        "Perangkat ini tidak mendukung ARCore. Desain tetap bisa dibuat di kanvas foto 2.5D seperti biasa."
    ArFallbackReason.NOT_INSTALLED ->
        "Play Services for AR belum terinstal/diperbarui atau pemasangan dibatalkan. " +
            "Desain tetap bisa dibuat di kanvas foto 2.5D seperti biasa."
    ArFallbackReason.SESSION_UNAVAILABLE ->
        "Sesi AR gagal dimulai (mis. izin kamera ditolak). " +
            "Desain tetap bisa dibuat di kanvas foto 2.5D seperti biasa."
}
