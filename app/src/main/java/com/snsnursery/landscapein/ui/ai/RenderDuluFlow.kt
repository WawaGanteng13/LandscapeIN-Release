package com.snsnursery.landscapein.ui.ai

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.snsnursery.landscapein.R
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.InfoBanner
import com.snsnursery.landscapein.ui.theme.SectionHeader

/**
 * U4: sampul galeri template = taman jadi berisi tanaman per tema.
 * Setiap id template dipetakan ke cover_<templateId>.jpg di drawable.
 * Id tak dikenal fallback ke foto yard lama agar UI tetap aman.
 */
object TemplateGalleryCover {
    /** Nama berkas drawable final untuk [templateId], mis. cover_minimalis.jpg. */
    fun namaBerkasFinal(templateId: String): String = "cover_${templateId}.jpg"

    fun untuk(templateId: String): Int = when (templateId) {
        "minimalis" -> R.drawable.cover_minimalis
        "zen_jepang" -> R.drawable.cover_zen_jepang
        "tropis_bali" -> R.drawable.cover_tropis_bali
        "jungle" -> R.drawable.cover_jungle
        "mediterania" -> R.drawable.cover_mediterania
        "modern_villa" -> R.drawable.cover_modern_villa
        "kering_xeric" -> R.drawable.cover_kering_xeric
        "kampung_asri" -> R.drawable.cover_kampung_asri
        else -> R.drawable.yard_modern_front
    }
}

/**
 * Studio Render-dulu: satu window foto full bleed berisi ambil foto,
 * unggah, dan tandai area dalam satu tempat. Foto tampil utuh tanpa
 * terpotong, panel bawah berisi keinginan, referensi, tombol render,
 * lalu galeri gaya. Semua testTag lama dipertahankan.
 */
@Composable
fun RenderDuluScreen(
    uiState: LandscapeUiState,
    prompt: String,
    onPromptChange: (String) -> Unit,
    referensiTerpasang: Boolean,
    onAmbilFoto: () -> Unit,
    onUnggahFoto: () -> Unit,
    onAmbilReferensi: () -> Unit,
    onPilihTemplate: (String) -> Unit,
    modifier: Modifier = Modifier,
    // U5b: URI referensi terpasang untuk thumbnail tile upload galeri.
    referensiUri: String? = null,
    // U5: template terpilih untuk tombol primer (default di pemanggil).
    templateTerpilihId: String? = null,
    // U5: tombol primer Render Taman; tap kartu template tetap jalan pintas.
    onRenderPrimer: () -> Unit = {},
    // U5: polygon area tanam dari overlay pratinjau.
    polygonAreaTanam: List<TitikAreaTanam> = emptyList(),
    onPolygonAreaChange: (List<TitikAreaTanam>) -> Unit = {},
    onResetPolygonArea: () -> Unit = {},
) {
    val fotoTerpasang = uiState.customImageUri != null
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("render_dulu_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Studio Foto Lahan",
                subtitle = "Satu foto, satu gaya, langsung render. Ketuk Render Taman bila sudah pas.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        item {
            JendelaFotoStudio(
                fotoUri = uiState.customImageUri,
                fotoTerpasang = fotoTerpasang,
                onAmbilFoto = onAmbilFoto,
                onUnggahFoto = onUnggahFoto,
                polygon = polygonAreaTanam,
                luasManualSqm = uiState.yardAreaSqm,
                luasEfektifSqm = uiState.areaTanamEfektifSqm,
                onPolygonChange = onPolygonAreaChange,
                onResetPolygon = onResetPolygonArea,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                placeholder = {
                    Text(
                        "Contoh: halaman teduh dengan lis rumput kucai di tepi jalan...",
                        fontSize = 12.sp
                    )
                },
                label = { Text("Keinginan taman", fontSize = 11.sp) },
                shape = RoundedCornerShape(AppCornerRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("renderdulu_prompt_input")
            )
        }

        item {
            BarisReferensiStudio(
                referensiTerpasang = referensiTerpasang,
                templateTerpilihId = templateTerpilihId,
                onAmbilReferensi = onAmbilReferensi,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            // Tombol primer Render Taman. Aktif hanya bila foto terpasang;
            // memakai template terpilih (atau ikut-referensi bila referensi
            // terpasang tanpa pilihan). Tap kartu template tetap jalan pintas.
            val namaTemplatePrimer =
                templateTerpilihId?.let { RenderStyleTemplates.byId(it)?.namaIndonesia }
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Button(
                    onClick = onRenderPrimer,
                    enabled = fotoTerpasang,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("render_dulu_cta_render")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("Render Taman", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = IkutReferensi.teksHintPrimer(
                        fotoTerpasang = fotoTerpasang,
                        referensiTerpasang = referensiTerpasang,
                        templateDipilihId = templateTerpilihId,
                        namaTemplate = namaTemplatePrimer
                    ),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("render_dulu_cta_hint")
                )
            }
        }

        item {
            val luasEfektif = uiState.areaTanamEfektifSqm
            InfoBanner(
                message = if (luasEfektif != null) {
                    "Luas area tanam ${AreaTanamHelper.formatSatuDesimal(luasEfektif)} m2 " +
                        "dipakai untuk jumlah dan biaya. Atur lewat Denah setelah kanvas dibuka."
                } else {
                    "Luas lahan ${uiState.yardAreaSqm} m2. Atur lewat Denah setelah kanvas dibuka."
                },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            SectionHeader(
                title = "Galeri Template",
                subtitle = "Ketuk gaya untuk render, atau unggah foto referensi dari HP",
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // U5b: tile pertama galeri = Upload Referensi dari HP. Membuka
        // picker referensi yang sama; bila terpasang tampilkan thumbnail.
        val jumlahTemplate = RenderStyleTemplates.ALL.size
        val jumlahSel = jumlahTemplate + 1
        val jumlahBaris = (jumlahSel + 1) / 2
        items(jumlahBaris) { indeksBaris ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (kolom in 0..1) {
                    val posisi = indeksBaris * 2 + kolom
                    when {
                        posisi == 0 -> UploadReferensiCard(
                            referensiUri = referensiUri,
                            referensiTerpasang = referensiTerpasang,
                            onAmbilReferensi = onAmbilReferensi,
                            modifier = Modifier.weight(1f)
                        )
                        else -> {
                            val indeksTemplate = posisi - 1
                            if (indeksTemplate < jumlahTemplate) {
                                val template = RenderStyleTemplates.ALL[indeksTemplate]
                                TemplateCoverCard(
                                    templateId = template.id,
                                    nama = template.namaIndonesia,
                                    kisaran = template.formatKisaranBiaya(),
                                    onPilih = { onPilihTemplate(template.id) },
                                    terpilih = template.id == templateTerpilihId,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Satu window foto full bleed: status, foto utuh tanpa potongan, tombol
 * ambil dan unggah, plus tandai area dalam kartu yang sama.
 */
@Composable
private fun JendelaFotoStudio(
    fotoUri: String?,
    fotoTerpasang: Boolean,
    onAmbilFoto: () -> Unit,
    onUnggahFoto: () -> Unit,
    polygon: List<TitikAreaTanam>,
    luasManualSqm: Float,
    luasEfektifSqm: Float?,
    onPolygonChange: (List<TitikAreaTanam>) -> Unit,
    onResetPolygon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(AppCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("render_dulu_photo_state")
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp)
            ) {
                Icon(
                    if (fotoTerpasang) Icons.Default.CheckCircle else Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.padding(4.dp))
                Text(
                    text = if (fotoTerpasang) {
                        "Foto lahan terpasang. Tandai area tanam langsung di foto."
                    } else {
                        "Belum ada foto lahan. Ambil foto atau unggah dari galeri."
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Foto tampil utuh (Fit) di atas latar hijau tua, tanpa potongan.
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                if (fotoUri != null) {
                    AsyncImage(
                        model = Uri.parse(fotoUri),
                        contentDescription = "Pratinjau foto lahan",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .testTag("render_dulu_photo_preview")
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 32.dp, horizontal = 24.dp)
                    ) {
                        Icon(
                            Icons.Default.Landscape,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Foto lahan tampil di sini, utuh tanpa terpotong",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAmbilFoto,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("cta_foto_lahan")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("Foto Lahan", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onUnggahFoto,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("cta_upload_lahan")
                ) {
                    Icon(
                        Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("Unggah", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Tandai area menyatu di window yang sama, tanpa kartu ganda.
            AreaTanamEditor(
                fotoUri = fotoUri,
                polygon = polygon,
                luasManualSqm = luasManualSqm,
                luasEfektifSqm = luasEfektifSqm,
                onPolygonChange = onPolygonChange,
                onReset = onResetPolygon,
                tanpaKartu = true,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            )
        }
    }
}

@Composable
private fun BarisReferensiStudio(
    referensiTerpasang: Boolean,
    templateTerpilihId: String?,
    onAmbilReferensi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (referensiTerpasang) "Foto referensi terpasang" else "Foto referensi (opsional)",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onAmbilReferensi,
                modifier = Modifier.height(40.dp).testTag("cta_referensi_lahan")
            ) {
                Icon(
                    Icons.Default.ImageSearch,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.padding(3.dp))
                Text(
                    if (referensiTerpasang) "Ganti" else "Pilih",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        // Fase A: status jujur ikut-referensi bila referensi terpasang dan
        // pengguna tak memilih template (tanpa default diam-diam).
        val statusIkut = IkutReferensi.statusTampilan(referensiTerpasang, templateTerpilihId)
        if (statusIkut != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = statusIkut,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("ikut_referensi_status")
            )
        }
    }
}

@Composable
private fun UploadReferensiCard(
    referensiUri: String?,
    referensiTerpasang: Boolean,
    onAmbilReferensi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(AppCornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = if (referensiTerpasang) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clickable(onClick = onAmbilReferensi)
            .testTag("gallery_upload_referensi")
    ) {
        Column {
            if (referensiUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(AppCornerRadius))
                        .testTag("gallery_upload_referensi_thumbnail")
                ) {
                    AsyncImage(
                        model = Uri.parse(referensiUri),
                        contentDescription = "Foto referensi terpasang",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(AppCornerRadius))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (referensiTerpasang) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.padding(2.dp))
                    }
                    Text(
                        text = if (referensiTerpasang) "Referensi Terpasang" else "Upload Referensi",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (referensiTerpasang) {
                        "Ketuk untuk Ganti (Pinterest/Google/galeri)"
                    } else {
                        "Foto dari HP (Pinterest/Google/galeri)"
                    },
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TemplateCoverCard(
    templateId: String,
    nama: String,
    kisaran: String,
    onPilih: () -> Unit,
    modifier: Modifier = Modifier,
    terpilih: Boolean = false,
) {
    Card(
        shape = RoundedCornerShape(AppCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clickable(onClick = onPilih)
            .then(
                if (terpilih) {
                    Modifier.border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(AppCornerRadius)
                    )
                } else {
                    Modifier
                }
            )
            .testTag("template_card_$templateId")
    ) {
        Column {
            Image(
                painter = painterResource(id = TemplateGalleryCover.untuk(templateId)),
                contentDescription = "Contoh taman $nama",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(AppCornerRadius))
            )
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = nama,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = kisaran,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
