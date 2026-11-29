package com.snsnursery.landscapein.ui.inspiration

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.snsnursery.landscapein.data.model.SharedInspirationPayload
import com.snsnursery.landscapein.data.model.SumberInspirasi
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace
import com.snsnursery.landscapein.ui.theme.InfoBanner
import com.snsnursery.landscapein.ui.theme.LabeledField
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Lembar tambah inspirasi multi-sumber:
 * 1) Foto dari Galeri / tangkapan layar Pinterest (tanpa izin penyimpanan luas)
 * 2) Tautan Pinterest / web dengan pengambilan pratinjau OpenGraph aman.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TambahInspirasiSheet(
    pendingShare: SharedInspirationPayload?,
    onDismiss: () -> Unit,
    onSimpan: (
        judul: String,
        sumber: SumberInspirasi,
        sourceUrl: String?,
        imageUri: String?,
        catatan: String,
        langsungTerapkan: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val awalDariUrl = remember(pendingShare) {
        InspirationUrlParser.extractFirstUrl(pendingShare?.sharedText)
    }
    var selectedTab by remember(pendingShare) {
        mutableStateOf(if (awalDariUrl != null && pendingShare?.imageUri == null) 1 else 0)
    }
    var judul by remember(pendingShare) {
        mutableStateOf(pendingShare?.subject.orEmpty())
    }
    var catatan by remember(pendingShare) {
        mutableStateOf(
            if (awalDariUrl == null) pendingShare?.sharedText.orEmpty() else ""
        )
    }
    var imageUriTerpilih by remember(pendingShare) {
        mutableStateOf(pendingShare?.imageUri)
    }
    var urlInput by remember(pendingShare) {
        mutableStateOf(awalDariUrl.orEmpty())
    }
    var sedangMuatUrl by remember { mutableStateOf(false) }
    var galatUrl by remember { mutableStateOf<String?>(null) }
    var pratinjauUrlGambar by remember { mutableStateOf<String?>(null) }
    var sumberUrlTerdeteksi by remember { mutableStateOf(SumberInspirasi.PINTEREST) }

    val galeriLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val internalUri = FileInspirationStore.copyImageToInternal(
                context,
                uri.toString(),
                UUID.randomUUID().toString().take(8)
            )
            imageUriTerpilih = internalUri ?: uri.toString()
            if (judul.isBlank()) {
                judul = "Foto Inspirasi Taman"
            }
        }
    }

    fun muatPratinjauTautan(raw: String) {
        scope.launch {
            sedangMuatUrl = true
            galatUrl = null
            when (val res = InspirationUrlParser.fetchUrlMetadata(raw)) {
                is InspirationFetchResult.Sukses -> {
                    sumberUrlTerdeteksi = res.sumber
                    pratinjauUrlGambar = res.imageUrl
                    if (judul.isBlank()) judul = res.title
                    if (catatan.isBlank() && res.description.isNotBlank()) {
                        catatan = res.description
                    }
                    if (res.imageUrl == null) {
                        galatUrl = "Gambar sampul tautan tidak ditemukan. Kamu tetap bisa menyimpan tautan atau mengunggah tangkapan layar."
                    }
                }
                is InspirationFetchResult.Gagal -> {
                    galatUrl = res.pesan
                }
            }
            sedangMuatUrl = false
        }
    }

    LaunchedEffect(awalDariUrl) {
        if (!awalDariUrl.isNullOrBlank()) {
            muatPratinjauTautan(awalDariUrl)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("tambah_inspirasi_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpace.S16, vertical = AppSpace.S8),
            verticalArrangement = Arrangement.spacedBy(AppSpace.S10)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pendingShare != null) "Inspirasi Diterima" else "Tambah Inspirasi Taman",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Simpan foto galeri atau tautan Pinterest sebagai referensi gaya",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            InfoBanner(
                message = "Inspirasi ditandai sebagai Referensi Gaya Pengguna dan tidak langsung mengubah harga resmi."
            )

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(AppCornerRadius))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Foto Galeri", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    modifier = Modifier.testTag("inspirasi_tab_galeri")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tautan Pinterest", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    modifier = Modifier.testTag("inspirasi_tab_tautan")
                )
            }

            if (selectedTab == 0) {
                OutlinedButton(
                    onClick = {
                        galeriLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("inspirasi_pilih_galeri_btn")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (imageUriTerpilih == null) "Pilih Foto atau Tangkapan Layar" else "Ganti Foto Terpilih",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!imageUriTerpilih.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUriTerpilih,
                        contentDescription = "Pratinjau foto inspirasi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(AppCornerRadius))
                    )
                }
            } else {
                LabeledField(label = "Tautan Pinterest atau situs web", errorText = galatUrl) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it; galatUrl = null },
                        placeholder = { Text("Contoh: https://pin.it/... atau pinterest.com/pin/...", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(AppCornerRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inspirasi_url_input")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.S8)
                ) {
                    OutlinedButton(
                        onClick = { muatPratinjauTautan(urlInput) },
                        enabled = !sedangMuatUrl && urlInput.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("inspirasi_ambil_pratinjau_btn")
                    ) {
                        if (sedangMuatUrl) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Memuat...", fontSize = 12.sp)
                        } else {
                            Text("Ambil Pratinjau", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (galatUrl != null) {
                        OutlinedButton(
                            onClick = {
                                selectedTab = 0
                                galeriLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("Unggah Foto", fontSize = 12.sp)
                        }
                    }
                }
                if (!pratinjauUrlGambar.isNullOrBlank()) {
                    AsyncImage(
                        model = pratinjauUrlGambar,
                        contentDescription = "Pratinjau tautan inspirasi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(AppCornerRadius))
                    )
                }
            }

            LabeledField(label = "Judul inspirasi", errorText = null) {
                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    placeholder = { Text("Contoh: Taman Tropis Minimalis Depan Rumah", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(AppCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inspirasi_judul_input")
                )
            }

            LabeledField(label = "Catatan gaya atau elemen disukai (opsional)", errorText = null) {
                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    placeholder = { Text("Contoh: suka batu pijakan dan kamboja di sudut", fontSize = 12.sp) },
                    maxLines = 2,
                    shape = RoundedCornerShape(AppCornerRadius),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val gambarFinal = if (selectedTab == 0) imageUriTerpilih else (pratinjauUrlGambar ?: imageUriTerpilih)
            val sumberFinal = if (selectedTab == 0) SumberInspirasi.GALERI else sumberUrlTerdeteksi
            val bisaSimpan = if (selectedTab == 0) {
                !gambarFinal.isNullOrBlank()
            } else {
                InspirationUrlParser.normalizeAndValidateUrl(urlInput).isSuccess
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AppSpace.S16),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.S8)
            ) {
                OutlinedButton(
                    onClick = {
                        val safeImage = if (selectedTab == 0 && !gambarFinal.isNullOrBlank()) {
                            FileInspirationStore.copyImageToInternal(
                                context,
                                gambarFinal,
                                UUID.randomUUID().toString().take(8)
                            ) ?: gambarFinal
                        } else gambarFinal
                        onSimpan(
                            judul,
                            sumberFinal,
                            if (selectedTab == 1) InspirationUrlParser.normalizeAndValidateUrl(urlInput).getOrNull() else null,
                            safeImage,
                            catatan,
                            false
                        )
                    },
                    enabled = bisaSimpan,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("inspirasi_simpan_btn")
                ) {
                    Text("Simpan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        val safeImage = if (selectedTab == 0 && !gambarFinal.isNullOrBlank()) {
                            FileInspirationStore.copyImageToInternal(
                                context,
                                gambarFinal,
                                UUID.randomUUID().toString().take(8)
                            ) ?: gambarFinal
                        } else gambarFinal
                        onSimpan(
                            judul,
                            sumberFinal,
                            if (selectedTab == 1) InspirationUrlParser.normalizeAndValidateUrl(urlInput).getOrNull() else null,
                            safeImage,
                            catatan,
                            true
                        )
                    },
                    enabled = bisaSimpan,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("inspirasi_terapkan_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pakai di Chat", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
