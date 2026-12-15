package com.snsnursery.landscapein.ui.ai

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.ai.render.MockAiRenderBackend
import com.snsnursery.landscapein.ai.render.RenderBackendFactory
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderStyleTemplate
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ai.render.RenderUiState
import com.snsnursery.landscapein.ai.render.keUiState
import com.snsnursery.landscapein.auth.IzinRender
import com.snsnursery.landscapein.auth.QuotaPolicy
import com.snsnursery.landscapein.auth.RenderQuotaGate
import com.snsnursery.landscapein.auth.TierKuota
import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.consult.WhatsappHelper
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.EmptyState
import com.snsnursery.landscapein.ui.theme.ErrorState
import com.snsnursery.landscapein.ui.theme.InfoBanner
import com.snsnursery.landscapein.ui.theme.LoadingState
import com.snsnursery.landscapein.ui.theme.SuccessTick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Saran penataan lahan berbasis aturan kebun dan data katalog internal.
 * Bukan analisis citra dan bukan AI percakapan.
 */
@Composable
fun AiSiteAnalysisDialog(
    uiState: LandscapeUiState,
    onDismiss: () -> Unit,
    onApplyAiRecommendations: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryAnalysis: () -> Unit = {},
    renderBackend: AiRenderBackend? = null,
    renderTemplates: List<RenderStyleTemplate> = RenderStyleTemplates.ALL,
    onCatatRender: (foto: Uri, templateId: String, bitmap: android.graphics.Bitmap) -> Unit = { _, _, _ -> },
    onLampirkanRender: (uri: String) -> Unit = {},
    katalogRepository: SnsNurseryRepository = SnsNurseryRepository(),
    prefsKuota: UserPrefsRepository? = null
) {
    val analysis = uiState.aiAnalysisResult

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(AppCornerRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("ai_site_analysis_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Judul
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Assessment,
                                    contentDescription = "Saran lahan",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Saran Penataan Lahan",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Aturan kebun tropis dari data katalog",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when {
                    uiState.isAiAnalyzing -> {
                        LoadingState(message = "Menyiapkan saran penataan untuk lahan ini...")
                    }
                    uiState.analysisError != null -> {
                        ErrorState(
                            judul = "Saran gagal dibuat",
                            message = uiState.analysisError,
                            onRetry = onRetryAnalysis
                        )
                    }
                    analysis == null -> {
                        EmptyState(
                            title = "Belum ada saran",
                            message = "Jalankan saran penataan untuk melihat rekomendasi tanaman yang cocok dengan lahan ini.",
                            actionLabel = "Buat saran",
                            onAction = onRetryAnalysis
                        )
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AnalysisSectionCard(
                                title = "Paparan sinar matahari",
                                content = analysis.sunlightCondition
                            )
                            AnalysisSectionCard(
                                title = "Kondisi tanah dan drainase",
                                content = analysis.soilCondition
                            )
                            AnalysisSectionCard(
                                title = "Rekomendasi penutup tanah",
                                content = analysis.groundCoverRecommendation
                            )
                            AnalysisSectionCard(
                                title = "Tips penataan",
                                content = analysis.architecturalTip
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    onApplyAiRecommendations()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Terapkan saran tanaman", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Fondasi render AI (G1a, mock lokal). Terpisah dari logika saran
                // teks mock di atas - logika itu tidak diubah.
                // R3: teruskan katalog agar pratinjau ikut dikunci stok.
                RenderPratinjauSection(
                    uiState = uiState,
                    templates = renderTemplates,
                    backendTerkait = renderBackend,
                    onCatatRender = onCatatRender,
                    onLampirkanRender = onLampirkanRender,
                    katalogRepository = katalogRepository,
                    prefsKuota = prefsKuota
                )
            }
        }
    }
}

@Composable
fun AnalysisSectionCard(
    title: String,
    content: String
) {
    Surface(
        shape = RoundedCornerShape(AppCornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = content,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 17.sp
            )
        }
    }
}

/**
 * Bagian pratinjau render AI: pilih gaya dari daftar + tombol Render, lalu
 * tampilkan matriks status lengkap (diam, memuat, sukses, gagal, kuota habis).
 * Backend dipilih lewat [RenderBackendFactory]: tanpa kunci dev memakai
 * [MockAiRenderBackend] lokal, dengan kunci memakai Gemini dev lokal.
 */
@Composable
private fun RenderPratinjauSection(
    uiState: LandscapeUiState,
    templates: List<RenderStyleTemplate>,
    backendTerkait: AiRenderBackend?,
    modifier: Modifier = Modifier,
    onCatatRender: (foto: Uri, templateId: String, bitmap: android.graphics.Bitmap) -> Unit = { _, _, _ -> },
    onLampirkanRender: (uri: String) -> Unit = {},
    katalogRepository: SnsNurseryRepository = SnsNurseryRepository(),
    prefsKuota: UserPrefsRepository? = null
) {
    val konteks = LocalContext.current
    val backend = remember(backendTerkait) { backendTerkait ?: RenderBackendFactory.pilihBackend(konteks) }
    val memakaiAi = backend !is MockAiRenderBackend
    val scope = rememberCoroutineScope()
    var templateTerpilihId by remember(templates) { mutableStateOf(templates.first().id) }
    var statusRender by remember { mutableStateOf<RenderUiState>(RenderUiState.Idle) }
    var menuTerbuka by remember { mutableStateOf(false) }
    var fotoLahanTerakhir by remember { mutableStateOf<Uri?>(null) }
    var jobRender by remember { mutableStateOf<Job?>(null) }
    // Lane 2: sisa terakhir untuk dialog upgrade (fail-closed hanya tampil sisa + dialog).
    var sisaHarianTerakhir by remember { mutableStateOf(QuotaPolicy.STARTER.harian) }
    var sisaBulananTerakhir by remember { mutableStateOf(QuotaPolicy.STARTER.bulanan) }
    var tierTerakhir by remember { mutableStateOf(TierKuota.STARTER) }
    var tampilkanDialogKuota by remember { mutableStateOf(false) }
    // Lane 2: nomor CS untuk tombol Hubungi Admin (default fallback, bukan hardcoded alur).
    var csNumber by remember { mutableStateOf(UserPrefsRepository.DEFAULT_CS_WHATSAPP) }
    LaunchedEffect(prefsKuota) {
        csNumber = runCatching { prefsKuota?.csWhatsappNumber?.first() }.getOrNull()
            ?: UserPrefsRepository.DEFAULT_CS_WHATSAPP
    }

    suspend fun izinDanCatat(): Pair<IzinRender, suspend () -> Unit> {
        val prefs = prefsKuota
            ?: return IzinRender(diizinkan = true, sisa = Int.MAX_VALUE) to {}
        return try {
            val akses = prefs.authUser.first()
            val uid = akses?.uid.orEmpty()
            val tier = prefs.tierKuotaAktif()
            val terpakaiHarian = prefs.renderTerpakai(uid, tier = tier)
            val terpakaiBulanan = prefs.renderTerpakaiBulanan(uid, prefs.bulanBerjalan(), tier)
            sisaHarianTerakhir = QuotaPolicy.sisaHarian(terpakaiHarian, tier)
            sisaBulananTerakhir = QuotaPolicy.sisaBulanan(terpakaiBulanan, tier)
            tierTerakhir = tier
            IzinRender(
                diizinkan = QuotaPolicy.bolehRender(terpakaiHarian, terpakaiBulanan, tier),
                pesanHabis = QuotaPolicy.pesanHabis(akses?.displayName.orEmpty(), tier),
                sisa = sisaHarianTerakhir
            ) to { prefs.catatRender(uid, tier = tier) }
        } catch (t: java.io.IOException) {
            // Lane 2 fail-closed: penyimpanan tak terbaca = render ditahan.
            IzinRender(
                diizinkan = false,
                pesanHabis = "Jatah render tak dapat diperiksa offline. " +
                    "Sambungkan internet lalu coba lagi.",
                sisa = 0
            ) to {}
        }
    }

    val templateTerpilih = templates.find { it.id == templateTerpilihId } ?: templates.first()

    fun jalankanRender() {
        val berkasSalinan = runCatching { com.snsnursery.landscapein.ui.session.FotoProyekStore.keFile(konteks, uiState.fotoLahanPath) }.getOrNull()
        val fotoLahan = (if (berkasSalinan != null) android.net.Uri.fromFile(berkasSalinan) else uiState.customImageUri?.let(Uri::parse))
            ?: Uri.parse("content://landscapein.mock/lahan/${uiState.backgroundType}")
        fotoLahanTerakhir = fotoLahan
        jobRender?.cancel()
        jobRender = scope.launch {
            statusRender = RenderUiState.Memuat
            // R3 + kuota harian: kunci stok katalog dan jatah pengguna
            // sebelum render, sama seperti alur chat.
            val (izin, catat) = izinDanCatat()
            val hasil = RenderQuotaGate.renderTervalidasiKuota(
                backend,
                RenderRequest(
                    fotoLahan = fotoLahan,
                    fotoInspirasi = null,
                    templateId = templateTerpilihId,
                    catatan = ""
                ),
                katalogRepository,
                izin
            ) { catat() }.keUiState()
            statusRender = hasil
            if (hasil is RenderUiState.Sukses) {
                onCatatRender(fotoLahan, hasil.templateId, hasil.bitmap)
            }
        }
    }

    fun jalankanRevisi(gambarDasar: android.graphics.Bitmap, instruksi: String) {
        jobRender?.cancel()
        jobRender = scope.launch {
            statusRender = RenderUiState.Memuat
            val (izin, catat) = izinDanCatat()
            // Lane 4: revisi analisis lewat gerbang katalog; dialog ini
            // tak membawa id spesies sehingga passthrough daftar kosong
            // (tetap di balik kuota + validasi).
            val hasil = RenderQuotaGate.renderLanjutanTervalidasiKuota(
                backend = backend,
                gambarDasar = gambarDasar,
                fotoReferensi = null,
                instruksi = instruksi,
                idsTerkait = emptyList(),
                repository = katalogRepository,
                izin = izin
            ) { catat() }.keUiState()
            statusRender = hasil
            if (hasil is RenderUiState.Sukses) {
                fotoLahanTerakhir?.let { foto ->
                    onCatatRender(foto, hasil.templateId, hasil.bitmap)
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pratinjau Render AI",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = if (memakaiAi) {
                "Render AI dari foto lahan ini. Pakai foto yang jelas agar denah terbaca."
            } else {
                "Mock lokal - Firebase/Blaze belum tersambung, hasil hanya placeholder."
            },
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )

        // Pemilih gaya dari daftar template.
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(AppCornerRadius),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { menuTerbuka = true }
                    .testTag("render_template_picker")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = templateTerpilih.namaIndonesia,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = "Pilih gaya render",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            DropdownMenu(
                expanded = menuTerbuka,
                onDismissRequest = { menuTerbuka = false }
            ) {
                templates.forEach { template ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = template.namaIndonesia,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = template.formatKisaranBiaya(),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            templateTerpilihId = template.id
                            menuTerbuka = false
                        },
                        modifier = Modifier.testTag("render_template_item_${template.id}")
                    )
                }
            }
        }

        Text(
            text = "${templateTerpilih.formatKisaranBiaya()} • ${templateTerpilih.paletTanamanIds.size} jenis tanaman",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = { jalankanRender() },
            enabled = statusRender != RenderUiState.Memuat,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("render_button")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Render", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        when (val status = statusRender) {
            is RenderUiState.Idle -> {
                InfoBanner(
                    message = if (memakaiAi) {
                        "Pilih gaya taman lalu tekan Render untuk melihat pratinjau AI."
                    } else {
                        "Pilih gaya taman lalu tekan Render untuk melihat pratinjau mock."
                    }
                )
            }
            is RenderUiState.Memuat -> {
                LoadingState(
                    message = if (memakaiAi) {
                        "Merender dengan AI, mohon tunggu..."
                    } else {
                        "Merender pratinjau mock (2-4 detik)..."
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        jobRender?.cancel()
                        if (statusRender is RenderUiState.Memuat) {
                            statusRender = RenderUiState.Idle
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("render_batal_btn")
                ) {
                    Text("Batalkan", fontSize = 12.sp)
                }
            }
            is RenderUiState.Sukses -> {
                var instruksiRevisi by remember(status.bitmap) { mutableStateOf("") }
                // R4: bandingkan foto lahan vs hasil render, lalu ekspor PNG.
                val fotoUriR4 = fotoLahanTerakhir
                var bitmapSebelum by remember(fotoUriR4) { mutableStateOf<android.graphics.Bitmap?>(null) }
                LaunchedEffect(fotoUriR4) {
                    bitmapSebelum = withContext(Dispatchers.IO) {
                        fotoUriR4?.let {
                            runCatching { RenderExportHelper.muatBitmapLahan(konteks, it) }.getOrNull()
                        }
                    }
                }
                var uriTersimpan by remember(status.bitmap) { mutableStateOf<Uri?>(null) }
                var pesanEkspor by remember(status.bitmap) { mutableStateOf<String?>(null) }
                var sedangMenyimpan by remember(status.bitmap) { mutableStateOf(false) }

                fun simpanPng(then: (Uri) -> Unit) {
                    if (sedangMenyimpan) return
                    val sudah = uriTersimpan
                    if (sudah != null) {
                        then(sudah)
                        return
                    }
                    scope.launch {
                        sedangMenyimpan = true
                        val uri = withContext(Dispatchers.IO) {
                            RenderExportHelper.saveRenderPng(konteks, status.bitmap, status.templateId)
                        }
                        sedangMenyimpan = false
                        if (uri != null) {
                            uriTersimpan = uri
                            pesanEkspor = "Hasil render tersimpan sebagai PNG."
                            then(uri)
                        } else {
                            pesanEkspor = "Gagal menyimpan PNG. Coba lagi."
                        }
                    }
                }

                BeforeAfterSlider(
                    sebelum = bitmapSebelum,
                    sesudah = status.bitmap,
                    labelSesudah = status.label
                )
                SuccessTick(
                    message = "${status.label} • ${templateTerpilih.formatKisaranBiaya()}"
                )
                OutlinedTextField(
                    value = instruksiRevisi,
                    onValueChange = { instruksiRevisi = it },
                    placeholder = {
                        Text(
                            "Contoh: tambah teduh di sisi kanan",
                            fontSize = 12.sp
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("render_revisi_input")
                )
                Button(
                    onClick = { jalankanRevisi(status.bitmap, instruksiRevisi) },
                    enabled = instruksiRevisi.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("render_revisi_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Revisi hasil ini", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { simpanPng { } },
                        enabled = !sedangMenyimpan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("render_save_png_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan PNG", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            simpanPng { uri ->
                                RenderExportHelper.shareRenderImage(
                                    konteks,
                                    uri,
                                    RenderExportHelper.sanitasiLabel(status.label)
                                )
                            }
                        },
                        enabled = !sedangMenyimpan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("render_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bagikan", fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            simpanPng { uri ->
                                onLampirkanRender(uri.toString())
                                pesanEkspor = "Hasil render dilampirkan ke proposal."
                            }
                        },
                        enabled = !sedangMenyimpan,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("render_attach_proposal_button")
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lampirkan ke proposal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val cs = uiState.csWhatsappNumber.ifBlank {
                                UserPrefsRepository.DEFAULT_CS_WHATSAPP
                            }
                            val pesan = RenderExportHelper.buildRenderWhatsappMessage(
                                status.namaTemplate,
                                status.label,
                                uiState.yardAreaSqm,
                                templateTerpilih.formatKisaranBiaya()
                            )
                            WhatsappHelper.openWhatsappConsult(konteks, cs, pesan)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("render_whatsapp_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kirim WA", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (uiState.renderLampiranUri != null) {
                    InfoBanner(message = "Lampiran proposal: tersimpan, dipakai otomatis di proposal R5.")
                }
                pesanEkspor?.let { InfoBanner(message = it) }
            }
            is RenderUiState.Gagal -> {
                ErrorState(
                    judul = "Render gagal",
                    message = status.pesan,
                    onRetry = { jalankanRender() }
                )
            }
            is RenderUiState.KuotaHabis -> {
                ErrorState(
                    judul = "Kuota habis",
                    message = status.pesan,
                    onRetry = { jalankanRender() }
                )
                // Lane 2 fail-closed: hanya tampil sisa + dialog upgrade.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { tampilkanDialogKuota = true },
                        modifier = Modifier.testTag("kuota_btn_upgrade")
                    ) {
                        Text("Lihat Sisa & Upgrade", fontSize = 12.sp)
                    }
                }
                if (tampilkanDialogKuota) {
                    com.snsnursery.landscapein.ui.quota.DialogUpgradeKuota(
                        tier = tierTerakhir,
                        sisaHarian = sisaHarianTerakhir,
                        sisaBulanan = sisaBulananTerakhir,
                        onTutup = { tampilkanDialogKuota = false },
                        onHubungiAdmin = {
                            tampilkanDialogKuota = false
                            WhatsappHelper.openWhatsappConsult(
                                konteks,
                                csNumber,
                                "Halo admin SNS Nursery, saya ingin upgrade kuota render ke Pro."
                            )
                        }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
        }
    }
}
