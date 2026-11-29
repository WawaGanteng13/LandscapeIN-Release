package com.snsnursery.landscapein.ui.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * CameraX Screen for capturing client project site photos as the base
 * for 2.5D landscape design and perspective projection.
 */
@Composable
fun CameraCaptureScreen(
    onDismiss: () -> Unit,
    onPhotoCaptured: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var showPerspectiveGrid by remember { mutableStateOf(true) }
    var isCapturing by remember { mutableStateOf(false) }
    var capturedPhotoUri by remember { mutableStateOf<String?>(null) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("camera_capture_screen")
    ) {
        if (!hasCameraPermission) {
            // Permission Request State
            CameraPermissionPlaceholder(
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onDismiss = onDismiss
            )
        } else {
            // Camera Preview View
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }

                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        try {
                            val provider = cameraProviderFuture.get()
                            cameraProvider = provider

                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }

                            val cameraSelector = CameraSelector.Builder()
                                .requireLensFacing(lensFacing)
                                .build()

                            provider.unbindAll()
                            activeCamera = provider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageCapture
                            )
                        } catch (exc: Exception) {
                            Log.e("CameraCaptureScreen", "Use case binding failed", exc)
                            captureError = "Gagal menginisialisasi kamera: ${exc.localizedMessage}"
                        }
                    }, ContextCompat.getMainExecutor(ctx))

                    previewView
                },
                update = { previewView ->
                    // Handle lensFacing switch
                    cameraProvider?.let { provider ->
                        try {
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val cameraSelector = CameraSelector.Builder()
                                .requireLensFacing(lensFacing)
                                .build()

                            provider.unbindAll()
                            activeCamera = provider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageCapture
                            )
                            if (activeCamera?.cameraInfo?.hasFlashUnit() == true) {
                                activeCamera?.cameraControl?.enableTorch(isTorchEnabled)
                            }
                        } catch (e: Exception) {
                            Log.e("CameraCaptureScreen", "Error updating camera", e)
                        }
                    }
                }
            )

            // Perspective & Ground Plane Horizon Overlay (2.5D Guide)
            if (showPerspectiveGrid && capturedPhotoUri == null) {
                LandscapePerspectiveGuideOverlay(
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top Camera Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Exit Button
                FilledIconButton(
                    onClick = onDismiss,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.5f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup Kamera")
                }

                // Guide Info Badge
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = "Foto Lahan Klien (2.5D Base)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Grid Guide Toggle
                FilledIconButton(
                    onClick = { showPerspectiveGrid = !showPerspectiveGrid },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (showPerspectiveGrid) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.5f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(Icons.Default.GridOn, contentDescription = "Toggle Grid Panduan")
                }
            }

            // Bottom Shutter & Controls Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Ground Plane Helper Hint
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Text(
                        text = "Arahkan kamera ke area tanah/lahan dengan sudut ~45°",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Flash / Torch Toggle
                    FilledIconButton(
                        onClick = {
                            isTorchEnabled = !isTorchEnabled
                            if (activeCamera?.cameraInfo?.hasFlashUnit() == true) {
                                activeCamera?.cameraControl?.enableTorch(isTorchEnabled)
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isTorchEnabled) Color(0xFFFFD54F) else Color.Black.copy(alpha = 0.5f),
                            contentColor = if (isTorchEnabled) Color.Black else Color.White
                        ),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isTorchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flashlight"
                        )
                    }

                    // Main Shutter Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.testTag("camera_shutter_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(4.dp, Color.White),
                            modifier = Modifier.size(76.dp)
                        ) {}

                        FilledIconButton(
                            onClick = {
                                if (!isCapturing) {
                                    isCapturing = true
                                    captureError = null
                                    takePhoto(
                                        context = context,
                                        imageCapture = imageCapture,
                                        onSuccess = { uri ->
                                            isCapturing = false
                                            capturedPhotoUri = uri.toString()
                                        },
                                        onError = { exc ->
                                            isCapturing = false
                                            captureError = "Gagal mengambil foto: ${exc.localizedMessage}"
                                        }
                                    )
                                }
                            },
                            enabled = !isCapturing,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color.White,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.size(62.dp)
                        ) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Icon(
                                    Icons.Default.PhotoCamera,
                                    contentDescription = "Ambil Foto Lahan",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }

                    // Switch Front/Back Lens
                    FilledIconButton(
                        onClick = {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.5f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.FlipCameraAndroid,
                            contentDescription = "Ganti Kamera Depan/Belakang"
                        )
                    }
                }
            }

            // Review / Confirmation Modal when photo is captured
            if (capturedPhotoUri != null) {
                PhotoReviewOverlay(
                    photoUri = capturedPhotoUri!!,
                    onRetake = {
                        capturedPhotoUri = null
                    },
                    onConfirm = {
                        val uri = capturedPhotoUri!!
                        capturedPhotoUri = null
                        onPhotoCaptured(uri)
                        onDismiss()
                    }
                )
            }
        }
    }
}

/**
 * Captures image via CameraX ImageCapture use case and saves to app cache.
 */
private fun takePhoto(
    context: Context,
    imageCapture: ImageCapture,
    onSuccess: (Uri) -> Unit,
    onError: (ImageCaptureException) -> Unit
) {
    val photoDir = File(context.cacheDir, "sns_site_captures").apply { mkdirs() }
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val photoFile = File(photoDir, "SITE_${timeStamp}.jpg")

    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                val savedUri = Uri.fromFile(photoFile)
                Log.d("CameraCaptureScreen", "Photo capture succeeded: $savedUri")
                onSuccess(savedUri)
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e("CameraCaptureScreen", "Photo capture failed: ${exception.message}", exception)
                onError(exception)
            }
        }
    )
}

/**
 * Visual 2.5D perspective grid and ground horizon guide to assist users in framing yard angle.
 */
@Composable
private fun LandscapePerspectiveGuideOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val horizonY = height * 0.42f
        val groundStart = height * 0.55f

        val guideColor = Color(0xFF66BB6A).copy(alpha = 0.65f)
        val horizonColor = Color(0xFFFFCA28).copy(alpha = 0.75f)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)

        // Horizon guideline
        drawLine(
            color = horizonColor,
            start = Offset(0f, horizonY),
            end = Offset(width, horizonY),
            strokeWidth = 2.5f,
            pathEffect = dashEffect
        )

        // Center reticle
        val centerX = width / 2f
        val centerY = (horizonY + groundStart) / 2f
        drawLine(
            color = guideColor,
            start = Offset(centerX - 24f, centerY),
            end = Offset(centerX + 24f, centerY),
            strokeWidth = 2f
        )
        drawLine(
            color = guideColor,
            start = Offset(centerX, centerY - 24f),
            end = Offset(centerX, centerY + 24f),
            strokeWidth = 2f
        )

        // Perspective fan lines projecting toward the ground plane
        val vanishingPoint = Offset(width * 0.5f, horizonY)
        val groundPoints = listOf(
            Offset(0f, height * 0.95f),
            Offset(width * 0.25f, height * 0.95f),
            Offset(width * 0.5f, height * 0.95f),
            Offset(width * 0.75f, height * 0.95f),
            Offset(width, height * 0.95f)
        )

        for (pt in groundPoints) {
            drawLine(
                color = guideColor.copy(alpha = 0.35f),
                start = vanishingPoint,
                end = pt,
                strokeWidth = 1.5f,
                pathEffect = dashEffect
            )
        }

        // Horizontal ground depth rings
        drawLine(
            color = guideColor.copy(alpha = 0.4f),
            start = Offset(width * 0.15f, height * 0.65f),
            end = Offset(width * 0.85f, height * 0.65f),
            strokeWidth = 1.5f
        )
        drawLine(
            color = guideColor.copy(alpha = 0.5f),
            start = Offset(width * 0.05f, height * 0.82f),
            end = Offset(width * 0.95f, height * 0.82f),
            strokeWidth = 1.5f
        )
    }
}

/**
 * Preview screen shown immediately after snapping a photo, allowing the user to inspect or retake.
 */
@Composable
private fun PhotoReviewOverlay(
    photoUri: String,
    onRetake: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
            .testTag("photo_review_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Foto Lahan Berhasil Ditangkap",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Gunakan foto ini sebagai bidang dasar desain taman 2.5D?",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            // Image Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                color = Color.DarkGray,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Foto Lahan Tertangkap",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onRetake,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ulangi Foto", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gunakan Lahan", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Clean permission request screen when camera permission has not yet been granted.
 */
@Composable
private fun CameraPermissionPlaceholder(
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1E231F))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Kamera Lahan",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Izin Akses Kamera Diperlukan",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "LandscapeIN menggunakan kamera untuk memfoto lahan nyata klien secara langsung, sehingga simulasi 2.5D dan penempatan tanaman sesuai dengan kondisi lapangan.",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Izinkan Akses Kamera", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onDismiss,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Batal / Kembali ke Kanvas")
            }
        }
    }
}
