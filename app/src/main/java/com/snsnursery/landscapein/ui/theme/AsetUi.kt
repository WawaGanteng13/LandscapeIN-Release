package com.snsnursery.landscapein.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Bank aset UI batch-1 (visual saja). Muat via Coil (cache memori +
 * disk otomatis, downsample via size) — BUKAN bitmap mentah di state.
 * Aset: `app/src/main/assets/ui/`. Tanpa logika bisnis.
 */
object AsetUi {

    const val EMPTY_CHAT = "ui/empty-chat.jpg"
    const val EMPTY_CANVAS = "ui/empty-canvas.jpg"
    const val EMPTY_PROJECT = "ui/empty-project.jpg"
    const val EMPTY_RAB = "ui/empty-rab.jpg"
    const val HEADER_DRAWER = "ui/header-drawer.jpg"
    const val HEADER_INSPIRASI = "ui/header-inspirasi.jpg"
    const val STYLE_MINIMALIS = "ui/style-minimalis.jpg"
    const val STYLE_TROPIS = "ui/style-tropis.jpg"
    const val STYLE_ZEN = "ui/style-zen.jpg"
    const val STYLE_KERING = "ui/style-kering.jpg"

    /** URI Coil untuk [nama] relatif folder assets. */
    fun gambarUri(nama: String): String = "file:///android_asset/$nama"

    /**
     * Thumbnail untuk id gaya (render + dialog); null = fallback
     * pemanggil (titik warna / ikon lama). Hanya 4 aset batch-1.
     */
    fun thumbUntukGaya(styleId: String?): String? = when (styleId) {
        "minimalis", "style_modern" -> STYLE_MINIMALIS
        "tropis_bali", "style_tropical" -> STYLE_TROPIS
        "zen_jepang", "style_zen" -> STYLE_ZEN
        "kering_xeric", "style_mediterranean" -> STYLE_KERING
        else -> null
    }

    /** Kunci cache stabil per gaya (latar adaptif). */
    fun kunciCache(styleId: String): String = "gaya:$styleId"
}

/**
 * Gambar aset batch-1 via Coil. [ukuranPx] batas downsample hemat
 * memori; [tag] untuk tes. Gagal muat = kotak kosong jujur.
 */
@Composable
fun GambarAset(
    nama: String,
    tag: String,
    modifier: Modifier = Modifier,
    ukuranPx: Int = 512,
    contentDescription: String? = null
) {
    val konteks = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(konteks)
            .data(AsetUi.gambarUri(nama))
            .size(ukuranPx)
            .memoryCacheKey("aset:$nama")
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier.testTag(tag)
    )
}

/**
 * Latar adaptif per gaya aktif: thumbnail gaya full-bleed, cache per
 * style. Gaya tanpa aset = permukaan netral (fallback aman, tanpa
 * crash, tanpa unduh). Visual saja.
 */
@Composable
fun LatarGaya(
    styleId: String?,
    tag: String,
    modifier: Modifier = Modifier
) {
    val konteks = LocalContext.current
    val thumb = AsetUi.thumbUntukGaya(styleId)
    Box(modifier = modifier.testTag(tag)) {
        if (thumb != null) {
            AsyncImage(
                model = ImageRequest.Builder(konteks)
                    .data(AsetUi.gambarUri(thumb))
                    .size(512)
                    .memoryCacheKey(AsetUi.kunciCache(styleId ?: "tanpa-gaya"))
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            androidx.compose.foundation.layout.Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(AppCornerRadius))
            )
        }
    }
}

/** Ilustrasi EmptyState: gambar aset 96dp berujung token. */
@Composable
fun IlustrasiKosong(
    nama: String,
    modifier: Modifier = Modifier
) {
    GambarAset(
        nama = nama,
        tag = "state_empty_ilustrasi",
        modifier = modifier
            .size(96.dp)
            .clip(RoundedCornerShape(AppCornerRadius)),
        ukuranPx = 256
    )
}
