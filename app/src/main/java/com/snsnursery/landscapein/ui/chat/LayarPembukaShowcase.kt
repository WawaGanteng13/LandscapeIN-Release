package com.snsnursery.landscapein.ui.chat

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.R
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace
import com.snsnursery.landscapein.ui.theme.MonoMetricBadge
import com.snsnursery.landscapein.ui.theme.StudioTeks

data class ContohCepatTaman(
    val templateId: String,
    val judul: String,
    val subjudul: String,
    val estimasiLabel: String,
    val deskripsiSiapPakai: String,
    @DrawableRes val gambarRes: Int
)

val CONTOH_CEPAT_TAMAN = listOf(
    ContohCepatTaman(
        templateId = "tropis_bali",
        judul = "Tropis Rimbun",
        subjudul = "Palem merah, pakis, dan batu alam",
        estimasiLabel = "Rp 300 rb/m2",
        deskripsiSiapPakai = "Taman tropis rimbun dengan palem merah di sudut, pakis hijau berlapis, dan batu pijakan alami",
        gambarRes = R.drawable.img_preset_tropis
    ),
    ContohCepatTaman(
        templateId = "zen_jepang",
        judul = "Zen Batu Alam",
        subjudul = "Kerikil putih, bonsai, dan lumut",
        estimasiLabel = "Rp 350 rb/m2",
        deskripsiSiapPakai = "Taman zen tenang dengan hamparan kerikil putih, satu bonsai utama, batu pijakan gelap, dan rumput kucai",
        gambarRes = R.drawable.img_preset_zen
    ),
    ContohCepatTaman(
        templateId = "kering_xeric",
        judul = "Taman Kering",
        subjudul = "Agave, pot terakota, hemat air",
        estimasiLabel = "Rp 150 rb/m2",
        deskripsiSiapPakai = "Taman kering modern hemat air dengan tanaman agave, pot terakota hangat, dan hamparan koral krem",
        gambarRes = R.drawable.img_preset_kering
    ),
    ContohCepatTaman(
        templateId = "minimalis",
        judul = "Minimalis Rapi",
        subjudul = "Garis bersih dan karpet kacang hias",
        estimasiLabel = "Rp 250 rb/m2",
        deskripsiSiapPakai = "Taman depan minimalis rapi dengan karpet Arachis pintoi, satu pohon ketapang kencana, dan lampu sorot hangat",
        gambarRes = R.drawable.img_showcase_hero
    )
)

/**
 * Layar pembuka penuh inspirasi visual ala Notion/Linear ketika pengguna belum
 * memasang foto lahan atau memulai render. Memberi contoh siap pakai satu ketuk
 * serta akses langsung ke kamera, galeri, dan papan inspirasi.
 */
@Composable
fun LayarPembukaShowcase(
    onAmbilFoto: () -> Unit,
    onUnggahFoto: () -> Unit,
    onBukaPapanInspirasi: () -> Unit,
    onTerapkanContoh: (ContohCepatTaman) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("layar_pembuka_showcase"),
        verticalArrangement = Arrangement.spacedBy(AppSpace.S12)
    ) {
        // Kartu Hero Editorial
        Surface(
            shape = RoundedCornerShape(AppCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_showcase_hero),
                        contentDescription = "Contoh taman arsitektural LandscapeIN",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("chat_sapaan_ilustrasi")
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(AppSpace.S14)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.90f)
                        ) {
                            Text(
                                text = "STUDIO DESAIN TAMAN",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Wujudkan taman impian dari foto halaman Anda",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 21.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpace.S12),
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.S8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onAmbilFoto,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pembuka_kamera_btn")
                    ) {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Foto Lahan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        onClick = onUnggahFoto,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pembuka_galeri_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Galeri HP",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        onClick = onBukaPapanInspirasi,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("pembuka_inspirasi_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CollectionsBookmark,
                                contentDescription = "Papan Inspirasi",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Seksi Contoh Cepat Siap Pakai
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Contoh cepat siap pakai",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Ketuk untuk langsung isi gaya",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpace.S10),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(CONTOH_CEPAT_TAMAN, key = { it.templateId }) { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .width(176.dp)
                        .clickable { onTerapkanContoh(item) }
                        .testTag("contoh_cepat_card_${item.templateId}")
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = item.gambarRes),
                            contentDescription = item.judul,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        )
                        Column(
                            modifier = Modifier.padding(AppSpace.S10),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = StudioTeks.rapikan(item.judul),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = StudioTeks.rapikan(item.subjudul),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 14.sp
                            )
                            MonoMetricBadge(
                                text = item.estimasiLabel,
                                highlighted = false
                            )
                        }
                    }
                }
            }
        }
    }
}
