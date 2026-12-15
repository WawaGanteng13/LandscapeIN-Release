package com.snsnursery.landscapein

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.snsnursery.landscapein.ai.GeminiLandscapeAssistant
import com.snsnursery.landscapein.ai.render.GantiRequest
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.KompositRevisi
import com.snsnursery.landscapein.ai.render.MaskGanti
import com.snsnursery.landscapein.ai.render.RenderBackendFactory
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ui.canvas.GantiAiDialog
import com.snsnursery.landscapein.data.local.LandscapeDatabase
import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import com.snsnursery.landscapein.data.repository.ProjectRepository
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.data.model.ExperienceMode
import com.snsnursery.landscapein.data.model.UserRole
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.KanvasHidup
import com.snsnursery.landscapein.ui.canvas.KanvasHidupSensor
import com.snsnursery.landscapein.ui.admin.AdminDashboardDialog
import com.snsnursery.landscapein.ui.ai.AiSiteAnalysisDialog
import com.snsnursery.landscapein.ui.ai.SetujuDuaDialog
import com.snsnursery.landscapein.ui.chat.ChatStudioScreen
import com.snsnursery.landscapein.ui.ar.ArAvailabilityMapper
import com.snsnursery.landscapein.ui.ar.ArCorePreflight
import com.snsnursery.landscapein.ui.ar.ArPlacementScreen
import com.snsnursery.landscapein.ui.ar.ArSupportStatus
import com.snsnursery.landscapein.ui.denah.DenahEditorView
import com.snsnursery.landscapein.ui.calculation.AreaCalculatorDialog
import com.snsnursery.landscapein.ui.camera.CameraPermissionWrapper
import com.snsnursery.landscapein.ui.camera.LapisanKamera
import com.snsnursery.landscapein.ui.canvas.CanvasControlsBar
import com.snsnursery.landscapein.ui.canvas.LandscapeCanvasView
import com.snsnursery.landscapein.ui.catalog.DualModeCatalogSheet
import com.snsnursery.landscapein.ui.catalog.PlantCatalogRow
import com.snsnursery.landscapein.ui.community.CommunityGalleryView
import com.snsnursery.landscapein.ui.components.AlurTerpanduHelper
import com.snsnursery.landscapein.ui.components.WorkflowStepperBar
import com.snsnursery.landscapein.ui.consult.ConsultNowDialog
import com.snsnursery.landscapein.ui.inspiration.FileInspirationStore
import com.snsnursery.landscapein.ui.inspiration.InspirationUrlParser
import com.snsnursery.landscapein.ui.inspiration.TambahInspirasiSheet
import com.snsnursery.landscapein.ui.quotation.ProposalExportDialog
import com.snsnursery.landscapein.ui.quotation.QuotationSheetView
import com.snsnursery.landscapein.ui.quotation.kirimProposalPdfKeWhatsapp
import com.snsnursery.landscapein.ui.styles.StyleMatchingDialog
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AsetUi
import com.snsnursery.landscapein.ui.theme.EmptyState
import com.snsnursery.landscapein.ui.theme.ErrorState
import com.snsnursery.landscapein.ui.theme.InfoBanner
import com.snsnursery.landscapein.ui.theme.LoadingState
import com.snsnursery.landscapein.ui.theme.MyApplicationTheme
import com.snsnursery.landscapein.ui.theme.SectionHeader
import com.snsnursery.landscapein.ui.theme.StudioGelapTheme

class MainActivity : ComponentActivity() {

    // G2: ViewModel dihubungkan ke Room + DataStore via factory (UX tidak berubah;
    // tanpa factory, konstruktor berparameter tidak bisa dibuat oleh factory bawaan).
    private val viewModel: LandscapeViewModel by viewModels { LandscapeViewModelFactory(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleShareIntent(intent)
        }

        setContent {
            MyApplicationTheme {
                val uiState by viewModel.uiState.collectAsState()

                MainLandscapeApp(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(incoming: Intent?) {
        InspirationUrlParser.parseShareIntent(incoming)?.let { payload ->
            viewModel.terimaShareEksternal(payload)
        }
    }
}

@Composable
fun MainLandscapeApp(
    uiState: LandscapeUiState,
    viewModel: LandscapeViewModel
) {
    var showRoleDropdown by remember { mutableStateOf(false) }
    var chatPromptInput by remember { mutableStateOf("") }
    // 0.5a lanjutan: keinginan + template tinggal di UiState (tahan restart).
    // U3: foto referensi opsional layar Render; tanpa pilihan awal (null).
    // 0.5a lanjutan: keinginan + template pindah ke UiState (tahan restart);
    // referensi foto tetap Uri lokal + cermin string ke UiState.
    var referensiUri by remember { mutableStateOf<android.net.Uri?>(null) }
    // Sinkronkan pilihan foto referensi dari UiState (termasuk dari Papan Inspirasi).
    androidx.compose.runtime.LaunchedEffect(uiState.referensiUri) {
        val tersimpan = uiState.referensiUri
        referensiUri = tersimpan?.let { runCatching { android.net.Uri.parse(it) }.getOrNull() }
    }
    var pendingReplaceElementId by remember { mutableStateOf<String?>(null) }
    // T2 fix: flag kamera tunggal di UiState (kameraAktif); remember lokal dihapus.
    var fotoBuruk by remember {
        mutableStateOf<Pair<String, com.snsnursery.landscapein.ui.ai.FotoCheck.Hasil>?>(null)
    }
    // Lane 3: referensi yang ditolak gerbang foto (orang/gagal-deteksi tak
    // bisa dioverride; cacat kualitas bisa). Dialog di bawah memakai
    // referensiPickerLauncher yang sama untuk ambil ulang.
    var referensiBuruk by remember {
        mutableStateOf<Pair<String, com.snsnursery.landscapein.ui.ai.FotoCheck.Hasil>?>(null)
    }
    val uiScope = androidx.compose.runtime.rememberCoroutineScope()
    // R6: ketersediaan AR untuk label mode denah (pemeriksaan ulang terjadi
    // di ArPlacementScreen; denah manual tetap penuh bila tak tersedia).
    val appContext = androidx.compose.ui.platform.LocalContext.current
    // Ganti-AI: backend inpainting tab kanvas (mock bila tanpa kunci).
    val backendGanti = remember(appContext) { RenderBackendFactory.pilihBackend(appContext) }
    // Asesmen-3: health-check model sekali per sesi (gratis, tanpa kuota).
    LaunchedEffect(backendGanti) {
        val gemini = backendGanti as? GeminiImageBackend ?: return@LaunchedEffect
        viewModel.laporkanModelMati(gemini.cekKesehatan())
    }
    // Fase A: parallax kanvas hidup dari rotation-vector (throttle ~30Hz di
    // KanvasHidupSensor; berhenti saat diam). Offset dasar faktor 1, tiap
    // lapisan dikali faktor kedalaman di LandscapeCanvasView.
    var parallaxHidup by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val sensorHidup = remember(appContext) {
        KanvasHidupSensor(appContext) { pitch, roll ->
            val (x, y) = KanvasHidup.offsetParallax(pitch, roll, 1f)
            parallaxHidup = androidx.compose.ui.geometry.Offset(x, y)
        }
    }
    androidx.compose.runtime.DisposableEffect(uiState.kanvasHidupAktif, uiState.renderDisetujui) {
        if (uiState.kanvasHidupAktif && uiState.renderDisetujui) {
            sensorHidup.start()
        } else {
            sensorHidup.stop()
            parallaxHidup = androidx.compose.ui.geometry.Offset.Zero
        }
        onDispose { sensorHidup.stop() }
    }
    var arSiap by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        arSiap = if (!ArCorePreflight.canQueryArCore(appContext)) {
            false
        } else {
            runCatching {
                val ketersediaan = com.google.ar.core.ArCoreApk.getInstance().checkAvailability(appContext)
                ArAvailabilityMapper.fromArCoreFlags(
                    isSupported = ketersediaan.isSupported,
                    isTransient = ketersediaan.isTransient,
                ) != ArSupportStatus.UNSUPPORTED
            }.getOrDefault(false)
        }
    }

    val yardPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            // Gerbang foto berlaku untuk galeri juga: decode bounded,
            // ukur kualitas + deteksi orang, tolak via DialogFotoBuruk.
            val bitmapGaleri = runCatching {
                com.snsnursery.landscapein.ui.ai.RenderExportHelper.muatBitmapLahan(
                    appContext, uri
                )
            }.getOrNull()
            val hasilGaleri = bitmapGaleri?.let {
                com.snsnursery.landscapein.ui.ai.FotoCheck.ukurDariBitmap(it)
            } ?: com.snsnursery.landscapein.ui.ai.FotoCheck.Hasil(
                false,
                com.snsnursery.landscapein.ui.ai.FotoCheck.Alasan.DATA_TIDAK_VALID
            )
            if (hasilGaleri.layak) {
                viewModel.selectBackground("custom", uri.toString())
            } else {
                fotoBuruk = uri.toString() to hasilGaleri
            }
        }
    }

    // U3: pemilih foto referensi opsional (diteruskan ke dialog pra-render).
    // Lane 3: referensi difilter gerbang foto yang SAMA dengan lahan
    // (ukur + deteksi orang fail-closed); yang ditolak masuk referensiBuruk
    // tanpa jalur override untuk orang/gagal-deteksi.
    val referensiPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bitmapReferensi = runCatching {
                com.snsnursery.landscapein.ui.ai.RenderExportHelper.muatBitmapLahan(
                    appContext, uri
                )
            }.getOrNull()
            val hasilReferensi = bitmapReferensi?.let {
                com.snsnursery.landscapein.ui.ai.FotoCheck.ukurDariBitmap(it)
            } ?: com.snsnursery.landscapein.ui.ai.FotoCheck.Hasil(
                false,
                com.snsnursery.landscapein.ui.ai.FotoCheck.Alasan.DATA_TIDAK_VALID
            )
            if (hasilReferensi.layak) {
                referensiUri = uri
                viewModel.setReferensiUri(uri.toString())
            } else {
                referensiBuruk = uri.toString() to hasilReferensi
            }
        }
    }

    // Fase 1: tab permanen. Back dari AR keluar mode AR; Back dari kanvas
    // pindah ke tab Chat (persetujuan dan desain utuh), bukan keluar aplikasi.
    androidx.activity.compose.BackHandler(enabled = uiState.isArCameraMode) {
        viewModel.toggleArCameraMode()
    }
    // T2 fix: BackHandler kamera pindah ke LapisanKamera (sumber-tunggal).
    androidx.activity.compose.BackHandler(
        enabled = uiState.tabAktif == 1 && !uiState.isArCameraMode
    ) {
        viewModel.kembaliDariKanvas()
    }
    androidx.activity.compose.BackHandler(
        enabled = uiState.tabAktif in 2..4 && !uiState.showDenahEditor
    ) {
        viewModel.pilihTab(0)
    }

    // Menu samping studio terpadu (geser tutup) menggantikan bar navigasi bawah.
    val drawerProyekState = androidx.compose.material3.rememberDrawerState(
        initialValue = androidx.compose.material3.DrawerValue.Closed
    )
    androidx.activity.compose.BackHandler(enabled = drawerProyekState.isOpen) {
        viewModel.setTampilkanDrawerProyek(false)
    }
    androidx.compose.runtime.LaunchedEffect(uiState.tampilkanDrawerProyek) {
        if (uiState.tampilkanDrawerProyek) drawerProyekState.open()
        else drawerProyekState.close()
    }
    androidx.compose.runtime.LaunchedEffect(drawerProyekState.currentValue) {
        if (!drawerProyekState.isOpen && uiState.tampilkanDrawerProyek) {
            viewModel.setTampilkanDrawerProyek(false)
        }
    }
    com.snsnursery.landscapein.ui.project.DrawerProyek(
        drawerState = drawerProyekState,
        daftar = uiState.daftarProyek,
        proyekAktifId = uiState.proyekAktifId,
        onPilih = { viewModel.pilihProyekAktif(it) },
        onBaru = { viewModel.buatProyekBaru(it) },
        onHapus = { viewModel.hapusProyek(it) },
        onTutup = { viewModel.setTampilkanDrawerProyek(false) },
        tabAktif = uiState.tabAktif,
        renderDisetujui = uiState.renderDisetujui,
        tampilkanAdmin = uiState.experienceMode == ExperienceMode.MITRA || uiState.currentUserRole != UserRole.CLIENT,
        onPilihTab = { tab ->
            viewModel.pilihTab(tab)
            viewModel.setTampilkanDrawerProyek(false)
        },
        onBukaAdmin = {
            viewModel.setTampilkanDrawerProyek(false)
            viewModel.setShowAdminDashboard(true)
        },
        konten = {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_landscape_scaffold"),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                val judulRuangAktif = when (uiState.tabAktif) {
                    1 -> if (uiState.isArCameraMode) "Pratinjau AR" else "Kanvas 2.5D"
                    2 -> "Katalog Spesies"
                    3 -> "Papan Inspirasi"
                    4 -> "Ringkasan Biaya RAB"
                    else -> uiState.tenantCompanyName
                }
                // Kepala arsitektural minimalis satu baris dengan hairline divider.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tombol Menu Samping + Identitas Studio
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = { viewModel.setTampilkanDrawerProyek(true) },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("buka_drawer_proyek")
                        ) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Menu studio dan proyek"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_logo_landscapein),
                                contentDescription = "Logo LandscapeIN",
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = "LandscapeIN",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = judulRuangAktif,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Mode Pengguna (Pemula / Mitra), Role Switcher Chip & Admin Shortcut
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val nextMode = if (uiState.experienceMode == ExperienceMode.PEMULA) {
                            ExperienceMode.MITRA
                        } else {
                            ExperienceMode.PEMULA
                        }
                        Surface(
                            shape = RoundedCornerShape(AppCornerRadius),
                            color = if (uiState.experienceMode == ExperienceMode.MITRA) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .clickable { viewModel.setExperienceMode(nextMode) }
                                .testTag("mode_pengguna_pill")
                        ) {
                            Text(
                                text = if (uiState.experienceMode == ExperienceMode.MITRA) "Mitra" else "Pemula",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.experienceMode == ExperienceMode.MITRA) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(AppCornerRadius),
                                color = Color(uiState.currentUserRole.badgeColor).copy(alpha = 0.15f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(uiState.currentUserRole.badgeColor)),
                                modifier = Modifier
                                    .clickable { showRoleDropdown = true }
                                    .testTag("role_switcher_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = uiState.currentUserRole.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(uiState.currentUserRole.badgeColor)
                                    )
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = "Pilih Peran",
                                        tint = Color(uiState.currentUserRole.badgeColor),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showRoleDropdown,
                                onDismissRequest = { showRoleDropdown = false }
                            ) {
                                UserRole.values().forEach { role ->
                                    DropdownMenuItem(
                                        text = { Text(role.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                        onClick = {
                                            viewModel.setUserRole(role)
                                            showRoleDropdown = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Panel Admin dan Sourcing", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    onClick = {
                                        showRoleDropdown = false
                                        viewModel.setShowAdminDashboard(true)
                                    }
                                )
                            }
                        }

                        if (uiState.experienceMode == ExperienceMode.MITRA || uiState.currentUserRole != UserRole.CLIENT) {
                            IconButton(
                                onClick = { viewModel.setShowAdminDashboard(true) },
                                modifier = Modifier.size(34.dp).testTag("open_admin_btn")
                            ) {
                                Icon(
                                    Icons.Default.AdminPanelSettings,
                                    contentDescription = "Panel Admin",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Bilah alur tiga tahap + strip alur terpandu 5 langkah di bawahnya.
                if (viewModel.stepperTerlihatUntukTab(uiState.tabAktif)) {
                val langkahAktif = remember(uiState) { AlurTerpanduHelper.tentukanLangkahAktif(uiState) }
                WorkflowStepperBar(
                    currentStep = uiState.currentWorkflowStep,
                    tahapSelesai = { viewModel.tahapSelesai(it) },
                    onTahapSelected = { tahap ->
                        viewModel.setTahapStudio(tahap)
                        when (tahap) {
                            1 -> {
                                viewModel.pilihTab(0)
                                viewModel.setKameraAktif(true)
                            }
                            2 -> viewModel.pilihTab(1)
                            else -> viewModel.setShowQuotationSheet(true)
                        }
                    },
                    onStepSelected = { step ->
                        viewModel.setWorkflowStep(step)
                        when (step) {
                            1 -> viewModel.pilihTab(0)
                            2 -> {
                                viewModel.pilihTab(0)
                                viewModel.setKameraAktif(true)
                            }
                            3 -> viewModel.runGeminiSiteAnalysis()
                            4 -> viewModel.setShowStyleDialog(true)
                            5 -> {
                                viewModel.pilihTab(2)
                                viewModel.setShowPlantCatalogSheet(true)
                            }
                            6 -> viewModel.pilihTab(1)
                            7 -> {
                                if (uiState.renderDisetujui) {
                                    viewModel.pilihTab(1)
                                    viewModel.toggleArCameraMode()
                                } else {
                                    viewModel.tolakArBitJujur()
                                }
                            }
                            8 -> viewModel.setShowQuotationSheet(true)
                            9 -> viewModel.setShowAdminDashboard(true)
                            10 -> viewModel.setShowConsultNowDialog(true)
                        }
                    },
                    langkahAktif = langkahAktif
                )
                } // U4: akhir stepper khusus tab goal path.

                // Bilah perintah kanvas: hanya saat kanvas 2.5D aktif agar
                // tidak dobel dengan komposer chat Tab 0.
                if (uiState.tabAktif == 1 && uiState.renderDisetujui) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chatPromptInput,
                        onValueChange = { chatPromptInput = it },
                        placeholder = {
                            Text(
                                "Contoh: ganti rumput dengan Arachis pintoi, tambah Rumput Kucai...",
                                fontSize = 11.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = "Perintah cepat",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = {
                            if (chatPromptInput.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        // Bilah cepat: terapkan perintah kata kunci lalu
                                        // teruskan teks ke komposer chat.
                                        val teks = chatPromptInput
                                        viewModel.submitNaturalLanguagePrompt(teks)
                                        viewModel.setKeinginanChat(teks)
                                        viewModel.setWorkflowStep(6)
                                        chatPromptInput = ""
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Send,
                                        contentDescription = "Kirim",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(AppCornerRadius),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("ai_natural_prompt_input")
                    )
                }
                }

                // AI Feedback / Alert Banner
                AnimatedVisibility(
                    visible = uiState.lastFeedbackMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    if (uiState.lastFeedbackMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(AppCornerRadius),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = uiState.lastFeedbackMessage ?: "",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.dismissFeedback() },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Tutup",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // Mode Studio Gelap untuk bilah kontrol Kanvas 2.5D saat aktif.
                if (uiState.tabAktif == 1 && uiState.renderDisetujui && !uiState.isArCameraMode) {
                    StudioGelapTheme {
                        CanvasControlsBar(
                            uiState = uiState,
                            onOpenCatalog = { viewModel.setShowPlantCatalogSheet(true) },
                            onOpenStyles = { viewModel.setShowStyleDialog(true) },
                            onOpenCalculator = { viewModel.setShowAreaCalculatorDialog(true) },
                            onOpenDenah = { viewModel.setShowDenahEditor(true) },
                            onOpenQuotation = { viewModel.setShowQuotationSheet(true) },
                            onRunAiAnalysis = { viewModel.runGeminiSiteAnalysis() },
                            onToggleAr = { viewModel.toggleArCameraMode() },
                            onToggleGrid = { viewModel.toggleGrid() },
                            onUploadYardPhoto = {
                                yardPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onOpenCamera = {
                                viewModel.setKameraAktif(true)
                            },
                            kanvasHidupAktif = uiState.kanvasHidupAktif,
                            onToggleKanvasHidup = { viewModel.toggleKanvasHidup() }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.tabAktif) {
                0 -> {
                    // TAB 0: selalu chat (pintu masuk + kembali via Back).
                    ChatStudioScreen(
                            uiState = uiState,
                            keinginan = uiState.keinginanChat,
                            onKeinginanChange = viewModel::setKeinginanChat,
                            templateTerpilihId = uiState.templateTerpilihId,
                            onPilihTemplate = viewModel::setTemplateTerpilihId,
                            referensiTerpasang = referensiUri != null,
                            referensiUri = referensiUri?.toString(),
                            onAmbilFoto = {
                                viewModel.setKameraAktif(true)
                            },
                            onUnggahFoto = {
                                yardPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onAmbilReferensi = {
                                referensiPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            polygonAreaTanam = uiState.polygonAreaTanam,
                            onPolygonChange = { viewModel.setPolygonAreaTanam(it) },
                            onResetPolygon = { viewModel.resetPolygonAreaTanam() },
                            repository = viewModel.repository,
                            onBukaKanvas = { templateId, jumlah ->
                                uiScope.launch {
                                    viewModel.bukaKanvasDariChat(templateId, jumlah)
                                }
                            },
                            prefsKuota = viewModel.userPrefs,
                            onCatatRender = { foto, templateId, bitmap ->
                                viewModel.catatHasilRender(foto, templateId, bitmap)
                            },
                            onMulaiTahapZona = { viewModel.mulaiTahapZona() },
                            onProgresTahapZona = { s, t -> viewModel.progresTahapZona(s, t) },
                            onBatalTahapZona = { viewModel.batalTahapZona() },
                            onTerapkanHasilTahapZona = { viewModel.terapkanHasilTahapZona(it) },
                            onMintaIdentifikasi = {
                                uiScope.launch {
                                    viewModel.identifikasiPascaSetuju()
                                }
                            },
                            estimasiIdentifikasi = viewModel.estimasiIdentifikasi(),
                            hargaPendingIdentifikasi = viewModel.adaHargaPending(),
                            onAlihkanSertakan = { viewModel.alihkanSertakan(it) },
                            onKonfirmasiIdentifikasi = { viewModel.konfirmasiIdentifikasi() },
                            // U5: jumlah + ganti spesies dari UiState/katalog.
                            jumlahIdentifikasi = { viewModel.jumlahIdentifikasi(it) },
                            onUbahJumlahIdentifikasi = { i, j -> viewModel.setJumlahIdentifikasi(i, j) },
                            kandidatGantiIdentifikasi = viewModel.repository.getAllInternalPlants(),
                            onGantiSpesiesIdentifikasi = { i, p -> viewModel.gantiSpesiesIdentifikasi(i, p) },
                            disetujuiInline = uiState.renderInlineDisetujui,
                            nomorDesainInline = uiState.nomorDesainInline,
                            onSetujuiInline = { viewModel.setujuiRenderInline() },
                            onBatalInline = { viewModel.batalkanRenderInline() },
                            onSuksesInline = { viewModel.tandaiRenderInlineSukses(it) },
                            onGagalInline = { viewModel.tandaiRenderInlineGagal(it) },
                            onKuotaInline = { viewModel.tandaiRenderInlineKuota(it) },
                            onSyncTapEditGantiSpesies = { h, plant -> viewModel.syncTapEditGantiSpesies(h, plant) },
                            onRefreshSpriteTapEdit = { h, plant, bmp -> viewModel.perbaruiSpriteDariTapEdit(h, plant, bmp) },
                            onSyncTapEditHapus = { h -> viewModel.syncTapEditHapus(h) },
                            onBukaKanvasUntukHotspot = { h -> viewModel.bukaKanvasUntukHotspot(h) },
                            onBukaPapanInspirasi = { viewModel.pilihTab(LandscapeViewModel.TAB_INSPIRASI) },
                            onProposalSent = { viewModel.tandaiPenawaranTerkirim() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                1 -> {
                    // TAB 1: Mode Studio Gelap untuk Kanvas 2.5D dan AR.
                    StudioGelapTheme {
                    if (uiState.isArCameraMode) {
                        ArPlacementScreen(
                            availablePlants = uiState.availablePlants,
                            placedElements = uiState.placedElements,
                            luasLahanSqm = uiState.luasKalkulasiSqm,
                            kanvasHidupAktif = uiState.kanvasHidupAktif,
                            onClose = { viewModel.toggleArCameraMode() },
                            onApplyToCanvas = { plants ->
                                plants.forEach { plant ->
                                    val spriteUri = com.snsnursery.landscapein.ui.ar.ArKanvas25dHelper
                                        .resolvePreferredSpriteUri(plant.id, uiState.placedElements)
                                    viewModel.addPlantToCanvas(plant, customPhotoUri = spriteUri)
                                }
                                viewModel.toggleArCameraMode()
                            },
                            // R6: dua arah denah dan AR + ukur ke kalkulasi R1.
                            reticleDariDenah = uiState.titikReticleDenah,
                            siteDenah = uiState.denahSite,
                            onPlaceKeDenah = { viewModel.tambahTitikDenahDariAr(it) },
                            titikUkurAr = uiState.titikUkurAr,
                            onTambahTitikUkur = { viewModel.tambahTitikUkurAr(it) },
                            onHapusTitikUkur = { viewModel.hapusTitikUkurTerakhir() },
                            onSelesaikanUkur = { viewModel.terapkanHasilUkurAr() },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (uiState.renderDisetujui) {
                    // Kanvas 2.5D interaktif dan pratinjau kamera.
                    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        LandscapeCanvasView(
                            uiState = uiState,
                            onSelectElement = { viewModel.selectElement(it) },
                            onUpdatePosition = { id, x, y -> viewModel.updateElementPosition(id, x, y) },
                            onUpdateScale = { id, scale -> viewModel.updateElementScale(id, scale) },
                            onUpdateRotation = { id, rot -> viewModel.updateElementRotation(id, rot) },
                            onMoveLayer = { id, up -> viewModel.moveElementLayer(id, up) },
                            onRemoveElement = { viewModel.removeElement(it) },
                            onRequestReplaceElement = { id ->
                                pendingReplaceElementId = id
                                viewModel.setShowPlantCatalogSheet(true)
                            },
                            onToggleArMode = { viewModel.toggleArCameraMode() },
                            onToggleLock = { viewModel.toggleElementLock(it) },
                            onToggleTambahSeleksi = { viewModel.toggleTambahSeleksi(it) },
                            onSetModeGrup = { viewModel.setModeGrup(it) },
                            onPindahGrup = { dx, dy -> viewModel.pindahGrup(dx, dy) },
                            onHapusGrup = { viewModel.hapusGrup() },
                            onKunciGrup = { viewModel.kunciGrup() },
                            onBubarSeleksi = { viewModel.bubarSeleksi() },
                            parallaxAktif = uiState.kanvasHidupAktif,
                            parallaxXDp = parallaxHidup.x,
                            parallaxYDp = parallaxHidup.y,
                            onPilihSemua = { viewModel.pilihSemuaElemen() },
                            onUbahSkalaGrup = { viewModel.skalaGrup(it) },
                            onRequestReplaceByPrompt = { ids -> viewModel.bukaDialogGantiPrompt(ids) }
                        )

                        // Status kanvas: memuat saat saran disiapkan
                        if (uiState.isAiAnalyzing) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                            ) {
                                LoadingState(message = "Menyiapkan saran penataan...")
                            }
                        }

                        // Status kanvas: foto lahan tidak terbaca
                        if (uiState.backgroundType == "custom" && uiState.customImageUri == null && uiState.fotoLahanPath == null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                ErrorState(
                                    judul = "Foto tidak terbaca",
                                    message = "Foto lahan tidak terbaca. Pilih ulang foto dari galeri atau kamera.",
                                    onRetry = {
                                        yardPhotoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )
                            }
                        }

                        // Status kanvas: masih kosong
                        if (uiState.placedElements.isEmpty() && !(uiState.backgroundType == "custom" && uiState.customImageUri == null && uiState.fotoLahanPath == null)) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                EmptyState(
                                    title = "Kanvas masih kosong",
                                    ilustrasi = AsetUi.EMPTY_CANVAS,
                                    message = "Tambahkan tanaman dari katalog untuk mulai menata lahan.",
                                    actionLabel = "Buka katalog",
                                    onAction = { viewModel.setShowPlantCatalogSheet(true) }
                                )
                            }
                        }
                    }
                    } // G4: akhir cabang AR vs kanvas
                    else {
                        // Kanvas terkunci: belum ada render yang disetujui.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyState(
                                title = "Kanvas terkunci",
                                ilustrasi = AsetUi.EMPTY_CANVAS,
                                message = "Setujui hasil render di tab Chat untuk membuka kanvas 2.5D.",
                                actionLabel = "Ke tab Chat",
                                onAction = { viewModel.pilihTab(0) }
                            )
                        }
                    }
                    } // akhir StudioGelapTheme
                    } // akhir cabang AR vs kanvas vs terkunci
                2 -> {
                    // TAB 2: Katalog dan pencarian spesies
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        SectionHeader(
                            title = "Katalog dan Pencarian Spesies",
                            subtitle = "Pilih tanaman untuk disimulasikan pada foto lahan"
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (!uiState.renderDisetujui) {
                            InfoBanner(
                                message = "Selesaikan dan setujui render di Tab Chat agar tanaman dapat ditambahkan ke Kanvas 2.5D.",
                                actionLabel = "Ke Chat",
                                onAction = { viewModel.pilihTab(0) }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        when {
                            uiState.isCatalogLoading -> {
                                LoadingState(message = "Memuat katalog tanaman...")
                            }
                            uiState.catalogError != null -> {
                                ErrorState(
                                    judul = "Katalog gagal dimuat",
                                    message = uiState.catalogError,
                                    onRetry = { viewModel.retryCatalog() }
                                )
                            }
                            uiState.availablePlants.isEmpty() -> {
                                EmptyState(
                                    title = "Tidak ada tanaman yang cocok",
                                    message = "Coba kata kunci lain atau atur ulang filter di lembar katalog.",
                                    actionLabel = "Buka filter katalog",
                                    onAction = { viewModel.setShowPlantCatalogSheet(true) }
                                )
                            }
                            else -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(0.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(uiState.availablePlants) { plant ->
                                        PlantCatalogRow(
                                            plant = plant,
                                            isInternal = uiState.isInternalCatalogMode,
                                            onAdd = {
                                                viewModel.addPlantToCanvas(plant)
                                                if (uiState.renderDisetujui) {
                                                    viewModel.pilihTab(1)
                                                }
                                            }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // TAB 3: Galeri komunitas terkurasi + Pustaka Inspirasi multi-sumber
                    CommunityGalleryView(
                        uiState = uiState,
                        onReact = { postId, reaction -> viewModel.reactToPost(postId, reaction) },
                        onAddCannedComment = { postId, comment -> viewModel.addCannedCommentToPost(postId, comment) },
                        onRetry = { viewModel.retryCommunity() },
                        onOpenAddInspiration = { viewModel.setShowAddInspirationSheet(true) },
                        onApplyUserInspiration = { viewModel.terapkanInspirasiKeChat(it) },
                        onDeleteUserInspiration = { viewModel.hapusInspirasiPengguna(it) }
                    )
                }
                4 -> {
                    // TAB 4: Hitungan biaya dan ringkasan penawaran
                    QuotationSummaryViewEmbedded(
                        uiState = uiState,
                        onOpenProposal = { viewModel.setShowProposalDialog(true) },
                        onConsultNow = { viewModel.setShowConsultNowDialog(true) },
                        onToggleLabor = { viewModel.toggleInstallationLabor(it) },
                        onToggleSoil = { viewModel.toggleSoilCompost(it) },
                        onToggleDrainage = { viewModel.toggleDrainageLayer(it) },
                        onBrowseCatalog = {
                            viewModel.pilihTab(2)
                            viewModel.setShowPlantCatalogSheet(true)
                        },
                        onRetryQuotation = { viewModel.refreshQuotation() },
                        rabZonaTeks = viewModel.rabZonaTeksUntukProposal(),
                        onProposalSent = { viewModel.tandaiPenawaranTerkirim() }
                    )
                }
            }

            // R6: overlay editor denah 2D dua arah (di atas tab aktif).
            if (uiState.showDenahEditor) {
                DenahEditorView(
                    site = uiState.denahSite,
                    selectedBedId = uiState.bedTerpilihId,
                    arTersedia = arSiap,
                    targetReticle = uiState.titikReticleDenah,
                    onSelectBed = { viewModel.pilihBedDenah(it) },
                    onMoveBed = { id, dx, dy -> viewModel.pindahBedDenah(id, dx, dy) },
                    onMoveVertex = { id, index, titik -> viewModel.pindahSudutBedDenah(id, index, titik) },
                    onTapSite = { viewModel.pilihReticleDenah(it) },
                    onAddBed = { viewModel.tambahBedDenah() },
                    onDeleteBed = { viewModel.hapusBedDenah(it) },
                    onApplyArea = { viewModel.terapkanLuasDenahKeKalkulasi(it) },
                    onClose = { viewModel.setShowDenahEditor(false) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    // Modal Sheets & Dialogs

    if (uiState.showPlantCatalogSheet) {
        DualModeCatalogSheet(
            uiState = uiState,
            onDismiss = {
                viewModel.setShowPlantCatalogSheet(false)
                pendingReplaceElementId = null
            },
            onSelectPlant = { plant ->
                val replaceId = pendingReplaceElementId
                if (replaceId != null) {
                    viewModel.mintaGantiAi(replaceId, plant)
                    pendingReplaceElementId = null
                } else {
                    viewModel.addPlantToCanvas(plant)
                }
            },
            onSetCatalogMode = { viewModel.setCatalogMode(it) },
            onFilterCategory = { viewModel.filterCatalog(category = it, clearCategory = it == null) },
            onFilterClimate = { viewModel.filterCatalog(climate = it) },
            onFilterEnvironment = { viewModel.filterCatalog(environment = it, clearEnvironment = it == null) },
            onSearchQueryChange = { viewModel.filterCatalog(query = it) },
            onRetryCatalog = { viewModel.retryCatalog() },
            onResetFilters = { viewModel.resetCatalogFilters() }
        )
    }

    // Ganti-AI (§3): dialog konfirmasi + eksekusi inpainting. Gagal di
    // titik mana pun = fallback sprite-swap agar alur tak buntu.
    val gantiAi = uiState.gantiAi
    if (gantiAi != null) {
        GantiAiDialog(
            namaA = gantiAi.namaA,
            namaB = gantiAi.baru.commonName,
            onKonfirmasi = {
                uiScope.launch {
                    val elemen = uiState.placedElements.find { it.id == gantiAi.elementId }
                    val dasar = viewModel.ambilRenderTerakhir()?.bitmap
                    val refId = gantiAi.baru.realPhotoResId ?: gantiAi.baru.drawableResId
                    val referensi = runCatching {
                        android.graphics.BitmapFactory.decodeResource(appContext.resources, refId)
                    }.getOrNull()
                    if (elemen == null || dasar == null || referensi == null) {
                        viewModel.batalGantiAi()
                        if (elemen != null) viewModel.replaceElement(elemen.id, gantiAi.baru)
                        return@launch
                    }
                    val kotak = MaskGanti.kotakDariElemen(
                        elemen.xRatio, elemen.yRatio, elemen.scale,
                        elemen.plant.category, dasar.width, dasar.height
                    )
                    val mask = withContext(kotlinx.coroutines.Dispatchers.Default) {
                        MaskGanti.rasterMask(
                            dasar.width, dasar.height, kotak,
                            MaskGanti.dilasiUntukLebar(kotak.kanan - kotak.kiri)
                        )
                    }
                    val tetangga = uiState.placedElements
                        .filter { it.id != elemen.id }
                        .take(3)
                        .map { it.plant.commonName }
                    when (val hasil = backendGanti.renderGanti(
                        GantiRequest(dasar, mask, referensi, gantiAi.namaA, gantiAi.baru.commonName, tetangga)
                    )) {
                        is RenderResult.Sukses -> {
                            val komposit = withContext(kotlinx.coroutines.Dispatchers.Default) {
                                KompositRevisi.gabung(dasar, hasil.bitmap, mask, featherPx = 8)
                            }
                            viewModel.terapkanHasilGantiAi(elemen.id, gantiAi.baru, komposit)
                        }
                        else -> {
                            viewModel.batalGantiAi()
                            viewModel.replaceElement(elemen.id, gantiAi.baru)
                        }
                    }
                }
            },
            onBatal = { viewModel.batalGantiAi() }
        )
    }

    // Ganti tanaman tunggal atau grup terpilih melalui chat prompt AI.
    if (uiState.gantiPromptTargetIds.isNotEmpty()) {
        val targetElemen = uiState.placedElements.filter {
            uiState.gantiPromptTargetIds.contains(it.id)
        }
        val katalogGabungan = (uiState.availablePlants + viewModel.repository.getAllInternalPlants())
            .distinctBy { it.id }
        val saranCepat = remember(katalogGabungan) {
            com.snsnursery.landscapein.ui.canvas.PromptGantiTanamanHelper.saranPromptCepat(katalogGabungan)
        }
        val tunggalId = if (targetElemen.size == 1) targetElemen.first().id else null

        com.snsnursery.landscapein.ui.canvas.GantiPromptDialog(
            namaTarget = targetElemen.map { it.plant.commonName },
            saranCepat = saranCepat,
            sedangMemproses = uiState.sedangGantiPrompt,
            onKirimPrompt = { promptTeks ->
                val targetIds = uiState.gantiPromptTargetIds
                uiScope.launch {
                    viewModel.setSedangGantiPrompt(true)
                    val terbuka = targetElemen.filterNot { it.isLocked }
                    val tanamanBaru = com.snsnursery.landscapein.ui.canvas.PromptGantiTanamanHelper
                        .uraiTanamanDariPrompt(promptTeks, katalogGabungan)
                    if (terbuka.isEmpty() || tanamanBaru == null) {
                        viewModel.terapkanGantiPrompt(targetIds, promptTeks, null, tanamanBaru)
                        return@launch
                    }
                    val dasar = viewModel.ambilRenderTerakhir()?.bitmap
                    val refId = tanamanBaru.realPhotoResId ?: tanamanBaru.drawableResId
                    val referensi = runCatching {
                        android.graphics.BitmapFactory.decodeResource(appContext.resources, refId)
                    }.getOrNull()

                    if (dasar == null || referensi == null) {
                        viewModel.terapkanGantiPrompt(targetIds, promptTeks, null, tanamanBaru)
                        return@launch
                    }

                    val mask = withContext(kotlinx.coroutines.Dispatchers.Default) {
                        val areaList = terbuka.map { el ->
                            val kotak = MaskGanti.kotakDariElemen(
                                el.xRatio, el.yRatio, el.scale,
                                el.plant.category, dasar.width, dasar.height
                            )
                            kotak to MaskGanti.dilasiUntukLebar(kotak.kanan - kotak.kiri)
                        }
                        if (areaList.size == 1) {
                            MaskGanti.rasterMask(
                                dasar.width, dasar.height,
                                areaList.first().first, areaList.first().second
                            )
                        } else {
                            MaskGanti.rasterMaskGabungan(dasar.width, dasar.height, areaList)
                        }
                    }
                    val namaA = terbuka.map { it.plant.commonName }.distinct().joinToString(", ")
                    val tetangga = uiState.placedElements
                        .filterNot { targetIds.contains(it.id) }
                        .take(3)
                        .map { it.plant.commonName }

                    when (val hasil = backendGanti.renderGanti(
                        GantiRequest(
                            gambarDasar = dasar,
                            mask = mask,
                            referensiB = referensi,
                            namaA = namaA,
                            namaB = tanamanBaru.commonName,
                            tetangga = tetangga,
                            catatanPrompt = promptTeks
                        )
                    )) {
                        is RenderResult.Sukses -> {
                            val komposit = withContext(kotlinx.coroutines.Dispatchers.Default) {
                                KompositRevisi.gabung(dasar, hasil.bitmap, mask, featherPx = 8)
                            }
                            viewModel.terapkanGantiPrompt(targetIds, promptTeks, komposit, tanamanBaru)
                        }
                        else -> {
                            viewModel.terapkanGantiPrompt(targetIds, promptTeks, null, tanamanBaru)
                        }
                    }
                }
            },
            onBatal = { viewModel.tutupDialogGantiPrompt() },
            onBukaKatalog = tunggalId?.let { id ->
                {
                    viewModel.tutupDialogGantiPrompt()
                    pendingReplaceElementId = id
                    viewModel.setShowPlantCatalogSheet(true)
                }
            }
        )
    }

    if (uiState.showStyleDialog) {
        StyleMatchingDialog(
            uiState = uiState,
            onDismiss = { viewModel.setShowStyleDialog(false) },
            onApplyStyle = { template -> viewModel.applyStyleTemplate(template) }
        )
    }

    if (uiState.showQuotationSheet) {
        QuotationSheetView(
            uiState = uiState,
            onDismiss = { viewModel.setShowQuotationSheet(false) },
            onToggleLabor = { viewModel.toggleInstallationLabor(it) },
            onToggleSoilCompost = { viewModel.toggleSoilCompost(it) },
            onToggleDrainage = { viewModel.toggleDrainageLayer(it) },
            onOpenProposalDialog = {
                viewModel.setShowQuotationSheet(false)
                viewModel.setShowProposalDialog(true)
            },
            onConsultNow = {
                viewModel.setShowQuotationSheet(false)
                viewModel.setShowConsultNowDialog(true)
            },
            onBrowseCatalog = { viewModel.setShowPlantCatalogSheet(true) },
            onRetryQuotation = { viewModel.refreshQuotation() },
            rabZonaTeks = viewModel.rabZonaTeksUntukProposal(),
            onProposalSent = { viewModel.tandaiPenawaranTerkirim() }
        )
    }

    if (uiState.showProposalDialog) {
        // G3: siapkan nomor runut sebelum dialog dirender (tetap tampil walau DataStore lambat).
        LaunchedEffect(Unit) { viewModel.ensureProposalNumber() }
        ProposalExportDialog(
            uiState = uiState,
            onDismiss = { viewModel.setShowProposalDialog(false) },
            rabZonaTeks = viewModel.rabZonaTeksUntukProposal(),
            onProposalSent = { viewModel.tandaiPenawaranTerkirim() }
        )
    }

    if (uiState.showAddInspirationSheet || uiState.pendingSharedPayload != null) {
        TambahInspirasiSheet(
            pendingShare = uiState.pendingSharedPayload,
            onDismiss = {
                viewModel.setShowAddInspirationSheet(false)
                viewModel.tutupShareEksternal()
            },
            onSimpan = { judul, sumber, sourceUrl, imageUri, catatan, langsungTerapkan ->
                viewModel.tambahInspirasiPengguna(
                    judul = judul,
                    sumber = sumber,
                    sourceUrl = sourceUrl,
                    imageUri = imageUri,
                    catatan = catatan,
                    langsungTerapkan = langsungTerapkan
                )
            }
        )
    }

    if (uiState.showAreaCalculatorDialog) {
        AreaCalculatorDialog(
            initialAreaSqm = uiState.yardAreaSqm,
            onDismiss = { viewModel.setShowAreaCalculatorDialog(false) },
            onApplyArea = { viewModel.setYardAreaSqm(it) }
        )
    }

    if (uiState.showAiDialog) {
        AiSiteAnalysisDialog(
            uiState = uiState,
            onDismiss = {
                viewModel.setShowAiDialog(false)
                viewModel.clearAnalysisError()
            },
            onApplyAiRecommendations = {
                val recommended = uiState.aiAnalysisResult?.recommendedPlants
                if (recommended != null) {
                    recommended.forEach { plant ->
                        viewModel.addPlantToCanvas(plant)
                    }
                }
            },
            onRetryAnalysis = { viewModel.runGeminiSiteAnalysis() },
            onCatatRender = { foto, templateId, bitmap ->
                viewModel.catatHasilRender(foto, templateId, bitmap)
            },
            onLampirkanRender = { uri ->
                viewModel.lampirkanRenderKeProposal(uri)
            },
            prefsKuota = viewModel.userPrefs
        )
    }

    if (uiState.tampilkanDialogSetuju2) {
        SetujuDuaDialog(
            identifikasi = uiState.identifikasi,
            dikecualikan = uiState.identifikasiDikecualikan,
            estimasi = viewModel.estimasiIdentifikasi(),
            // U3 revisi: harga cache bukan final, bertanda menunggu.
            hargaPending = viewModel.adaHargaPending(),
            onAlihkan = { viewModel.alihkanSertakan(it) },
            // Dialog hanya mengunci hasil AI; kanvas dibuka via Lihat 2.5D.
            onSetuju = {
                viewModel.konfirmasiIdentifikasi()
            },
            onBatal = { viewModel.batalkanDialogSetuju2() }
        )
    }

    // Alur chat tanpa dialog tengah. Stepper tetap indikator progres.
    // Persetujuan lewat tombol Lihat 2.5D di panel kebutuhan chat.

    if (uiState.showAdminDashboard) {
        AdminDashboardDialog(
            uiState = uiState,
            onDismiss = { viewModel.setShowAdminDashboard(false) },
            onFulfillRequest = { id, price -> viewModel.fulfillSourcingRequest(id, price) },
            onUpdateInternalPrice = { id, price, stock -> viewModel.updateInternalPrice(id, price, stock) }
        )
    }

    if (uiState.showConsultNowDialog) {
        ConsultNowDialog(
            uiState = uiState,
            onDismiss = { viewModel.setShowConsultNowDialog(false) },
            onUpdateClient = { name, phone, address, notes ->
                viewModel.updateClientDetails(name, phone, address, notes)
            }
        )
    }

    // T2 fix: satu flag uiState.kameraAktif menggerakkan render + back.
    LapisanKamera(
        kameraAktif = uiState.kameraAktif,
        onKembali = { viewModel.kembaliDariKamera() },
        kontenKamera = {
            CameraPermissionWrapper(
                onDismiss = { viewModel.setKameraAktif(false) },
                onPhotoCaptured = { photoUri ->
                val bitmap = runCatching {
                    com.snsnursery.landscapein.ui.ai.RenderExportHelper.muatBitmapLahan(
                        appContext, android.net.Uri.parse(photoUri)
                    )
                }.getOrNull()
                val hasil = bitmap?.let {
                    com.snsnursery.landscapein.ui.ai.FotoCheck.ukurDariBitmap(it)
                } ?: com.snsnursery.landscapein.ui.ai.FotoCheck.Hasil(
                    false,
                    com.snsnursery.landscapein.ui.ai.FotoCheck.Alasan.DATA_TIDAK_VALID
                )
                viewModel.setKameraAktif(false)
                if (hasil.layak) {
                    viewModel.selectBackground("custom", photoUri)
                } else {
                    fotoBuruk = photoUri to hasil
                }
            }
        )
        }
    )
    fotoBuruk?.let { (uri, hasil) ->
        com.snsnursery.landscapein.ui.camera.DialogFotoBuruk(
            hasil = hasil,
            onAmbilUlang = {
                fotoBuruk = null
                viewModel.setKameraAktif(true)
            },
            // Lane 3: pertahanan berlapis; tombol "Pakai saja" sudah
            // disembunyikan dialog untuk orang/gagal-deteksi, dan di sini
            // callback pun menolak bila alasan tak bisa dioverride.
            onPakaiSaja = {
                if (com.snsnursery.landscapein.ui.ai.PeoplePhotoGate.bolehOverride(hasil.alasan)) {
                    viewModel.selectBackground("custom", uri)
                }
                fotoBuruk = null
            }
        )
    }
    // Lane 3: referensi yang ditolak gerbang. Ambil ulang membuka picker
    // referensi yang sama; "Pakai saja" hanya untuk cacat kualitas
    // (dialog menyembunyikannya untuk orang/gagal-deteksi, dijaga juga
    // di callback ini).
    referensiBuruk?.let { (uri, hasil) ->
        com.snsnursery.landscapein.ui.camera.DialogFotoBuruk(
            hasil = hasil,
            onAmbilUlang = {
                referensiBuruk = null
                referensiPickerLauncher.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            onPakaiSaja = {
                if (com.snsnursery.landscapein.ui.ai.PeoplePhotoGate.bolehOverride(hasil.alasan)) {
                    referensiUri = android.net.Uri.parse(uri)
                    viewModel.setReferensiUri(uri)
                }
                referensiBuruk = null
            }
        )
    }
    }) // konten DrawerProyek (Scaffold + dialog di dalam drawer)
}

@Composable
fun QuotationSummaryViewEmbedded(
    uiState: LandscapeUiState,
    onOpenProposal: () -> Unit,
    onConsultNow: () -> Unit,
    onToggleLabor: (Boolean) -> Unit,
    onToggleSoil: (Boolean) -> Unit,
    onToggleDrainage: (Boolean) -> Unit,
    onBrowseCatalog: () -> Unit = {},
    onRetryQuotation: () -> Unit = {},
    rabZonaTeks: List<String> = emptyList(),
    onProposalSent: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val quotation = uiState.quotationSummary
    val isMitra = uiState.experienceMode == ExperienceMode.MITRA
    var sedangKirimWa by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        val adaTentatifAi = (quotation?.tentativeAiItemsCount ?: 0) > 0
        SectionHeader(
            title = if (isMitra) "Kalibrasi RAB dan Penawaran" else "Ringkasan Biaya Taman",
            subtitle = if (adaTentatifAi) {
                "Harga tentatif menyesuaikan desain taman impian AI (${uiState.experienceMode.label})"
            } else {
                "Harga resmi ${uiState.tenantCompanyName} (${uiState.experienceMode.label})"
            }
        )

        if (uiState.quotationSentAtMillis != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(AppCornerRadius),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_penawaran_terkirim")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Penawaran Terkirim lewat WhatsApp",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            quotation == null -> {
                LoadingState(message = "Menghitung estimasi biaya...")
            }
            uiState.placedElements.isEmpty() && quotation.items.isEmpty() -> {
                EmptyState(
                    title = "Belum ada tanaman terpilih",
                    message = "Tambahkan tanaman atau setujui identifikasi AI dulu agar total estimasi bisa dihitung.",
                    actionLabel = "Buka katalog",
                    onAction = onBrowseCatalog
                )
            }
            else -> {
                Card(
                    shape = RoundedCornerShape(AppCornerRadius),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = when {
                                adaTentatifAi -> "ESTIMASI TENTATIF DESAIN AI:"
                                isMitra -> "TOTAL ESTIMASI PROYEK (8 KOMPONEN):"
                                else -> "ESTIMASI PAKET TAMAN:"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Rp ${String.format("%,d", quotation.grandTotal)}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Luas lahan: ${String.format("%.1f", uiState.luasKalkulasiSqm)} m2, ${quotation.items.size} jenis tanaman, perkiraan ${quotation.estimatedDays} hari kerja",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (quotation.pendingExternalItemsCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(AppCornerRadius),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ada ${quotation.pendingExternalItemsCount} item menunggu harga admin dan belum masuk total.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quotation_items_list"),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    item {
                        Text(
                            text = if (isMitra) "Rincian tanaman dan elemen" else "Tanaman pilihan untuk taman Anda",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    items(quotation.items) { item ->
                        val labelTentatif = if (item.isAiTentative) ", estimasi tentatif AI" else ""
                        com.snsnursery.landscapein.ui.quotation.QuotationItemRow(
                            name = item.plant.commonName,
                            detail = if (isMitra) {
                                "${item.quantity} unit @ Rp ${String.format("%,d", item.unitPrice)} (${item.plant.botanicalName})$labelTentatif"
                            } else {
                                "${item.quantity} unit, perawatan ${item.plant.waterNeed.label.lowercase()}$labelTentatif"
                            },
                            priceText = if (item.isSourcingRequest) {
                                "Menunggu harga admin"
                            } else {
                                "Rp ${String.format("%,d", item.subtotal)}"
                            },
                            isPending = item.isSourcingRequest
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isMitra) "Pekerjaan dan material dasar (8 komponen)" else "Paket pengerjaan dan media tanam",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        com.snsnursery.landscapein.ui.quotation.QuotationOptionRow(
                            title = "Jasa tanam dan perapihan",
                            subtitle = if (isMitra) "Rp 45.000 / m2, garansi hidup 30 hari" else "Sudah termasuk penataan dan garansi 30 hari",
                            cost = quotation.installationLaborCost,
                            checked = uiState.includeInstallationLabor,
                            onCheckedChange = onToggleLabor
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        if (isMitra) {
                            com.snsnursery.landscapein.ui.quotation.QuotationOptionRow(
                                title = "Tanah subur dan kompos matang",
                                subtitle = "Rp 35.000 / m2, tebal 5 sampai 8 cm",
                                cost = quotation.soilAndCompostCost,
                                checked = uiState.includeSoilCompost,
                                onCheckedChange = onToggleSoil
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            com.snsnursery.landscapein.ui.quotation.QuotationOptionRow(
                                title = "Pasir dan lapisan drainase",
                                subtitle = "Rp 25.000 / m2, ijuk dan pasir urug",
                                cost = quotation.drainageLayerCost,
                                checked = uiState.includeDrainageLayer,
                                onCheckedChange = onToggleDrainage
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        } else {
                            val biayaMediaDanDrainase = quotation.soilAndCompostCost + quotation.drainageLayerCost
                            com.snsnursery.landscapein.ui.quotation.QuotationItemRow(
                                name = "Media tanam subur dan drainase",
                                detail = "Paket dasar agar akar sehat dan tidak tergenang",
                                priceText = "Rp ${String.format("%,d", biayaMediaDanDrainase)}",
                                isPending = false
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                androidx.compose.material3.Button(
                    onClick = {
                        if (sedangKirimWa) return@Button
                        sedangKirimWa = true
                        scope.launch {
                            val sent = kirimProposalPdfKeWhatsapp(
                                context = context,
                                uiState = uiState,
                                rabZonaTeks = rabZonaTeks
                            )
                            sedangKirimWa = false
                            if (sent) onProposalSent()
                        }
                    },
                    enabled = !sedangKirimWa,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("kirim_pdf_wa_btn")
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (sedangKirimWa) "Menyiapkan PDF..." else "Kirim PDF ke WhatsApp",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = onOpenProposal,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Cetak Proposal", fontWeight = FontWeight.Bold)
                    }
                    androidx.compose.material3.OutlinedButton(
                        onClick = onConsultNow,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Konsultasi", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * G2 — Factory yang menyuntikkan SavedStateHandle + Room + DataStore ke ViewModel.
 * Tidak mengubah fitur/UX: hanya mengganti cara ViewModel dibuat agar tahan process-death
 * dan terhubung ke single-source-of-truth.
 */
class LandscapeViewModelFactory(private val appContext: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val catalog = SnsNurseryRepository()
        // Lane 1: migrasi data lama (sesi/riwayat/PNG global) ke lingkup
        // tenant bawaan + proyek seed. Idempoten: tanpa duplikat/hilang.
        runCatching {
            com.snsnursery.landscapein.ui.session.MigrasiLingkupProyek.migrasi(
                appContext.filesDir,
                com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID,
                com.snsnursery.landscapein.data.local.SeedData.DEMO_PROJECT_ID
            )
        }
        return LandscapeViewModel(
            repository = catalog,
            aiAssistant = GeminiLandscapeAssistant(catalog),
            savedStateHandle = extras.createSavedStateHandle(),
            projectRepository = ProjectRepository(LandscapeDatabase.getInstance(appContext), catalog),
            userPrefs = UserPrefsRepository.fromContext(appContext),
            // Lane 1: SEMUA baca/tulis sesi+render+lampiran via lingkup ini.
            scopedStores = com.snsnursery.landscapein.ui.session.FileProjectScopedStores(appContext.filesDir),
            // Warisan global (fallback bila proyek belum dipilih; transisi mulus).
            sessionStore = com.snsnursery.landscapein.ui.session.FileSessionStore(appContext),
            // T3: persistensi render produksi (PNG + history.json internal).
            renderPngStore = com.snsnursery.landscapein.ui.session.FileRenderPngStore(appContext),
            renderHistory = com.snsnursery.landscapein.ui.session.RenderHistoryFile(appContext),
            // Picker-bind: salin foto picker ke filesDir proyek aktif agar
            // tahan restart (izin baca picker hanya sementara). Gagal = null.
            penyalinFoto = { proyek, uri ->
                runCatching {
                    com.snsnursery.landscapein.ui.session.FotoProyekStore.salin(
                        appContext, proyek, uri
                    )?.workingPath
                }.getOrNull()
            },
            inspirationStore = FileInspirationStore(appContext)
        ) as T
    }
}
