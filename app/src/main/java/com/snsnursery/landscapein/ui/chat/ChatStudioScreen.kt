package com.snsnursery.landscapein.ui.chat

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.GantiRequest
import com.snsnursery.landscapein.auth.IzinRender
import com.snsnursery.landscapein.auth.QuotaPolicy
import com.snsnursery.landscapein.auth.RenderQuotaGate
import com.snsnursery.landscapein.auth.izinDanCatatRender
import com.snsnursery.landscapein.ai.render.MockAiRenderBackend
import com.snsnursery.landscapein.ai.render.PelukisBertahap
import com.snsnursery.landscapein.ai.render.RenderBackendFactory
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ai.render.RenderUiState
import com.snsnursery.landscapein.ai.render.KompositRevisi
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ai.render.RevisiDelta
import com.snsnursery.landscapein.ai.render.keUiState
import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.ai.AreaTanamEditor
import com.snsnursery.landscapein.ui.ai.AturanSirkulasi
import com.snsnursery.landscapein.ui.ai.IkutReferensi
import com.snsnursery.landscapein.ui.ai.IsiKlaster
import com.snsnursery.landscapein.ui.approval.SetujuDuaHost
import com.snsnursery.landscapein.ui.approval.SetujuDuaMode
import com.snsnursery.landscapein.ui.approval.SetujuDuaState
import com.snsnursery.landscapein.ui.ai.PreRenderChip
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import com.snsnursery.landscapein.ui.ai.RenderExportHelper
import com.snsnursery.landscapein.ui.consult.WhatsappHelper
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace
import com.snsnursery.landscapein.ui.theme.SnsDisabledBg
import com.snsnursery.landscapein.ui.theme.SnsDisabledFg
import com.snsnursery.landscapein.ui.theme.StudioTeks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Layar chat utama LandscapeIN (ganti RenderDuluScreen di Tab 0).
 *
 * Daftar gelembung plus komposer bawah: chip lampiran foto, unggah,
 * template, referensi HP, kolom Keinginan taman, tombol primer Buat Taman
 * 56dp. Toggle tandai area menempel pada foto. Tanpa konfirmasi pra-render.
 * Estetik sunyi kebun: gelembung user mint rata kanan maks 80 persen,
 * gelembung AI putih garis outline, tanpa gradien ungu atau biru,
 * tanpa avatar robot, tanpa card soup.
 * Bahasa Indonesia, tanpa em-dash, token AppSpace dan AppCornerRadius.
 */
@Composable
fun ChatStudioScreen(
    uiState: LandscapeUiState,
    keinginan: String,
    onKeinginanChange: (String) -> Unit,
    templateTerpilihId: String?,
    onPilihTemplate: (String) -> Unit,
    referensiTerpasang: Boolean,
    referensiUri: String?,
    onAmbilFoto: () -> Unit,
    onUnggahFoto: () -> Unit,
    onAmbilReferensi: () -> Unit,
    polygonAreaTanam: List<com.snsnursery.landscapein.ui.ai.TitikAreaTanam>,
    onPolygonChange: (List<com.snsnursery.landscapein.ui.ai.TitikAreaTanam>) -> Unit,
    onResetPolygon: () -> Unit,
    repository: SnsNurseryRepository,
    onBukaKanvas: (templateId: String, jumlah: Map<String, Int>) -> Unit,
    modifier: Modifier = Modifier,
    backendTerkait: AiRenderBackend? = null,
    prefsKuota: UserPrefsRepository? = null,
    onCatatRender: (foto: Uri, templateId: String, bitmap: android.graphics.Bitmap) -> Unit = { _, _, _ -> },
    onMintaIdentifikasi: () -> Unit = {},
    // F3-UI: orkestrasi tahap zona (produksi: teruskan ke ViewModel).
    onMulaiTahapZona: () -> Unit = {},
    onProgresTahapZona: (Int, Int) -> Unit = { _, _ -> },
    onBatalTahapZona: () -> Unit = {},
    onTerapkanHasilTahapZona: (android.graphics.Bitmap) -> Unit = {},
    // Chat terpadu: kartu SETUJU-2 inline (sumber kebenaran UiState).
    estimasiIdentifikasi: Long = 0L,
    // U3 revisi: true = estimasi + baris bertanda menunggu harga admin.
    hargaPendingIdentifikasi: Boolean = false,
    onAlihkanSertakan: (Int) -> Unit = {},
    onKonfirmasiIdentifikasi: () -> Unit = {},
    // U5: ubah jumlah + ganti spesies per baris kartu.
    jumlahIdentifikasi: (Int) -> Int = { 1 },
    onUbahJumlahIdentifikasi: (Int, Int) -> Unit = { _, _ -> },
    kandidatGantiIdentifikasi: List<com.snsnursery.landscapein.data.model.PlantItem> = emptyList(),
    onGantiSpesiesIdentifikasi: (Int, com.snsnursery.landscapein.data.model.PlantItem) -> Unit = { _, _ -> },
    // Chat terpadu: status render inline dari UiState (tahan pindah tab).
    disetujuiInline: Boolean = false,
    nomorDesainInline: Int = 0,
    onSetujuiInline: () -> Unit = {},
    onBatalInline: () -> Unit = {},
    // Chat terpadu: tulis balik status render ke UiState agar tahan pindah
    // tab (hoist penuh; sebelumnya hanya persetujuan yang di-hoist).
    onSuksesInline: (String) -> Unit = {},
    onGagalInline: (String) -> Unit = {},
    onKuotaInline: (String) -> Unit = {},
    // Tap-to-select direct edit & Papan Inspirasi
    onSyncTapEditGantiSpesies: (HotspotTanaman, com.snsnursery.landscapein.data.model.PlantItem) -> Unit = { _, _ -> },
    onRefreshSpriteTapEdit: (HotspotTanaman, com.snsnursery.landscapein.data.model.PlantItem, Bitmap) -> Unit = { _, _, _ -> },
    onSyncTapEditHapus: (HotspotTanaman) -> Unit = {},
    onBukaKanvasUntukHotspot: (HotspotTanaman) -> Unit = {},
    onBukaPapanInspirasi: () -> Unit = {},
    onProposalSent: () -> Unit = {},
    // Lane 2: klien kuota server (proxy + App Check). Null = gerbang lokal
    // tier-aware (cache); terisi = server memutuskan, fail-closed.
    quotaClient: com.snsnursery.landscapein.auth.QuotaProxyClient? = null
) {
    val konteks = LocalContext.current
    val scope = rememberCoroutineScope()
    val backend = remember(backendTerkait) {
        backendTerkait ?: RenderBackendFactory.pilihBackend(konteks)
    }
    val memakaiAi = backend !is MockAiRenderBackend

    val turnTersimpanAwal = uiState.riwayatRender.lastOrNull()
    val templateAwalId = uiState.templateHasilInline ?: turnTersimpanAwal?.templateId
    var statusRender by remember {
        mutableStateOf<RenderUiState>(
            when {
                uiState.statusRenderInline == "sukses" && turnTersimpanAwal != null -> {
                    val tid = templateAwalId.orEmpty()
                    val namaTpl = if (RenderStyleTemplates.isIkutReferensi(tid)) {
                        RenderStyleTemplates.NAMA_IKUT_REFERENSI
                    } else {
                        RenderStyleTemplates.byId(tid)?.namaIndonesia ?: tid
                    }
                    RenderUiState.Sukses(
                        bitmap = turnTersimpanAwal.bitmap,
                        templateId = tid,
                        namaTemplate = namaTpl,
                        label = if (disetujuiInline) "Disetujui" else "Selesai"
                    )
                }
                uiState.statusRenderInline == "gagal" ->
                    RenderUiState.Gagal(uiState.galatRenderInline ?: "Render gagal.")
                uiState.statusRenderInline == "kuota" ->
                    RenderUiState.KuotaHabis(uiState.galatRenderInline ?: "Kuota render harian habis.")
                else -> RenderUiState.Idle
            }
        )
    }
    var kebutuhanChips by remember {
        mutableStateOf(
            if (uiState.statusRenderInline == "sukses" && !templateAwalId.isNullOrBlank()) {
                PreRenderQuantities.awal(repository, templateAwalId, uiState.luasKalkulasiSqm)
            } else {
                emptyList()
            }
        )
    }
    // Konsistensi revisi: base revisi = bitmap TERAKHIR YANG DISETUJUI,
    // bukan render terkini. Lokal per sesi chat (persistensi milik T3).
    var bitmapDisetujui by remember {
        mutableStateOf<Bitmap?>(if (disetujuiInline) turnTersimpanAwal?.bitmap else null)
    }
    var revisi by remember { mutableStateOf("") }
    // Asesmen-2: peringatan revisi-tanpa-mask (null = bermask/tenang).
    var peringatanRevisi by remember { mutableStateOf<String?>(null) }
    var tandaiAktif by remember { mutableStateOf(false) }
    var templateIdHasil by remember { mutableStateOf(templateAwalId) }
    var nomorDesain by remember { mutableStateOf(uiState.nomorDesainInline) }
    var jobRender by remember { mutableStateOf<Job?>(null) }
    // F3-UI: job + base kumulatif orkestrasi tahap zona.
    var jobTahap by remember { mutableStateOf<Job?>(null) }
    var baseTahap by remember { mutableStateOf<Bitmap?>(null) }
    // Tap-to-select & Undo/Redo stack
    var undoStack by remember { mutableStateOf<List<SnapshotRevisiRender>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<SnapshotRevisiRender>>(emptyList()) }
    var hotspotTerpilih by remember { mutableStateOf<HotspotTanaman?>(null) }
    var tapNormTerpilih by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var tampilkanTapSheet by remember { mutableStateOf(false) }
    var tampilkanStudioGelap by remember { mutableStateOf(false) }

    LaunchedEffect(
        uiState.statusRenderInline,
        uiState.riwayatRender.size,
        uiState.galatRenderInline,
        disetujuiInline
    ) {
        if (statusRender is RenderUiState.Memuat) return@LaunchedEffect
        val turnTerakhir = uiState.riwayatRender.lastOrNull()
        when (uiState.statusRenderInline) {
            "idle" -> if (turnTerakhir == null && statusRender !is RenderUiState.Idle) {
                statusRender = RenderUiState.Idle
                bitmapDisetujui = null
                templateIdHasil = null
                kebutuhanChips = emptyList()
                nomorDesain = 0
            }
            "sukses" -> if (turnTerakhir != null && statusRender is RenderUiState.Idle) {
                val tid = uiState.templateHasilInline ?: turnTerakhir.templateId
                val namaTpl = if (RenderStyleTemplates.isIkutReferensi(tid)) {
                    RenderStyleTemplates.NAMA_IKUT_REFERENSI
                } else {
                    RenderStyleTemplates.byId(tid)?.namaIndonesia ?: tid
                }
                statusRender = RenderUiState.Sukses(
                    bitmap = turnTerakhir.bitmap,
                    templateId = tid,
                    namaTemplate = namaTpl,
                    label = if (disetujuiInline) "Disetujui" else "Selesai"
                )
                templateIdHasil = tid
                nomorDesain = maxOf(nomorDesain, uiState.nomorDesainInline)
                if (disetujuiInline && bitmapDisetujui == null) {
                    bitmapDisetujui = turnTerakhir.bitmap
                }
                if (kebutuhanChips.isEmpty() && tid.isNotBlank()) {
                    kebutuhanChips = PreRenderQuantities.awal(repository, tid, uiState.luasKalkulasiSqm)
                }
            }
            "gagal" -> if (statusRender is RenderUiState.Idle) {
                statusRender = RenderUiState.Gagal(uiState.galatRenderInline ?: "Render gagal.")
            }
            "kuota" -> if (statusRender is RenderUiState.Idle) {
                statusRender = RenderUiState.KuotaHabis(uiState.galatRenderInline ?: "Kuota render harian habis.")
            }
        }
    }

    /**
     * Izin render tier-aware (lane-2, fail-closed) + pencatat harian/bulanan.
     * Tanpa prefs (uji) selalu diizinkan; produksi membaca uid, tier tenant
     * aktif, dan hitungan dari DataStore. Gagal baca = DITOLAK agar kegagalan
     * tak pernah meloloskan render diam-diam (klien hanya tampil sisa +
     * dialog upgrade). Enforcement resmi di server via [quotaClient] bila ada:
     * server menolak = render tidak jalan; galat server = ditolak juga.
     */
    suspend fun izinDanCatat(): Pair<IzinRender, suspend () -> Unit> =
        // Lane 4: logika pindah ke helper bersama (dipakai juga oleh
        // dialog ganti MainActivity); perilaku identik, tanpa duplikasi.
        izinDanCatatRender(prefsKuota, quotaClient)

    // Picker-bind: salinan milik aplikasi dihitung terpasang agar pratinjau
    // tetap tampil walau URI picker mentah sudah basi pasca restart.
    val fotoTerpasang = uiState.customImageUri != null || uiState.fotoLahanPath != null
    // Picker-consume: salinan milik aplikasi (file:// absolut) didahulukan,
    // URI mentah sebagai cadangan sesi berjalan, mock bila belum ada foto.
    // SalinanAda via keFile agar tahan restart (izin baca picker sementara).
    val fotoLahanUri = remember(konteks, uiState.customImageUri, uiState.fotoLahanPath, uiState.backgroundType) {
        val berkas = runCatching {
            com.snsnursery.landscapein.ui.session.FotoProyekStore.keFile(konteks, uiState.fotoLahanPath)
        }.getOrNull()
        if (berkas != null) android.net.Uri.fromFile(berkas)
        else com.snsnursery.landscapein.ui.session.FotoLahanResolve.pilihUriTampil(
            fotoLahanPath = null,
            customImageUri = uiState.customImageUri,
            backgroundType = uiState.backgroundType,
            salinanAda = false
        ).let(Uri::parse)
    }
    val fotoInspirasiUri = remember(referensiUri) {
        referensiUri?.let(Uri::parse)
    }
    var sebelumBitmap by remember(fotoLahanUri, fotoTerpasang) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(fotoLahanUri, fotoTerpasang) {
        sebelumBitmap = if (fotoTerpasang) {
            withContext(Dispatchers.IO) {
                runCatching { RenderExportHelper.muatBitmapLahan(konteks, fotoLahanUri) }.getOrNull()
            }
        } else null
    }
    val hotspotsAktif = remember(uiState.identifikasi, uiState.placedElements, uiState.identifikasiDikecualikan) {
        TapEditRenderHelper.buatHotspots(
            identifikasi = uiState.identifikasi,
            placedElements = uiState.placedElements,
            dikecualikan = uiState.identifikasiDikecualikan
        )
    }

    val modeRender = IkutReferensi.tentukanMode(referensiTerpasang, templateTerpilihId)
    // Gaya default otomatis: BelumPilih memakai template pertama katalog.
    // Tidak ditulis ke templateTerpilihId agar ikut-referensi tak rusak.
    val defaultGayaId = RenderStyleTemplates.ALL.firstOrNull()?.id
    val templateEfektifId: String? = IkutReferensi.idEfektif(modeRender, defaultGayaId)
    // Chip terlihat: default hanya berlaku saat BelumPilih (tanpa referensi).
    val gayaOtomatisId: String? =
        if (modeRender is IkutReferensi.ModeRender.BelumPilih) defaultGayaId else null
    val namaGayaEfektif = when {
        templateEfektifId == null -> "Pilih gaya dulu"
        RenderStyleTemplates.isIkutReferensi(templateEfektifId) ->
            RenderStyleTemplates.NAMA_IKUT_REFERENSI
        else -> RenderStyleTemplates.byId(templateEfektifId)?.namaIndonesia ?: templateEfektifId
    }
    val stateMurni = ChatStudioState(
        fase = when (statusRender) {
            is RenderUiState.Idle -> FaseChat.DIAM
            is RenderUiState.Memuat -> FaseChat.MEMUAT
            is RenderUiState.Sukses -> if (disetujuiInline) FaseChat.DISETUJUI else FaseChat.HASIL
            is RenderUiState.Gagal -> FaseChat.GAGAL
            is RenderUiState.KuotaHabis -> FaseChat.KUOTA_HABIS
        },
        keinginan = keinginan,
        fotoAda = fotoTerpasang
    )
    val bisaKirim = fotoTerpasang &&
        keinginan.trim().length >= 3 &&
        templateEfektifId != null &&
        statusRender !is RenderUiState.Memuat

    fun jalankanRender() {
        val targetTemplate = templateEfektifId ?: return
        val dasar = PreRenderQuantities.keRenderRequest(
            fotoLahan = fotoLahanUri,
            templateId = targetTemplate,
            deskripsi = keinginan,
            chips = emptyList(),
            fotoInspirasi = fotoInspirasiUri
        )
        val catatanSirkulasi = AturanSirkulasi.tambahInstruksiSirkulasi(
            dasar.catatan,
            uiState.daftarLaranganSirkulasi.map { it.label }
        )
        val permintaan = dasar.copy(catatan = catatanSirkulasi)
        peringatanRevisi = null
        jobRender?.cancel()
        jobRender = scope.launch {
            statusRender = RenderUiState.Memuat
            onBatalInline()
            bitmapDisetujui = null
            revisi = ""
            val (izin, catat) = izinDanCatat()
            statusRender = RenderQuotaGate.renderTervalidasiKuota(
                backend,
                permintaan,
                repository,
                izin
            ) { catat() }.keUiState()
            if (statusRender is RenderUiState.Sukses) {
                val hasil = statusRender as RenderUiState.Sukses
                templateIdHasil = targetTemplate
                nomorDesain++
                onSuksesInline(targetTemplate)
                kebutuhanChips = PreRenderQuantities.awal(
                    repository,
                    targetTemplate,
                    uiState.luasKalkulasiSqm
                )
                onCatatRender(fotoLahanUri, targetTemplate, hasil.bitmap)
            } else if (statusRender is RenderUiState.Gagal) {
                onGagalInline((statusRender as RenderUiState.Gagal).pesan)
            } else if (statusRender is RenderUiState.KuotaHabis) {
                onKuotaInline((statusRender as RenderUiState.KuotaHabis).pesan)
            }
        }
    }

    fun jalankanRevisi() {
        if (statusRender !is RenderUiState.Sukses) return
        // Tanpa base disetujui = render ulang dari foto awal (perilaku lama).
        // Asesmen-2: mask dari polygon tandai bila ada.
        val rencana = RevisiDelta.rencanakanBermask(
            bitmapDisetujui, revisi, polygonAreaTanam
        ) ?: run {
            jalankanRender()
            return
        }
        peringatanRevisi = if (rencana.mask == null) RevisiDelta.PERINGATAN_TANPA_MASK else null
        jobRender?.cancel()
        jobRender = scope.launch {
            statusRender = RenderUiState.Memuat
            val (izin, catat) = izinDanCatat()
            // Lane 4: revisi lewat gerbang katalog; tentatif di-upsert dulu
            // agar lolos sebagai katalog, asing sejati diblokir pra-backend.
            hotspotsAktif.map { it.plant }.forEach { tanam ->
                if (repository.getPlantById(tanam.id) == null) {
                    repository.upsertTanamanAi(tanam)
                }
            }
            val mentah = RenderQuotaGate.renderLanjutanTervalidasiKuota(
                backend = backend,
                gambarDasar = rencana.dasar,
                fotoReferensi = fotoInspirasiUri,
                instruksi = rencana.instruksi,
                idsTerkait = hotspotsAktif.map { it.plant.id },
                repository = repository,
                izin = izin
            ) { catat() }
            // Asesmen-2: komposit bermask di sisi app (§3); tanpa mask =
            // teruskan apa adanya (perilaku lama + peringatan jujur).
            val jadi = if (mentah is RenderResult.Sukses && rencana.mask != null) {
                mentah.copy(
                    bitmap = KompositRevisi.gabung(
                        rencana.dasar, mentah.bitmap, rencana.mask, featherPx = 8
                    )
                )
            } else {
                mentah
            }
            statusRender = jadi.keUiState()
            if (statusRender is RenderUiState.Sukses) {
                val hasil = (statusRender as RenderUiState.Sukses)
                templateIdHasil = hasil.templateId
                onSuksesInline(hasil.templateId)
                onCatatRender(fotoLahanUri, hasil.templateId, hasil.bitmap)
            } else if (statusRender is RenderUiState.Gagal) {
                onGagalInline((statusRender as RenderUiState.Gagal).pesan)
            } else if (statusRender is RenderUiState.KuotaHabis) {
                onKuotaInline((statusRender as RenderUiState.KuotaHabis).pesan)
            }
        }
    }

    fun jalankanTapEditPerintah(instruksiArea: String) {
        val sekarang = statusRender as? RenderUiState.Sukses ?: return
        val hs = hotspotTerpilih
        val tapNorm = tapNormTerpilih
        val snapshotLama = SnapshotRevisiRender(
            bitmap = sekarang.bitmap,
            templateId = sekarang.templateId,
            label = sekarang.label
        )
        tampilkanTapSheet = false
        jobRender?.cancel()
        jobRender = scope.launch {
            statusRender = RenderUiState.Memuat
            val mask = withContext(Dispatchers.Default) {
                TapEditRenderHelper.buatMaskArea(
                    sekarang.bitmap.width,
                    sekarang.bitmap.height,
                    hs,
                    tapNorm
                )
            }
            val (izin, catat) = izinDanCatat()
            val instruksiPenuh = if (hs != null) {
                "Edit hanya area ${hs.plant.commonName}: $instruksiArea. Pertahankan bagian taman lain persis sama."
            } else {
                "Edit hanya area titik yang ditandai: $instruksiArea. Pertahankan bagian taman lain persis sama."
            }
            // Lane 4: tap-edit lewat gerbang katalog (blokir asing sebelum backend).
            hotspotsAktif.map { it.plant }.forEach { tanam ->
                if (repository.getPlantById(tanam.id) == null) {
                    repository.upsertTanamanAi(tanam)
                }
            }
            val mentah = RenderQuotaGate.renderLanjutanTervalidasiKuota(
                backend = backend,
                gambarDasar = sekarang.bitmap,
                fotoReferensi = fotoInspirasiUri,
                instruksi = instruksiPenuh,
                idsTerkait = (if (hs != null) listOf(hs.plant.id) else emptyList()) +
                    hotspotsAktif.map { it.plant.id }.distinct(),
                repository = repository,
                izin = izin
            ) { catat() }
            val jadi = if (mentah is RenderResult.Sukses) {
                val komposit = withContext(Dispatchers.Default) {
                    KompositRevisi.gabung(sekarang.bitmap, mentah.bitmap, mask, featherPx = 8)
                }
                mentah.copy(bitmap = komposit)
            } else {
                mentah
            }
            val uiBaru = jadi.keUiState()
            if (uiBaru is RenderUiState.Sukses) {
                undoStack = (undoStack + snapshotLama).takeLast(6)
                redoStack = emptyList()
                statusRender = uiBaru
                bitmapDisetujui = uiBaru.bitmap
                templateIdHasil = uiBaru.templateId
                onSuksesInline(uiBaru.templateId)
                onCatatRender(fotoLahanUri, uiBaru.templateId, uiBaru.bitmap)
            } else {
                statusRender = uiBaru
                if (uiBaru is RenderUiState.Gagal) onGagalInline(uiBaru.pesan)
                if (uiBaru is RenderUiState.KuotaHabis) onKuotaInline(uiBaru.pesan)
            }
        }
    }

    fun jalankanTapEditGantiSpesies(baru: com.snsnursery.landscapein.data.model.PlantItem) {
        val sekarang = statusRender as? RenderUiState.Sukses ?: return
        val hs = hotspotTerpilih
        val tapNorm = tapNormTerpilih
        val snapshotLama = SnapshotRevisiRender(
            bitmap = sekarang.bitmap,
            templateId = sekarang.templateId,
            label = sekarang.label
        )
        tampilkanTapSheet = false
        if (hs != null) {
            onSyncTapEditGantiSpesies(hs, baru)
        }
        jobRender?.cancel()
        jobRender = scope.launch {
            statusRender = RenderUiState.Memuat
            val mask = withContext(Dispatchers.Default) {
                TapEditRenderHelper.buatMaskArea(
                    sekarang.bitmap.width,
                    sekarang.bitmap.height,
                    hs,
                    tapNorm
                )
            }
            val refId = baru.realPhotoResId ?: baru.drawableResId
            val referensi = runCatching {
                android.graphics.BitmapFactory.decodeResource(konteks.resources, refId)
            }.getOrNull()
            val (izin, catat) = izinDanCatat()
            // Lane 4: ganti-spesies lewat gerbang katalog; spesies baru
            // di-upsert dulu bila tentatif, id lama+baru ikut divalidasi.
            if (repository.getPlantById(baru.id) == null) {
                repository.upsertTanamanAi(baru)
            }
            val idGanti = (listOfNotNull(hs?.plant?.id) + baru.id).distinct()
            val mentah = if (referensi != null) {
                RenderQuotaGate.renderGantiTervalidasiKuota(
                    backend = backend,
                    request = GantiRequest(
                        gambarDasar = sekarang.bitmap,
                        mask = mask,
                        referensiB = referensi,
                        namaA = hs?.plant?.commonName ?: "tanaman area ini",
                        namaB = baru.commonName,
                        tetangga = hotspotsAktif.filter { it.idKunci != hs?.idKunci }.take(3).map { it.plant.commonName }
                    ),
                    idsTerkait = idGanti,
                    repository = repository,
                    izin = izin
                ) { catat() }
            } else {
                RenderQuotaGate.renderLanjutanTervalidasiKuota(
                    backend = backend,
                    gambarDasar = sekarang.bitmap,
                    fotoReferensi = fotoInspirasiUri,
                    instruksi = "Ganti area ini menjadi ${baru.commonName} (${baru.botanicalName}) yang realistis.",
                    idsTerkait = idGanti,
                    repository = repository,
                    izin = izin
                ) { catat() }
            }
            val hasilBitmap = if (mentah is RenderResult.Sukses) {
                withContext(Dispatchers.Default) {
                    KompositRevisi.gabung(sekarang.bitmap, mentah.bitmap, mask, featherPx = 8)
                }
            } else {
                sekarang.bitmap
            }
            undoStack = (undoStack + snapshotLama).takeLast(6)
            redoStack = emptyList()
            statusRender = RenderUiState.Sukses(
                bitmap = hasilBitmap,
                templateId = sekarang.templateId,
                namaTemplate = sekarang.namaTemplate,
                label = "Diganti ke ${baru.commonName}"
            )
            bitmapDisetujui = hasilBitmap
            onCatatRender(fotoLahanUri, sekarang.templateId, hasilBitmap)
            if (hs != null) {
                onRefreshSpriteTapEdit(hs, baru, hasilBitmap)
            }
        }
    }

    fun jalankanTapEditHapus() {
        val hs = hotspotTerpilih
        if (hs != null) {
            onSyncTapEditHapus(hs)
        }
        jalankanTapEditPerintah("Hapus tanaman pada area ini lalu isi rapi dengan rumput atau tanah alami di sekitarnya")
    }

    val daftarScroll = rememberScrollState()
    LaunchedEffect(statusRender, disetujuiInline, kebutuhanChips.size) {
        androidx.compose.runtime.withFrameNanos {}
        daftarScroll.animateScrollTo(daftarScroll.maxValue)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tinggiMaks = maxHeight
        Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(daftarScroll)
                .testTag("chat_studio_daftar")
                .padding(
                    horizontal = AppSpace.S16,
                    vertical = AppSpace.S10
                ),
            verticalArrangement = Arrangement.spacedBy(AppSpace.S10)
        ) {
            Column(modifier = Modifier.testTag("chat_bubble_sapa")) {
                Text(
                    text = "Ruang Desain AI",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(AppSpace.S4))
                Text(
                    text = "Kirim foto halaman lalu ubah gaya, ganti tanaman langsung di foto, hingga susun RAB.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }

            if (statusRender is RenderUiState.Idle && !fotoTerpasang) {
                LayarPembukaShowcase(
                    onAmbilFoto = onAmbilFoto,
                    onUnggahFoto = onUnggahFoto,
                    onBukaPapanInspirasi = onBukaPapanInspirasi,
                    onTerapkanContoh = { contoh ->
                        onPilihTemplate(contoh.templateId)
                        onKeinginanChange(contoh.deskripsiSiapPakai)
                    }
                )
            }

            if (fotoTerpasang || keinginan.trim().isNotEmpty()) {
                GelembungPengguna(
                        modifier = Modifier.testTag("chat_bubble_user"),
                        isi = {
                            // Satu foto tampil sekali: di gelembung saat idle,
                            // pindah ke editor komposer saat menandai area.
                            // Picker-bind: model dari UiState (salinan milik
                            // aplikasi didahulukan) agar tahan restart.
                            if (fotoTerpasang && fotoLahanUri != null && !tandaiAktif) {
                                AsyncImage(
                                    model = fotoLahanUri,
                                    contentDescription = "Foto lahan pengguna",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(AppSpace.S32 * 5)
                                        .clip(RoundedCornerShape(AppCornerRadius))
                                        .testTag("chat_user_foto")
                                )
                                Spacer(modifier = Modifier.height(AppSpace.S6))
                            }
                            if (keinginan.trim().isNotEmpty()) {
                                Text(
                                    text = StudioTeks.rapikan(keinginan.trim().take(280)),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                Text(
                                    text = "Foto lahan terpasang.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (tandaiAktif && fotoTerpasang) {
                                Spacer(modifier = Modifier.height(AppSpace.S6))
                                Text(
                                    text = "Area tanam ditandai pada foto di komposer bawah.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    )
            }

            if (statusRender !is RenderUiState.Idle || stateMurni.fase != FaseChat.DIAM) {
                val templateHasil = templateIdHasil?.let { RenderStyleTemplates.byId(it) }
                ChatBubbleHasil(
                    status = statusRender,
                    namaGaya = templateIdHasil?.let {
                        if (RenderStyleTemplates.isIkutReferensi(it)) {
                            RenderStyleTemplates.NAMA_IKUT_REFERENSI
                        } else {
                            RenderStyleTemplates.byId(it)?.namaIndonesia ?: it
                        }
                    } ?: namaGayaEfektif,
                    revisi = revisi,
                    onRevisiChange = { revisi = it },
                    onKirimRevisi = { jalankanRevisi() },
                    onSetuju = {
                        onSetujuiInline()
                        bitmapDisetujui = (statusRender as? RenderUiState.Sukses)?.bitmap
                            ?: bitmapDisetujui
                        onMintaIdentifikasi()
                    },
                    onCobaLagi = { jalankanRender() },
                    onBatal = {
                        jobRender?.cancel()
                        if (statusRender is RenderUiState.Memuat) {
                            statusRender = RenderUiState.Idle
                        }
                    },
                    nomorDesain = nomorDesainInline.coerceAtLeast(1),
                    disetujui = disetujuiInline,
                    judulHasil = templateHasil?.judulHasil ?: "",
                    subJudulHasil = templateHasil?.subJudulHasil ?: "",
                    hotspots = hotspotsAktif,
                    selectedHotspotId = hotspotTerpilih?.idKunci,
                    onTapFoto = { xNorm, yNorm, hs ->
                        hotspotTerpilih = hs
                        tapNormTerpilih = xNorm to yNorm
                        tampilkanTapSheet = true
                    },
                    sebelumBitmap = sebelumBitmap,
                    bisaUndo = undoStack.isNotEmpty(),
                    bisaRedo = redoStack.isNotEmpty(),
                    onUndo = {
                        val prev = undoStack.lastOrNull()
                        val curr = statusRender as? RenderUiState.Sukses
                        if (prev != null && curr != null) {
                            redoStack = (redoStack + SnapshotRevisiRender(curr.bitmap, curr.templateId, curr.label)).takeLast(6)
                            undoStack = undoStack.dropLast(1)
                            statusRender = RenderUiState.Sukses(
                                bitmap = prev.bitmap,
                                templateId = prev.templateId,
                                namaTemplate = namaGayaEfektif,
                                label = prev.label
                            )
                            bitmapDisetujui = prev.bitmap
                        }
                    },
                    onRedo = {
                        val next = redoStack.lastOrNull()
                        val curr = statusRender as? RenderUiState.Sukses
                        if (next != null && curr != null) {
                            undoStack = (undoStack + SnapshotRevisiRender(curr.bitmap, curr.templateId, curr.label)).takeLast(6)
                            redoStack = redoStack.dropLast(1)
                            statusRender = RenderUiState.Sukses(
                                bitmap = next.bitmap,
                                templateId = next.templateId,
                                namaTemplate = namaGayaEfektif,
                                label = next.label
                            )
                            bitmapDisetujui = next.bitmap
                        }
                    },
                    onBukaStudioGelap = { tampilkanStudioGelap = true }
                )
                // Asesmen-2: peringatan revisi-tanpa-mask (jujur).
                if (peringatanRevisi != null) {
                    Text(
                        text = peringatanRevisi!!,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("chat_revisi_tanpa_mask")
                    )
                }
            }

            // Hitungan-ganda: kunci AI + chips user DIGABUNG (AI menang
            // untuk cocok; user bertahan untuk tak-cocok berlabel estimasi).
            // Isi-klaster: tempel luas hamparan per chip dari box terkonfirmasi.
            val kebutuhanTampil = remember(
                uiState.identifikasiTerkunci, kebutuhanChips,
                uiState.identifikasi, uiState.yardAreaSqm
            ) {
                val terkunci = uiState.identifikasiTerkunci
                if (terkunci == null) {
                    kebutuhanChips
                } else {
                    val area = IsiKlaster.areaPerId(
                        uiState.identifikasi, uiState.yardAreaSqm
                    )
                    PreRenderQuantities.dariPeta(terkunci) { id ->
                        repository.getPlantById(id)?.commonName
                            ?: uiState.identifikasi.firstOrNull { it.plant.id == id }?.plant?.commonName
                    }.map { chip -> chip.copy(klasterM2 = area[chip.plantId]) }
                }
            }

            if (disetujuiInline && statusRender is RenderUiState.Sukses) {
                // Chat terpadu: kartu SETUJU-2 inline (sumber kebenaran
                // sama dengan dialog — coret/setuju satu UiState).
                if (uiState.identifikasi.isNotEmpty()) {
                    // Lane 4: satu permukaan SETUJU-2 (mode KARTU). Tombol
                    // tunggal: Setuju sebelum kunci, Lihat 2.5D sesudahnya.
                    SetujuDuaHost(
                        mode = SetujuDuaMode.KARTU,
                        state = SetujuDuaState(
                            daftar = uiState.identifikasi,
                            dikecualikan = uiState.identifikasiDikecualikan,
                            jumlahManual = uiState.identifikasiJumlah,
                            luasSqm = uiState.luasKalkulasiSqm,
                            disetujui = uiState.identifikasiTerkunci != null
                        ),
                        onAlihkan = onAlihkanSertakan,
                        onSetuju = {
                            if (uiState.identifikasiTerkunci != null) {
                                val hasilId = templateIdHasil ?: templateEfektifId ?: return@SetujuDuaHost
                                onBukaKanvas(hasilId, PreRenderQuantities.keMap(kebutuhanTampil))
                            } else {
                                onKonfirmasiIdentifikasi()
                            }
                        },
                        // U5: jumlah + ganti diteruskan dari ViewModel.
                        jumlah = jumlahIdentifikasi,
                        onUbahJumlah = onUbahJumlahIdentifikasi,
                        kandidatGanti = kandidatGantiIdentifikasi,
                        onGantiSpesies = onGantiSpesiesIdentifikasi
                    )
                    Spacer(modifier = Modifier.height(AppSpace.S6))
                }
                ChatPanelKebutuhan(
                    kebutuhan = kebutuhanTampil,
                    luasEfektifSqm = uiState.areaTanamEfektifSqm,
                    luasManualSqm = uiState.yardAreaSqm,
                    identifikasiBerjalan = uiState.identifikasiBerjalan,
                    onLihatKanvas = {
                        val hasilId = templateIdHasil ?: templateEfektifId ?: return@ChatPanelKebutuhan
                        onBukaKanvas(hasilId, PreRenderQuantities.keMap(kebutuhanTampil))
                    },
                    // 0.5c: satuan per baris mengikuti kategori katalog atau tanaman AI.
                    satuanUntuk = { plantId ->
                        val plant = repository.getPlantById(plantId)
                            ?: uiState.identifikasi.firstOrNull { it.plant.id == plantId }?.plant
                        plant?.let { ChatWaPesan.satuanJumlah(it.category) } ?: "tanaman"
                    }
                )
                // F3-UI: pintu masuk render per zona (butuh render
                // disetujui + daftar zona). Hasil akhir masuk jalur
                // persetujuan biasa (statusRender diganti Sukses baru).
                if (uiState.daftarZonaTanam.isNotEmpty() && uiState.tahapZona == null) {
                    OutlinedButton(
                        onClick = {
                            baseTahap = (statusRender as? RenderUiState.Sukses)?.bitmap
                            onMulaiTahapZona()
                        },
                        modifier = Modifier.testTag("tahap_zona_buka")
                    ) {
                        Text("Render per zona")
                    }
                }
                val tahapZona = uiState.tahapZona
                if (tahapZona != null) {
                    fun laksanaTahap(sampaiIndeks: Int?) {
                        val dasar = baseTahap
                            ?: (statusRender as? RenderUiState.Sukses)?.bitmap
                            ?: return
                        val zonas = uiState.daftarZonaTanam
                        if (zonas.isEmpty()) return
                        jobTahap?.cancel()
                        jobTahap = scope.launch {
                            // Lane 4: tahap zona lewat gerbang kuota + katalog.
                            val (izin, catat) = izinDanCatat()
                            val rencana = PelukisBertahap.rencanakan(
                                dasar.width, dasar.height, zonas
                            )
                            val petaZona = zonas.associateBy { it.id }
                            val (siap, _) = PelukisBertahap.susunTahap(
                                rencana,
                                namaBUntuk = { id ->
                                    petaZona[id]?.plantId?.let {
                                        repository.getPlantById(it)?.commonName
                                    }
                                },
                                referensiUntuk = { id ->
                                    val tanam = petaZona[id]?.plantId?.let {
                                        repository.getPlantById(it)
                                    } ?: return@susunTahap null
                                    val resId = tanam.realPhotoResId ?: tanam.drawableResId
                                    runCatching {
                                        android.graphics.BitmapFactory.decodeResource(
                                            konteks.resources, resId
                                        )
                                    }.getOrNull()
                                },
                                tetanggaUntuk = { id ->
                                    zonas.filter { it.id != id }.take(3).map { it.label }
                                }
                            )
                            val kerja = if (sampaiIndeks == null) {
                                siap
                            } else {
                                val target = tahapZona.daftar
                                    .getOrNull(sampaiIndeks)?.zonaId
                                val posTarget = rencana.indexOfFirst { it.zonaId == target }
                                siap.filter { s ->
                                    rencana.indexOfFirst { it.zonaId == s.zonaId } <= posTarget
                                }
                            }
                            val akhir = PelukisBertahap.jalankan(
                                backend, dasar, kerja,
                                onProgres = { s, t -> onProgresTahapZona(s, t) },
                                // Lane 4: tiap tahap divalidasi katalog
                                // (plantId zona) di balik kuota.
                                repository = repository,
                                idsTerkaitUntuk = { s ->
                                    listOfNotNull(petaZona[s.zonaId]?.plantId)
                                },
                                izin = izin,
                                catatBerhasil = catat
                            ) ?: return@launch
                            baseTahap = akhir
                            val tuntas = sampaiIndeks == null ||
                                sampaiIndeks >= tahapZona.daftar.size - 1
                            if (tuntas) {
                                onTerapkanHasilTahapZona(akhir)
                                statusRender = RenderUiState.Sukses(
                                    templateId = templateIdHasil ?: templateEfektifId ?: "",
                                    namaTemplate = namaGayaEfektif,
                                    label = "Tahap zona (AI)",
                                    bitmap = akhir
                                )
                                onBatalInline()
                            }
                        }
                    }
                    DialogTahapZona(
                        daftar = tahapZona.daftar,
                        berjalan = jobTahap?.isActive == true,
                        selesai = tahapZona.selesai,
                        total = tahapZona.total,
                        onRenderSampai = { laksanaTahap(it) },
                        onRenderSemua = { laksanaTahap(null) },
                        onBatal = {
                            jobTahap?.cancel()
                            onBatalTahapZona()
                        },
                        onTutup = {
                            jobTahap?.cancel()
                            onBatalTahapZona()
                        }
                    )
                }
                val baris = kebutuhanTampil.map {
                    ChatWaPesan.barisKebutuhan(it.namaUmum, it.jumlah, it.klasterM2)
                }
                val ringkasan = uiState.quotationSummary
                val adaDesain = uiState.placedElements.isNotEmpty()
                fun cariPlant(id: String) = repository.getPlantById(id)
                    ?: uiState.identifikasi.firstOrNull { it.plant.id == id }?.plant
                val adaTentatifAi = (ringkasan?.tentativeAiItemsCount ?: 0) > 0 ||
                    kebutuhanTampil.any { chip ->
                        val p = cariPlant(chip.plantId)
                        p != null && !p.isInternalInventory && p.priceIdr > 0L
                    }
                val total = if (adaDesain) {
                    ringkasan?.grandTotal ?: 0L
                } else {
                    PreRenderQuantities.estimasi(kebutuhanTampil) { id ->
                        cariPlant(id)?.priceIdr ?: 0L
                    }
                }
                val gayaTampil = templateIdHasil?.let {
                    if (RenderStyleTemplates.isIkutReferensi(it)) {
                        RenderStyleTemplates.NAMA_IKUT_REFERENSI
                    } else {
                        RenderStyleTemplates.byId(it)?.namaIndonesia ?: it
                    }
                } ?: namaGayaEfektif
                ChatKirimWaCta(
                    total = total,
                    biayaMaterial = (ringkasan?.totalPlantCost ?: 0L) +
                        (ringkasan?.soilAndCompostCost ?: 0L) +
                        (ringkasan?.drainageLayerCost ?: 0L),
                    biayaJasa = ringkasan?.installationLaborCost ?: 0L,
                    subjudul = when {
                        adaTentatifAi ->
                            "Harga bersifat tentatif menyesuaikan desain taman impian AI dan survei lapangan"
                        adaDesain -> null
                        uiState.identifikasiTerkunci != null ->
                            "Harga tentatif berdasarkan tanaman hasil identifikasi AI"
                        else ->
                            "Estimasi awal kebutuhan, total final dihitung di kanvas"
                    },
                    onKirimWa = {
                        val cs = uiState.csWhatsappNumber.ifBlank {
                            UserPrefsRepository.DEFAULT_CS_WHATSAPP
                        }
                        val pesan = ChatWaPesan.pesanRingkasanRab(
                            namaGaya = gayaTampil,
                            luasSqm = uiState.luasKalkulasiSqm,
                            barisKebutuhan = baris,
                            grandTotal = total,
                            nomorProposal = uiState.proposalNumber.ifBlank { null },
                            tentatif = adaTentatifAi
                        )
                        WhatsappHelper.openWhatsappConsult(konteks, cs, pesan)
                        onProposalSent()
                    }
                )
            }
        }

        KomposerChat(
            fotoTerpasang = fotoTerpasang,
            referensiTerpasang = referensiTerpasang,
            templateTerpilihId = templateTerpilihId,
            onPilihTemplate = onPilihTemplate,
            gayaOtomatisId = gayaOtomatisId,
            keinginan = keinginan,
            onKeinginanChange = onKeinginanChange,
            bisaKirim = bisaKirim,
            onKirim = { jalankanRender() },
            onAmbilFoto = onAmbilFoto,
            onUnggahFoto = onUnggahFoto,
            onAmbilReferensi = onAmbilReferensi,
            tandaiAktif = tandaiAktif,
            onTandaiChange = { tandaiAktif = it },
            polygonAreaTanam = polygonAreaTanam,
            onPolygonChange = onPolygonChange,
            onResetPolygon = onResetPolygon,
            luasManualSqm = uiState.yardAreaSqm,
            luasEfektifSqm = uiState.areaTanamEfektifSqm,
            fotoUri = fotoLahanUri.toString(),
            memakaiAi = memakaiAi,
            onBukaPapanInspirasi = onBukaPapanInspirasi,
            modifier = Modifier.heightIn(max = tinggiMaks * 0.75f),
            tampilkanSapaan = statusRender is RenderUiState.Idle && !fotoTerpasang
        )
        }
    }

    if (tampilkanStudioGelap && statusRender is RenderUiState.Sukses) {
        val curr = statusRender as RenderUiState.Sukses
        StudioEditGelapDialog(
            bitmap = curr.bitmap,
            namaGaya = curr.namaTemplate.ifBlank { namaGayaEfektif },
            sebelumBitmap = sebelumBitmap,
            hotspots = hotspotsAktif,
            selectedHotspotId = hotspotTerpilih?.idKunci,
            bisaUndo = undoStack.isNotEmpty(),
            bisaRedo = redoStack.isNotEmpty(),
            onUndo = {
                val prev = undoStack.lastOrNull()
                if (prev != null) {
                    redoStack = (redoStack + SnapshotRevisiRender(curr.bitmap, curr.templateId, curr.label)).takeLast(6)
                    undoStack = undoStack.dropLast(1)
                    statusRender = RenderUiState.Sukses(
                        bitmap = prev.bitmap,
                        templateId = prev.templateId,
                        namaTemplate = namaGayaEfektif,
                        label = prev.label
                    )
                    bitmapDisetujui = prev.bitmap
                }
            },
            onRedo = {
                val next = redoStack.lastOrNull()
                if (next != null) {
                    undoStack = (undoStack + SnapshotRevisiRender(curr.bitmap, curr.templateId, curr.label)).takeLast(6)
                    redoStack = redoStack.dropLast(1)
                    statusRender = RenderUiState.Sukses(
                        bitmap = next.bitmap,
                        templateId = next.templateId,
                        namaTemplate = namaGayaEfektif,
                        label = next.label
                    )
                    bitmapDisetujui = next.bitmap
                }
            },
            onTapFoto = { xNorm, yNorm, hs ->
                hotspotTerpilih = hs
                tapNormTerpilih = xNorm to yNorm
                tampilkanTapSheet = true
            },
            onPilihHotspotChip = { hs ->
                hotspotTerpilih = hs
                tapNormTerpilih = ((hs.bbox.xMin + hs.bbox.xMax) / 2000f) to ((hs.bbox.yMin + hs.bbox.yMax) / 2000f)
                tampilkanTapSheet = true
            },
            onTutup = { tampilkanStudioGelap = false }
        )
    }

    if (tampilkanTapSheet && statusRender is RenderUiState.Sukses) {
        EditTanamanTapSheet(
            hotspot = hotspotTerpilih,
            kandidatGanti = kandidatGantiIdentifikasi.ifEmpty { repository.getAllInternalPlants() },
            onDismiss = { tampilkanTapSheet = false },
            onGantiSpesies = { baru -> jalankanTapEditGantiSpesies(baru) },
            onGeserDiKanvas = {
                tampilkanTapSheet = false
                tampilkanStudioGelap = false
                val hs = hotspotTerpilih
                if (hs != null) {
                    onBukaKanvasUntukHotspot(hs)
                }
            },
            onUbahViaPerintah = { teks -> jalankanTapEditPerintah(teks) },
            onHapusArea = { jalankanTapEditHapus() }
        )
    }
}

@Composable
private fun GelembungPengguna(
    modifier: Modifier = Modifier,
    isi: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(AppCornerRadius),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth(0.8f)
        ) {
            Column(modifier = Modifier.padding(AppSpace.S10)) {
                isi()
            }
        }
    }
}

@Composable
private fun GelembungAI(
    modifier: Modifier = Modifier,
    isi: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(AppCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(AppSpace.S2 / 2, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(AppSpace.S10)) {
                isi()
            }
        }
    }
}

@Composable
private fun KomposerChat(
    fotoTerpasang: Boolean,
    referensiTerpasang: Boolean,
    templateTerpilihId: String?,
    onPilihTemplate: (String) -> Unit,
    gayaOtomatisId: String?,
    keinginan: String,
    onKeinginanChange: (String) -> Unit,
    bisaKirim: Boolean,
    onKirim: () -> Unit,
    onAmbilFoto: () -> Unit,
    onUnggahFoto: () -> Unit,
    onAmbilReferensi: () -> Unit,
    tandaiAktif: Boolean,
    onTandaiChange: (Boolean) -> Unit,
    polygonAreaTanam: List<com.snsnursery.landscapein.ui.ai.TitikAreaTanam>,
    onPolygonChange: (List<com.snsnursery.landscapein.ui.ai.TitikAreaTanam>) -> Unit,
    onResetPolygon: () -> Unit,
    luasManualSqm: Float,
    luasEfektifSqm: Float?,
    fotoUri: String?,
    memakaiAi: Boolean,
    onBukaPapanInspirasi: () -> Unit = {},
    modifier: Modifier = Modifier,
    // UI-refresh: ilustrasi sapaan saat komposer idle (visual saja).
    tampilkanSapaan: Boolean = false
) {
    var menuPlusTerbuka by remember { mutableStateOf(false) }
    var menuGayaTerbuka by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_komposer")
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = AppSpace.S12,
                    vertical = AppSpace.S10
                ),
            verticalArrangement = Arrangement.spacedBy(AppSpace.S8)
        ) {
            val hint = IkutReferensi.teksHintPrimer(
                fotoTerpasang = fotoTerpasang,
                referensiTerpasang = referensiTerpasang,
                templateDipilihId = templateTerpilihId,
                namaTemplate = templateTerpilihId?.let {
                    RenderStyleTemplates.byId(it)?.namaIndonesia
                },
                namaDefault = gayaOtomatisId?.let {
                    RenderStyleTemplates.byId(it)?.namaIndonesia
                }
            )
            // Foto hanya di sini saat menandai; selebihnya di gelembung pengguna.
            if (fotoTerpasang && fotoUri != null && tandaiAktif) {
                AreaTanamEditor(
                    fotoUri = fotoUri,
                    polygon = polygonAreaTanam,
                    luasManualSqm = luasManualSqm,
                    luasEfektifSqm = luasEfektifSqm,
                    onPolygonChange = onPolygonChange,
                    onReset = onResetPolygon,
                    tanpaKartu = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            TextField(
                value = keinginan,
                onValueChange = onKeinginanChange,
                label = { Text("Keinginan taman", fontSize = 11.sp) },
                placeholder = {
                    Text("Ceritakan taman impianmu…", fontSize = 13.sp)
                },
                textStyle = TextStyle(fontSize = 13.sp),
                shape = RoundedCornerShape(AppCornerRadius),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_keinginan_input")
            )

            Text(
                text = StudioTeks.rapikan(hint),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("chat_hint")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.S8),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    IconButton(
                        onClick = { menuPlusTerbuka = true },
                        modifier = Modifier.testTag("chat_menu_plus")
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Tambah lampiran",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    DropdownMenu(
                        expanded = menuPlusTerbuka,
                        onDismissRequest = { menuPlusTerbuka = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (fotoTerpasang) "Foto terpasang" else "Foto") },
                            leadingIcon = {
                                Icon(Icons.Default.CameraAlt, contentDescription = null)
                            },
                            onClick = { menuPlusTerbuka = false; onAmbilFoto() },
                            modifier = Modifier.testTag("chat_chip_foto")
                        )
                        DropdownMenuItem(
                            text = { Text("Unggah") },
                            leadingIcon = {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            },
                            onClick = { menuPlusTerbuka = false; onUnggahFoto() },
                            modifier = Modifier.testTag("chat_chip_unggah")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(if (referensiTerpasang) "Referensi terpasang" else "Referensi HP")
                            },
                            leadingIcon = {
                                Icon(Icons.Default.ImageSearch, contentDescription = null)
                            },
                            onClick = { menuPlusTerbuka = false; onAmbilReferensi() },
                            modifier = Modifier.testTag("chat_chip_referensi")
                        )
                        DropdownMenuItem(
                            text = { Text("Papan Inspirasi") },
                            leadingIcon = {
                                Icon(Icons.Default.ImageSearch, contentDescription = null)
                            },
                            onClick = { menuPlusTerbuka = false; onBukaPapanInspirasi() },
                            modifier = Modifier.testTag("chat_chip_papan_inspirasi")
                        )
                    }
                }
                Box {
                    OutlinedButton(
                        onClick = { menuGayaTerbuka = true },
                        contentPadding = PaddingValues(
                            horizontal = AppSpace.S12,
                            vertical = AppSpace.S6
                        ),
                        modifier = Modifier.testTag("chat_gaya_btn")
                    ) {
                        Text(
                            text = templateTerpilihId?.let {
                                RenderStyleTemplates.byId(it)?.namaIndonesia ?: "Gaya"
                            } ?: gayaOtomatisId?.let {
                                "${RenderStyleTemplates.byId(it)?.namaIndonesia ?: it} (otomatis)"
                            } ?: if (referensiTerpasang) {
                                RenderStyleTemplates.NAMA_IKUT_REFERENSI
                            } else {
                                "Gaya"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(AppSpace.S4))
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(AppSpace.S16)
                        )
                    }
                    DropdownMenu(
                        expanded = menuGayaTerbuka,
                        onDismissRequest = { menuGayaTerbuka = false }
                    ) {
                        RenderStyleTemplates.ALL.forEach { template ->
                            DropdownMenuItem(
                                text = { Text(template.namaIndonesia) },
                                trailingIcon = if (template.id == (templateTerpilihId ?: gayaOtomatisId)) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Terpilih",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else null,
                                onClick = { menuGayaTerbuka = false; onPilihTemplate(template.id) },
                                modifier = Modifier.testTag("chat_template_${template.id}")
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { onTandaiChange(!tandaiAktif) },
                    enabled = fotoTerpasang,
                    contentPadding = PaddingValues(
                        horizontal = AppSpace.S12,
                        vertical = AppSpace.S6
                    ),
                    colors = if (tandaiAktif) {
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    } else {
                        ButtonDefaults.outlinedButtonColors()
                    },
                    modifier = Modifier.testTag("chat_tandai_area_toggle")
                ) {
                    Icon(
                        Icons.Default.Draw,
                        contentDescription = null,
                        modifier = Modifier.size(AppSpace.S16)
                    )
                    Spacer(modifier = Modifier.width(AppSpace.S4))
                    Text("Area", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onKirim,
                    enabled = bisaKirim,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = SnsDisabledBg,
                        disabledContentColor = SnsDisabledFg
                    ),
                    contentPadding = PaddingValues(AppSpace.S12),
                    modifier = Modifier
                        .size(AppSpace.S32 + AppSpace.S16)
                        .testTag("chat_kirim_taman")
                ) {
                    Icon(
                        Icons.Default.ArrowUpward,
                        contentDescription = "Kirim",
                        modifier = Modifier.size(AppSpace.S16)
                    )
                }
            }
            if (!memakaiAi) {
                Text(
                    text = "Mock lokal, hasil hanya placeholder.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
