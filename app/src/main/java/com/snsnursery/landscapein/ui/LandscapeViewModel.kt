package com.snsnursery.landscapein.ui

import com.snsnursery.landscapein.BuildConfig

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.graphics.Bitmap
import android.net.Uri
import com.snsnursery.landscapein.ai.CommandActionResult
import com.snsnursery.landscapein.ai.GeminiLandscapeAssistant
import com.snsnursery.landscapein.ai.YardAnalysisResult
import com.snsnursery.landscapein.ai.render.MAKS_RIWAYAT_RENDER
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ai.render.RenderTurn
import com.snsnursery.landscapein.data.tenant.TenantRegistry
import com.snsnursery.landscapein.ui.session.ChatSessionSnapshot
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.ai.render.CodecGambar
import com.snsnursery.landscapein.ui.session.RenderPngStore
import com.snsnursery.landscapein.ui.session.RenderTersimpan
import com.snsnursery.landscapein.ui.session.RenderHistoryStore
import com.snsnursery.landscapein.ui.session.ProjectScopedStores
import com.snsnursery.landscapein.ui.session.SessionStore
import com.snsnursery.landscapein.data.local.entity.SourcingRequestEntity
import com.snsnursery.landscapein.data.model.ClimateFilter
import com.snsnursery.landscapein.data.model.CommunityPost
import com.snsnursery.landscapein.data.model.EnvironmentType
import com.snsnursery.landscapein.data.model.ExperienceMode
import com.snsnursery.landscapein.data.model.GardenStyleTemplate
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.QuotationSummary
import com.snsnursery.landscapein.data.model.SharedInspirationPayload
import com.snsnursery.landscapein.data.model.SourcingRequest
import com.snsnursery.landscapein.data.model.SumberInspirasi
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.data.model.UserInspiration
import com.snsnursery.landscapein.data.model.UserRole
import com.snsnursery.landscapein.data.model.WaterRequirement
import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import com.snsnursery.landscapein.data.repository.ProjectRepository
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.chat.HotspotTanaman
import com.snsnursery.landscapein.ui.inspiration.InspirationStore
import com.snsnursery.landscapein.ui.inspiration.InspirationUrlParser
import com.snsnursery.landscapein.ui.denah.ArPoseMeter
import com.snsnursery.landscapein.ui.denah.DenahArBridge
import com.snsnursery.landscapein.ui.denah.DenahBed
import com.snsnursery.landscapein.ui.denah.DenahPoint
import com.snsnursery.landscapein.ui.denah.MapperKoordinat
import com.snsnursery.landscapein.ui.denah.siteDenahBawaan
import com.snsnursery.landscapein.ai.render.MaskGanti
import com.snsnursery.landscapein.ui.ai.AreaTanamHelper
import com.snsnursery.landscapein.ui.ai.AturanSirkulasi
import com.snsnursery.landscapein.ui.ai.CropRenderSprite
import com.snsnursery.landscapein.ui.ai.HasilSirkulasi
import com.snsnursery.landscapein.ui.ai.KotakRasio
import com.snsnursery.landscapein.ui.ai.IsiKlaster
import com.snsnursery.landscapein.ui.ai.RabZonaCalculator
import com.snsnursery.landscapein.ui.ai.RabZonaItem
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaLarangan
import com.snsnursery.landscapein.ui.ai.ZonaTanam
import com.snsnursery.landscapein.ui.quotation.buildProposalNumber
import com.snsnursery.landscapein.ui.quotation.proposalSequenceFromTimestamp
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** Id template turn ganti-via-AI di riwayat render. */
const val TEMPLATE_GANTI_UI = "ganti-ai"

/** Id template turn tahap-zona di riwayat render. */
const val TEMPLATE_TAHAP_ZONA_UI = "tahap-zona"

/**
 * Status dialog konfirmasi ganti-via-AI: elemen [elementId] bernama
 * [namaA] diganti menjadi tanaman [baru].
 */
data class GantiAiUiState(
    val elementId: String,
    val namaA: String,
    val baru: PlantItem
)

/**
 * Satu baris daftar tahap zona F3-UI: [zonaId] + [label] + [status].
 */
data class StatusTahapZona(
    val zonaId: String,
    val label: String,
    val status: Status
) {
    enum class Status {
        MENUNGGU, BERJALAN, SELESAI, GAGAL, DILEWATI
    }
}

/** Status orkestrasi tahap zona: daftar + hitungan progres. */
data class TahapZonaUiState(
    val daftar: List<StatusTahapZona>,
    val selesai: Int,
    val total: Int
)

data class LandscapeUiState(
    // Workflow Step (1..10)
    val currentWorkflowStep: Int = 6, // Default on 2.5D Canvas Generation step
    
    // User Roles & Access
    val currentUserRole: UserRole = UserRole.CLIENT,
    val experienceMode: ExperienceMode = ExperienceMode.PEMULA,
    val tenantCompanyName: String = "LandscapeIN",
    val tenantLogoText: String = "LandscapeIN Design Studio",
    val tenantMarginMultiplier: Float = 1.0f,
    
    // Site Capture & Background ("kosong" = belum ada foto lahan; U3 tidak
    // lagi menampilkan foto contoh bawaan di layar pertama)
    val backgroundType: String = "kosong", // "kosong", "modern_front", "tropical_patio", "custom"
    val customImageUri: String? = null,
    // Picker-bind: salinan foto milik aplikasi (path relatif filesDir).
    // URI picker mentah tanpa persistable permission tidak dijamin terbaca
    // ulang pasca restart; salinan ini membuat pratinjau + render tahan
    // relaunch. Null = belum disalin (JVM atau salin gagal: jalur lama).
    val fotoLahanPath: String? = null,
    val yardAreaSqm: Float = 8.5f,
    // U5: polygon area tanam di atas pratinjau foto (rasio 0..1). Bila valid
    // (minimal 3 titik), luas efektif menggantikan input manual untuk
    // kalkulasi jumlah dan quotation.
    val polygonAreaTanam: List<TitikAreaTanam> = emptyList(),
    val areaTanamEfektifSqm: Float? = null,
    val isArCameraMode: Boolean = false,
    // T2: layar kamera biasa (CameraX) dibuka dari stepper langkah 2 /
    // toolbar kanvas. Di-hoist dari remember lokal MainActivity agar back
    // kamera (tutup + kembali ke Chat) teruji murni JVM.
    val kameraAktif: Boolean = false,
    // Fase A: RAB polygon multi-zona berlabel guna (tanam/rumput/paving/kolam).
    // Luas efektif per zona = luas manual x fraksi polygon zona.
    val daftarZonaTanam: List<ZonaTanam> = emptyList(),
    // F3-UI: non-null = dialog orkestrasi tahap zona tampil.
    val tahapZona: TahapZonaUiState? = null,
    // Fase A: larangan sirkulasi (tangga/pintu/jalur) dari pelajaran teras Wawa.
    val daftarLaranganSirkulasi: List<ZonaLarangan> = AturanSirkulasi.zonaTerasWawaBawaan(),
    // Fase A: toggle kanvas hidup (parallax sensor, persiapan 3D).
    val kanvasHidupAktif: Boolean = false,
    
    // U3: gerbang persetujuan render-dulu. Kanvas 2.5D dan pendukungnya
    // (katalog, gaya, denah, penawaran) baru dibuka setelah pengguna
    // menekan Setuju pada hasil render ultrarealistik.
    val renderDisetujui: Boolean = false,

    // 2.5D Canvas & Projection Engine (pencahayaan selalu siang alami)
    val placedElements: List<PlacedElement> = emptyList(),
    val selectedElementId: String? = null,
    // Grup D5: himpunan seleksi; tunggal = pertama (kompatibel).
    val selectedIds: Set<String> = emptySet(),
    // Grup D5: true = tap menambah seleksi, false = tap ganti seleksi.
    val modeGrup: Boolean = false,
    val sunAngleDeg: Float = 45f,
    val perspectiveTilt: Float = 1.0f,
    val showPerspectiveGrid: Boolean = true,
    val groundPlaneDetected: Boolean = true,
    
    // 0.5a: draf chat di-hoist dari Composable agar selamat dari buka-tutup
    // aplikasi (temuan E2E Muse #1). Sebelumnya hidup di remember() MainActivity.
    val keinginanChat: String = "",
    val templateTerpilihId: String? = null,
    val referensiUri: String? = null,

    // Fase 1: tab aktif (permanen). Kanvas terkunci sampai render disetujui.
    val tabAktif: Int = LandscapeViewModel.TAB_CHAT,
    // Chat terpadu Opsi A: status render inline hidup di UiState (tahan
    // pindah tab + kill-app), bukan remember lokal ChatStudioScreen.
    val statusRenderInline: String = "idle",
    val templateHasilInline: String? = null,
    val renderInlineDisetujui: Boolean = false,
    val nomorDesainInline: Int = 0,
    val galatRenderInline: String? = null,
    val identifikasi: List<IdentifikasiCocok.HasilCocok> = emptyList(),
    val tampilkanDialogSetuju2: Boolean = false,
    val identifikasiDikecualikan: Set<Int> = emptySet(),
    // U5: jumlah manual per baris identifikasi (indeks -> jumlah 1..99).
    // Kosong = bawaan 1 per baris (klaster dihitung saat konfirmasi).
    val identifikasiJumlah: Map<Int, Int> = emptyMap(),
    // Satu sumber kebenaran kebutuhan: peta id -> jumlah dari identifikasi
    // AI yang dikonfirmasi dialog; null = panel memakai estimasi template.
    val identifikasiTerkunci: Map<String, Int>? = null,
    val identifikasiBerjalan: Boolean = false,

    // Dual-Mode Catalog
    val isInternalCatalogMode: Boolean = true, // Mode 1 (Internal) vs Mode 2 (External)
    val selectedCategory: PlantCategory? = null,
    val activeClimateFilter: ClimateFilter = ClimateFilter.ALL,
    val activeEnvironmentFilter: EnvironmentType? = null,
    val activeSunlightFilter: SunlightRequirement? = null,
    val activeWaterFilter: WaterRequirement? = null,
    val catalogSearchQuery: String = "",
    val availablePlants: List<PlantItem> = emptyList(),
    
    // Sourcing Requests (Fulfillment)
    val sourcingRequests: List<SourcingRequest> = emptyList(),
    val lastCreatedSourcingRequest: SourcingRequest? = null,
    
    // Style Matching & AI Reference
    val styleTemplates: List<GardenStyleTemplate> = emptyList(),
    val activeStyleTemplate: GardenStyleTemplate? = null,
    val isAiAnalyzing: Boolean = false,
    val aiAnalysisResult: YardAnalysisResult? = null,
    val showStyleDialog: Boolean = false,
    
    // Pricing & Anti-Hallucination Quotation
    val quotationSummary: QuotationSummary? = null,
    val includeInstallationLabor: Boolean = true,
    val includeSoilCompost: Boolean = true,
    val includeDrainageLayer: Boolean = true,
    val clientName: String = "Bpk. Hendra Gunawan",
    val clientPhone: String = "0812-9876-5432",
    val projectAddress: String = "Cluster Pine Forest No. 18, BSD City",
    val clientNotes: String = "Taman depan bernuansa modern minimalis tahan panas",
    
    // Community & Moderation
    val communityPosts: List<CommunityPost> = emptyList(),
    
    // Dialogs & Sheets
    val showQuotationSheet: Boolean = false,
    val showProposalDialog: Boolean = false,
    // Folder proyek: daftar + aktif + drawer (kosong = demo bawaan).
    val daftarProyek: List<com.snsnursery.landscapein.data.local.entity.ProjectEntity> = emptyList(),
    val proyekAktifId: String = "",
    // Lane 1: tenant aktif untuk lingkup store (default = tenant bawaan).
    val tenantAktifId: String = TenantRegistry.DEFAULT_TENANT_ID,
    val tampilkanDrawerProyek: Boolean = false,
    // G3/G5 — diisi dari DataStore (default = perilaku aplikasi saat ini).
    val csWhatsappNumber: String = UserPrefsRepository.DEFAULT_CS_WHATSAPP,
    val proposalNumber: String = "",
    val showAreaCalculatorDialog: Boolean = false,
    val showPlantCatalogSheet: Boolean = false,
    // Ganti-AI: non-null = dialog konfirmasi "ganti A jadi B?" tampil.
    val gantiAi: GantiAiUiState? = null,
    // Ganti via chat prompt (tunggal maupun grup terpilih).
    val gantiPromptTargetIds: Set<String> = emptySet(),
    val sedangGantiPrompt: Boolean = false,
    val showAiDialog: Boolean = false,
    val showAdminDashboard: Boolean = false,
    val showConsultNowDialog: Boolean = false,
    // Status layar khusus UI (tidak mengubah logika bisnis, hanya untuk
    // menampilkan status ideal, memuat, kosong, dan gagal di tiap layar).
    val isCatalogLoading: Boolean = false,
    val catalogError: String? = null,
    val isCommunityLoading: Boolean = false,
    val communityError: String? = null,
    val analysisError: String? = null,
    val lastFeedbackMessage: String? = null,
    // R2: riwayat render in-memory (maks 3 turn terbaru). Bitmap tidak masuk
    // SavedStateHandle, jadi riwayat ini tidak dipulihkan saat process-death.
    val riwayatRender: List<RenderTurn> = emptyList(),
    // R4: URI PNG render yang dilampirkan ke proposal (seam untuk R5:
    // PDF proposal memakai URI ini sebagai gambar lampiran).
    val renderLampiranUri: String? = null,
    // R6: denah 2D top-down dua arah dengan AR. Satu store dengan kanvas
    // 2.5D dan AR: place AR memunculkan titik di denah, tap denah menandai
    // reticle AR, hasil ukur AR menjadi polygon + luas ke kalkulasi R1.
    val denahSite: com.snsnursery.landscapein.ui.denah.DenahSite = siteDenahBawaan(),
    val bedTerpilihId: String? = null,
    val titikReticleDenah: DenahPoint? = null,
    val titikUkurAr: List<ArPoseMeter> = emptyList(),
    val sumberDenahTerakhir: String = "manual",
    val showDenahEditor: Boolean = false,
    // Pustaka inspirasi multi-sumber (Pinterest, tautan web, galeri) & share sheet
    val userInspirations: List<UserInspiration> = emptyList(),
    val showAddInspirationSheet: Boolean = false,
    val pendingSharedPayload: SharedInspirationPayload? = null,
    // Penanda status penawaran terkirim ke WhatsApp
    val quotationSentAtMillis: Long? = null
) {
    /** Luas untuk kalkulasi: area tanam bila ditandai, else input manual. */
    val luasKalkulasiSqm: Float
        get() = areaTanamEfektifSqm ?: yardAreaSqm
}

class LandscapeViewModel(
    val repository: SnsNurseryRepository = SnsNurseryRepository(),
    private val aiAssistant: GeminiLandscapeAssistant = GeminiLandscapeAssistant(repository),
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val projectRepository: ProjectRepository? = null,
    val userPrefs: UserPrefsRepository? = null,
    // 0.5a: null = tanpa persistensi sesi (perilaku lama, aman untuk uji JVM).
    private val sessionStore: SessionStore? = null,
    // T3: null = tanpa persistensi PNG render (perilaku lama, aman untuk uji JVM).
    private val renderPngStore: RenderPngStore? = null,
    // T3: null = tanpa persistensi metadata render (perilaku lama, aman untuk uji JVM).
    private val renderHistory: RenderHistoryStore? = null,
    // Picker-bind: penyalin URI picker ke path milik aplikasi
    // (projectId aktif + uri sumber). Null = tanpa salin (perilaku lama,
    // aman untuk uji JVM). Produksi: bungkus FotoProyekStore.salin.
    private val penyalinFoto: ((String, android.net.Uri) -> String?)? = null,
    // Lane 1: pintu lingkup tenant/proyek. Null = perilaku lama (aman untuk uji JVM).
    private val scopedStores: ProjectScopedStores? = null,
    // Pustaka inspirasi multi-sumber: null = tanpa persistensi berkas (aman untuk uji JVM).
    private val inspirationStore: InspirationStore? = null
) : ViewModel() {

    companion object {
        // Fase 1: tab permanen. Kanvas terkunci sampai render disetujui.
        const val TAB_CHAT = 0
        const val TAB_KANVAS = 1
        const val TAB_KATALOG = 2
        const val TAB_INSPIRASI = 3
        const val TAB_PENAWARAN = 4
        // Kunci SavedStateHandle untuk pemulihan process-death ("Don't keep activities").
        const val SS_STEP = "g2_workflow_step"
        const val SS_ROLE = "g2_user_role"
        const val SS_EXPERIENCE_MODE = "g2_experience_mode"
        const val SS_AREA = "g2_yard_area"
        const val SS_BACKGROUND = "g2_background_type"
        const val SS_CUSTOM_URI = "g2_custom_uri"
        const val SS_LABOR = "g2_include_labor"
        const val SS_SOIL = "g2_include_soil"
        const val SS_DRAINAGE = "g2_include_drainage"
        // U3: status persetujuan render-dulu ikut bertahan saat process-death.
        const val SS_APPROVED = "u3_render_disetujui"
        // U5: polygon area tanam sebagai string "x,y;x,y" agar tahan process-death.
        const val SS_POLYGON = "u5_polygon_area"
        // Chat terpadu: status render inline tahan process-death.
        const val SS_INLINE_STATUS = "chat_inline_status"
        const val SS_INLINE_TEMPLATE = "chat_inline_template"
        const val SS_INLINE_SETUJU = "chat_inline_setuju"
        const val SS_INLINE_NOMOR = "chat_inline_nomor"
        const val SS_INLINE_GALAT = "chat_inline_galat"
    }

    private val _uiState = MutableStateFlow(LandscapeUiState())
    val uiState: StateFlow<LandscapeUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
        // U3: layar pertama selalu kosong (empty state render-dulu). Tanpa
        // foto contoh bawaan dan tanpa elemen bawaan; kanvas 2.5D baru terisi
        // lewat persetujuan render atau katalog setelah persetujuan.
        restoreTransientState()
        // 0.5a: sesi tersimpan (buka-tutup aplikasi) menimpa default,
        // setelah status process-death dipulihkan.
        restoreChatSession()
        // T3: riwayat render tersimpan (file internal) menimpa default;
        // berjalan juga bila sessionStore null (produksi tanpa FileSessionStore).
        restoreRiwayatRenderDariBerkas()
        observePersistentStores()
        recalculateQuotation()
    }

    private fun loadInitialData() {
        val internalPlants = repository.getAllInternalPlants()
        val templates = repository.getStyleTemplates()
        val posts = repository.getCommunityPosts()
        val requests = repository.getSourcingRequests()
        val savedInspirations = runCatching { inspirationStore?.loadAll().orEmpty() }.getOrDefault(emptyList())

        _uiState.update {
            it.copy(
                availablePlants = internalPlants,
                styleTemplates = templates,
                communityPosts = posts,
                sourcingRequests = requests,
                userInspirations = savedInspirations
            )
        }
    }

    // ---- G2: ketahanan process-death + single-source-of-truth ----

    /** Kembalikan status sesi dari SavedStateHandle (disimpan tiap setter di bawah). */
    private fun restoreTransientState() {
        _uiState.update { state ->
            val role = savedStateHandle.get<String>(SS_ROLE)
                ?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
                ?: state.currentUserRole
            val expMode = savedStateHandle.get<String>(SS_EXPERIENCE_MODE)
                ?.let { runCatching { ExperienceMode.valueOf(it) }.getOrNull() }
                ?: state.experienceMode
            val (company, margin) = roleDefaults(role)
            val area = savedStateHandle.get<Float>(SS_AREA) ?: state.yardAreaSqm
            // U5: pulihkan polygon lalu hitung ulang luas efektif dari area pulihan.
            val polygon = AreaTanamHelper.dariString(savedStateHandle.get<String>(SS_POLYGON))
            state.copy(
                currentWorkflowStep = savedStateHandle.get<Int>(SS_STEP) ?: state.currentWorkflowStep,
                currentUserRole = role,
                experienceMode = expMode,
                tenantCompanyName = company,
                tenantMarginMultiplier = margin,
                yardAreaSqm = area,
                polygonAreaTanam = polygon,
                areaTanamEfektifSqm = AreaTanamHelper.luasEfektifSqm(polygon, area),
                backgroundType = savedStateHandle.get<String>(SS_BACKGROUND) ?: state.backgroundType,
                customImageUri = savedStateHandle.get<String>(SS_CUSTOM_URI) ?: state.customImageUri,
                includeInstallationLabor = savedStateHandle.get<Boolean>(SS_LABOR)
                    ?: state.includeInstallationLabor,
                includeSoilCompost = savedStateHandle.get<Boolean>(SS_SOIL)
                    ?: state.includeSoilCompost,
                includeDrainageLayer = savedStateHandle.get<Boolean>(SS_DRAINAGE)
                    ?: state.includeDrainageLayer,
                renderDisetujui = savedStateHandle.get<Boolean>(SS_APPROVED)
                    ?: state.renderDisetujui,
                statusRenderInline = savedStateHandle.get<String>(SS_INLINE_STATUS)
                    ?: state.statusRenderInline,
                templateHasilInline = savedStateHandle.get<String>(SS_INLINE_TEMPLATE)
                    ?: state.templateHasilInline,
                renderInlineDisetujui = savedStateHandle.get<Boolean>(SS_INLINE_SETUJU)
                    ?: state.renderInlineDisetujui,
                nomorDesainInline = savedStateHandle.get<Int>(SS_INLINE_NOMOR)
                    ?: state.nomorDesainInline,
                galatRenderInline = savedStateHandle.get<String>(SS_INLINE_GALAT)
                    ?: state.galatRenderInline
            )
        }
        recalculateQuotation()
    }

    private fun roleDefaults(role: UserRole): Pair<String, Float> = when (role) {
        UserRole.CLIENT -> "LandscapeIN" to 1.0f
        UserRole.BUSINESS_ADMIN -> "LandscapeIN Official HQ" to 1.0f
        UserRole.SAAS_TENANT -> "GreenArtisan Studio (Mitra SaaS)" to 1.15f
    }

    /**
     * Hubungkan Room (seed sekali) + DataStore ke StateFlow.
     * Tanpa repo/prefs (default null) perilaku 100% in-memory seperti sebelumnya.
     */
    private fun observePersistentStores() {
        val repo = projectRepository ?: return
        viewModelScope.launch {
            runCatching { repo.ensureSeeded() }
            // Terapkan preferensi tersimpan bila sesi ini belum punya nilai eksplisit.
            userPrefs?.let { prefs ->
                val handleHasRole = savedStateHandle.contains(SS_ROLE)
                val handleHasArea = savedStateHandle.contains(SS_AREA)
                if (!handleHasRole) {
                    val savedRole = prefs.activeRole.first()
                    val (company, margin) = roleDefaults(savedRole)
                    _uiState.update {
                        it.copy(
                            currentUserRole = savedRole,
                            tenantCompanyName = company,
                            tenantMarginMultiplier = margin
                        )
                    }
                }
                if (!savedStateHandle.contains(SS_EXPERIENCE_MODE)) {
                    val savedMode = prefs.experienceMode.first()
                    _uiState.update { it.copy(experienceMode = savedMode) }
                }
                if (!handleHasArea) {
                    _uiState.update { it.copy(yardAreaSqm = prefs.defaultAreaSqm.first()) }
                }
                if (!savedStateHandle.contains(SS_LABOR)) {
                    _uiState.update { it.copy(includeInstallationLabor = prefs.includeInstallation.first()) }
                }
                if (!savedStateHandle.contains(SS_SOIL)) {
                    _uiState.update { it.copy(includeSoilCompost = prefs.includeSoilCompost.first()) }
                }
                if (!savedStateHandle.contains(SS_DRAINAGE)) {
                    _uiState.update { it.copy(includeDrainageLayer = prefs.includeDrainage.first()) }
                }
                // G5: nomor CS WhatsApp selalu dari DataStore (bukan hardcoded dialog).
                _uiState.update { it.copy(csWhatsappNumber = prefs.csWhatsappNumber.first()) }
                // Folder proyek: id aktif tersimpan (kosong = belum pilih; tanpa tulis demo).
                _uiState.update { it.copy(proyekAktifId = prefs.activeProjectId.first()) }
                // Lane 1: tenant aktif tersimpan (kosong = tenant bawaan).
                _uiState.update { it.copy(tenantAktifId = prefs.activeTenantId.first()) }
                recalculateQuotation()
            }
            // Folder proyek: daftar proyek untuk drawer (thumbnail = render terakhir).
            viewModelScope.launch {
                repo.projects.collect { daftar ->
                    _uiState.update { it.copy(daftarProyek = daftar) }
                }
            }
            repo.sourcingRequests.collect { rows ->
                _uiState.update { it.copy(sourcingRequests = rows.map(::mapSourcingRow)) }
            }
        }
    }

    private fun mapSourcingRow(row: SourcingRequestEntity): SourcingRequest = SourcingRequest(
        id = row.id,
        speciesName = row.speciesName,
        botanicalName = row.botanicalName,
        clientName = row.clientName,
        clientPhone = row.clientPhone,
        quantityRequested = row.quantityRequested,
        status = row.status,
        quotedPriceIdr = row.quotedPriceIdr,
        requestDate = row.requestDate
    )

    // ---- Lane 1: resolusi store lingkup tenant/proyek ----

    /** Tenant aktif (kosong = bawaan). */
    private fun tenantAktif(): String =
        _uiState.value.tenantAktifId.ifBlank { TenantRegistry.DEFAULT_TENANT_ID }

    /**
     * Sesi lingkup aktif. Bila provider absen = warisan [sessionStore];
     * bila proyek belum dipilih = null (tanpa tulis global/demo).
     */
    private fun sesiAktif(): SessionStore? {
        val scoped = scopedStores ?: return sessionStore
        val proyek = _uiState.value.proyekAktifId
        if (proyek.isBlank()) return null
        return runCatching { scoped.sesi(tenantAktif(), proyek) }.getOrNull()
    }

    /** PNG render lingkup aktif (aturan sama dengan [sesiAktif]). */
    private fun pngAktif(): RenderPngStore? {
        val scoped = scopedStores ?: return renderPngStore
        val proyek = _uiState.value.proyekAktifId
        if (proyek.isBlank()) return null
        return runCatching { scoped.pngRender(tenantAktif(), proyek) }.getOrNull()
    }

    /** Metadata riwayat lingkup aktif (aturan sama dengan [sesiAktif]). */
    private fun histAktif(): RenderHistoryStore? {
        val scoped = scopedStores ?: return renderHistory
        val proyek = _uiState.value.proyekAktifId
        if (proyek.isBlank()) return null
        return runCatching { scoped.riwayatRender(tenantAktif(), proyek) }.getOrNull()
    }

    /** Lampiran lingkup aktif; null bila provider absen / proyek belum dipilih. */
    private fun lampiranAktif(): com.snsnursery.landscapein.data.project.LampiranProyekStore? {
        val scoped = scopedStores ?: return null
        val proyek = _uiState.value.proyekAktifId
        if (proyek.isBlank()) return null
        return runCatching { scoped.lampiran(tenantAktif(), proyek) }.getOrNull()
    }

    /** Tulis balik kanvas ke proyek AKTIF. Id kosong = tak ada tulis (tanpa fallback demo). */
    private fun persistDesignAsync() {
        val repo = projectRepository ?: return
        val proyek = _uiState.value.proyekAktifId
        if (proyek.isBlank()) return
        val snapshot = _uiState.value.placedElements
        viewModelScope.launch {
            runCatching { repo.replaceDesignElements(proyek, snapshot) }
        }
    }

    private fun persistPrefsAsync() {
        val prefs = userPrefs ?: return
        val s = _uiState.value
        viewModelScope.launch {
            runCatching {
                prefs.setActiveRole(s.currentUserRole)
                prefs.setExperienceMode(s.experienceMode)
                prefs.setDefaultAreaSqm(s.yardAreaSqm)
                prefs.setIncludeInstallation(s.includeInstallationLabor)
                prefs.setIncludeSoilCompost(s.includeSoilCompost)
                prefs.setIncludeDrainage(s.includeDrainageLayer)
            }
        }
    }

    fun setWorkflowStep(step: Int) {
        savedStateHandle[SS_STEP] = step.coerceIn(1, 10)
        _uiState.update { it.copy(currentWorkflowStep = savedStateHandle.get<Int>(SS_STEP)!!) }
        persistSession()
    }

    /**
     * U1: UI memanggil nomor tahap (1..3). Dipetakan ke langkah kerja
     * 2/6/8 agar state lama dan persistensi tetap kompatibel.
     */
    fun setTahapStudio(tahap: Int) {
        val langkah = when (tahap.coerceIn(1, 3)) {
            1 -> 2
            2 -> 6
            else -> 8
        }
        setWorkflowStep(langkah)
    }

    // ---- 0.5a: draf chat hoist dari Composable + persistensi sesi ----

    fun setKeinginanChat(teks: String) {
        _uiState.update { it.copy(keinginanChat = teks) }
        persistSession()
    }

    fun setTemplateTerpilihId(templateId: String?) {
        _uiState.update { it.copy(templateTerpilihId = templateId) }
        persistSession()
    }

    fun setReferensiUri(uri: String?) {
        _uiState.update { it.copy(referensiUri = uri) }
        persistSession()
    }

    /** Simpan potret sesi chat; sinkron agar deterministik di uji JVM. */
    private fun persistSession() {
        val store = sesiAktif() ?: return
        val s = _uiState.value
        runCatching {
            store.save(
            ChatSessionSnapshot(
                    keinginan = s.keinginanChat,
                    templateIdPilih = s.templateTerpilihId,
                    referensiUri = s.referensiUri,
                    fotoUri = s.customImageUri,
                    fotoPath = s.fotoLahanPath,
                    backgroundType = s.backgroundType,
                    polygonAreaTanam = s.polygonAreaTanam,
                    renderDisetujui = s.renderDisetujui,
                    workflowStep = s.currentWorkflowStep,
                    yardAreaSqm = s.yardAreaSqm,
                    placedElements = s.placedElements,
                    daftarZonaTanam = s.daftarZonaTanam,
                    daftarRenderTersimpan = s.riwayatRender.mapIndexed { i, turn ->
                        RenderTersimpan(
                            fotoLahan = turn.fotoLahan,
                            templateId = turn.templateId,
                            namaPng = namaPngRender(i)
                        )
                    }
                )
            )
        }
    }

    /** T3: nama file PNG deterministik per posisi riwayat (maks 3). */
    private fun namaPngRender(indeks: Int): String = "render_$indeks.png"

    /** Pulihkan potret sesi bila ada; dipanggil setelah restoreTransientState. */
    private fun restoreChatSession() {
        val snap = sesiAktif()?.load() ?: return
        _uiState.update { state ->
            state.copy(
                keinginanChat = snap.keinginan,
                templateTerpilihId = snap.templateIdPilih,
                referensiUri = snap.referensiUri,
                customImageUri = snap.fotoUri,
                fotoLahanPath = snap.fotoPath,
                backgroundType = snap.backgroundType,
                polygonAreaTanam = snap.polygonAreaTanam,
                areaTanamEfektifSqm = AreaTanamHelper.luasEfektifSqm(
                    snap.polygonAreaTanam, snap.yardAreaSqm
                ),
                renderDisetujui = snap.renderDisetujui,
                currentWorkflowStep = snap.workflowStep,
                yardAreaSqm = snap.yardAreaSqm,
                placedElements = snap.placedElements,
                daftarZonaTanam = snap.daftarZonaTanam
            )
        }
        restoreRiwayatRender(snap)
        recalculateQuotation()
    }

    /** T3: pulihkan riwayat render dari PNG tersimpan (maks 3); gagal baca = lewati. */
    private fun restoreRiwayatRender(snap: ChatSessionSnapshot) {
        val png = pngAktif() ?: return
        if (snap.daftarRenderTersimpan.isEmpty()) return
        val pulih = snap.daftarRenderTersimpan.mapNotNull { meta ->
            val bitmap = runCatching { png.muat(meta.namaPng) }.getOrNull() ?: return@mapNotNull null
            RenderTurn(fotoLahan = meta.fotoLahan, templateId = meta.templateId, bitmap = bitmap)
        }.takeLast(MAKS_RIWAYAT_RENDER)
        if (pulih.isEmpty()) return
        _uiState.update { it.copy(riwayatRender = pulih) }
    }

    /**
     * T3: pulihkan riwayat render dari berkas internal (history.json + PNG).
     * Berjalan tanpa sessionStore; gagal baca = diam (riwayat kosong).
     * D10: bila minimal satu PNG terbaca (bukti render pernah dicatat),
     * gate persetujuan dibuka kembali agar kanvas terbuka pasca kill-app.
     */
    private fun restoreRiwayatRenderDariBerkas() {
        val png = pngAktif() ?: return
        val hist = histAktif() ?: return
        val daftar = runCatching { hist.muat() }.getOrDefault(emptyList())
        if (daftar.isEmpty()) return
        val pulih = daftar.mapNotNull { meta ->
            if (meta.namaPng.isBlank()) return@mapNotNull null
            val bitmap = runCatching { png.muat(meta.namaPng) }.getOrNull() ?: return@mapNotNull null
            RenderTurn(fotoLahan = meta.fotoLahan, templateId = meta.templateId, bitmap = bitmap)
        }.takeLast(MAKS_RIWAYAT_RENDER)
        if (pulih.isEmpty()) return
        // D10: PNG terbaca = bukti render pernah dicatat; buka gate kanvas.
        savedStateHandle[SS_APPROVED] = true
        _uiState.update { it.copy(riwayatRender = pulih, renderDisetujui = true) }
    }

    fun setUserRole(role: UserRole) {
        savedStateHandle[SS_ROLE] = role.name
        val alignedMode = when (role) {
            UserRole.CLIENT -> _uiState.value.experienceMode
            UserRole.BUSINESS_ADMIN, UserRole.SAAS_TENANT -> ExperienceMode.MITRA
        }
        savedStateHandle[SS_EXPERIENCE_MODE] = alignedMode.name
        _uiState.update { state ->
            val (company, multiplier) = roleDefaults(role)
            state.copy(
                currentUserRole = role,
                experienceMode = alignedMode,
                tenantMarginMultiplier = multiplier,
                tenantCompanyName = company
            )
        }
        persistPrefsAsync()
        recalculateQuotation()
    }

    /** Ubah Mode Pemula / Mode Mitra tanpa menghapus progres proyek aktif. */
    fun setExperienceMode(mode: ExperienceMode) {
        savedStateHandle[SS_EXPERIENCE_MODE] = mode.name
        _uiState.update { state ->
            val nextRole = when {
                mode == ExperienceMode.MITRA && state.currentUserRole == UserRole.CLIENT ->
                    UserRole.SAAS_TENANT
                mode == ExperienceMode.PEMULA && state.currentUserRole != UserRole.CLIENT ->
                    UserRole.CLIENT
                else -> state.currentUserRole
            }
            savedStateHandle[SS_ROLE] = nextRole.name
            val (company, multiplier) = roleDefaults(nextRole)
            state.copy(
                experienceMode = mode,
                currentUserRole = nextRole,
                tenantCompanyName = company,
                tenantMarginMultiplier = multiplier,
                lastFeedbackMessage = "${mode.label} aktif: ${mode.subtitle}."
            )
        }
        persistPrefsAsync()
        recalculateQuotation()
    }

    fun setCatalogMode(isInternal: Boolean) {
        _uiState.update { it.copy(isInternalCatalogMode = isInternal) }
        filterCatalog()
    }

    fun selectBackground(type: String, customUri: String? = null) {
        savedStateHandle[SS_BACKGROUND] = type
        if (customUri != null) savedStateHandle[SS_CUSTOM_URI] = customUri
        // Picker-bind: salin URI picker mentah ke penyimpanan milik aplikasi
        // agar foto tetap terbaca pasca restart (izin baca picker sementara).
        // Gagal salin = null (perilaku lama via customImageUri).
        // Picker-bind: salin URI picker ke penyimpanan milik aplikasi.
        // Id proyek diteruskan apa adanya (bisa kosong); sanitasi direktori
        // milik store yang memetakan kosong ke folder aman. Tanpa fallback
        // id demo di sini: lingkup ditentukan pemanggil/pabrik.
        val fotoPath = if (type == "custom" && customUri != null) {
            val penyalin = penyalinFoto
            if (penyalin == null) {
                null
            } else {
                runCatching {
                    penyalin(_uiState.value.proyekAktifId, android.net.Uri.parse(customUri))
                }.getOrNull()
            }
        } else null
        // U3: ganti foto lahan mengulang alur render-dulu dari awal.
        savedStateHandle[SS_APPROVED] = false
        // Chat terpadu: foto baru juga mereset status inline agar nomor
        // desain dan lencana basi tidak menempel pada foto baru.
        resetRenderInline()
        _uiState.update {
            it.copy(
                backgroundType = type,
                customImageUri = customUri,
                // Foto baru menimpa salinan lama; tipe non-custom membersihkan.
                fotoLahanPath = fotoPath,
                groundPlaneDetected = true,
                renderDisetujui = false,
                selectedElementId = null,
                selectedIds = emptySet(),
                modeGrup = false,
                tabAktif = TAB_CHAT
            )
        }
        persistSession()
    }

    fun toggleArCameraMode() {
        val s = _uiState.value
        // U2: AR hanya bermakna sesudah render disetujui. Tolak dengan
        // pesan jujur, bukan diam-diam, agar user tahu syaratnya.
        if (!s.renderDisetujui && !s.isArCameraMode) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Selesaikan render dan setujui dulu untuk buka AR.")
            }
            return
        }
        _uiState.update { it.copy(isArCameraMode = !it.isArCameraMode) }
    }

    /**
     * U2: penolakan AR eksplisit untuk jalur UI yang tidak lewat
     * toggle (mis. aksi cepat). Pesan sama dengan toggle.
     */
    fun tolakArBitJujur() {
        _uiState.update {
            it.copy(lastFeedbackMessage = "Selesaikan render dan setujui dulu untuk buka AR.")
        }
    }

    /** T2: buka/tutup layar kamera biasa (CameraX). Terpisah dari mode AR. */
    fun setKameraAktif(aktif: Boolean) {
        _uiState.update { it.copy(kameraAktif = aktif) }
    }

    /**
     * T2: back dari layar kamera: tutup kamera + pindah ke tab Chat,
     * persetujuan dan desain utuh (cermin kembaliDariKanvas).
     */
    fun kembaliDariKamera() {
        _uiState.update { it.copy(kameraAktif = false, tabAktif = TAB_CHAT) }
    }

    fun setYardAreaSqm(area: Float) {
        val clamped = area.coerceIn(1.0f, 250.0f)
        savedStateHandle[SS_AREA] = clamped
        _uiState.update { state ->
            state.copy(
                yardAreaSqm = clamped,
                // U5: luas manual berubah, hitung ulang efektif bila polygon ada.
                areaTanamEfektifSqm = AreaTanamHelper.luasEfektifSqm(
                    state.polygonAreaTanam, clamped
                )
            )
        }
        persistPrefsAsync()
        recalculateQuotation()
    }

    // ---- U5: pratinjau foto + tombol Render + area tanam ----

    /**
     * Tombol primer Render Taman aktif hanya bila foto lahan terpasang.
     * Murni pembacaan status agar mudah diuji tanpa Compose.
     */
    /**
     * Picker-bind: salinan milik aplikasi dihitung sebagai foto terpasang
     * agar render tetap bisa walau URI picker mentah sudah basi.
     */
    fun bisaRender(): Boolean =
        _uiState.value.customImageUri != null || _uiState.value.fotoLahanPath != null

    /**
     * Picker-consume: string foto untuk request render + catatan riwayat.
     * Salinan milik aplikasi didahulukan (tahan URI basi pasca restart);
     * [bacaSalinanAda] diuji false (JVM) dan true saat berkas salinan ada.
     * Tanpa Context agar murni JVM; resolve file:// absolut milik Compose.
     */
    fun fotoLahanUntukRender(bacaSalinanAda: () -> Boolean = { false }): String {
        val s = _uiState.value
        if (bacaSalinanAda() && !s.fotoLahanPath.isNullOrBlank()) return "file://salinan/${s.fotoLahanPath}"
        return s.customImageUri ?: "content://landscapein.mock/lahan/${s.backgroundType}"
    }

    /**
     * Simpan polygon area tanam dari overlay pratinjau. Bila valid, luas
     * efektif menggantikan input manual untuk kalkulasi jumlah dan biaya.
     */
    fun setPolygonAreaTanam(polygon: List<TitikAreaTanam>) {
        val bersih = AreaTanamHelper.bersihkan(polygon)
        savedStateHandle[SS_POLYGON] = AreaTanamHelper.keString(bersih)
        _uiState.update { state ->
            val efektif = AreaTanamHelper.luasEfektifSqm(bersih, state.yardAreaSqm)
            state.copy(
                polygonAreaTanam = bersih,
                areaTanamEfektifSqm = efektif,
                lastFeedbackMessage = if (efektif != null) {
                    AreaTanamHelper.pesanTersimpan(efektif)
                } else {
                    state.lastFeedbackMessage
                }
            )
        }
        recalculateQuotation()
        persistSession()
    }

    /** Hapus area tanam; kalkulasi kembali memakai luas manual. */
    fun resetPolygonAreaTanam() {
        savedStateHandle[SS_POLYGON] = ""
        _uiState.update {
            it.copy(
                polygonAreaTanam = emptyList(),
                areaTanamEfektifSqm = null,
                lastFeedbackMessage = AreaTanamHelper.pesanDihapus(it.yardAreaSqm)
            )
        }
        recalculateQuotation()
        persistSession()
    }

    // ---- Fase A: RAB polygon multi-zona berlabel guna ----

    /** Ganti seluruh daftar zona tanam (mis. dari editor zona). */
    fun setDaftarZonaTanam(zonas: List<ZonaTanam>) {
        _uiState.update { it.copy(daftarZonaTanam = zonas) }
        // Lane 4: zona berubah = ringkasan ikut berubah (satu store).
        recalculateQuotation()
    }

    /** Tambah satu zona tanam berlabel guna. */
    fun tambahZonaTanam(zona: ZonaTanam) {
        _uiState.update { it.copy(daftarZonaTanam = it.daftarZonaTanam + zona) }
        recalculateQuotation()
    }

    /** Hapus zona tanam berdasarkan id. */
    // ---- F3-UI: orkestrasi tahap zona ----

    /**
     * Susun daftar tahap dari [daftarZonaTanam] urut painter
     * belakang-ke-depan. Tanpa zona = tanpa efek.
     */
    fun mulaiTahapZona() {
        val zonas = _uiState.value.daftarZonaTanam
        if (zonas.isEmpty()) return
        val urutan = com.snsnursery.landscapein.ai.render.TahapZona.urutBelakangKeDepan(
            zonas.map { it.id to it.polygon }
        )
        val peta = zonas.associateBy { it.id }
        _uiState.update {
            it.copy(
                tahapZona = TahapZonaUiState(
                    daftar = urutan.mapNotNull { id ->
                        peta[id]?.let { z ->
                            StatusTahapZona(id, z.label, StatusTahapZona.Status.MENUNGGU)
                        }
                    },
                    selesai = 0,
                    total = urutan.size
                )
            )
        }
    }

    /** Perbarui hitungan + status baris (selesai/SELESAI, lanjut/BERJALAN). */
    fun progresTahapZona(selesai: Int, total: Int) {
        _uiState.update { state ->
            val kini = state.tahapZona ?: return@update state
            kini.copy(
                daftar = kini.daftar.mapIndexed { indeks, baris ->
                    val status = when {
                        indeks < selesai -> StatusTahapZona.Status.SELESAI
                        indeks == selesai -> StatusTahapZona.Status.BERJALAN
                        else -> StatusTahapZona.Status.MENUNGGU
                    }
                    baris.copy(status = status)
                },
                selesai = selesai,
                total = total
            ).let { state.copy(tahapZona = it) }
        }
    }

    /** Batal: tutup orkestrasi (Job korutin dibatalkan pemanggil UI). */
    fun batalTahapZona() {
        _uiState.update { it.copy(tahapZona = null) }
    }

    /**
     * Tahap terakhir selesai: catat ke riwayat render jalur BIASA
     * (SETUJU-2/RAB/kanvas downstream reuse utuh), tutup orkestrasi.
     */
    fun terapkanHasilTahapZona(bitmap: Bitmap) {
        val fotoLahan = ambilRenderTerakhir()?.fotoLahan ?: fotoLahanUntukRender()
        catatHasilRender(Uri.parse(fotoLahan), TEMPLATE_TAHAP_ZONA_UI, bitmap)
        _uiState.update { it.copy(tahapZona = null) }
    }

    fun hapusZonaTanam(zonaId: String) {
        _uiState.update { state ->
            state.copy(daftarZonaTanam = state.daftarZonaTanam.filterNot { it.id == zonaId })
        }
        // Lane 4: zona berubah = ringkasan ikut berubah (satu store).
        recalculateQuotation()
    }

    /**
     * Hitung RAB per zona memakai spacing dan harga katalog SNS. Tanaman luar
     * inventori (needsAdminQuote) dihitung 0 dan berlabel menunggu harga admin.
     */
    fun rabZonaItems(): List<RabZonaItem> = RabZonaCalculator.hitungSemua(
        zonas = _uiState.value.daftarZonaTanam,
        luasManualSqm = _uiState.value.yardAreaSqm,
        spacingCmResolver = { id -> repository.getPlantById(id)?.spacingCm },
        hargaSatuanResolver = { id ->
            val plant = repository.getPlantById(id)
            if (plant == null || plant.needsAdminQuote || plant.priceIdr <= 0L) 0L
            else plant.priceIdr
        }
    )

    /** Baris teks RAB berlabel per zona untuk proposal PDF. */
    fun rabZonaTeksUntukProposal(): List<String> =
        RabZonaCalculator.buildRabTeks(rabZonaItems())

    // ---- Fase A: kanvas hidup (toggle parallax sensor, persiapan 3D) ----

    fun toggleKanvasHidup() {
        _uiState.update { it.copy(kanvasHidupAktif = !it.kanvasHidupAktif) }
    }

    /**
     * Fase A: pastikan tanaman sementara dari prompt terdaftar di katalog
     * eksternal agar ikut quotation RAB berlabel (bukan hilang karena id
     * tak dikenal). Idempotent: id yang sudah ada tidak digandakan.
     */
    private fun pastikanKatalogSementara(plant: PlantItem) {
        if (repository.getPlantById(plant.id) == null) {
            repository.daftarkanTanamanLuarSementara(plant)
        }
    }

    /** Sourcing request: tulis ke Room bila SSOT tersedia, else in-memory lama. */
    private fun trackSourcingRequest(plant: PlantItem, qty: Int = 1, feedback: String? = null) {
        val repo = projectRepository
        val state = _uiState.value
        if (repo == null) {
            val req = repository.addSourcingRequest(
                species = plant,
                clientName = state.clientName,
                clientPhone = state.clientPhone,
                qty = qty
            )
            _uiState.update {
                it.copy(
                    sourcingRequests = repository.getSourcingRequests(),
                    lastCreatedSourcingRequest = req,
                    lastFeedbackMessage = feedback ?: it.lastFeedbackMessage
                )
            }
        } else {
            viewModelScope.launch {
                val req = runCatching {
                    repo.addSourcingRequest(plant, state.clientName, state.clientPhone, qty)
                }.getOrNull()
                _uiState.update {
                    it.copy(
                        lastCreatedSourcingRequest = req,
                        lastFeedbackMessage = feedback ?: it.lastFeedbackMessage
                    )
                }
            }
        }
    }

    // U3: gerbang persetujuan render-dulu. Kanvas 2.5D dan pendukungnya
    // terkunci sampai render ultrarealistik disetujui pengguna.
    private fun kanvasTerkunci(): Boolean = !_uiState.value.renderDisetujui

    private fun tolakAksiTerkunci(aksi: String) {
        _uiState.update {
            it.copy(lastFeedbackMessage = "$aksi tersedia setelah render disetujui di layar Render.")
        }
    }

    fun addPlantToCanvas(plant: PlantItem, customPhotoUri: String? = null) {
        if (kanvasTerkunci()) {
            tolakAksiTerkunci("Tambah tanaman")
            return
        }
        // Automatic Flagging Rule: External selections automatically log a Sourcing Request
        if (!plant.isInternalInventory || plant.needsAdminQuote) {
            trackSourcingRequest(
                plant,
                feedback = "Spesies '${plant.commonName}' ditambahkan ke desain 2.5D real photo."
            )
        }

        val newElement = PlacedElement(
            id = UUID.randomUUID().toString(),
            plant = plant,
            xRatio = 0.45f + (Math.random().toFloat() * 0.1f - 0.05f),
            yRatio = 0.60f + (Math.random().toFloat() * 0.1f - 0.05f),
            scale = if (plant.category == PlantCategory.TREE_POHON) 1.1f else 1.0f,
            zIndex = when (plant.category) {
                PlantCategory.GROUND_COVER -> 0
                PlantCategory.TREE_POHON, PlantCategory.PALM_BONSAI -> 1
                PlantCategory.SHRUB_PERDU -> 1
                PlantCategory.HARDSCAPE_LIGHTING -> 2
            },
            customPhotoUri = customPhotoUri
        )
        _uiState.update { state ->
            state.copy(
                placedElements = state.placedElements + newElement,
                selectedElementId = newElement.id,
                selectedIds = setOf(newElement.id),
                showPlantCatalogSheet = false
            )
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    fun selectElement(elementId: String?) {
        tulisSeleksi(if (elementId == null) emptySet() else setOf(elementId))
    }

    /** Tulis himpunan seleksi; tunggal selalu = pertama (kompatibel). */
    private fun tulisSeleksi(ids: Set<String>) {
        _uiState.update {
            it.copy(selectedIds = ids, selectedElementId = ids.firstOrNull())
        }
    }

    /**
     * Tambah/keluarkan [elementId] dari grup (tap saat mode grup).
     * Id tak dikenal diabaikan.
     */
    fun toggleTambahSeleksi(elementId: String) {
        if (_uiState.value.placedElements.none { it.id == elementId }) return
        val kini = _uiState.value.selectedIds
        tulisSeleksi(if (kini.contains(elementId)) kini - elementId else kini + elementId)
    }

    /** Nyalakan/matikan mode grup (tap = tambah vs tap = ganti). */
    fun setModeGrup(aktif: Boolean) {
        _uiState.update { it.copy(modeGrup = aktif) }
    }

    /** Bubar: kosongkan seleksi + matikan mode grup. */
    fun bubarSeleksi() {
        _uiState.update {
            it.copy(selectedIds = emptySet(), selectedElementId = null, modeGrup = false)
        }
    }

    /** Pilih seluruh elemen taman di kanvas sebagai satu grup. */
    fun pilihSemuaElemen() {
        val semuaIds = _uiState.value.placedElements.map { it.id }.toSet()
        if (semuaIds.isEmpty()) return
        _uiState.update {
            it.copy(
                selectedIds = semuaIds,
                selectedElementId = semuaIds.firstOrNull(),
                modeGrup = true,
                lastFeedbackMessage = "${semuaIds.size} tanaman dipilih bersama."
            )
        }
    }

    /**
     * Pindah grup: delta sama ke semua terpilih via jalur satuan
     * [updateElementPosition] (jepit + sirkulasi + kunci per elemen).
     */
    fun pindahGrup(dx: Float, dy: Float) {
        val ids = _uiState.value.selectedIds.toList()
        for (id in ids) {
            val el = _uiState.value.placedElements.find { it.id == id } ?: continue
            updateElementPosition(id, el.xRatio + dx, el.yRatio + dy)
        }
        persistDesignAsync()
    }

    /**
     * Ubah ukuran seluruh elemen terpilih yang tidak terkunci secara
     * proporsional menuju skala rata-rata [targetScale] (0.4f..2.8f).
     */
    fun skalaGrup(targetScale: Float) {
        val ids = _uiState.value.selectedIds
        if (ids.isEmpty()) return
        val terbuka = _uiState.value.placedElements.filter { ids.contains(it.id) && !it.isLocked }
        if (terbuka.isEmpty()) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Elemen terpilih terkunci. Buka kunci dulu untuk mengubah skala.")
            }
            return
        }
        val targetTerjepit = targetScale.coerceIn(0.4f, 2.8f)
        val rataKini = terbuka.map { it.scale }.average().toFloat().coerceAtLeast(0.1f)
        val faktor = targetTerjepit / rataKini
        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (ids.contains(el.id) && !el.isLocked) {
                    el.copy(scale = (el.scale * faktor).coerceIn(0.4f, 2.8f))
                } else el
            }
            state.copy(placedElements = updated)
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    /** Tambah/kurangi skala seluruh elemen terpilih yang tidak terkunci. */
    fun ubahSkalaGrupDelta(delta: Float) {
        val ids = _uiState.value.selectedIds
        if (ids.isEmpty()) return
        val terbuka = _uiState.value.placedElements.filter { ids.contains(it.id) && !it.isLocked }
        if (terbuka.isEmpty()) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Elemen terpilih terkunci. Buka kunci dulu untuk mengubah skala.")
            }
            return
        }
        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (ids.contains(el.id) && !el.isLocked) {
                    el.copy(scale = (el.scale + delta).coerceIn(0.4f, 2.8f))
                } else el
            }
            state.copy(placedElements = updated)
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    /** Hapus semua terpilih; RAB dihitung ulang; seleksi bubar. */
    fun hapusGrup() {
        val ids = _uiState.value.selectedIds
        if (ids.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                placedElements = state.placedElements.filterNot { ids.contains(it.id) },
                selectedIds = emptySet(),
                selectedElementId = null
            )
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    /** Kunci semua terpilih (deterministik, bukan toggle). */
    fun kunciGrup() {
        val ids = _uiState.value.selectedIds
        if (ids.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                placedElements = state.placedElements.map { el ->
                    if (ids.contains(el.id)) el.copy(isLocked = true) else el
                },
                lastFeedbackMessage = "${ids.size} elemen dikunci bersama."
            )
        }
        persistDesignAsync()
    }

    fun updateElementPosition(elementId: String, newXRatio: Float, newYRatio: Float) {
        // U3: elemen terkunci tidak bisa digeser; abaikan diam-diam agar
        // tiap frame drag tidak membanjiri umpan balik.
        val terkunci = _uiState.value.placedElements.any { it.id == elementId && it.isLocked }
        if (terkunci) return
        // Fase A: tolak penempatan yang menghalangi sirkulasi (tangga/pintu/jalur).
        val sirkulasi = AturanSirkulasi.validasiPenempatan(
            newXRatio, newYRatio, _uiState.value.daftarLaranganSirkulasi
        )
        if (sirkulasi is HasilSirkulasi.Ditolak) {
            _uiState.update { it.copy(lastFeedbackMessage = sirkulasi.alasan) }
            return
        }
        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (el.id == elementId) {
                    el.copy(
                        xRatio = newXRatio.coerceIn(0.05f, 0.95f),
                        yRatio = newYRatio.coerceIn(0.15f, 0.95f)
                    )
                } else el
            }
            state.copy(placedElements = updated)
        }
        persistDesignAsync()
    }

    fun updateElementScale(elementId: String, newScale: Float) {
        val terkunci = _uiState.value.placedElements.any { it.id == elementId && it.isLocked }
        if (terkunci) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Elemen terkunci. Buka kunci dulu untuk mengubah skala.")
            }
            return
        }
        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (el.id == elementId) {
                    el.copy(scale = newScale.coerceIn(0.4f, 2.8f))
                } else el
            }
            state.copy(placedElements = updated)
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    fun updateElementRotation(elementId: String, newRotation: Float) {
        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (el.id == elementId) {
                    el.copy(rotation = newRotation.coerceIn(0f, 360f))
                } else el
            }
            state.copy(placedElements = updated)
        }
        persistDesignAsync()
    }

    fun moveElementLayer(elementId: String, moveUp: Boolean) {
        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (el.id == elementId) {
                    val newZ = if (moveUp) (el.zIndex + 1).coerceAtMost(2) else (el.zIndex - 1).coerceAtLeast(0)
                    el.copy(zIndex = newZ)
                } else el
            }
            state.copy(placedElements = updated)
        }
        persistDesignAsync()
    }

    // U3: toggle kunci per elemen 2.5D. Elemen terkunci tidak bisa
    // digeser (drag diabaikan) maupun diubah skalanya sampai dibuka lagi.
    fun toggleElementLock(elementId: String) {
        var terkunciBaru = false
        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (el.id == elementId) {
                    terkunciBaru = !el.isLocked
                    el.copy(isLocked = terkunciBaru)
                } else el
            }
            val nama = state.placedElements.find { it.id == elementId }?.plant?.commonName
                ?: "Elemen"
            state.copy(
                placedElements = updated,
                lastFeedbackMessage = if (terkunciBaru) {
                    "$nama dikunci. Geser dan skala dinonaktifkan."
                } else {
                    "$nama dibuka. Geser dan skala aktif lagi."
                }
            )
        }
        persistDesignAsync()
    }

    fun replaceElement(
        elementId: String,
        newPlant: PlantItem,
        newCustomPhotoUri: String? = null
    ) {
        if (kanvasTerkunci()) {
            tolakAksiTerkunci("Ganti tanaman")
            return
        }
        if (!newPlant.isInternalInventory || newPlant.needsAdminQuote) {
            trackSourcingRequest(newPlant)
        }
        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (el.id == elementId) {
                    el.copy(plant = newPlant, customPhotoUri = newCustomPhotoUri)
                } else el
            }
            state.copy(
                placedElements = updated,
                showPlantCatalogSheet = false,
                lastFeedbackMessage = "Tanaman berhasil diganti dengan ${newPlant.commonName}."
            )
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    // ---- Ganti-AI (§3): konfirmasi + terap hasil inpainting ----

    /**
     * Buka dialog konfirmasi ganti-via-AI untuk [elementId] menjadi
     * [baru]. Tanpa efek bila elemen tak dikenal (panggil seimbang).
     */
    fun mintaGantiAi(elementId: String, baru: PlantItem) {
        val elemen = _uiState.value.placedElements.find { it.id == elementId }
            ?: return
        _uiState.update {
            it.copy(
                gantiAi = GantiAiUiState(
                    elementId = elementId,
                    namaA = elemen.plant.commonName,
                    baru = baru
                ),
                showPlantCatalogSheet = false
            )
        }
    }

    /** Tutup dialog ganti-via-AI tanpa aksi. */
    fun batalGantiAi() {
        _uiState.update { it.copy(gantiAi = null) }
    }

    /**
     * Terapkan hasil ganti-via-AI: elemen menjadi [baru] (jalur
     * [replaceElement] agar RAB ikut), bitmap komposit dicatat ke
     * riwayat render, dialog ditutup.
     */
    fun terapkanHasilGantiAi(elementId: String, baru: PlantItem, bitmap: Bitmap) {
        val elemen = _uiState.value.placedElements.find { it.id == elementId }
        val spriteUri = if (elemen != null && bitmap.width > 0 && bitmap.height > 0) {
            val kotakPx = MaskGanti.kotakDariElemen(
                elemen.xRatio,
                elemen.yRatio,
                elemen.scale,
                elemen.plant.category,
                bitmap.width,
                bitmap.height
            )
            val kotakRasio = KotakRasio(
                kiri = (kotakPx.kiri / bitmap.width).coerceIn(0f, 1f),
                atas = (kotakPx.atas / bitmap.height).coerceIn(0f, 1f),
                kanan = (kotakPx.kanan / bitmap.width).coerceIn(0f, 1f),
                bawah = (kotakPx.bawah / bitmap.height).coerceIn(0f, 1f)
            )
            potongDanSimpanSprite(bitmap, kotakRasio, "ganti")
        } else null
        replaceElement(elementId, baru, newCustomPhotoUri = spriteUri)
        val fotoLahan = ambilRenderTerakhir()?.fotoLahan ?: fotoLahanUntukRender()
        catatHasilRender(Uri.parse(fotoLahan), TEMPLATE_GANTI_UI, bitmap)
        _uiState.update { it.copy(gantiAi = null) }
    }

    // ---- Ganti via Chat Prompt (tunggal atau grup terpilih) ----

    /** Buka dialog ganti tanaman via chat prompt untuk satu atau banyak elemen. */
    fun bukaDialogGantiPrompt(elementIds: Set<String>) {
        val valid = elementIds.filter { id -> _uiState.value.placedElements.any { it.id == id } }.toSet()
        if (valid.isEmpty()) return
        _uiState.update {
            it.copy(
                gantiPromptTargetIds = valid,
                sedangGantiPrompt = false,
                showPlantCatalogSheet = false
            )
        }
    }

    /** Tutup dialog ganti via chat prompt. */
    fun tutupDialogGantiPrompt() {
        _uiState.update {
            it.copy(gantiPromptTargetIds = emptySet(), sedangGantiPrompt = false)
        }
    }

    /** Tandai proses AI inpainting untuk ganti prompt sedang berjalan/selesai. */
    fun setSedangGantiPrompt(aktif: Boolean) {
        _uiState.update { it.copy(sedangGantiPrompt = aktif) }
    }

    /**
     * Terapkan penggantian satu tanaman atau grup terpilih berdasarkan chat
     * prompt pengguna. Mengurai prompt menjadi tanaman katalog/tentatif AI,
     * memotong sprite 2.5D segar bila [hasilBitmap] tersedia, memperbarui
     * elemen kanvas (elemen terkunci dilewati), lalu menghitung ulang RAB.
     */
    fun terapkanGantiPrompt(
        targetIds: Set<String>,
        prompt: String,
        hasilBitmap: Bitmap? = null,
        tanamanTerurai: PlantItem? = null
    ): PlantItem? {
        if (kanvasTerkunci()) {
            tolakAksiTerkunci("Ganti tanaman via prompt")
            tutupDialogGantiPrompt()
            return null
        }
        val stateKini = _uiState.value
        val targetElemen = stateKini.placedElements.filter { targetIds.contains(it.id) }
        if (targetElemen.isEmpty()) {
            tutupDialogGantiPrompt()
            return null
        }
        val terbuka = targetElemen.filterNot { it.isLocked }
        if (terbuka.isEmpty()) {
            _uiState.update {
                it.copy(
                    gantiPromptTargetIds = emptySet(),
                    sedangGantiPrompt = false,
                    lastFeedbackMessage = "Elemen terpilih terkunci. Buka kunci dulu untuk mengganti tanaman."
                )
            }
            return null
        }
        val katalogLengkap = (stateKini.availablePlants + repository.getAllInternalPlants())
            .distinctBy { it.id }
        val baru = tanamanTerurai
            ?: com.snsnursery.landscapein.ui.canvas.PromptGantiTanamanHelper
                .uraiTanamanDariPrompt(prompt, katalogLengkap)
        if (baru == null) {
            _uiState.update {
                it.copy(
                    sedangGantiPrompt = false,
                    lastFeedbackMessage = "Tulis nama tanaman atau perintah ganti yang jelas."
                )
            }
            return null
        }
        if (!baru.isInternalInventory) {
            repository.upsertTanamanAi(baru)
        }
        if (!baru.isInternalInventory || baru.needsAdminQuote) {
            trackSourcingRequest(baru)
        }

        val spritePerId = mutableMapOf<String, String?>()
        if (hasilBitmap != null && hasilBitmap.width > 0 && hasilBitmap.height > 0) {
            for (el in terbuka) {
                val kotakPx = MaskGanti.kotakDariElemen(
                    el.xRatio,
                    el.yRatio,
                    el.scale,
                    el.plant.category,
                    hasilBitmap.width,
                    hasilBitmap.height
                )
                val kotakRasio = KotakRasio(
                    kiri = (kotakPx.kiri / hasilBitmap.width).coerceIn(0f, 1f),
                    atas = (kotakPx.atas / hasilBitmap.height).coerceIn(0f, 1f),
                    kanan = (kotakPx.kanan / hasilBitmap.width).coerceIn(0f, 1f),
                    bawah = (kotakPx.bawah / hasilBitmap.height).coerceIn(0f, 1f)
                )
                spritePerId[el.id] = potongDanSimpanSprite(hasilBitmap, kotakRasio, "prompt_ganti")
            }
        }

        val terbukaIds = terbuka.map { it.id }.toSet()
        val pesanSukses = if (terbukaIds.size == 1) {
            "Tanaman diganti menjadi ${baru.commonName} via prompt."
        } else {
            "${terbukaIds.size} tanaman grup diganti menjadi ${baru.commonName} via prompt."
        }

        _uiState.update { state ->
            val updated = state.placedElements.map { el ->
                if (terbukaIds.contains(el.id)) {
                    el.copy(
                        plant = baru,
                        customPhotoUri = spritePerId[el.id]
                    )
                } else el
            }
            state.copy(
                placedElements = updated,
                gantiPromptTargetIds = emptySet(),
                sedangGantiPrompt = false,
                lastFeedbackMessage = pesanSukses
            )
        }
        if (hasilBitmap != null) {
            val fotoLahan = ambilRenderTerakhir()?.fotoLahan ?: fotoLahanUntukRender()
            catatHasilRender(Uri.parse(fotoLahan), TEMPLATE_GANTI_UI, hasilBitmap)
        }
        persistDesignAsync()
        recalculateQuotation()
        return baru
    }

    fun removeElement(elementId: String) {
        _uiState.update { state ->
            state.copy(
                placedElements = state.placedElements.filterNot { it.id == elementId },
                selectedIds = state.selectedIds - elementId,
                selectedElementId = (state.selectedIds - elementId).firstOrNull()
                    ?: if (state.selectedElementId == elementId) null else state.selectedElementId
            )
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    fun clearCanvas() {
        _uiState.update { state ->
            state.copy(
                placedElements = emptyList(),
                selectedElementId = null,
                selectedIds = emptySet(),
                modeGrup = false,
                lastFeedbackMessage = "Kanvas bersih. Silakan tambahkan tanaman baru."
            )
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    // Style Matching & Palette Application
    fun applyStyleTemplate(template: GardenStyleTemplate) {
        if (kanvasTerkunci()) {
            tolakAksiTerkunci("Terapkan gaya")
            return
        }
        val recommendedPlants = template.recommendedPlantIds.mapNotNull { repository.getPlantById(it) }
        val groundCover = repository.getPlantById(template.defaultGroundCoverId)
            ?: repository.getAllInternalPlants().first()
        val focalTree = repository.getPlantById(template.defaultFocalTreeId)
            ?: repository.getAllInternalPlants()[2]
        val borderShrub = recommendedPlants.find { it.category == PlantCategory.SHRUB_PERDU }
            ?: repository.getAllInternalPlants()[4]
        val lightOrHardscape = recommendedPlants.find { it.category == PlantCategory.HARDSCAPE_LIGHTING }
            ?: repository.getAllInternalPlants().last()

        val newElements = listOf(
            PlacedElement(
                id = UUID.randomUUID().toString(),
                plant = groundCover,
                xRatio = 0.58f,
                yRatio = 0.68f,
                scale = 1.30f,
                zIndex = 0
            ),
            PlacedElement(
                id = UUID.randomUUID().toString(),
                plant = focalTree,
                xRatio = 0.25f,
                yRatio = 0.44f,
                scale = 1.15f,
                zIndex = 1
            ),
            PlacedElement(
                id = UUID.randomUUID().toString(),
                plant = borderShrub,
                xRatio = 0.80f,
                yRatio = 0.54f,
                scale = 0.95f,
                zIndex = 1
            ),
            PlacedElement(
                id = UUID.randomUUID().toString(),
                plant = lightOrHardscape,
                xRatio = 0.32f,
                yRatio = 0.72f,
                scale = 0.90f,
                zIndex = 2
            )
        )

        _uiState.update {
            it.copy(
                activeStyleTemplate = template,
                placedElements = newElements,
                selectedElementId = newElements.first().id,
                selectedIds = setOf(newElements.first().id),
                showStyleDialog = false,
                lastFeedbackMessage = "Gaya '${template.name}' berhasil diterapkan dengan palet tanaman terverifikasi."
            )
        }
        persistDesignAsync()
        recalculateQuotation()
    }

    // U3: kontrol siang/senja/malam dan musim hujan/kemarau dihapus.
    // Kanvas selalu memakai siang alami; perintah chat terkait hanya
    // dijawab dengan pesan penjelasan (lihat submitNaturalLanguagePrompt).

    /**
     * U3: terapkan palet template render ke kanvas 2.5D lalu setujui.
     * Dipanggil tombol "Setuju, buka kanvas 2.5D" setelah render sukses.
     * Fase A: id ikut-referensi membuka kanvas tanpa mengubah elemen
     * (desain mengikuti foto referensi).
     * Id asing dilewati (gate katalog sudah memblokirnya saat render), id
     * katalog ditempatkan satu elemen per spesies pada slot tetap.
     * @return true bila persetujuan tercatat (selalu true untuk template dikenal).
     */
    fun terapkanHasilRenderKeKanvas(
        templateId: String,
        jumlahTanaman: Map<String, Int> = emptyMap()
    ): Boolean {
        if (RenderStyleTemplates.isIkutReferensi(templateId)) {
            savedStateHandle[SS_APPROVED] = true
            _uiState.update {
                it.copy(
                    renderDisetujui = true,
                    tabAktif = TAB_KANVAS,
                    activeStyleTemplate = null,
                    lastFeedbackMessage = "Render disetujui mengikuti foto referensi. Kanvas 2.5D dibuka."
                )
            }
            persistDesignAsync()
            recalculateQuotation()
            return true
        }
        val template = com.snsnursery.landscapein.ai.render.RenderStyleTemplates.byId(templateId)
            ?: return false
        val slot = listOf(
            Triple(0.58f, 0.68f, 1.30f),
            Triple(0.25f, 0.44f, 1.15f),
            Triple(0.80f, 0.54f, 0.95f),
            Triple(0.32f, 0.72f, 0.90f),
            Triple(0.62f, 0.50f, 1.00f),
            Triple(0.45f, 0.60f, 1.00f)
        )
        val baru = template.paletTanamanIds.mapNotNull { id ->
            repository.getPlantById(id)
        }.mapIndexed { indeks, plant ->
            val (x, y, skala) = slot[indeks % slot.size]
            PlacedElement(
                id = UUID.randomUUID().toString(),
                plant = plant,
                xRatio = x,
                yRatio = y,
                scale = if (plant.category == PlantCategory.TREE_POHON) 1.15f else skala,
                zIndex = when (plant.category) {
                    PlantCategory.GROUND_COVER -> 0
                    PlantCategory.TREE_POHON, PlantCategory.PALM_BONSAI -> 1
                    PlantCategory.SHRUB_PERDU -> 1
                    PlantCategory.HARDSCAPE_LIGHTING -> 2
                }
            )
        }
        baru.filter { !it.plant.isInternalInventory || it.plant.needsAdminQuote }
            .forEach {
                trackSourcingRequest(
                    it.plant,
                    qty = jumlahTanaman[it.plant.id] ?: 1,
                    feedback = null
                )
            }
        savedStateHandle[SS_APPROVED] = true
        _uiState.update {
            it.copy(
                placedElements = baru,
                selectedElementId = baru.firstOrNull()?.id,
                selectedIds = baru.firstOrNull()?.let { setOf(it.id) } ?: emptySet(),
                activeStyleTemplate = null,
                renderDisetujui = true,
                tabAktif = TAB_KANVAS,
                lastFeedbackMessage = "Render disetujui. Kanvas 2.5D dibuka dengan ${baru.size} tanaman gaya ${template.namaIndonesia}."
            )
        }
        persistDesignAsync()
        recalculateQuotation()
        return true
    }

    /** U3: batalkan persetujuan (mis. pengguna menekan render ulang). */
    fun batalkanPersetujuanRender() {
        savedStateHandle[SS_APPROVED] = false
        _uiState.update {
            it.copy(
                renderDisetujui = false,
                lastFeedbackMessage = "Persetujuan dibatalkan. Render ulang untuk membuka kanvas."
            )
        }
    }

    /**
     * 0.5d — Tahap selesai dari STATE nyata, bukan posisi langkah.
     * 1 Foto = ada foto lahan; 2 Rancang = render disetujui;
     * 3 Wujudkan = ada desain berpenawaran.
     */
    fun tahapSelesai(nomorTahap: Int): Boolean {
        val s = _uiState.value
        return when (nomorTahap) {
            1 -> s.backgroundType != "kosong" &&
                (s.backgroundType != "custom" || s.customImageUri != null)
            2 -> s.renderDisetujui
            3 -> s.placedElements.isNotEmpty() && s.quotationSummary != null
            else -> false
        }
    }

    /** Fase 1: tab permanen menggantikan flag tampilkanChatUlang (dihapus). */

    /** Fase 1: kanvas hanya tersedia sesudah render disetujui. */
    fun tabTersedia(tab: Int): Boolean = when (tab) {
        TAB_KANVAS -> _uiState.value.renderDisetujui
        TAB_CHAT, TAB_KATALOG, TAB_INSPIRASI, TAB_PENAWARAN -> true
        else -> false
    }

    /**
     * U4: stepper tiga tahap hanya tampil di tab goal path (Chat,
     * Kanvas, Penawaran). Di Katalog/Inspirasi disembunyikan agar
     * tidak dobel dengan bottom bar 5 tab.
     */
    fun stepperTerlihatUntukTab(tab: Int): Boolean = when (tab) {
        TAB_CHAT, TAB_KANVAS, TAB_PENAWARAN -> true
        else -> false
    }

    /** Pilih tab; tab terkunci ditolak dengan pesan jujur (tak ada navigasi diam-diam). */
    fun pilihTab(tab: Int) {
        if (!tabTersedia(tab)) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Selesaikan render dulu untuk membuka kanvas 2.5D.")
            }
            return
        }
        _uiState.update { it.copy(tabAktif = tab) }
    }

    /** Back dari kanvas: pindah ke tab Chat, persetujuan dan desain utuh. */
    fun kembaliDariKanvas() {
        if (_uiState.value.tabAktif == TAB_KANVAS) {
            _uiState.update { it.copy(tabAktif = TAB_CHAT) }
        }
    }

    // ---- Chat terpadu: render inline di UiState (tahan pindah tab) ----

    /** Render AI selesai: catat template + naikkan nomor desain. */
    fun tandaiRenderInlineSukses(templateId: String) {
        savedStateHandle[SS_INLINE_STATUS] = "sukses"
        savedStateHandle[SS_INLINE_TEMPLATE] = templateId
        val nomor = (_uiState.value.nomorDesainInline + 1).coerceAtLeast(1)
        savedStateHandle[SS_INLINE_NOMOR] = nomor
        _uiState.update {
            it.copy(
                statusRenderInline = "sukses",
                templateHasilInline = templateId,
                nomorDesainInline = nomor,
                galatRenderInline = null
            )
        }
    }

    /** Render AI gagal: catat pesan jujur (tanpa karangan). */
    fun tandaiRenderInlineGagal(pesan: String) {
        savedStateHandle[SS_INLINE_STATUS] = "gagal"
        savedStateHandle[SS_INLINE_GALAT] = pesan
        _uiState.update {
            it.copy(statusRenderInline = "gagal", galatRenderInline = pesan)
        }
    }

    /** Kuota render habis: tanpa tombol render ulang (isi ulang dari luar). */
    fun tandaiRenderInlineKuota(pesan: String) {
        savedStateHandle[SS_INLINE_STATUS] = "kuota"
        savedStateHandle[SS_INLINE_GALAT] = pesan
        _uiState.update {
            it.copy(statusRenderInline = "kuota", galatRenderInline = pesan)
        }
    }

    /** Setujui render inline (SETUJU-1 di bubble chat). */
    fun setujuiRenderInline() {
        savedStateHandle[SS_INLINE_SETUJU] = true
        _uiState.update { it.copy(renderInlineDisetujui = true) }
    }

    /** Batalkan/ulang render inline (kembali ke belum disetujui). */
    fun batalkanRenderInline() {
        savedStateHandle[SS_INLINE_SETUJU] = false
        _uiState.update { it.copy(renderInlineDisetujui = false) }
    }

    /**
     * Kembalikan status inline ke idle: dipanggil saat foto lahan diganti
     * agar nomor desain dan lencana basi tidak menempel pada foto baru.
     */
    fun resetRenderInline() {
        savedStateHandle[SS_INLINE_STATUS] = "idle"
        savedStateHandle[SS_INLINE_TEMPLATE] = null
        savedStateHandle[SS_INLINE_SETUJU] = false
        savedStateHandle[SS_INLINE_NOMOR] = 0
        savedStateHandle[SS_INLINE_GALAT] = null
        _uiState.update {
            it.copy(
                statusRenderInline = "idle",
                templateHasilInline = null,
                renderInlineDisetujui = false,
                nomorDesainInline = 0,
                galatRenderInline = null
            )
        }
    }

    /**
     * Reset chat saat ganti/baru proyek: inline idle, approval lama
     * dicabut, turns render + kartu SETUJU-2 + kunci kebutuhan dibersihkan.
     * Draf komposer ikut dikosongkan agar teks/template/referensi proyek
     * lama tidak terbawa; recalculateQuotation mengisi ulang tampilan.
     * Seleksi grup ikut dibubarkan agar sorotan kanvas proyek lama tidak
     * menempel pada elemen proyek baru yang ber-id sama.
     * Tampilan kuotasi ikut dibersihkan (ringkasan, nomor proposal,
     * lampiran render); recalculateQuotation yang sudah ada mengisi ulang
     * dari kanvas proyek baru, jadi tanpa logika hitung ganda di sini.
     * Overlay ikut ditutup (tahapZona, gantiAi) agar dialog orkestrasi
     * proyek lama tidak mengambang di atas kanvas proyek baru.
     * Proyek baru mulai dari chat kosong; riwayat proyek lama tidak
     * terbawa (turns per proyek di Room belum dihidrasi ke UiState).
     */
    /**
     * Reset chat saat ganti proyek. [simpanSesi] = tulis sesi yang sedang
     * berjalan ke lingkupnya dulu; [hapusBerkasRiwayat] = hapus berkas
     * PNG/metadata lingkup AKTIF. Ganti proyek memakai (false, false) agar
     * riwayat proyek lain utuh; reset eksplisit memakai default (true, true).
     */
    fun resetChatUntukProyek(simpanSesi: Boolean = true, hapusBerkasRiwayat: Boolean = true) {
        savedStateHandle[SS_APPROVED] = false
        resetRenderInline()
        _uiState.update {
            it.copy(
                keinginanChat = "",
                templateTerpilihId = null,
                referensiUri = null,
                selectedIds = emptySet(),
                selectedElementId = null,
                modeGrup = false,
                quotationSummary = null,
                proposalNumber = "",
                renderLampiranUri = null,
                tahapZona = null,
                gantiAi = null,
                renderDisetujui = false,
                riwayatRender = emptyList(),
                identifikasi = emptyList(),
                identifikasiDikecualikan = emptySet(),
                identifikasiTerkunci = null,
                identifikasiBerjalan = false,
                tampilkanDialogSetuju2 = false
            )
        }
        if (hapusBerkasRiwayat) {
            runCatching { pngAktif()?.hapusSemua() }
            runCatching { histAktif()?.hapus() }
        }
        recalculateQuotation()
        if (simpanSesi) persistSession()
    }

    /**
     * Fase 2 OTOMATIS: dipanggil setiap render disetujui (SETUJU-1).
     * Tanpa foto = jalur template lama. Dengan foto = identifikasi AI;
     * kosong/gagal = fallback jalur template agar tetap bisa lanjut offline.
     */
    suspend fun setujuiDanIdentifikasi(
        gambarBase64: String?,
        templateId: String,
        jumlah: Map<String, Int>,
        identifikasi: (suspend (String) -> List<IdentifikasiCocok.HasilCocok>)? = null
    ) {
        if (gambarBase64.isNullOrBlank()) {
            terapkanHasilRenderKeKanvas(templateId, jumlah)
            return
        }
        val panggil: suspend (String) -> List<IdentifikasiCocok.HasilCocok> =
            identifikasi ?: { b64 -> identifikasiViaAsisten(b64) }
        val hasil = try {
            panggil(gambarBase64)
        } catch (e: Exception) {
            emptyList<IdentifikasiCocok.HasilCocok>()
        }
        if (hasil.isEmpty()) {
            terapkanHasilRenderKeKanvas(templateId, jumlah)
            return
        }
        terimaIdentifikasi(hasil)
    }

    /**
     * Fase 2 wiring: buka kanvas lewat identifikasi bila ada bitmap
     * render terakhir; tanpa bitmap (atau encode gagal) langsung jalur
     * template lama. Injektor identifikasi hanya untuk uji agar tanpa
     * jaringan; produksi memakai asisten AI + kunci dev.
     */
    suspend fun bukaKanvasDenganIdentifikasi(
        templateId: String,
        jumlah: Map<String, Int>,
        identifikasi: (suspend (String) -> List<IdentifikasiCocok.HasilCocok>)? = null
    ) {
        val bitmap = ambilRenderTerakhir()?.bitmap
        if (bitmap == null) {
            terapkanHasilRenderKeKanvas(templateId, jumlah)
            return
        }
        val b64 = runCatching {
            CodecGambar().bitmapKeJpegBase64(bitmap)
        }.getOrNull().orEmpty()
        if (b64.isBlank()) {
            terapkanHasilRenderKeKanvas(templateId, jumlah)
            return
        }
        setujuiDanIdentifikasi(b64, templateId, jumlah, identifikasi)
    }

    /**
     * Identifikasi AI atas render terakhir, dipicu tombol Setuju di chat.
     * Tanpa bitmap = diam (panel tetap estimasi template); kosong/gagal =
     * pesan jujur tanpa dialog. Hasil basi dibuang bila render baru masuk
     * saat AI dipanggil. Tidak pernah membuka kanvas.
     */
    suspend fun identifikasiPascaSetuju(
        identifikasi: (suspend (String) -> List<IdentifikasiCocok.HasilCocok>)? = null
    ) {
        val turnAwal = ambilRenderTerakhir()
        val bitmap = turnAwal?.bitmap ?: return
        val b64 = runCatching {
            CodecGambar().bitmapKeJpegBase64(bitmap)
        }.getOrNull().orEmpty()
        if (b64.isBlank()) return
        _uiState.update { it.copy(identifikasiBerjalan = true) }
        try {
            val panggil: suspend (String) -> List<IdentifikasiCocok.HasilCocok> =
                identifikasi ?: { b -> identifikasiViaAsisten(b) }
            val hasil = try {
                panggil(b64)
            } catch (e: Exception) {
                emptyList<IdentifikasiCocok.HasilCocok>()
            }
            if (ambilRenderTerakhir() !== turnAwal) return
            terimaIdentifikasi(hasil)
        } finally {
            _uiState.update { it.copy(identifikasiBerjalan = false) }
        }
    }

    /**
     * Lihat 2.5D dari chat: kunci ada = terapkan identifikasi langsung
     * tanpa panggil AI; AI berjalan = pesan tunggu; tanpa kunci = jalur
     * identifikasi-kanvas lama (AI lalu dialog, atau fallback template).
     */
    suspend fun bukaKanvasDariChat(
        templateId: String,
        jumlah: Map<String, Int>,
        identifikasi: (suspend (String) -> List<IdentifikasiCocok.HasilCocok>)? = null
    ) {
        val s = _uiState.value
        if (s.identifikasiBerjalan) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "AI sedang mengidentifikasi tanaman. Tunggu sebentar lalu ketuk Lihat 2.5D lagi.")
            }
            return
        }
        if (s.identifikasiTerkunci != null) {
            terapkanHasilIdentifikasi()
            return
        }
        bukaKanvasDenganIdentifikasi(templateId, jumlah, identifikasi)
    }

    /**
     * Fase 2 SETUJU-2 — terima hasil identifikasi pasca-render.
     * Daftar kosong = tak ada yang dikenali: dialog tidak dibuka, beri pesan jujur.
     */
    fun terimaIdentifikasi(hasil: List<IdentifikasiCocok.HasilCocok>) {
        if (hasil.isEmpty()) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Tidak ada tanaman yang dikenali. Coba foto lebih dekat atau tambah cahaya.")
            }
            return
        }
        hasil.forEach { item ->
            if (!item.plant.isInternalInventory) {
                repository.upsertTanamanAi(item.plant)
            }
        }
        _uiState.update {
            it.copy(
                identifikasi = hasil,
                identifikasiDikecualikan = emptySet(),
                // U5: daftar baru = jumlah manual bersih.
                identifikasiJumlah = emptyMap(),
                tampilkanDialogSetuju2 = true
            )
        }
    }

    /** Coret item dari daftar (indeks posisi, bukan id). */
    fun alihkanSertakan(indeks: Int) {
        // Lane 4: satu reducer untuk dialog + kartu.
        val sesudah = com.snsnursery.landscapein.ui.approval.SetujuDuaStateMachine.reduce(
            keSetujuDuaState(), com.snsnursery.landscapein.ui.approval.SetujuDuaEvent.Alihkan(indeks)
        )
        terapkanSetujuDuaState(sesudah)
    }

    /** U5: jumlah manual baris identifikasi (dijepit 1..99). */
    fun jumlahIdentifikasi(indeks: Int): Int =
        com.snsnursery.landscapein.ui.approval.SetujuDuaStateMachine
            .jumlahUntuk(keSetujuDuaState(), indeks)

    /** U5: ubah jumlah baris identifikasi. */
    fun setJumlahIdentifikasi(indeks: Int, jumlah: Int) {
        val sesudah = com.snsnursery.landscapein.ui.approval.SetujuDuaStateMachine.reduce(
            keSetujuDuaState(),
            com.snsnursery.landscapein.ui.approval.SetujuDuaEvent.UbahJumlah(indeks, jumlah)
        )
        terapkanSetujuDuaState(sesudah)
    }

    /** U5: ganti spesies satu baris identifikasi dari katalog. */
    fun gantiSpesiesIdentifikasi(indeks: Int, baru: com.snsnursery.landscapein.data.model.PlantItem) {
        val sesudah = com.snsnursery.landscapein.ui.approval.SetujuDuaStateMachine.reduce(
            keSetujuDuaState(),
            com.snsnursery.landscapein.ui.approval.SetujuDuaEvent.GantiSpesies(indeks, baru)
        )
        terapkanSetujuDuaState(sesudah)
    }

    /**
     * Estimasi total item yang disertakan.
     * U3 revisi + U5: harga cache bukan final (ditandai pending di UI),
     * dikali jumlah manual per baris agar konsisten dengan RAB.
     * Lane 4: dihitung satu mesin hitung milik dialog + kartu.
     */
    fun estimasiIdentifikasi(): Long =
        com.snsnursery.landscapein.ui.approval.SetujuDuaStateMachine
            .estimasi(keSetujuDuaState())

    /**
     * U3 revisi: true bila ada baris tersertakan yang harganya menunggu
     * (eksternal needsAdminQuote atau priceIdr kosong). Harga katalog
     * menunggu update pemilik; kartu/dialog bertanda pending.
     */
    fun adaHargaPending(): Boolean =
        com.snsnursery.landscapein.ui.approval.SetujuDuaStateMachine
            .hargaPending(keSetujuDuaState())

    /** Potret UiState identifikasi sebagai state satu mesin hitung. */
    private fun keSetujuDuaState(): com.snsnursery.landscapein.ui.approval.SetujuDuaState {
        val s = _uiState.value
        return com.snsnursery.landscapein.ui.approval.SetujuDuaState(
            daftar = s.identifikasi,
            dikecualikan = s.identifikasiDikecualikan,
            jumlahManual = s.identifikasiJumlah,
            luasSqm = s.luasKalkulasiSqm,
            disetujui = s.identifikasiTerkunci != null
        )
    }

    /** Tulis kembali hasil reducer tanpa menyentuh bendera dialog/terkunci. */
    private fun terapkanSetujuDuaState(
        sesudah: com.snsnursery.landscapein.ui.approval.SetujuDuaState
    ) {
        _uiState.update { s ->
            s.copy(
                identifikasi = sesudah.daftar,
                identifikasiDikecualikan = sesudah.dikecualikan,
                identifikasiJumlah = sesudah.jumlahManual
            )
        }
    }

    private fun hitungPetaIdentifikasiTerkunci(s: LandscapeUiState): Map<String, Int> {
        // Lane 4: satu mesin hitung jumlah terkunci untuk dialog + kartu.
        return com.snsnursery.landscapein.ui.approval.SetujuDuaStateMachine.petaJumlah(
            com.snsnursery.landscapein.ui.approval.SetujuDuaState(
                daftar = s.identifikasi,
                dikecualikan = s.identifikasiDikecualikan,
                jumlahManual = s.identifikasiJumlah,
                luasSqm = s.luasKalkulasiSqm
            )
        )
    }

    /**
     * Setuju: tutup dialog, kunci peta id -> jumlah item yang disertakan
     * sebagai satu sumber kebenaran panel kebutuhan + RAB, kembalikan peta.
     */
    fun konfirmasiIdentifikasi(): Map<String, Int> {
        val jumlah = hitungPetaIdentifikasiTerkunci(_uiState.value)
        _uiState.update { it.copy(tampilkanDialogSetuju2 = false, identifikasiTerkunci = jumlah) }
        recalculateQuotation()
        return jumlah
    }

    /** Batal: tutup dialog tanpa mengubah daftar, coretan, atau hitungan. */
    fun batalkanDialogSetuju2() {
        _uiState.update { it.copy(tampilkanDialogSetuju2 = false) }
    }

    /** Panggil asisten AI dengan kunci BuildConfig; kosong bila tanpa kunci. */
    suspend fun identifikasiViaAsisten(
        gambarBase64: String,
        mimeType: String = "image/jpeg",
        model: String = com.snsnursery.landscapein.ai.IdentifikasiVision.MODEL_IDENTIFIKASI
    ): List<IdentifikasiCocok.HasilCocok> {
        val kunci = runCatching { BuildConfig.GEMINI_API_KEY }.getOrDefault("")
        if (kunci.isBlank()) return emptyList()
        return aiAssistant.identifikasiTanaman(gambarBase64, mimeType, kunci, model)
    }

    private fun potongDanSimpanSprite(
        renderBitmap: Bitmap?,
        kotak: KotakRasio,
        prefix: String
    ): String? {
        if (renderBitmap == null) return null
        val pngStore = pngAktif() ?: return null
        val sprite = CropRenderSprite.potongSpriteDenganTepiHalus(renderBitmap, kotak)
            ?: return null
        val nama = "sprite_${prefix}_${UUID.randomUUID().toString().take(8)}.png"
        return pngStore.simpanSprite(nama, sprite)
    }

    private fun potongDanSimpanSpriteBbox(
        renderBitmap: Bitmap?,
        bbox: IdentifikasiCocok.Bbox?,
        prefix: String
    ): String? {
        val b = bbox ?: return null
        return potongDanSimpanSprite(
            renderBitmap,
            CropRenderSprite.kotakDariBbox(b.xMin, b.yMin, b.xMax, b.yMax),
            prefix
        )
    }

    private fun bangunElemenDariIdentifikasi(s: LandscapeUiState): Pair<List<PlacedElement>, Map<Int, String>> {
        val renderBitmap = ambilRenderTerakhir()?.bitmap
        val dipakaiDenganIndeks = s.identifikasi.mapIndexedNotNull { i, h ->
            if (i in s.identifikasiDikecualikan) null else (i to h)
        }
        val dipakai = dipakaiDenganIndeks.map { it.second }
        val slot = listOf(
            Triple(0.58f, 0.68f, 1.0f),
            Triple(0.25f, 0.44f, 1.0f),
            Triple(0.80f, 0.54f, 1.0f),
            Triple(0.32f, 0.72f, 1.0f),
            Triple(0.62f, 0.60f, 1.0f),
            Triple(0.45f, 0.50f, 1.0f)
        )
        val penempatan = com.snsnursery.landscapein.ui.ai.PenempatanBbox.tempatkan(
            dipakai.map {
                com.snsnursery.landscapein.ui.ai.PenempatanBbox.Masukan(it.plant.category, it.bbox)
            }
        )
        val idPertamaPerIndeksAsli = mutableMapOf<Int, String>()
        val baru = dipakaiDenganIndeks.flatMapIndexed { indeks, (origIdx, h) ->
            val box = h.bbox
            val spriteUri = potongDanSimpanSpriteBbox(renderBitmap, box, "ai_$origIdx")
            val manualQty = s.identifikasiJumlah[origIdx]
            if (h.klaster && box != null) {
                val jumlah = manualQty ?: IsiKlaster.hitungJumlah(box, s.luasKalkulasiSqm, h.plant.spacingCm)
                IsiKlaster.ubin(box, jumlah, h.plant.category).mapIndexed { k, t ->
                    val elId = UUID.randomUUID().toString()
                    if (k == 0) idPertamaPerIndeksAsli[origIdx] = elId
                    PlacedElement(
                        id = elId,
                        plant = h.plant,
                        xRatio = t.xRatio,
                        yRatio = t.yRatio,
                        scale = t.scale,
                        zIndex = t.zIndex,
                        customPhotoUri = spriteUri
                    )
                }
            } else {
                val pb = penempatan[indeks]
                val (baseX, baseY, baseScale, baseZ) = if (pb != null) {
                    listOf(pb.xRatio, pb.yRatio, pb.scale, pb.zIndex.toFloat())
                } else {
                    val (x, y, skala) = slot[indeks % slot.size]
                    val adjustedScale = if (h.plant.category == PlantCategory.TREE_POHON) skala * 1.15f else skala
                    val z = if (h.plant.category == PlantCategory.GROUND_COVER) 0f else 1f
                    listOf(x, y, adjustedScale, z)
                }
                val qty = (manualQty ?: 1).coerceIn(1, 20)
                (0 until qty).map { k ->
                    val elId = UUID.randomUUID().toString()
                    if (k == 0) idPertamaPerIndeksAsli[origIdx] = elId
                    PlacedElement(
                        id = elId,
                        plant = h.plant,
                        xRatio = if (k == 0) baseX else (baseX + 0.04f * k).coerceIn(0.12f, 0.88f),
                        yRatio = baseY,
                        scale = baseScale,
                        zIndex = baseZ.toInt(),
                        customPhotoUri = spriteUri
                    )
                }
            }
        }
        return baru to idPertamaPerIndeksAsli
    }

    /**
     * SETUJU-2 dikonfirmasi: bangun objek 2.5D dari identifikasi yang
     * disertakan (bukan dari palet template), buka kanvas.
     */
    fun terapkanHasilIdentifikasi() {
        val s = _uiState.value
        val dipakaiDenganIndeks = s.identifikasi.mapIndexedNotNull { i, h ->
            if (i in s.identifikasiDikecualikan) null else (i to h)
        }
        dipakaiDenganIndeks.forEach { (_, item) ->
            if (!item.plant.isInternalInventory) {
                repository.upsertTanamanAi(item.plant)
            }
        }
        // T1-d: item luar-katalog yang belum ada estimasi harga masuk antrean sourcing.
        dipakaiDenganIndeks.groupBy { (_, item) -> item.plant.id }.forEach { (_, entries) ->
            val plant = entries.first().second.plant
            if (!plant.isInternalInventory) {
                val totalQty = entries.sumOf { (origIdx, _) -> s.identifikasiJumlah[origIdx] ?: 1 }
                trackSourcingRequest(plant, qty = totalQty, feedback = null)
            }
        }
        val (baru, _) = bangunElemenDariIdentifikasi(s)
        _uiState.update {
            it.copy(
                placedElements = baru,
                renderDisetujui = true,
                tabAktif = TAB_KANVAS,
                tampilkanDialogSetuju2 = false
            )
        }
        persistSession()
        recalculateQuotation()
    }

    /**
     * Seam khusus uji: setujui render tanpa template (produksi memakai
     * terapkanHasilRenderKeKanvas). Jangan dipakai di UI produksi.
     */
    fun setujuiRenderUntukUji() {
        _uiState.update { it.copy(renderDisetujui = true) }
    }

    fun setSunAngle(deg: Float) {
        _uiState.update { it.copy(sunAngleDeg = deg) }
    }

    fun setPerspectiveTilt(tilt: Float) {
        _uiState.update { it.copy(perspectiveTilt = tilt.coerceIn(0.5f, 1.8f)) }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showPerspectiveGrid = !it.showPerspectiveGrid) }
    }

    fun updateClientDetails(name: String, phone: String, address: String, notes: String) {
        _uiState.update {
            it.copy(
                clientName = name,
                clientPhone = phone,
                projectAddress = address,
                clientNotes = notes
            )
        }
    }

    fun filterCatalog(
        category: PlantCategory? = null,
        climate: ClimateFilter? = null,
        environment: EnvironmentType? = null,
        query: String? = null,
        clearCategory: Boolean = false,
        clearEnvironment: Boolean = false
    ) {
        _uiState.update { state ->
            val cat = if (clearCategory) null else (category ?: state.selectedCategory)
            val clim = climate ?: state.activeClimateFilter
            val env = if (clearEnvironment) null else (environment ?: state.activeEnvironmentFilter)
            val q = query ?: state.catalogSearchQuery
            val filtered = runCatching {
                repository.filterPlants(
                    isInternalOnly = state.isInternalCatalogMode,
                    category = cat,
                    climateFilter = clim,
                    environmentFilter = env,
                    searchQuery = q
                )
            }
            state.copy(
                selectedCategory = cat,
                activeClimateFilter = clim,
                activeEnvironmentFilter = env,
                catalogSearchQuery = q,
                availablePlants = filtered.getOrElse { state.availablePlants },
                catalogError = filtered.exceptionOrNull()?.let {
                    "Katalog gagal dimuat. Periksa filter lalu coba lagi."
                }
            )
        }
    }

    fun resetCatalogFilters() {
        _uiState.update { state ->
            val filtered = runCatching {
                repository.filterPlants(
                    isInternalOnly = state.isInternalCatalogMode,
                    category = null,
                    climateFilter = ClimateFilter.ALL,
                    environmentFilter = null,
                    searchQuery = ""
                )
            }
            state.copy(
                selectedCategory = null,
                activeClimateFilter = ClimateFilter.ALL,
                activeEnvironmentFilter = null,
                catalogSearchQuery = "",
                availablePlants = filtered.getOrElse { state.availablePlants },
                catalogError = filtered.exceptionOrNull()?.let {
                    "Katalog gagal dimuat. Periksa filter lalu coba lagi."
                }
            )
        }
    }

    /** Muat ulang katalog dari repositori (dipakai tombol Coba lagi). */
    fun retryCatalog() {
        _uiState.update { it.copy(isCatalogLoading = true, catalogError = null) }
        viewModelScope.launch {
            val state = _uiState.value
            val result = runCatching {
                repository.filterPlants(
                    isInternalOnly = state.isInternalCatalogMode,
                    category = state.selectedCategory,
                    climateFilter = state.activeClimateFilter,
                    environmentFilter = state.activeEnvironmentFilter,
                    searchQuery = state.catalogSearchQuery
                )
            }
            _uiState.update {
                it.copy(
                    isCatalogLoading = false,
                    availablePlants = result.getOrElse { state.availablePlants },
                    catalogError = result.exceptionOrNull()?.let {
                        "Katalog gagal dimuat. Periksa koneksi data lalu coba lagi."
                    }
                )
            }
        }
    }

    /** Muat ulang galeri komunitas dari repositori (dipakai tombol Coba lagi). */
    fun retryCommunity() {
        _uiState.update { it.copy(isCommunityLoading = true, communityError = null) }
        viewModelScope.launch {
            val result = runCatching { repository.getCommunityPosts() }
            _uiState.update {
                it.copy(
                    isCommunityLoading = false,
                    communityPosts = result.getOrNull() ?: it.communityPosts,
                    communityError = result.exceptionOrNull()?.let {
                        "Galeri gagal dimuat. Coba lagi dalam beberapa saat."
                    }
                )
            }
        }
    }

    /** Hitung ulang ringkasan biaya (dipakai tombol Muat ulang saat ringkasan kosong). */
    fun refreshQuotation() {
        recalculateQuotation()
    }

    fun toggleInstallationLabor(enabled: Boolean) {
        savedStateHandle[SS_LABOR] = enabled
        _uiState.update { it.copy(includeInstallationLabor = enabled) }
        persistPrefsAsync()
        recalculateQuotation()
    }

    fun toggleSoilCompost(enabled: Boolean) {
        savedStateHandle[SS_SOIL] = enabled
        _uiState.update { it.copy(includeSoilCompost = enabled) }
        persistPrefsAsync()
        recalculateQuotation()
    }

    fun toggleDrainageLayer(enabled: Boolean) {
        savedStateHandle[SS_DRAINAGE] = enabled
        _uiState.update { it.copy(includeDrainageLayer = enabled) }
        persistPrefsAsync()
        recalculateQuotation()
    }

    private fun recalculateQuotation() {
        val state = _uiState.value
        val summary = repository.calculateQuotation(
            placedElements = state.placedElements,
            // U5: area tanam yang ditandai menggantikan input manual bila ada.
            areaSqm = state.luasKalkulasiSqm,
            includeInstallation = state.includeInstallationLabor,
            includeSoilCompost = state.includeSoilCompost,
            includeDrainage = state.includeDrainageLayer,
            tenantMarginMultiplier = state.tenantMarginMultiplier,
            extraGroupedCounts = state.identifikasiTerkunci ?: emptyMap(),
            plantFallbackLookup = { id -> state.identifikasi.firstOrNull { it.plant.id == id }?.plant },
            // Lane 4: RAB zona polygon masuk grandTotal satu store.
            zoneItems = rabZonaItems()
        )
        _uiState.update { it.copy(quotationSummary = summary) }
    }

    // Community Interaction (Safe: Reactions & Pre-Approved Comments Only)
    fun reactToPost(postId: String, reaction: String) {
        repository.reactToCommunityPost(postId, reaction)
        _uiState.update { it.copy(communityPosts = repository.getCommunityPosts()) }
    }

    fun addCannedCommentToPost(postId: String, comment: String) {
        repository.addPreApprovedComment(postId, comment)
        _uiState.update {
            it.copy(
                communityPosts = repository.getCommunityPosts(),
                lastFeedbackMessage = "Komentar apresiasi terkirim."
            )
        }
    }

    // Admin Sourcing Fulfill
    fun fulfillSourcingRequest(requestId: String, quotedPrice: Long) {
        val repo = projectRepository
        if (repo == null) {
            repository.updateSourcingRequestStatus(
                requestId = requestId,
                newStatus = "DISETUJUI_DENGAN_HARGA",
                quotedPrice = quotedPrice
            )
                _uiState.update {
                    it.copy(
                        sourcingRequests = repository.getSourcingRequests(),
                        lastFeedbackMessage = "Permintaan $requestId telah diberi penawaran harga Rp ${String.format("%,d", quotedPrice)}."
                    )
                }
                recalculateQuotation()
            } else {
                viewModelScope.launch {
                    runCatching {
                        repo.updateSourcingStatus(requestId, "DISETUJUI_DENGAN_HARGA", quotedPrice)
                    }
                    _uiState.update {
                        it.copy(
                            lastFeedbackMessage = "Permintaan $requestId telah diberi penawaran harga Rp ${String.format("%,d", quotedPrice)}."
                        )
                    }
                    recalculateQuotation()
                }
            }
        }

    fun updateInternalPrice(plantId: String, newPrice: Long, newStock: Int) {
        repository.updateInternalPrice(plantId, newPrice, newStock)
        projectRepository?.let { repo ->
            viewModelScope.launch { runCatching { repo.refreshCatalogCache() } }
        }
        _uiState.update {
            it.copy(
                availablePlants = repository.getAllInternalPlants(),
                lastFeedbackMessage = "Harga dan stok katalog berhasil diperbarui."
            )
        }
        recalculateQuotation()
    }

    // Analisis lahan berbasis aturan kebun (pencocokan kata kunci + data katalog).
    fun runGeminiSiteAnalysis() {
        _uiState.update { it.copy(isAiAnalyzing = true, showAiDialog = true, analysisError = null) }
        viewModelScope.launch {
            val result = runCatching {
                aiAssistant.analyzeYardPhoto(
                    yardType = _uiState.value.backgroundType,
                    areaSqm = _uiState.value.luasKalkulasiSqm
                )
            }
            _uiState.update {
                it.copy(
                    isAiAnalyzing = false,
                    aiAnalysisResult = result.getOrNull() ?: it.aiAnalysisResult,
                    analysisError = result.exceptionOrNull()?.let {
                        "Saran gagal disiapkan. Coba lagi dalam beberapa saat."
                    }
                )
            }
        }
    }

    fun clearAnalysisError() {
        _uiState.update { it.copy(analysisError = null) }
    }

    fun submitNaturalLanguagePrompt(commandText: String) {
        if (commandText.isBlank()) return
        val currentlySelected = _uiState.value.placedElements
            .find { it.id == _uiState.value.selectedElementId }?.plant

        val result = aiAssistant.processNaturalLanguageCommand(commandText, currentlySelected)
        when (result) {
            is CommandActionResult.ReplaceElement -> {
                pastikanKatalogSementara(result.newPlant)
                val targetElement = _uiState.value.placedElements.find { it.plant.id == result.targetPlantId }
                    ?: _uiState.value.placedElements.firstOrNull()
                if (targetElement != null) {
                    replaceElement(targetElement.id, result.newPlant)
                } else {
                    addPlantToCanvas(result.newPlant)
                }
            }
            is CommandActionResult.AddElement -> {
                // Fase A: tanaman luar inventori dari prompt didaftarkan dulu
                // agar ikut RAB berlabel (bukan hilang saat quotation).
                pastikanKatalogSementara(result.plant)
                addPlantToCanvas(result.plant)
                _uiState.update { it.copy(lastFeedbackMessage = "Ditambahkan: ${result.plant.commonName}") }
            }
            is CommandActionResult.ChangeTimeOfDay -> {
                _uiState.update { it.copy(lastFeedbackMessage = "Kanvas selalu memakai siang alami. Hasil malam hari bisa dilihat pada gambar render.") }
            }
            is CommandActionResult.ChangeSeason -> {
                _uiState.update { it.copy(lastFeedbackMessage = "Kanvas selalu memakai kondisi hijau subur. Pilihan musim dihapus agar layar sederhana.") }
            }
            is CommandActionResult.UpdateArea -> {
                setYardAreaSqm(result.newAreaSqm)
                _uiState.update { it.copy(lastFeedbackMessage = "Luas lahan diperbarui menjadi ${result.newAreaSqm} m²") }
            }
            is CommandActionResult.ClearCanvas -> {
                clearCanvas()
            }
            is CommandActionResult.GeneralResponse -> {
                _uiState.update { it.copy(lastFeedbackMessage = result.message) }
            }
        }
    }

    /**
     * Asesmen-3: laporkan model mati dari health-check start.
     * Semua hidup = diam (tanpa pesan).
     */
    fun laporkanModelMati(hasil: Map<String, Boolean>) {
        val mati = hasil.filterValues { !it }.keys.sorted()
        if (mati.isEmpty()) return
        _uiState.update {
            it.copy(
                lastFeedbackMessage = "Model AI mati: ${mati.joinToString(", ")}. " +
                    "Hubungi admin untuk perbarui aplikasi."
            )
        }
    }

    fun dismissFeedback() {
        _uiState.update { it.copy(lastFeedbackMessage = null) }
    }

    fun setShowQuotationSheet(show: Boolean) {
        _uiState.update { it.copy(showQuotationSheet = show) }
    }

    fun setShowProposalDialog(show: Boolean) {
        _uiState.update { it.copy(showProposalDialog = show) }
    }

    /**
     * G3 — Siapkan nomor proposal runut `SNS-TAHUN-XXXX` dari DataStore.
     * Tanpa prefs (mode in-memory lama) pakai fallback turunan waktu.
     */
    fun ensureProposalNumber() {
        if (_uiState.value.proposalNumber.isNotBlank()) return
        viewModelScope.launch {
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val seq = runCatching { userPrefs?.nextProposalSequence() }.getOrNull()
            val number = if (seq != null && seq > 0) {
                buildProposalNumber(year, seq)
            } else {
                buildProposalNumber(year, proposalSequenceFromTimestamp(System.currentTimeMillis()))
            }
            _uiState.update { it.copy(proposalNumber = number) }
        }
    }

    fun setShowAreaCalculatorDialog(show: Boolean) {
        _uiState.update { it.copy(showAreaCalculatorDialog = show) }
    }

    fun setShowPlantCatalogSheet(show: Boolean) {
        _uiState.update { it.copy(showPlantCatalogSheet = show) }
    }

    fun setShowAiDialog(show: Boolean) {
        _uiState.update { it.copy(showAiDialog = show) }
    }

    fun setShowStyleDialog(show: Boolean) {
        _uiState.update { it.copy(showStyleDialog = show) }
    }

    fun setShowAdminDashboard(show: Boolean) {
        _uiState.update { it.copy(showAdminDashboard = show) }
    }

    fun setShowConsultNowDialog(show: Boolean) {
        _uiState.update { it.copy(showConsultNowDialog = show) }
    }

    // ---- Folder proyek: daftar + aktif + ganti/baru/hapus ----

    /** Buka/tutup drawer daftar proyek ala Gemini mobile. */
    fun setTampilkanDrawerProyek(tampil: Boolean) {
        _uiState.update { it.copy(tampilkanDrawerProyek = tampil) }
    }

    /**
     * Ganti proyek aktif: selamatkan sesi lingkup LAMA, reset in-memory
     * TANPA menghapus berkas lingkup (history proyek lain utuh), lalu muat
     * elemen Room + hidrasi sesi/riwayat lingkup BARU.
     * Tanpa repo (mode in-memory lama) hanya ganti id + tutup drawer.
     * Chat selalu di-reset dulu (bubble inline, approval, turns,
     * identifikasi) agar riwayat proyek lama tidak terbawa.
     */
    fun pilihProyekAktif(projectId: String) {
        val repo = projectRepository
        // Lane 1: selamatkan sesi lingkup lama sebelum reset.
        persistSession()
        resetChatUntukProyek(simpanSesi = false, hapusBerkasRiwayat = false)
        if (repo == null) {
            _uiState.update { it.copy(proyekAktifId = projectId, tampilkanDrawerProyek = false) }
            return
        }
        viewModelScope.launch {
            runCatching { userPrefs?.setActiveProjectId(projectId) }
            val tenant = tenantAktif()
            val elemen = runCatching { repo.placedElementsSnapshot(projectId) }.getOrDefault(emptyList())
            val proyek = _uiState.value.daftarProyek.find { it.id == projectId }
                ?: runCatching { repo.projects.first().find { it.id == projectId } }.getOrNull()
            _uiState.update {
                it.copy(
                    proyekAktifId = projectId,
                    tampilkanDrawerProyek = false,
                    placedElements = elemen,
                    selectedElementId = null,
                    clientName = proyek?.clientName?.ifBlank { it.clientName } ?: it.clientName,
                    clientPhone = proyek?.clientPhone?.ifBlank { it.clientPhone } ?: it.clientPhone,
                    projectAddress = proyek?.projectAddress?.ifBlank { it.projectAddress } ?: it.projectAddress,
                    clientNotes = proyek?.clientNotes ?: it.clientNotes,
                    yardAreaSqm = proyek?.areaSqm?.coerceIn(1.0f, 250.0f) ?: it.yardAreaSqm,
                    areaTanamEfektifSqm = null,
                    lastFeedbackMessage = "Proyek dibuka."
                )
            }
            // Lane 1: hidrasi sesi + riwayat lingkup baru (bila tersimpan).
            pulihkanSesiLingkup(tenant, projectId)
            recalculateQuotation()
            persistDesignAsync()
        }
    }

    /**
     * Lane 1: hidrasi sesi + riwayat render lingkup (tenant, proyek) yang
     * baru dipilih. Elemen kanvas tetap dari Room (sudah dimuat pemanggil);
     * snapshot hanya mengisi draf chat/foto/status + riwayat render.
     * Lingkup kosong = tetap kosong (tidak menyentuh lingkup lain).
     */
    private fun pulihkanSesiLingkup(tenantId: String, projectId: String) {
        val scoped = scopedStores ?: return
        val snap = runCatching { scoped.sesi(tenantId, projectId).load() }.getOrNull()
        if (snap != null) {
            _uiState.update { state ->
                state.copy(
                    keinginanChat = snap.keinginan,
                    templateTerpilihId = snap.templateIdPilih,
                    referensiUri = snap.referensiUri,
                    customImageUri = snap.fotoUri,
                    fotoLahanPath = snap.fotoPath,
                    backgroundType = snap.backgroundType,
                    polygonAreaTanam = snap.polygonAreaTanam,
                    areaTanamEfektifSqm = AreaTanamHelper.luasEfektifSqm(
                        snap.polygonAreaTanam, snap.yardAreaSqm
                    ),
                    renderDisetujui = snap.renderDisetujui,
                    currentWorkflowStep = snap.workflowStep,
                    yardAreaSqm = snap.yardAreaSqm,
                    daftarZonaTanam = snap.daftarZonaTanam
                )
            }
            restoreRiwayatRender(snap)
        } else {
            // Tanpa snapshot sesi: hidrasi dari berkas riwayat lingkup
            // (history.json + PNG) bila ada.
            val daftar = runCatching {
                scoped.riwayatRender(tenantId, projectId).muat()
            }.getOrDefault(emptyList())
            if (daftar.isEmpty()) return
            val pulih = daftar.mapNotNull { meta ->
                if (meta.namaPng.isBlank()) return@mapNotNull null
                val bitmap = runCatching {
                    scoped.pngRender(tenantId, projectId).muat(meta.namaPng)
                }.getOrNull() ?: return@mapNotNull null
                RenderTurn(fotoLahan = meta.fotoLahan, templateId = meta.templateId, bitmap = bitmap)
            }.takeLast(MAKS_RIWAYAT_RENDER)
            if (pulih.isEmpty()) return
            // PNG terbaca = bukti render pernah dicatat; buka gate kanvas.
            savedStateHandle[SS_APPROVED] = true
            _uiState.update { it.copy(riwayatRender = pulih, renderDisetujui = true) }
        }
        recalculateQuotation()
    }

    /** Buat proyek baru di tenant aktif lalu jadikan aktif. */
    fun buatProyekBaru(namaKlien: String = "Klien Baru") {
        val repo = projectRepository ?: return
        viewModelScope.launch {
            val tenant = tenantAktif()
            val id = runCatching { repo.buatProyekBaru(tenant, namaKlien) }.getOrNull() ?: return@launch
            pilihProyekAktif(id)
        }
    }

    /**
     * Hapus proyek (cascade: elemen + turns ikut hilang). Proyek terakhir
     * dilindungi agar selalu ada jangkar (pengganti proteksi demo Lane 1).
     */
    fun hapusProyek(projectId: String) {
        val repo = projectRepository ?: return
        val daftar = _uiState.value.daftarProyek
        if (daftar.size <= 1 && daftar.any { it.id == projectId }) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Proyek terakhir tidak bisa dihapus.")
            }
            return
        }
        viewModelScope.launch {
            runCatching { repo.hapusProyek(projectId) }
            if (_uiState.value.proyekAktifId == projectId) {
                pilihProyekAktif("")
            }
        }
    }

    // ---- R2: riwayat render untuk revisi follow-up (maks 3 turn) ----

    /**
     * Catat satu putaran render yang berhasil: foto request, template, dan
     * bitmap hasil. Hanya 3 turn terbaru yang disimpan; turn terlama dibuang.
     */
    fun catatHasilRender(fotoLahan: Uri, templateId: String, bitmap: Bitmap) {
        val turn = RenderTurn(
            fotoLahan = fotoLahan.toString(),
            templateId = templateId,
            bitmap = bitmap
        )
        _uiState.update { state ->
            state.copy(
                riwayatRender = (state.riwayatRender + turn).takeLast(MAKS_RIWAYAT_RENDER),
                // Render baru membatalkan kunci lama: panel kembali ke estimasi
                // template sampai identifikasi baru dikonfirmasi.
                identifikasiTerkunci = null
            )
        }
        simpanPngRiwayat()
        simpanRiwayatKeBerkas()
        persistSession()
    }

    /** Ambil hasil render terakhir untuk dijadikan dasar revisi, atau null. */
    fun ambilRenderTerakhir(): RenderTurn? = _uiState.value.riwayatRender.lastOrNull()

    /** Kosongkan riwayat render (mis. setelah ganti foto lahan). */
    fun bersihkanRiwayatRender() {
        _uiState.update { it.copy(riwayatRender = emptyList()) }
        runCatching { pngAktif()?.hapusSemua() }
        runCatching { histAktif()?.hapus() }
        persistSession()
    }

    /**
     * T3: tulis ulang PNG seluruh riwayat (maks 3) agar nama file selalu
     * selaras posisi. Gagal tulis = lewati (riwayat in-memory tetap jalan).
     */
    private fun simpanPngRiwayat() {
        val png = pngAktif() ?: return
        val riwayat = _uiState.value.riwayatRender
        runCatching {
            png.hapusSemua()
            riwayat.forEachIndexed { i, turn ->
                png.simpan(namaPngRender(i), turn.bitmap)
            }
        }
    }

    /**
     * T3: tulis metadata riwayat ke berkas internal (history.json) agar
     * selaras dengan PNG. Gagal tulis = lewati (JVM tanpa berkas tetap hijau).
     */
    private fun simpanRiwayatKeBerkas() {
        val hist = histAktif() ?: return
        val riwayat = _uiState.value.riwayatRender
        runCatching {
            hist.simpan(
                riwayat.mapIndexed { i, turn ->
                    RenderTersimpan(
                        fotoLahan = turn.fotoLahan,
                        templateId = turn.templateId,
                        namaPng = namaPngRender(i)
                    )
                }
            )
        }
    }

    // ---- R4: lampiran render untuk proposal (seam R5) ----

    /**
     * Lampirkan URI PNG hasil render ke proposal: simpan di StateFlow agar
     * dialog R5 bisa membaca, plus catat persisten di lingkup proyek aktif
     * (survive restart; tanpa tulis ke proyek demo).
     */
    fun lampirkanRenderKeProposal(uri: String) {
        _uiState.update { it.copy(renderLampiranUri = uri) }
        val lampiran = lampiranAktif() ?: return
        runCatching { lampiran.simpan(uri) }
    }

    /** Hapus lampiran render dari proposal (StateFlow + berkas lingkup aktif). */
    fun hapusLampiranRender() {
        _uiState.update { it.copy(renderLampiranUri = null) }
        val lampiran = lampiranAktif() ?: return
        runCatching { lampiran.hapus() }
    }

    // ---- R6: denah 2D top-down dua arah dengan AR (satu store G2) ----

    fun setShowDenahEditor(show: Boolean) {
        _uiState.update { it.copy(showDenahEditor = show) }
    }

    fun pilihBedDenah(bedId: String?) {
        _uiState.update { it.copy(bedTerpilihId = bedId) }
    }

    /** Tambah bed persegi di tengah lahan dengan nama runut. */
    fun tambahBedDenah() {
        _uiState.update { state ->
            val site = state.denahSite
            val nomor = site.beds.size + 1
            val cx = site.lebarMeter / 2f
            val cy = site.tinggiMeter / 2f
            val hw = minOf(1.5f, site.lebarMeter / 4f).coerceAtLeast(0.25f)
            val hh = minOf(1f, site.tinggiMeter / 4f).coerceAtLeast(0.25f)
            val bed = DenahBed(
                nama = "Bed $nomor",
                polygon = listOf(
                    DenahPoint((cx - hw).coerceAtLeast(0f), (cy - hh).coerceAtLeast(0f)),
                    DenahPoint((cx + hw).coerceAtMost(site.lebarMeter), (cy - hh).coerceAtLeast(0f)),
                    DenahPoint((cx + hw).coerceAtMost(site.lebarMeter), (cy + hh).coerceAtMost(site.tinggiMeter)),
                    DenahPoint((cx - hw).coerceAtLeast(0f), (cy + hh).coerceAtMost(site.tinggiMeter)),
                ),
            )
            state.copy(
                denahSite = site.copy(beds = site.beds + bed),
                bedTerpilihId = bed.id,
                sumberDenahTerakhir = "manual",
            )
        }
    }

    fun hapusBedDenah(bedId: String) {
        _uiState.update { state ->
            state.copy(
                denahSite = state.denahSite.copy(beds = state.denahSite.beds.filterNot { it.id == bedId }),
                bedTerpilihId = if (state.bedTerpilihId == bedId) null else state.bedTerpilihId,
                sumberDenahTerakhir = "manual",
            )
        }
    }

    /** Seret badan bed sejauh delta meter (dijepit ke dalam lahan). */
    fun pindahBedDenah(bedId: String, dxMeter: Float, dyMeter: Float) {
        if (!dxMeter.isFinite() || !dyMeter.isFinite()) return
        _uiState.update { state ->
            val site = state.denahSite
            val updated = site.beds.map { bed ->
                if (bed.id == bedId) MapperKoordinat.geserBed(bed, dxMeter, dyMeter, site) else bed
            }
            state.copy(denahSite = site.copy(beds = updated), sumberDenahTerakhir = "manual")
        }
    }

    /** Pindah satu sudut bed (snap dinding sudah diterapkan editor; dijepit lahan). */
    fun pindahSudutBedDenah(bedId: String, vertexIndex: Int, titik: DenahPoint) {
        if (!titik.xMeter.isFinite() || !titik.yMeter.isFinite()) return
        _uiState.update { state ->
            val site = state.denahSite
            val updated = site.beds.map { bed ->
                if (bed.id == bedId && vertexIndex in bed.polygon.indices) {
                    val polygon = bed.polygon.mapIndexed { i, sudut ->
                        if (i == vertexIndex) {
                            DenahPoint(
                                titik.xMeter.coerceIn(0f, site.lebarMeter),
                                titik.yMeter.coerceIn(0f, site.tinggiMeter),
                            )
                        } else sudut
                    }
                    bed.copy(polygon = polygon)
                } else bed
            }
            state.copy(denahSite = site.copy(beds = updated), sumberDenahTerakhir = "manual")
        }
    }

    /** Tap denah menandai target reticle AR. */
    fun pilihReticleDenah(titik: DenahPoint?) {
        _uiState.update { it.copy(titikReticleDenah = titik) }
    }

    /** Place di AR memunculkan titik di denah (penanda tanam). */
    fun tambahTitikDenahDariAr(titik: DenahPoint) {
        _uiState.update { state ->
            val site = state.denahSite
            val jepit = DenahPoint(
                titik.xMeter.coerceIn(0f, site.lebarMeter),
                titik.yMeter.coerceIn(0f, site.tinggiMeter),
            )
            state.copy(
                denahSite = site.copy(penandaTanam = (site.penandaTanam + jepit).takeLast(200)),
                sumberDenahTerakhir = "ar",
                lastFeedbackMessage = "Titik tanam AR tercatat di denah.",
            )
        }
    }

    /** Satu tap ukur AR (pose meter dunia) ditampung untuk polygon. */
    fun tambahTitikUkurAr(pose: ArPoseMeter) {
        if (!pose.xMeter.isFinite() || !pose.zMeter.isFinite()) return
        _uiState.update { state ->
            state.copy(titikUkurAr = (state.titikUkurAr + pose).take(64))
        }
    }

    fun hapusTitikUkurTerakhir() {
        _uiState.update { state ->
            state.copy(titikUkurAr = state.titikUkurAr.dropLast(1))
        }
    }

    fun bersihkanUkurAr() {
        _uiState.update { it.copy(titikUkurAr = emptyList()) }
    }

    /**
     * Tap-to-measure AR menjadi polygon + luas yang mengalir ke kalkulasi R1:
     * tambah bed "Hasil ukur AR", terapkan luas via [setYardAreaSqm].
     * Kembalikan luas (m2), atau 0 bila titik kurang dari 3.
     */
    fun terapkanHasilUkurAr(): Float {
        val state = _uiState.value
        val (polygon, luas) = DenahArBridge.polygonDariHasilUkur(state.titikUkurAr, state.denahSite)
        if (polygon.size < 3 || luas <= 0f) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Tambah minimal 3 titik ukur agar luas terhitung.")
            }
            return 0f
        }
        val bed = DenahBed(nama = "Hasil ukur AR", polygon = polygon)
        _uiState.update {
            it.copy(
                denahSite = it.denahSite.copy(beds = it.denahSite.beds + bed),
                titikUkurAr = emptyList(),
                sumberDenahTerakhir = "ukur",
            )
        }
        setYardAreaSqm(luas)
        _uiState.update {
            it.copy(
                lastFeedbackMessage = "Hasil ukur AR ${String.format("%.1f", luas)} m2 diterapkan ke kalkulasi.",
            )
        }
        return luas
    }

    /** Terapkan total luas bed denah ke kalkulasi R1. */
    fun terapkanLuasDenahKeKalkulasi(luasM2: Float) {
        if (!luasM2.isFinite() || luasM2 <= 0f) {
            _uiState.update {
                it.copy(lastFeedbackMessage = "Luas denah belum valid untuk diterapkan.")
            }
            return
        }
        setYardAreaSqm(luasM2)
        _uiState.update {
            it.copy(
                lastFeedbackMessage = "Luas denah ${String.format("%.1f", luasM2)} m2 diterapkan ke kalkulasi.",
            )
        }
    }

    // ---- Pustaka Inspirasi Multi-Sumber & Share Sheet ----

    fun setShowAddInspirationSheet(show: Boolean) {
        _uiState.update { it.copy(showAddInspirationSheet = show) }
    }

    fun terimaShareEksternal(payload: SharedInspirationPayload) {
        _uiState.update {
            it.copy(
                pendingSharedPayload = payload,
                tabAktif = TAB_INSPIRASI
            )
        }
    }

    fun tutupShareEksternal() {
        _uiState.update { it.copy(pendingSharedPayload = null) }
    }

    fun tambahInspirasiPengguna(
        judul: String,
        sumber: SumberInspirasi,
        sourceUrl: String? = null,
        imageUri: String? = null,
        catatan: String = "",
        langsungTerapkan: Boolean = false
    ): UserInspiration {
        val (styleId, palette) = InspirationUrlParser.analyzeStyleAndPalette(judul, catatan, repository)
        val item = UserInspiration(
            id = UUID.randomUUID().toString().take(8),
            judul = judul.trim().ifBlank { "Inspirasi ${sumber.label}" },
            sumber = sumber,
            sourceUrl = sourceUrl?.takeIf { it.isNotBlank() },
            imageUri = imageUri?.takeIf { it.isNotBlank() },
            detectedStyleId = styleId,
            styleLabel = "Referensi Gaya Pengguna",
            plantPaletteSuggestions = palette,
            catatan = catatan.trim()
        )
        val updated = listOf(item) + _uiState.value.userInspirations
        _uiState.update {
            it.copy(
                userInspirations = updated,
                showAddInspirationSheet = false,
                pendingSharedPayload = null,
                lastFeedbackMessage = "Inspirasi '${item.judul}' disimpan ke Papan Inspirasi."
            )
        }
        runCatching { inspirationStore?.saveAll(updated) }
        if (langsungTerapkan) {
            terapkanInspirasiKeChat(item)
        }
        return item
    }

    fun hapusInspirasiPengguna(id: String) {
        val updated = _uiState.value.userInspirations.filterNot { it.id == id }
        _uiState.update {
            it.copy(
                userInspirations = updated,
                lastFeedbackMessage = "Inspirasi dihapus dari daftar Anda."
            )
        }
        runCatching { inspirationStore?.saveAll(updated) }
    }

    fun terapkanInspirasiKeChat(item: UserInspiration) {
        val templateId = item.detectedStyleId
        val saranPrompt = buildString {
            append("Terapkan gaya dari referensi '${item.judul}'")
            if (item.plantPaletteSuggestions.isNotEmpty()) {
                append(" dengan nuansa tanaman seperti ${item.plantPaletteSuggestions.take(3).joinToString(", ")}")
            }
            if (item.catatan.isNotBlank()) {
                append(". Catatan: ${item.catatan}")
            }
        }
        _uiState.update { state ->
            state.copy(
                referensiUri = item.imageUri ?: state.referensiUri,
                templateTerpilihId = templateId ?: state.templateTerpilihId,
                keinginanChat = if (state.keinginanChat.isBlank()) saranPrompt else state.keinginanChat,
                tabAktif = TAB_CHAT,
                pendingSharedPayload = null,
                lastFeedbackMessage = "Inspirasi '${item.judul}' diterapkan ke Chat AI."
            )
        }
        persistSession()
    }

    // ---- Tap-to-Select & Direct Edit dari Foto Render ----

    fun syncTapEditGantiSpesies(hotspot: HotspotTanaman, baru: PlantItem) {
        if (!baru.isInternalInventory) {
            repository.upsertTanamanAi(baru)
        }
        val idx = hotspot.identifikasiIndeks
        if (idx != null && idx in _uiState.value.identifikasi.indices) {
            gantiSpesiesIdentifikasi(idx, baru)
        }
        val placedId = hotspot.placedElementId
        if (placedId != null) {
            replaceElement(placedId, baru)
        }
        if (_uiState.value.identifikasiTerkunci != null) {
            val kunciBaru = hitungPetaIdentifikasiTerkunci(_uiState.value)
            _uiState.update { it.copy(identifikasiTerkunci = kunciBaru) }
            recalculateQuotation()
        }
    }

    fun perbaruiSpriteDariTapEdit(hotspot: HotspotTanaman, baru: PlantItem, bitmap: Bitmap) {
        val placedId = hotspot.placedElementId ?: return
        val spriteUri = potongDanSimpanSpriteBbox(bitmap, hotspot.bbox, "tap_ganti")
        if (spriteUri != null) {
            _uiState.update { state ->
                state.copy(
                    placedElements = state.placedElements.map { el ->
                        if (el.id == placedId) el.copy(plant = baru, customPhotoUri = spriteUri) else el
                    }
                )
            }
            persistDesignAsync()
        }
    }

    fun syncTapEditHapus(hotspot: HotspotTanaman) {
        val idx = hotspot.identifikasiIndeks
        if (idx != null && idx !in _uiState.value.identifikasiDikecualikan) {
            alihkanSertakan(idx)
        }
        val placedId = hotspot.placedElementId
        if (placedId != null) {
            removeElement(placedId)
        }
        if (_uiState.value.identifikasiTerkunci != null) {
            val kunciBaru = hitungPetaIdentifikasiTerkunci(_uiState.value)
            _uiState.update { it.copy(identifikasiTerkunci = kunciBaru) }
            recalculateQuotation()
        }
    }

    /** Pastikan render disetujui dan elemen ada di kanvas lalu sorot elemen tersebut. */
    fun bukaKanvasUntukHotspot(hotspot: HotspotTanaman) {
        val state = _uiState.value
        val renderBitmap = ambilRenderTerakhir()?.bitmap
        var targetId: String? = null
        val nextPlaced = when {
            hotspot.placedElementId != null && state.placedElements.any { it.id == hotspot.placedElementId } -> {
                targetId = hotspot.placedElementId
                state.placedElements
            }
            state.placedElements.isEmpty() && state.identifikasi.isNotEmpty() -> {
                val (elemenSemua, petaId) = bangunElemenDariIdentifikasi(state)
                targetId = hotspot.identifikasiIndeks?.let { petaId[it] }
                    ?: elemenSemua.firstOrNull { it.plant.id == hotspot.plant.id }?.id
                if (targetId != null) {
                    elemenSemua
                } else {
                    val cx = ((hotspot.bbox.xMin + hotspot.bbox.xMax) / 2000f).coerceIn(0.12f, 0.88f)
                    val cy = ((hotspot.bbox.yMin + hotspot.bbox.yMax) / 2000f).coerceIn(0.25f, 0.90f)
                    val spriteUri = potongDanSimpanSpriteBbox(renderBitmap, hotspot.bbox, "hs")
                    val extra = PlacedElement(
                        id = hotspot.placedElementId ?: UUID.randomUUID().toString(),
                        plant = hotspot.plant,
                        xRatio = cx,
                        yRatio = cy,
                        scale = 1.0f,
                        zIndex = 1,
                        customPhotoUri = spriteUri
                    )
                    targetId = extra.id
                    elemenSemua + extra
                }
            }
            else -> {
                val cx = ((hotspot.bbox.xMin + hotspot.bbox.xMax) / 2000f).coerceIn(0.12f, 0.88f)
                val cy = ((hotspot.bbox.yMin + hotspot.bbox.yMax) / 2000f).coerceIn(0.25f, 0.90f)
                val spriteUri = potongDanSimpanSpriteBbox(renderBitmap, hotspot.bbox, "hs")
                val el = PlacedElement(
                    id = hotspot.placedElementId ?: UUID.randomUUID().toString(),
                    plant = hotspot.plant,
                    xRatio = cx,
                    yRatio = cy,
                    scale = 1.0f,
                    zIndex = 1,
                    customPhotoUri = spriteUri
                )
                targetId = el.id
                state.placedElements + el
            }
        }
        val finalTargetId = targetId
            ?: nextPlaced.lastOrNull { it.plant.id == hotspot.plant.id }?.id
        savedStateHandle[SS_APPROVED] = true
        _uiState.update {
            it.copy(
                renderDisetujui = true,
                renderInlineDisetujui = true,
                placedElements = nextPlaced,
                selectedElementId = finalTargetId,
                selectedIds = setOfNotNull(finalTargetId),
                tabAktif = TAB_KANVAS
            )
        }
        persistDesignAsync()
        recalculateQuotation()
        persistSession()
    }

    fun tandaiPenawaranTerkirim() {
        _uiState.update {
            it.copy(
                quotationSentAtMillis = System.currentTimeMillis(),
                lastFeedbackMessage = "Penawaran siap dikirim lewat WhatsApp."
            )
        }
    }
}
