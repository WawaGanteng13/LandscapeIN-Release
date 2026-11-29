package com.snsnursery.landscapein.ai.render

import android.content.Context
import android.net.Uri
import com.snsnursery.landscapein.BuildConfig

/**
 * Pilih backend render yang dipakai UI.
 *
 * Aturan jujur: kunci kosong berarti belum ada akses AI sehingga pemanggil
 * memakai [MockAiRenderBackend] (label mock tetap jujur di UI); kunci ada
 * berarti memakai [GeminiImageBackend] dev lokal. Tidak ada fallback
 * diam-diam: pemanggil bisa memeriksa lewat [memakaiMock].
 */
object RenderBackendFactory {

    /**
     * Inti seleksi yang bisa diuji tanpa jaringan dan tanpa BuildConfig:
     * kunci kosong menjadi mock, kunci terisi menjadi Gemini.
     */
    fun pilihBackend(
        apiKey: String,
        muatGambar: (Uri) -> ByteArray? = { null }
    ): AiRenderBackend =
        if (apiKey.isBlank()) {
            MockAiRenderBackend()
        } else {
            GeminiImageBackend(apiKey = apiKey, muatGambar = muatGambar)
        }

    /**
     * Seleksi produksi: baca kunci dev dari BuildConfig (yang diisi Gradle
     * dari `local.properties`, default kosong) dan muat foto via ContentResolver (picker-consume: file:// salinan dibaca langsung sebagai berkas).
     */
    fun pilihBackend(context: Context): AiRenderBackend {
        val kunci = runCatching { BuildConfig.GEMINI_API_KEY }.getOrNull().orEmpty()
        if (kunci.isBlank()) return MockAiRenderBackend()
        val resolver = context.contentResolver
        return GeminiImageBackend(
            apiKey = kunci,
            muatGambar = { uri ->
                runCatching {
                    if (uri.scheme == "file") {
                        uri.path?.let { java.io.File(it).takeIf { f -> f.exists() }?.readBytes() }
                    } else {
                        resolver.openInputStream(uri)?.use { it.readBytes() }
                    }
                }.getOrNull()
            }
        )
    }

    /** True bila [backend] adalah mock lokal (bukan hasil AI). */
    fun memakaiMock(backend: AiRenderBackend): Boolean = backend is MockAiRenderBackend
}
