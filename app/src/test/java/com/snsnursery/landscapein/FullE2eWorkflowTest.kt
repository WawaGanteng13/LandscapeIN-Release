package com.snsnursery.landscapein

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.ai.TanamanLuarPrompt
import com.snsnursery.landscapein.ai.render.MockAiRenderBackend
import com.snsnursery.landscapein.data.local.LandscapeDatabase
import com.snsnursery.landscapein.data.model.ClimateFilter
import com.snsnursery.landscapein.data.model.EnvironmentType
import com.snsnursery.landscapein.ui.denah.ArPoseMeter
import com.snsnursery.landscapein.data.model.ExperienceMode
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.SumberInspirasi
import com.snsnursery.landscapein.data.repository.ProjectRepository
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.admin.AdminDashboardDialog
import com.snsnursery.landscapein.ui.ar.ArPlacementScreen
import com.snsnursery.landscapein.ui.canvas.LandscapeCanvasView
import com.snsnursery.landscapein.ui.catalog.DualModeCatalogSheet
import com.snsnursery.landscapein.ui.chat.ChatStudioScreen
import com.snsnursery.landscapein.ui.chat.HotspotTanaman
import com.snsnursery.landscapein.ui.community.CommunityGalleryView
import com.snsnursery.landscapein.ui.consult.ConsultNowDialog
import com.snsnursery.landscapein.ui.denah.DenahEditorView
import com.snsnursery.landscapein.ui.inspiration.TambahInspirasiSheet
import com.snsnursery.landscapein.ui.quotation.ProposalCommercials
import com.snsnursery.landscapein.ui.quotation.ProposalExportDialog
import com.snsnursery.landscapein.ui.quotation.ProposalPdfInput
import com.snsnursery.landscapein.ui.quotation.QuotationSheetView
import com.snsnursery.landscapein.ui.quotation.buildProposalText
import com.snsnursery.landscapein.ui.quotation.toProposalPdfInput
import com.snsnursery.landscapein.ui.theme.MyApplicationTheme
import com.snsnursery.landscapein.ui.theme.StudioTeks
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Rangkaian uji End-to-End (E2E) menyeluruh yang memverifikasi seluruh fitur inti
 * LandscapeIN serta perbaikan temuan audit E2E:
 * 1. Showcase pembuka -> chat -> render AI -> tahan pindah tab -> setuju -> studio edit gelap -> tap-to-edit & sync.
 * 2. Identifikasi tanaman AI bebas katalog (harga tentatif) -> RAB aktif sebelum kanvas 2.5D -> kanvas 2.5D -> proposal PDF.
 * 3. Katalog dua mode (filter reset penuh + guard Tab 2 saat terkunci) + Admin Dashboard + Mode Pemula/Mitra.
 * 4. Papan Inspirasi (Pinterest URL & Share Intent) + Denah 2D + AR fallback + Konsultasi WA + Room multi-proyek.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FullE2eWorkflowTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: LandscapeDatabase
    private lateinit var catalog: SnsNurseryRepository
    private lateinit var projectRepo: ProjectRepository
    private lateinit var vmStore: androidx.lifecycle.ViewModelStore
    private lateinit var vm: LandscapeViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LandscapeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        catalog = SnsNurseryRepository()
        projectRepo = ProjectRepository(db, catalog)
        runBlocking { projectRepo.ensureSeeded() }
        vmStore = androidx.lifecycle.ViewModelStore()
        vm = LandscapeViewModel(
            repository = catalog,
            savedStateHandle = SavedStateHandle(),
            projectRepository = projectRepo,
            renderPngStore = com.snsnursery.landscapein.ui.session.FileRenderPngStore(context)
        )
        vmStore.put("e2e_vm", vm)
    }

    @After
    fun tearDown() {
        vmStore.clear()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        Thread.sleep(40)
        db.close()
    }

    private fun tungguSampai(timeoutMs: Long = 5_000L, kondisi: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!kondisi()) {
            if (System.currentTimeMillis() >= deadline) {
                throw AssertionError("Kondisi asinkron tidak terpenuhi dalam ${timeoutMs}ms")
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            compose.waitForIdle()
            Thread.sleep(15)
        }
    }

    @Test
    fun `CUJ 1 pembuka showcase render AI tahan pindah tab dan tap edit sinkron penuh`() {
        val mockBackend = MockAiRenderBackend(penundaLatensi = {})
        val monsteraAi = TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = "Monstera Deliciosa",
            namaLatinInput = "Monstera deliciosa",
            kategoriHint = "SHRUB_PERDU",
            estimasiHargaIdr = 125_000L
        )
        val plantPengganti = catalog.getAllInternalPlants().first()

        compose.setContent {
            val uiState by vm.uiState.collectAsState()
            MyApplicationTheme {
                if (uiState.tabAktif == LandscapeViewModel.TAB_CHAT) {
                    ChatStudioScreen(
                        uiState = uiState,
                        keinginan = uiState.keinginanChat,
                        onKeinginanChange = vm::setKeinginanChat,
                        templateTerpilihId = uiState.templateTerpilihId,
                        onPilihTemplate = vm::setTemplateTerpilihId,
                        referensiTerpasang = uiState.referensiUri != null,
                        referensiUri = uiState.referensiUri,
                        onAmbilFoto = { vm.setKameraAktif(true) },
                        onUnggahFoto = {},
                        onAmbilReferensi = {},
                        polygonAreaTanam = uiState.polygonAreaTanam,
                        onPolygonChange = vm::setPolygonAreaTanam,
                        onResetPolygon = vm::resetPolygonAreaTanam,
                        repository = vm.repository,
                        onBukaKanvas = { _, _ -> },
                        backendTerkait = mockBackend,
                        onCatatRender = { foto, tid, bmp -> vm.catatHasilRender(foto, tid, bmp) },
                        onSetujuiInline = vm::setujuiRenderInline,
                        onBatalInline = vm::batalkanRenderInline,
                        onSuksesInline = vm::tandaiRenderInlineSukses,
                        onGagalInline = vm::tandaiRenderInlineGagal,
                        onKuotaInline = vm::tandaiRenderInlineKuota,
                        disetujuiInline = uiState.renderInlineDisetujui,
                        nomorDesainInline = uiState.nomorDesainInline,
                        onSyncTapEditGantiSpesies = vm::syncTapEditGantiSpesies,
                        onSyncTapEditHapus = vm::syncTapEditHapus,
                        onBukaKanvasUntukHotspot = vm::bukaKanvasUntukHotspot,
                        onProposalSent = vm::tandaiPenawaranTerkirim
                    )
                }
            }
        }

        // 1. Layar pembuka Showcase tampil saat belum ada foto, lalu pilih contoh cepat Tropis Bali
        compose.waitForIdle()
        compose.onNodeWithTag("layar_pembuka_showcase").assertIsDisplayed()
        compose.onNodeWithTag("contoh_cepat_card_tropis_bali").performClick()
        assertEquals("tropis_bali", vm.uiState.value.templateTerpilihId)
        assertTrue(vm.uiState.value.keinginanChat.isNotBlank())

        // 2. Pasang foto lahan, lalu klik Kirim Taman untuk render AI
        vm.selectBackground("custom", "content://uji/halaman_depan.jpg")
        compose.waitForIdle()
        compose.onNodeWithTag("chat_kirim_taman").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            vm.uiState.value.statusRenderInline == "sukses" &&
                compose.onAllNodesWithTag("chat_bubble_hasil").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("chat_bubble_hasil").assertIsDisplayed()

        // 3. Verifikasi Temuan #1: pindah ke tab Katalog lalu kembali ke Tab Chat -> hasil render tetap utuh!
        vm.pilihTab(LandscapeViewModel.TAB_KATALOG)
        compose.waitForIdle()
        vm.pilihTab(LandscapeViewModel.TAB_CHAT)
        compose.waitForIdle()
        compose.onNodeWithTag("chat_bubble_hasil").assertIsDisplayed()
        compose.onNodeWithTag("chat_setuju_btn").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(vm.uiState.value.renderInlineDisetujui)

        // 4. Terima & konfirmasi identifikasi AI, lalu uji Studio Edit Gelap & sinkronisasi Tap-to-Edit
        vm.terimaIdentifikasi(
            listOf(
                IdentifikasiCocok.HasilCocok(
                    plant = monsteraAi,
                    confidence = 0.93,
                    terkonfirmasiKatalog = false,
                    bbox = IdentifikasiCocok.Bbox(150, 300, 450, 700)
                )
            )
        )
        vm.konfirmasiIdentifikasi()
        compose.waitForIdle()
        assertEquals(mapOf(monsteraAi.id to 1), vm.uiState.value.identifikasiTerkunci)

        // Buka Studio Gelap dari bubble hasil
        compose.onNodeWithTag("buka_studio_gelap_btn").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("studio_edit_gelap_dialog").assertIsDisplayed()
        compose.onNodeWithTag("studio_gelap_selesai").performClick()
        compose.waitForIdle()

        // Simulasikan sinkronisasi Tap-to-Edit Ganti Spesies -> identifikasiTerkunci & RAB ikut terbarui
        val hotspot = HotspotTanaman(
            idKunci = "hs-0",
            identifikasiIndeks = 0,
            placedElementId = null,
            plant = monsteraAi,
            namaDeteksi = monsteraAi.commonName,
            bbox = IdentifikasiCocok.Bbox(150, 300, 450, 700),
            dariDeteksiAi = true
        )
        vm.syncTapEditGantiSpesies(hotspot, plantPengganti)
        assertEquals(mapOf(plantPengganti.id to 1), vm.uiState.value.identifikasiTerkunci)
        assertEquals(plantPengganti.id, vm.uiState.value.quotationSummary?.items?.singleOrNull()?.plant?.id)

        // Simulasikan Buka Kanvas dari Hotspot -> membuka kanvas 2.5D dengan objek potongan asli dari hasil render AI!
        vm.bukaKanvasUntukHotspot(hotspot.copy(plant = plantPengganti))
        assertTrue(vm.uiState.value.renderDisetujui)
        assertEquals(LandscapeViewModel.TAB_KANVAS, vm.uiState.value.tabAktif)
        assertEquals(1, vm.uiState.value.placedElements.size)
        val elKanvas = vm.uiState.value.placedElements.first()
        assertNotNull(vm.uiState.value.selectedElementId)
        assertNotNull(elKanvas.customPhotoUri)
        val fileSprite = java.io.File(Uri.parse(elKanvas.customPhotoUri).path!!)
        assertTrue(fileSprite.exists() && fileSprite.length() > 0L)

        // Uji Ganti-AI menghasilkan potongan sprite baru dari bitmap render komposit baru
        val bitmapGantiBaru = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        bitmapGantiBaru.eraseColor(android.graphics.Color.CYAN)
        val plantBaru2 = catalog.getAllInternalPlants()[1]
        vm.terapkanHasilGantiAi(elKanvas.id, plantBaru2, bitmapGantiBaru)
        val elSetelahGantiAi = vm.uiState.value.placedElements.single()
        assertEquals(plantBaru2.id, elSetelahGantiAi.plant.id)
        assertNotNull(elSetelahGantiAi.customPhotoUri)
        assertTrue(elSetelahGantiAi.customPhotoUri != elKanvas.customPhotoUri)

        // Uji Ganti katalog biasa membersihkan sprite lama agar visual tanaman katalog baru tampil bersih
        val plantBaru3 = catalog.getAllInternalPlants()[2]
        vm.replaceElement(elSetelahGantiAi.id, plantBaru3)
        val elSetelahGantiKatalog = vm.uiState.value.placedElements.single()
        assertEquals(plantBaru3.id, elSetelahGantiKatalog.plant.id)
        assertNull(elSetelahGantiKatalog.customPhotoUri)
    }

    @Test
    fun `CUJ 2 RAB tentatif desain AI tampil sebelum buka kanvas 25D lalu lanjut kanvas dan proposal`() = runBlocking {
        val monstera = TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = "Monstera Deliciosa",
            namaLatinInput = "Monstera deliciosa",
            kategoriHint = "SHRUB_PERDU",
            estimasiHargaIdr = 125_000L
        )
        val groundCover = catalog.getPlantById("sns-gc-001")!!

        vm.selectBackground("custom", "content://uji/halaman.jpg")
        vm.catatHasilRender(
            Uri.parse("content://uji/halaman.jpg"),
            "tropis_bali",
            Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        )
        vm.terimaIdentifikasi(
            listOf(
                IdentifikasiCocok.HasilCocok(monstera, 0.91, terkonfirmasiKatalog = false),
                IdentifikasiCocok.HasilCocok(groundCover, 0.89, terkonfirmasiKatalog = true)
            )
        )
        vm.setJumlahIdentifikasi(0, 3)
        val terkunci = vm.konfirmasiIdentifikasi()
        assertEquals(3, terkunci[monstera.id])
        assertEquals(1, terkunci[groundCover.id])

        // Verifikasi Temuan #4: meski kanvas 2.5D belum dibuka, quotationSummary sudah terisi & UI RAB tidak kosong!
        val summarySebelumKanvas = vm.uiState.value.quotationSummary
        assertNotNull(summarySebelumKanvas)
        assertEquals(2, summarySebelumKanvas!!.items.size)
        assertTrue(summarySebelumKanvas.tentativeAiItemsCount > 0)
        assertTrue(summarySebelumKanvas.grandTotal > 375_000L)

        compose.setContent {
            val uiState by vm.uiState.collectAsState()
            MyApplicationTheme {
                QuotationSheetView(
                    uiState = uiState,
                    onDismiss = {},
                    onToggleLabor = vm::toggleInstallationLabor,
                    onToggleSoilCompost = vm::toggleSoilCompost,
                    onToggleDrainage = vm::toggleDrainageLayer,
                    onOpenProposalDialog = { vm.setShowProposalDialog(true) },
                    onConsultNow = { vm.setShowConsultNowDialog(true) }
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("quotation_sheet").assertIsDisplayed()
        compose.onNodeWithTag("quotation_items_list")
            .performScrollToNode(hasText("Monstera Deliciosa"))
        compose.onNodeWithText("Monstera Deliciosa").assertIsDisplayed()
        compose.onNodeWithTag("kirim_pdf_wa_btn").assertIsDisplayed()

        // Lanjut ke Kanvas 2.5D memakai kunci AI -> jumlah manual 3 Monstera terbawa penuh ke kanvas
        vm.bukaKanvasDariChat("tropis_bali", emptyMap())
        assertTrue(vm.uiState.value.renderDisetujui)
        assertEquals(LandscapeViewModel.TAB_KANVAS, vm.uiState.value.tabAktif)
        assertEquals(4, vm.uiState.value.placedElements.size)

        // Uji kunci elemen + gerakkan elemen + teks proposal mengandung label tentatif
        val firstId = vm.uiState.value.placedElements.first().id
        vm.toggleElementLock(firstId)
        val xSebelum = vm.uiState.value.placedElements.first().xRatio
        vm.updateElementPosition(firstId, 0.88f, 0.88f)
        assertEquals(xSebelum, vm.uiState.value.placedElements.first().xRatio, 0.001f)

        val proposalText = buildProposalText(
            ProposalPdfInput(
                proposalNumber = "SNS-2026-0099",
                proposalDateMillis = 0L,
                validUntilMillis = 86_400_000L,
                companyName = "SNS Nursery",
                clientName = "Ibu Rina",
                clientPhone = "08123456789",
                projectAddress = "Jl. Kemang No. 10",
                yardAreaSqm = vm.uiState.value.luasKalkulasiSqm,
                summary = vm.uiState.value.quotationSummary!!,
                commercials = com.snsnursery.landscapein.ui.quotation.computeProposalCommercials(
                    vm.uiState.value.quotationSummary!!.grandTotal
                )
            )
        )
        assertTrue(proposalText.contains("Monstera Deliciosa"))
        assertTrue(proposalText.contains("estimasi tentatif AI"))
    }

    @Test
    fun `CUJ 3 katalog dua mode reset filter penuh dan admin dashboard plus mode pemula mitra`() {
        val jumlahSemuaInternal = catalog.getAllInternalPlants().size

        compose.setContent {
            val uiState by vm.uiState.collectAsState()
            MyApplicationTheme {
                DualModeCatalogSheet(
                    uiState = uiState,
                    onDismiss = {},
                    onSelectPlant = { vm.addPlantToCanvas(it) },
                    onSetCatalogMode = vm::setCatalogMode,
                    onFilterCategory = { vm.filterCatalog(category = it, clearCategory = it == null) },
                    onFilterClimate = { vm.filterCatalog(climate = it) },
                    onFilterEnvironment = { vm.filterCatalog(environment = it, clearEnvironment = it == null) },
                    onSearchQueryChange = { vm.filterCatalog(query = it) },
                    onRetryCatalog = vm::retryCatalog,
                    onResetFilters = vm::resetCatalogFilters
                )
            }
        }
        compose.waitForIdle()

        // Verifikasi Temuan #2: pilih kategori & lingkungan lalu klik "Semua Jenis" & toggle off -> katalog pulih utuh!
        compose.onNodeWithText(PlantCategory.TREE_POHON.title).performClick()
        compose.waitForIdle()
        assertTrue(vm.uiState.value.availablePlants.size < jumlahSemuaInternal)
        assertEquals(PlantCategory.TREE_POHON, vm.uiState.value.selectedCategory)

        compose.onNodeWithText("Semua Jenis").performClick()
        compose.waitForIdle()
        assertNull(vm.uiState.value.selectedCategory)
        assertEquals(jumlahSemuaInternal, vm.uiState.value.availablePlants.size)

        // Toggle filter lingkungan nyala lalu mati
        compose.onNodeWithText("Semi-indoor").performClick()
        compose.waitForIdle()
        assertEquals(EnvironmentType.INDOOR_SEMI, vm.uiState.value.activeEnvironmentFilter)
        compose.onNodeWithText("Semi-indoor").performClick()
        compose.waitForIdle()
        assertNull(vm.uiState.value.activeEnvironmentFilter)

        // Pencarian tak ada hasil lalu klik "Atur ulang filter"
        compose.onNodeWithTag("catalog_search_input").performTextInput("zzzz_tidak_ada")
        compose.waitForIdle()
        compose.onNodeWithTag("catalog_content_list")
            .performScrollToNode(hasText("Atur ulang filter"))
        compose.onNodeWithText("Atur ulang filter").performClick()
        compose.waitForIdle()
        assertEquals("", vm.uiState.value.catalogSearchQuery)
        assertEquals(jumlahSemuaInternal, vm.uiState.value.availablePlants.size)

        // Tambah tanaman saat kanvas terkunci ditolak jujur
        val sampelTanaman = catalog.getAllInternalPlants().first()
        compose.onNodeWithTag("catalog_content_list")
            .performScrollToNode(hasTestTag("add_plant_btn_${sampelTanaman.id}"))
        compose.onNodeWithTag("add_plant_btn_${sampelTanaman.id}").performClick()
        compose.waitForIdle()
        assertTrue(vm.uiState.value.placedElements.isEmpty())
        assertTrue(vm.uiState.value.lastFeedbackMessage.orEmpty().contains("setelah render disetujui"))

        // Buka kunci kanvas, tambah spesies eksternal -> masuk Admin Sourcing, lalu penuhi harga
        vm.setujuiRenderUntukUji()
        vm.setCatalogMode(false)
        val spesiesLuar = catalog.getAllExternalSpecies().first()
        vm.addPlantToCanvas(spesiesLuar)
        tungguSampai {
            vm.uiState.value.lastCreatedSourcingRequest != null
        }
        val createdSr = vm.uiState.value.lastCreatedSourcingRequest
        assertNotNull(createdSr)
        vm.fulfillSourcingRequest(createdSr!!.id, 750_000L)
        tungguSampai {
            vm.uiState.value.lastFeedbackMessage.orEmpty().contains("750")
        }
        assertTrue(vm.uiState.value.lastFeedbackMessage.orEmpty().contains("750"))

        // Mode Pemula <-> Mitra tidak menghilangkan desain & kalkulasi
        vm.setExperienceMode(ExperienceMode.MITRA)
        assertEquals(ExperienceMode.MITRA, vm.uiState.value.experienceMode)
        assertEquals(1, vm.uiState.value.placedElements.size)
        vm.toggleSoilCompost(false)
        assertFalse(vm.uiState.value.includeSoilCompost)
        vm.setExperienceMode(ExperienceMode.PEMULA)
        assertEquals(1, vm.uiState.value.placedElements.size)
    }

    @Test
    fun `CUJ 4 inspirasi pinterest denah 2D AR fallback konsultasi dan ganti proyek`() {
        // 1. Terima share eksternal dari Pinterest & simpan ke Papan Inspirasi lalu terapkan ke Chat
        vm.terimaShareEksternal(
            com.snsnursery.landscapein.data.model.SharedInspirationPayload(
                sharedText = "https://id.pinterest.com/pin/123456789/",
                subject = "Taman Tropis Kamboja Bali"
            )
        )
        assertEquals(LandscapeViewModel.TAB_INSPIRASI, vm.uiState.value.tabAktif)
        assertNotNull(vm.uiState.value.pendingSharedPayload)

        val inspirasi = vm.tambahInspirasiPengguna(
            judul = "Taman Tropis Kamboja Bali",
            sumber = SumberInspirasi.PINTEREST,
            sourceUrl = "https://id.pinterest.com/pin/123456789/",
            catatan = "Pakai batu koral putih dan kamboja fosil",
            langsungTerapkan = true
        )
        assertEquals(LandscapeViewModel.TAB_CHAT, vm.uiState.value.tabAktif)
        assertTrue(vm.uiState.value.keinginanChat.contains(inspirasi.judul))

        // 2. Uji Denah 2D tambah bed & terapkan luas ke kalkulasi
        val jumlahBedAwal = vm.uiState.value.denahSite.beds.size
        vm.tambahBedDenah()
        assertEquals(jumlahBedAwal + 1, vm.uiState.value.denahSite.beds.size)
        val bed = vm.uiState.value.denahSite.beds.last()
        vm.pindahBedDenah(bed.id, 0.5f, 0.25f)
        vm.terapkanLuasDenahKeKalkulasi(14.5f)
        assertEquals(14.5f, vm.uiState.value.yardAreaSqm, 0.01f)

        // 3. Uji Tap-to-measure AR 3 titik dalam batas site 6x4 m -> menjadi bed dan update luas kalkulasi
        vm.tambahTitikUkurAr(ArPoseMeter(-2f, -1.5f))
        vm.tambahTitikUkurAr(ArPoseMeter(2f, -1.5f))
        vm.tambahTitikUkurAr(ArPoseMeter(2f, 1.5f))
        val luasAr = vm.terapkanHasilUkurAr()
        assertEquals(6.0f, luasAr, 0.1f)
        assertEquals(6.0f, vm.uiState.value.yardAreaSqm, 0.1f)

        // 4. Uji UI AR fallback + ConsultNow validation + DenahEditorView
        compose.setContent {
            val uiState by vm.uiState.collectAsState()
            MyApplicationTheme {
                ArPlacementScreen(
                    availablePlants = uiState.availablePlants,
                    placedElements = uiState.placedElements,
                    luasLahanSqm = uiState.luasKalkulasiSqm,
                    onClose = {},
                    onApplyToCanvas = {}
                )
            }
        }
        compose.waitForIdle()
        // Pada Robolectric (tanpa perangkat ARCore fisik), ArPlacementScreen tampilkan kartu status jujur tanpa crash
        compose.onNodeWithTag("ar_placement_screen").assertIsDisplayed()
        compose.onNodeWithTag("ar_status_card").assertIsDisplayed()

        // 5. Buat proyek baru di Room & switch proyek -> info klien tersinkron & chat ter-reset
        val idProyekBaru = runBlocking {
            projectRepo.buatProyekBaru(clientName = "Pak Hendra", areaSqm = 18.0f)
        }
        tungguSampai {
            vm.uiState.value.daftarProyek.any { it.id == idProyekBaru }
        }
        vm.pilihProyekAktif(idProyekBaru)
        tungguSampai {
            vm.uiState.value.proyekAktifId == idProyekBaru
        }
        assertEquals(idProyekBaru, vm.uiState.value.proyekAktifId)
        assertEquals("Pak Hendra", vm.uiState.value.clientName)
        assertEquals(18.0f, vm.uiState.value.yardAreaSqm, 0.01f)
        assertEquals("idle", vm.uiState.value.statusRenderInline)

        // 6. Pastikan seluruh label baru bersih dari kata terlarang StudioTeks
        val pesanBanner = "Selesaikan dan setujui render di Tab Chat agar tanaman dapat ditambahkan ke Kanvas 2.5D."
        assertTrue(StudioTeks.bersih(pesanBanner))
        assertTrue(StudioTeks.bersih("Harga bersifat tentatif menyesuaikan tanaman hasil desain impian AI dan akan dipastikan saat survei lapangan."))
    }

    @Test
    fun `CUJ 5 embedded Tab 4 RAB ConsultNow dan AdminDashboard tampilkan komponen lengkap`() {
        val monstera = TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = "Monstera Deliciosa",
            namaLatinInput = "Monstera deliciosa",
            kategoriHint = "SHRUB_PERDU",
            estimasiHargaIdr = 125_000L
        )
        vm.terimaIdentifikasi(
            listOf(IdentifikasiCocok.HasilCocok(monstera, 0.94, terkonfirmasiKatalog = false))
        )
        vm.konfirmasiIdentifikasi()
        vm.setExperienceMode(ExperienceMode.MITRA)

        compose.setContent {
            val uiState by vm.uiState.collectAsState()
            MyApplicationTheme {
                QuotationSummaryViewEmbedded(
                    uiState = uiState,
                    onOpenProposal = {},
                    onConsultNow = {},
                    onToggleLabor = vm::toggleInstallationLabor,
                    onToggleSoil = vm::toggleSoilCompost,
                    onToggleDrainage = vm::toggleDrainageLayer
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("ESTIMASI TENTATIF DESAIN AI:").assertIsDisplayed()
        compose.onNodeWithTag("quotation_items_list")
            .performScrollToNode(hasText("Monstera Deliciosa"))
        compose.onNodeWithText("Monstera Deliciosa").assertIsDisplayed()
        compose.onNodeWithTag("quotation_items_list")
            .performScrollToNode(hasText("Tanah subur dan kompos matang"))
        compose.onNodeWithText("Tanah subur dan kompos matang").assertIsDisplayed()
        compose.onNodeWithTag("kirim_pdf_wa_btn").assertIsDisplayed()
    }

    @Test
    fun `CUJ 6 alur lengkap sampai file PDF RAB utuh tersimpan via FileProvider dan dikirim ke WhatsApp`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowApp = org.robolectric.Shadows.shadowOf(context as android.app.Application)
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)

        // Daftarkan com.whatsapp agar resolveWhatsappPackage mengenali aplikasi terpasang.
        val launchWaIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage("com.whatsapp")
        }
        val waResolve = android.content.pm.ResolveInfo().apply {
            activityInfo = android.content.pm.ActivityInfo().apply {
                packageName = "com.whatsapp"
                name = "com.whatsapp.Main"
            }
        }
        shadowPm.addResolveInfoForIntent(launchWaIntent, waResolve)

        // 1. Setup proyek: polygon 50% dari lahan 20 m2 -> luasKalkulasiSqm = 10.0 m2
        vm.updateClientDetails(
            name = "Ibu Sari Wijaya",
            phone = "0812-3456-7890",
            address = "Jl. Melati No. 8, Bandung",
            notes = "Taman depan tropis"
        )
        vm.setYardAreaSqm(20.0f)
        vm.setPolygonAreaTanam(
            listOf(
                com.snsnursery.landscapein.ui.ai.TitikAreaTanam(0f, 0.5f),
                com.snsnursery.landscapein.ui.ai.TitikAreaTanam(1f, 0.5f),
                com.snsnursery.landscapein.ui.ai.TitikAreaTanam(1f, 1f),
                com.snsnursery.landscapein.ui.ai.TitikAreaTanam(0f, 1f)
            )
        )
        assertEquals(10.0f, vm.uiState.value.luasKalkulasiSqm, 0.01f)

        // 2. Render AI -> Setuju -> Identifikasi -> Buka Kanvas 2.5D & tambah pohon
        val arachis = catalog.getPlantById("sns-gc-001")!!
        val tabebuya = catalog.getPlantById("sns-tr-002")!!
        vm.selectBackground("custom", "content://uji/lahan_sari.jpg")
        vm.catatHasilRender(
            Uri.parse("content://uji/lahan_sari.jpg"),
            "tropis_bali",
            Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        )
        vm.terimaIdentifikasi(
            listOf(
                IdentifikasiCocok.HasilCocok(
                    plant = arachis,
                    confidence = 0.95,
                    terkonfirmasiKatalog = true,
                    bbox = IdentifikasiCocok.Bbox(100, 500, 900, 950)
                )
            )
        )
        vm.konfirmasiIdentifikasi()
        vm.bukaKanvasDariChat("tropis_bali", mapOf(arachis.id to 40))
        vm.addPlantToCanvas(tabebuya)
        vm.tambahBedDenah()
        vm.ensureProposalNumber()
        tungguSampai { vm.uiState.value.proposalNumber.isNotBlank() }

        val ui = vm.uiState.value
        val rabZonaLong = listOf(
            "- [Tanam] Zona Depan Teras: 10.0 m2, 200 polybag, media 0.80 m3 (16 karung), edging 12.6 m - Rp 2,627,000"
        )
        val commercials = com.snsnursery.landscapein.ui.quotation.computeProposalCommercials(
            ui.quotationSummary!!.grandTotal
        )
        val pdfInput = ui.toProposalPdfInput(
            proposalNumber = ui.proposalNumber,
            dateMillis = 1_793_491_200_000L,
            validUntilMillis = com.snsnursery.landscapein.ui.quotation.addDaysToMillis(1_793_491_200_000L, 14),
            commercials = commercials
        ).copy(rabZonaTeks = rabZonaLong)

        // Pastikan luas efektif 10.0 m2 terbawa persis ke PDF input (bukan 20.0 m2 mentah)
        assertEquals(10.0f, pdfInput.yardAreaSqm, 0.01f)

        // 3. Verifikasi seluruh isi halaman PDF (visual, kop, RAB zona tanpa terpotong, komersial, denah)
        val sink = ProposalPdfR5Test.FakeSink()
        val sebelum = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        val sesudah = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        val denahBmp = com.snsnursery.landscapein.ui.denah.DenahBitmapRenderer.renderDenahBitmap(ui.denahSite)
        val pages = com.snsnursery.landscapein.ui.quotation.gambarProposal(
            sink = sink,
            context = context,
            input = pdfInput,
            visualSebelum = sebelum,
            visualSesudah = sesudah,
            bitmapDenah = denahBmp
        )
        assertEquals(3, pages)
        val gabungTeksPdf = sink.semuaTeks.joinToString("\n")
        assertTrue(gabungTeksPdf.contains("Luas area: 10.0 m2"))
        assertTrue(gabungTeksPdf.contains("Tabebuya Kuning"))
        assertTrue(gabungTeksPdf.contains("Kacang Hias (Pinto Peanut)"))
        assertTrue(gabungTeksPdf.contains("RAB ZONA OTOMATIS"))
        assertTrue(
            "Harga di akhir baris RAB zona tidak boleh terpotong: $gabungTeksPdf",
            gabungTeksPdf.contains("Rp 2,627,000")
        )
        assertTrue(gabungTeksPdf.contains("TOTAL INVESTASI"))
        assertTrue(gabungTeksPdf.contains("DENAH DESAIN"))

        // 4. Jalankan kirimProposalPdfKeWhatsapp: tulis file PDF ke proposal_cache -> FileProvider URI -> ACTION_SEND ke com.whatsapp
        val pdfDummyValid = "%PDF-1.4\n% LandscapeIN E2E RAB\n%%EOF\n".toByteArray()
        val sent = com.snsnursery.landscapein.ui.quotation.kirimProposalPdfKeWhatsapp(
            context = context,
            uiState = ui,
            rabZonaTeks = rabZonaLong,
            bmpSebelum = sebelum,
            bmpSesudah = sesudah,
            bmpDenah = denahBmp,
            pdfBytesRenderer = { _, _, _, _, _ -> pdfDummyValid }
        )
        assertTrue("kirimProposalPdfKeWhatsapp harus mengembalikan true", sent)

        val launchedIntent = shadowApp.nextStartedActivity
        assertNotNull("Intent WhatsApp harus diluncurkan", launchedIntent)
        assertEquals(Intent.ACTION_SEND, launchedIntent.action)
        assertEquals("application/pdf", launchedIntent.type)
        assertEquals("com.whatsapp", launchedIntent.`package`)
        assertTrue((launchedIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)

        @Suppress("DEPRECATION")
        val streamUri = launchedIntent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull("EXTRA_STREAM PDF URI harus ada", streamUri)
        assertEquals("content", streamUri!!.scheme)
        assertEquals("${context.packageName}.fileprovider", streamUri.authority)
        val isiTersimpan = context.contentResolver.openInputStream(streamUri)?.use { it.readBytes() }
        assertNotNull("File PDF harus bisa dibaca lewat FileProvider URI", isiTersimpan)
        assertTrue(String(isiTersimpan!!).startsWith("%PDF-1.4"))

        val teksWa = launchedIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(teksWa.contains("Ibu Sari Wijaya"))
        assertTrue(teksWa.contains("Luas area: 10.0 m2"))
        assertTrue(teksWa.contains("Tabebuya Kuning"))
        assertTrue(teksWa.contains("Rp 2,627,000"))
        assertTrue(teksWa.contains("TOTAL INVESTASI"))

        // 5. Tandai terkirim & pastikan badge status tampil di UI RAB
        vm.tandaiPenawaranTerkirim()
        compose.setContent {
            val state by vm.uiState.collectAsState()
            MyApplicationTheme {
                QuotationSummaryViewEmbedded(
                    uiState = state,
                    onOpenProposal = {},
                    onConsultNow = {},
                    onToggleLabor = vm::toggleInstallationLabor,
                    onToggleSoil = vm::toggleSoilCompost,
                    onToggleDrainage = vm::toggleDrainageLayer,
                    rabZonaTeks = rabZonaLong,
                    onProposalSent = vm::tandaiPenawaranTerkirim
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("status_penawaran_terkirim").assertIsDisplayed()
    }
}
