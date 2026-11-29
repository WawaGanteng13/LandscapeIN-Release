package com.snsnursery.landscapein.ui.ar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Yard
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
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
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.canvas.KanvasHidupSensor
import com.snsnursery.landscapein.ui.denah.ArPoseMeter
import com.snsnursery.landscapein.ui.denah.DenahArBridge
import com.snsnursery.landscapein.ui.denah.DenahPoint
import com.snsnursery.landscapein.ui.denah.DenahSite
import com.snsnursery.landscapein.ui.denah.siteDenahBawaan
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.rememberARCameraStream
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import io.github.sceneview.node.Node
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberOnGestureListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import kotlin.math.max

/**
 * G4 + 2.5D AI Render AR — Layar AR nyata berbasis SceneView 3.6.2 + ARCore.
 *
 * Fitur utama:
 * - Memproyeksikan komposisi objek 2.5D hasil render AI ([placedElements] beserta
 *   potongan PNG `customPhotoUri`, lapisan kedalaman `zIndex`, skala, dan rotasi)
 *   langsung ke bidang permukaan nyata di depan kamera HP.
 * - Setiap objek 2.5D memiliki pivot sumbu-Y (billboard menghadap kamera HP) dan
 *   parallax kedalaman per lapisan mengikuti pergerakan/kemiringan HP pengguna.
 * - Penanaman tanaman satuan dari picker AR juga memprioritaskan sprite hasil render AI
 *   jika tersedia di Kanvas 2.5D, lalu jatuh ke foto real / GLB / ikon katalog.
 */
private data class ArPlacedGroup(
    val id: String,
    val anchor: Anchor,
    val sprites: List<ArKanvasSpriteSpec>,
    val isFromKanvasGarden: Boolean,
)

@Composable
fun ArPlacementScreen(
    availablePlants: List<PlantItem>,
    onClose: () -> Unit,
    onApplyToCanvas: (List<PlantItem>) -> Unit,
    modifier: Modifier = Modifier,
    // Kanvas 2.5D -> AR: daftar elemen aktif hasil render AI / tata letak kanvas.
    placedElements: List<PlacedElement> = emptyList(),
    luasLahanSqm: Float = 8.5f,
    kanvasHidupAktif: Boolean = true,
    // R6: jembatan dua arah denah dan AR.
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
    val placedGroups = remember { mutableStateListOf<ArPlacedGroup>() }
    var groupSeq by remember { mutableIntStateOf(0) }
    var hasAutoPlacedKanvas by remember { mutableStateOf(false) }
    var userClearedGarden by remember { mutableStateOf(false) }

    val kanvasSpecs = remember(placedElements, luasLahanSqm) {
        ArKanvas25dHelper.mapKanvasKeArSprites(placedElements, luasLahanSqm)
    }

    // Bersihkan anchor ARCore saat layar AR ditutup.
    DisposableEffect(Unit) {
        onDispose {
            placedGroups.forEach { runCatching { it.anchor.detach() } }
            placedGroups.clear()
        }
    }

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
        if (supportStatus == ArSupportStatus.TRANSIENT_CHECKING) {
            supportStatus = ArSupportStatus.UNSUPPORTED
            fallbackReason = ArFallbackReason.SESSION_UNAVAILABLE
        }
    }

    val decision = supportStatus?.let(ArAvailabilityMapper::decide)
        ?: ArModeDecision.CheckingAvailability

    val projectKanvasAtHit: (HitResult) -> Unit = { hit ->
        if (kanvasSpecs.isNotEmpty()) {
            runCatching { hit.createAnchor() }.getOrNull()?.let { anchor ->
                // Ganti proyeksi taman sebelumnya agar tidak menumpuk ganda.
                val iter = placedGroups.iterator()
                while (iter.hasNext()) {
                    val existing = iter.next()
                    if (existing.isFromKanvasGarden) {
                        runCatching { existing.anchor.detach() }
                        iter.remove()
                    }
                }
                groupSeq += 1
                placedGroups.add(
                    0,
                    ArPlacedGroup(
                        id = "kanvas_$groupSeq",
                        anchor = anchor,
                        sprites = kanvasSpecs,
                        isFromKanvasGarden = true,
                    ),
                )
                hasAutoPlacedKanvas = true
                userClearedGarden = false
            }
        }
    }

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
                    placedElements = placedElements,
                    kanvasSpecs = kanvasSpecs,
                    selectedPlant = selectedPlant,
                    onSelectPlant = { selectedPlant = it },
                    placedGroups = placedGroups,
                    hasAutoPlacedKanvas = hasAutoPlacedKanvas,
                    userClearedGarden = userClearedGarden,
                    initialParallaxAktif = kanvasHidupAktif,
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
                    onProjectKanvasAtReticle = projectKanvasAtHit,
                    onPlaceAtReticle = { hit ->
                        if (kanvasSpecs.isNotEmpty() && placedGroups.none { it.isFromKanvasGarden }) {
                            projectKanvasAtHit(hit)
                        } else {
                            val plant = selectedPlant
                            if (plant != null) {
                                runCatching { hit.createAnchor() }.getOrNull()?.let { anchor ->
                                    groupSeq += 1
                                    val spec = ArKanvas25dHelper.spriteUntukTanamSatuan(
                                        nodeId = "satuan_$groupSeq",
                                        plant = plant,
                                        placedElements = placedElements,
                                    )
                                    placedGroups.add(
                                        ArPlacedGroup(
                                            id = "single_$groupSeq",
                                            anchor = anchor,
                                            sprites = listOf(spec),
                                            isFromKanvasGarden = false,
                                        ),
                                    )
                                }
                            }
                        }
                        poseDariHit(hit)?.let { pose ->
                            onPlaceKeDenah(
                                DenahArBridge.titikDenahDariPoseAr(pose.xMeter, pose.zMeter, siteDenah),
                            )
                        }
                    },
                    onUndoLast = {
                        placedGroups.removeLastOrNull()?.let { removed ->
                            runCatching { removed.anchor.detach() }
                        }
                    },
                    onClearAll = {
                        placedGroups.forEach { runCatching { it.anchor.detach() } }
                        placedGroups.clear()
                        userClearedGarden = true
                    },
                    onClose = onClose,
                    onApplyToCanvas = {
                        val addedPlants = placedGroups
                            .filter { !it.isFromKanvasGarden }
                            .flatMap { group -> group.sprites.map { it.plant } }
                        onApplyToCanvas(addedPlants)
                    },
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
    placedElements: List<PlacedElement>,
    kanvasSpecs: List<ArKanvasSpriteSpec>,
    selectedPlant: PlantItem?,
    onSelectPlant: (PlantItem) -> Unit,
    placedGroups: SnapshotStateList<ArPlacedGroup>,
    hasAutoPlacedKanvas: Boolean,
    userClearedGarden: Boolean,
    initialParallaxAktif: Boolean,
    onFallback: (ArFallbackReason) -> Unit,
    onProjectKanvasAtReticle: (HitResult) -> Unit,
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
    val context = LocalContext.current
    var reticleHit by remember { mutableStateOf<HitResult?>(null) }
    var modeUkur by remember { mutableStateOf(false) }
    var pivotParallaxAktif by remember(initialParallaxAktif) { mutableStateOf(true) }
    var trackingHint by remember {
        mutableStateOf(
            if (kanvasSpecs.isNotEmpty()) {
                "Arahkan kamera ke lantai untuk memproyeksikan ${kanvasSpecs.size} objek 2.5D AI"
            } else {
                "Arahkan kamera ke lantai/tanah hingga grid bidang muncul"
            },
        )
    }
    var tampilkanHintAwal by remember { mutableStateOf(true) }

    // Filter sensor rotation-vector untuk parallax berlapis mengikuti gerakan HP user.
    val tiltFilter = remember { ArRelativeTiltFilter() }
    val sensorAr = remember(context) {
        KanvasHidupSensor(context) { pitch, roll ->
            tiltFilter.update(pitch, roll)
        }
    }
    DisposableEffect(pivotParallaxAktif) {
        if (pivotParallaxAktif) {
            sensorAr.start()
        } else {
            sensorAr.stop()
            tiltFilter.reset()
        }
        onDispose { sensorAr.stop() }
    }

    // Referensi langsung node SceneView untuk update pivot Y & parallax 60fps tanpa recomposition.
    val spriteNodesByKey = remember {
        mutableMapOf<String, Pair<ArKanvasSpriteSpec, Node>>()
    }

    LaunchedEffect(Unit) {
        delay(5000)
        tampilkanHintAwal = false
    }
    LaunchedEffect(reticleHit != null) {
        if (reticleHit != null) {
            tampilkanHintAwal = false
        }
    }

    // Auto-proyeksi taman 2.5D AI saat permukaan lantai pertama kali terkunci.
    val currentHit = reticleHit
    LaunchedEffect(currentHit != null, kanvasSpecs.size, hasAutoPlacedKanvas, userClearedGarden) {
        if (currentHit != null &&
            kanvasSpecs.isNotEmpty() &&
            !hasAutoPlacedKanvas &&
            !userClearedGarden &&
            placedGroups.none { it.isFromKanvasGarden }
        ) {
            onProjectKanvasAtReticle(currentHit)
        }
    }

    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val cameraStream = rememberARCameraStream(materialLoader)

    SideEffect { cameraStream.isDepthOcclusionEnabled = true }

    val totalSpritesCount = placedGroups.sumOf { it.sprites.size }
    val aiSpritesCount = placedGroups.sumOf { g -> g.sprites.count { it.isFromAiRender } }
    val newlyAddedSinglesCount = placedGroups.count { !it.isFromKanvasGarden }
    val hasKanvasGroupPlaced = placedGroups.any { it.isFromKanvasGarden }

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
            onSessionUpdated = { _, frame ->
                val camPose = frame.camera.pose.translation
                val camX = camPose[0]
                val camZ = camPose[2]
                val (pitchDelta, rollDelta) = tiltFilter.currentDelta()

                spriteNodesByKey.values.forEach { (spec, node) ->
                    if (node.parent != null) {
                        if (pivotParallaxAktif) {
                            val worldPos = node.worldPosition
                            val yawDeg = ArKanvas25dHelper.computeBillboardYawDeg(
                                nodeWorldX = worldPos.x,
                                nodeWorldZ = worldPos.z,
                                cameraWorldX = camX,
                                cameraWorldZ = camZ,
                            )
                            node.worldRotation = Rotation(
                                x = 0f,
                                y = yawDeg,
                                z = -spec.baseRotationDeg,
                            )
                            val shift = ArKanvas25dHelper.computeParallaxOffsetMeters(
                                pitchRad = pitchDelta,
                                rollRad = rollDelta,
                                depthFactor = spec.depthFactor,
                            )
                            node.position = Position(
                                x = spec.localXMeter + shift.shiftXMeter,
                                y = (spec.worldHeightMeters / 2f) + shift.shiftYMeter,
                                z = spec.localZMeter + shift.shiftZMeter,
                            )
                        } else {
                            node.rotation = Rotation(x = 0f, y = 0f, z = -spec.baseRotationDeg)
                            node.position = Position(
                                x = spec.localXMeter,
                                y = spec.worldHeightMeters / 2f,
                                z = spec.localZMeter,
                            )
                        }
                    }
                }
            },
            onGestureListener = rememberOnGestureListener(
                onSingleTapConfirmed = { _, _ ->
                    reticleHit?.let(onPlaceAtReticle)
                },
            ),
        ) {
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
                            trackingHint = when {
                                kanvasSpecs.isNotEmpty() && !hasKanvasGroupPlaced ->
                                    "Bidang terkunci, ketuk untuk proyeksi Taman 2.5D AI (${kanvasSpecs.size} objek)"
                                else ->
                                    "Bidang terkunci, ketuk untuk tanam ${selectedPlant?.commonName ?: "tanaman"}"
                            }
                        }
                        ?: run {
                            reticleHit = null
                            trackingHint = if (kanvasSpecs.isNotEmpty()) {
                                "Arahkan kamera ke lantai untuk melihat Taman 2.5D AI"
                            } else {
                                "Arahkan kamera ke lantai/tanah hingga grid bidang muncul"
                            }
                            null
                        }
                },
            ) {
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

            // Render semua grup anchor (komposisi Taman 2.5D AI & tanaman satuan).
            placedGroups.forEach { group ->
                key(group.id) {
                    AnchorNode(anchor = group.anchor) {
                        group.sprites.forEach { spec ->
                            val nodeKey = "${group.id}_${spec.elementId}"
                            key(nodeKey) {
                                DisposableEffect(nodeKey) {
                                    onDispose { spriteNodesByKey.remove(nodeKey) }
                                }
                                Node(
                                    position = Position(
                                        x = spec.localXMeter,
                                        y = spec.worldHeightMeters / 2f,
                                        z = spec.localZMeter,
                                    ),
                                    rotation = Rotation(
                                        x = 0f,
                                        y = 0f,
                                        z = -spec.baseRotationDeg,
                                    ),
                                    apply = {
                                        spriteNodesByKey[nodeKey] = spec to this
                                    },
                                ) {
                                    Ar25dSpriteContent(
                                        spec = spec,
                                        modelLoader = modelLoader,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reticle tengah layar.
        val reticleTerkunci = reticleHit != null
        val warnaReticle = if (reticleTerkunci) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.White.copy(alpha = 0.72f)
        }
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp)
                .testTag("ar_center_reticle"),
        ) {
            val radius = size.minDimension / 2f
            drawCircle(
                color = warnaReticle,
                radius = radius,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = if (reticleTerkunci) 3.dp.toPx() else 2.dp.toPx(),
                ),
            )
            drawCircle(
                color = warnaReticle,
                radius = if (reticleTerkunci) 4.dp.toPx() else 2.5.dp.toPx(),
            )
        }

        // Bar atas: kembali + status tracking + toggle pivot/parallax + undo.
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
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .testTag("ar_back_button")
                        .clickable(onClick = onClose),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke kanvas",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Kanvas",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        val aiTag = if (aiSpritesCount > 0) " • $aiSpritesCount Objek AI" else ""
                        Text(
                            text = "$trackingHint ($totalSpritesCount tampil$aiTag)",
                            fontSize = 11.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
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
                if (placedGroups.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onUndoLast,
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(AppCornerRadius))
                            .testTag("ar_undo_button"),
                    ) {
                        Icon(
                            Icons.Default.Undo,
                            contentDescription = "Urungkan terakhir",
                            tint = Color.White,
                        )
                    }
                }
            }

            // Chip indikator & toggle 2.5D Pivot + Parallax.
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (pivotParallaxAktif) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                    } else {
                        Color.Black.copy(alpha = 0.65f)
                    },
                    modifier = Modifier
                        .testTag("ar_pivot_parallax_chip")
                        .clickable { pivotParallaxAktif = !pivotParallaxAktif },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.Autorenew,
                            contentDescription = "Pivot dan Parallax 2.5D",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (pivotParallaxAktif) {
                                "2.5D Pivot & Parallax: Aktif"
                            } else {
                                "2.5D Pivot & Parallax: Diam"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = tampilkanHintAwal,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("ar_onboarding_hint"),
                ) {
                    Text(
                        text = if (kanvasSpecs.isNotEmpty()) {
                            "Arahkan kamera ke lantai teras/halaman: taman 2.5D hasil render AI otomatis tampil dan mengikuti gerakan HP."
                        } else {
                            "Gerakkan kamera perlahan ke permukaan tanah atau teras agar titik penanaman mengunci otomatis."
                        },
                        fontSize = 11.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Bar bawah: proyeksi Taman 2.5D AI + katalog tanaman (pakai sprite AI jika ada) + ukur lahan.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.62f))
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
                    val aiSpriteUri = remember(plant.id, placedElements) {
                        ArKanvas25dHelper.resolvePreferredSpriteUri(plant.id, placedElements)
                    }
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
                            Box {
                                val visualModel: Any = when {
                                    aiSpriteUri != null -> aiSpriteUri
                                    plant.realPhotoResId != null -> plant.realPhotoResId
                                    !plant.imageUrl.isNullOrBlank() -> plant.imageUrl
                                    else -> plant.drawableResId
                                }
                                if (visualModel is Int) {
                                    androidx.compose.foundation.Image(
                                        painter = painterResource(id = visualModel),
                                        contentDescription = plant.commonName,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(AppCornerRadius)),
                                        contentScale = ContentScale.Crop,
                                    )
                                } else {
                                    AsyncImage(
                                        model = visualModel,
                                        contentDescription = plant.commonName,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(AppCornerRadius)),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                                if (aiSpriteUri != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .testTag("ar_ai_badge_${plant.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Default.AutoAwesome,
                                                contentDescription = "Objek 2.5D Render AI",
                                                tint = Color.White,
                                                modifier = Modifier.size(9.dp),
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                "2.5D AI",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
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

            // Tombol proyeksi / pindah seluruh komposisi Taman 2.5D dari Kanvas.
            if (kanvasSpecs.isNotEmpty() && !modeUkur) {
                Button(
                    onClick = { reticleHit?.let(onProjectKanvasAtReticle) },
                    enabled = reticleHit != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                    ),
                    shape = RoundedCornerShape(AppCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("ar_kanvas_project_button"),
                ) {
                    Icon(Icons.Default.Yard, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasKanvasGroupPlaced) {
                            "Pindahkan Taman 2.5D (${kanvasSpecs.size} Objek) ke Bidik"
                        } else {
                            "Pasang Taman 2.5D AI (${kanvasSpecs.size} Objek)"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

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
                            "Tanam ${selectedPlant.commonName}"
                        } else {
                            "Tanam di Sini"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                if (newlyAddedSinglesCount > 0 && !modeUkur) {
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
                        Text(
                            "Terapkan $newlyAddedSinglesCount ke kanvas",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Baris ukur lahan.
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

            if (placedGroups.isNotEmpty()) {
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
 * Render satu objek 2.5D di dalam node AR:
 * 1. Bila [ArKanvasSpriteSpec.spriteUri] ada (`customPhotoUri` hasil crop render AI),
 *    muat menjadi Bitmap + `ImageNode(bitmap = ...)` agar yang tampil di AR benar-benar
 *    objek tanaman hasil render AI (bukan ikon katalog).
 * 2. Bila tidak ada sprite AI lokal tetapi ada URL katalog, muat via Coil ke Bitmap.
 * 3. Bila keduanya tidak tersedia, cek model GLB opsional atau fallback billboard drawable `real_*`.
 */
@Composable
private fun io.github.sceneview.NodeScope.Ar25dSpriteContent(
    spec: ArKanvasSpriteSpec,
    modelLoader: io.github.sceneview.loaders.ModelLoader,
) {
    val context = LocalContext.current
    var loadedBitmap by remember(spec.spriteUri, spec.imageUrl) { mutableStateOf<Bitmap?>(null) }
    var loadAttempted by remember(spec.spriteUri, spec.imageUrl) { mutableStateOf(false) }

    LaunchedEffect(spec.spriteUri, spec.imageUrl) {
        loadAttempted = false
        val bmp = when {
            !spec.spriteUri.isNullOrBlank() -> decodeArSpriteBitmap(context, spec.spriteUri)
            !spec.imageUrl.isNullOrBlank() -> loadRemoteSpriteBitmap(context, spec.imageUrl)
            else -> null
        }
        loadedBitmap = bmp
        loadAttempted = true
    }

    val activeBitmap = loadedBitmap
    if (activeBitmap != null) {
        val aspect = remember(activeBitmap) {
            val h = activeBitmap.height.coerceAtLeast(1)
            (activeBitmap.width.toFloat() / h.toFloat()).coerceIn(0.35f, 2.5f)
        }
        ImageNode(
            bitmap = activeBitmap,
            size = Size(spec.worldHeightMeters * aspect, spec.worldHeightMeters),
        )
    } else if (loadAttempted || (spec.spriteUri.isNullOrBlank() && spec.imageUrl.isNullOrBlank())) {
        val asset = remember(spec.plant.id, spec.fallbackDrawableRes) {
            ArPlantCatalog.assetFor(spec.plant)
        }
        val modelInstance = if (!spec.isFromAiRender) {
            rememberModelInstance(modelLoader, asset.glbAssetPath)
        } else {
            null
        }
        if (modelInstance != null) {
            ModelNode(
                modelInstance = modelInstance,
                scaleToUnits = spec.worldHeightMeters,
                centerOrigin = Position(x = 0f, y = -1f, z = 0f),
            )
        } else {
            val quadSize = remember(spec.fallbackDrawableRes, spec.worldHeightMeters) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, spec.fallbackDrawableRes, bounds)
                val aspect = if (bounds.outHeight > 0) {
                    (bounds.outWidth.toFloat() / bounds.outHeight.toFloat()).coerceIn(0.35f, 2.5f)
                } else {
                    1f
                }
                Size(spec.worldHeightMeters * aspect, spec.worldHeightMeters)
            }
            ImageNode(
                imageResId = spec.fallbackDrawableRes,
                size = quadSize,
            )
        }
    }
}

/**
 * Decode PNG/JPEG sprite hasil crop AI (`file://`, `content://`, atau path lokal)
 * menjadi [Bitmap] ARGB_8888 berukuran aman (maks [maxDimensionPx] px) di Dispatchers.IO.
 */
internal suspend fun decodeArSpriteBitmap(
    context: Context,
    uriString: String,
    maxDimensionPx: Int = 512,
): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val parsed = Uri.parse(uriString)
        fun openInput(): InputStream? = when (parsed.scheme?.lowercase()) {
            null, "", "file" -> {
                val path = parsed.path ?: uriString
                val f = File(path)
                if (f.exists() && f.canRead()) FileInputStream(f) else null
            }
            else -> context.contentResolver.openInputStream(parsed)
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openInput()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sample = 1
        while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDimensionPx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openInput()?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide > maxDimensionPx && maxSide > 0) {
            val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
            val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
            if (scaled != decoded) decoded.recycle()
            scaled
        } else {
            decoded
        }
    }.getOrNull()
}

private suspend fun loadRemoteSpriteBitmap(
    context: Context,
    imageUrl: String,
    maxDimensionPx: Int = 512,
): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val req = ImageRequest.Builder(context)
            .data(imageUrl)
            .size(maxDimensionPx)
            .allowHardware(false)
            .build()
        val result = context.imageLoader.execute(req)
        (result.drawable as? BitmapDrawable)?.bitmap
    }.getOrNull()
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
                    Text(
                        "Kembali ke kanvas 2.5D foto",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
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
