package com.snsnursery.landscapein.ui.inspiration

import android.content.Intent
import android.net.Uri
import android.os.Build
import com.snsnursery.landscapein.ai.render.RenderStyleTemplates
import com.snsnursery.landscapein.data.model.SharedInspirationPayload
import com.snsnursery.landscapein.data.model.SumberInspirasi
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

data class ParsedInspirationMeta(
    val title: String?,
    val imageUrl: String?,
    val description: String?
)

sealed class InspirationFetchResult {
    data class Sukses(
        val canonicalUrl: String,
        val sumber: SumberInspirasi,
        val title: String,
        val imageUrl: String?,
        val description: String
    ) : InspirationFetchResult()

    data class Gagal(val pesan: String) : InspirationFetchResult()
}

/**
 * Utilitas murni JVM + jaringan untuk mengekstrak tautan Pinterest/Web,
 * memvalidasi URL secara aman, mengurai OpenGraph (og:image / og:title),
 * dan memetakan gaya ke palet tanaman katalog secara deterministik.
 */
object InspirationUrlParser {

    private val URL_REGEX = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val IMAGE_EXT_REGEX = Regex("""\.(jpe?g|png|webp)(\?.*)?$""", RegexOption.IGNORE_CASE)
    private val META_TAG_REGEX = Regex("""<meta\s+[^>]*>""", RegexOption.IGNORE_CASE)
    private val TITLE_TAG_REGEX = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    /** Ekstrak URL HTTP(S) pertama dari teks bebas (mis. teks share Pinterest). */
    fun extractFirstUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val match = URL_REGEX.find(raw.trim()) ?: return null
        return match.value.trimEnd('.', ',', ';', ')', ']')
    }

    /** Validasi keamanan URL: hanya http/https dengan host publik yang valid. */
    fun normalizeAndValidateUrl(raw: String?): Result<String> {
        val extracted = extractFirstUrl(raw) ?: raw?.trim().orEmpty()
        if (extracted.isBlank()) {
            return Result.failure(IllegalArgumentException("Tempel tautan Pinterest atau web terlebih dahulu."))
        }
        val withScheme = if (extracted.startsWith("http://", true) || extracted.startsWith("https://", true)) {
            extracted
        } else {
            "https://$extracted"
        }
        val parsed = runCatching { URI(withScheme) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Format tautan tidak valid."))
        val scheme = parsed.scheme?.lowercase().orEmpty()
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("Tautan harus memakai protokol http atau https."))
        }
        val host = parsed.host?.lowercase().orEmpty()
        if (host.isBlank() || !host.contains('.')) {
            return Result.failure(IllegalArgumentException("Alamat situs pada tautan tidak lengkap."))
        }
        if (isPrivateOrLocalHost(host)) {
            return Result.failure(IllegalArgumentException("Tautan jaringan lokal tidak diizinkan."))
        }
        return Result.success(withScheme)
    }

    internal fun isPrivateOrLocalHost(host: String): Boolean {
        val h = host.lowercase().trim()
        if (h == "localhost" || h.endsWith(".local") || h.endsWith(".internal")) return true
        if (h == "::1" || h == "0.0.0.0") return true
        val ipv4 = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(h)
        if (ipv4 != null) {
            val a = ipv4.groupValues[1].toIntOrNull() ?: return true
            val b = ipv4.groupValues[2].toIntOrNull() ?: return true
            if (a == 10 || a == 127 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 192 && b == 168) return true
            if (a == 172 && b in 16..31) return true
        }
        return false
    }

    /** Klasifikasi sumber dari domain URL. */
    fun classifySource(url: String): SumberInspirasi {
        val host = runCatching { URI(url).host?.lowercase().orEmpty() }.getOrDefault("")
        return if (host.contains("pinterest.") || host == "pin.it" || host.endsWith(".pin.it")) {
            SumberInspirasi.PINTEREST
        } else {
            SumberInspirasi.TAUTAN_WEB
        }
    }

    /** Parse metadata OpenGraph dan Twitter Card dari HTML halaman. */
    fun extractMetadataFromHtml(html: String, baseUrl: String): ParsedInspirationMeta {
        var ogImage: String? = null
        var twitterImage: String? = null
        var ogTitle: String? = null
        var ogDesc: String? = null

        META_TAG_REGEX.findAll(html).forEach { match ->
            val tag = match.value
            val key = (extractAttr(tag, "property") ?: extractAttr(tag, "name"))?.lowercase().orEmpty()
            val content = extractAttr(tag, "content")?.trim()
            if (content.isNullOrBlank()) return@forEach
            when (key) {
                "og:image", "og:image:secure_url" -> if (ogImage == null) ogImage = resolveUrl(content, baseUrl)
                "twitter:image", "twitter:image:src" -> if (twitterImage == null) twitterImage = resolveUrl(content, baseUrl)
                "og:title", "twitter:title" -> if (ogTitle == null) ogTitle = decodeHtmlEntities(content)
                "og:description", "description" -> if (ogDesc == null) ogDesc = decodeHtmlEntities(content)
            }
        }

        val pageTitle = TITLE_TAG_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?.let(::decodeHtmlEntities)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        return ParsedInspirationMeta(
            title = ogTitle ?: pageTitle,
            imageUrl = ogImage ?: twitterImage,
            description = ogDesc
        )
    }

    private fun extractAttr(tag: String, attrName: String): String? {
        val doubleQ = Regex("""\b$attrName\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE).find(tag)
        if (doubleQ != null) return doubleQ.groupValues[1]
        val singleQ = Regex("""\b$attrName\s*=\s*'([^']*)'""", RegexOption.IGNORE_CASE).find(tag)
        return singleQ?.groupValues?.get(1)
    }

    private fun resolveUrl(candidate: String, baseUrl: String): String? {
        val clean = decodeHtmlEntities(candidate).trim()
        if (clean.isBlank()) return null
        return when {
            clean.startsWith("https://", true) || clean.startsWith("http://", true) -> clean
            clean.startsWith("//") -> "https:$clean"
            else -> runCatching { URI(baseUrl).resolve(clean).toString() }.getOrNull()
        }
    }

    private fun decodeHtmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("\\s+"), " ")
        .trim()

    /**
     * Ambil pratinjau OpenGraph dari tautan Pinterest/Web di background thread.
     * Menjaga kegagalan tetap jujur dan menyarankan unggah tangkapan layar.
     */
    suspend fun fetchUrlMetadata(rawUrl: String): InspirationFetchResult = withContext(Dispatchers.IO) {
        val validated = normalizeAndValidateUrl(rawUrl).getOrElse { err ->
            return@withContext InspirationFetchResult.Gagal(err.message ?: "Tautan tidak valid.")
        }
        val sumber = classifySource(validated)
        if (IMAGE_EXT_REGEX.containsMatchIn(validated)) {
            return@withContext InspirationFetchResult.Sukses(
                canonicalUrl = validated,
                sumber = sumber,
                title = "Inspirasi dari ${sumber.label}",
                imageUrl = validated,
                description = ""
            )
        }
        val client = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()

        runCatching {
            val host = URI(validated).host
            val resolved = InetAddress.getByName(host)
            if (resolved.isLoopbackAddress || resolved.isSiteLocalAddress || resolved.isLinkLocalAddress) {
                return@withContext InspirationFetchResult.Gagal("Tautan jaringan lokal tidak diizinkan.")
            }
            val request = Request.Builder()
                .url(validated)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Mobile Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/*;q=0.8")
                .build()
            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                val finalSumber = classifySource(finalUrl)
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (!response.isSuccessful) {
                    return@withContext InspirationFetchResult.Gagal(
                        "Tautan tidak dapat dibuka (${response.code}). Unggah tangkapan layar dari galeri sebagai gantinya."
                    )
                }
                if (contentType.startsWith("image/")) {
                    return@withContext InspirationFetchResult.Sukses(
                        canonicalUrl = finalUrl,
                        sumber = finalSumber,
                        title = "Inspirasi dari ${finalSumber.label}",
                        imageUrl = finalUrl,
                        description = ""
                    )
                }
                val bodyBytes = response.body?.byteStream()?.use { stream ->
                    val buffer = ByteArray(256 * 1024)
                    val read = stream.read(buffer)
                    if (read > 0) String(buffer, 0, read, Charsets.UTF_8) else ""
                }.orEmpty()
                val meta = extractMetadataFromHtml(bodyBytes, finalUrl)
                InspirationFetchResult.Sukses(
                    canonicalUrl = finalUrl,
                    sumber = finalSumber,
                    title = meta.title?.take(80) ?: "Inspirasi dari ${finalSumber.label}",
                    imageUrl = meta.imageUrl,
                    description = meta.description?.take(180).orEmpty()
                )
            }
        }.getOrElse {
            InspirationFetchResult.Gagal(
                "Pratinjau tautan gagal dimuat. Periksa koneksi atau unggah tangkapan layar dari galeri."
            )
        }
    }

    /**
     * Petakan judul/catatan inspirasi ke ID gaya + daftar tanaman saran katalog
     * secara deterministik (berjalan luring maupun daring tanpa harga palsu).
     */
    fun analyzeStyleAndPalette(
        judul: String,
        catatan: String,
        repository: SnsNurseryRepository
    ): Pair<String, List<String>> {
        val teks = "$judul $catatan".lowercase()
        val templateId = when {
            teks.contains("zen") || teks.contains("jepang") || teks.contains("batu") -> "zen_jepang"
            teks.contains("tropis") || teks.contains("bali") || teks.contains("resort") -> "tropis_bali"
            teks.contains("jungle") || teks.contains("rimbun") || teks.contains("hutan") -> "jungle"
            teks.contains("mediteran") || teks.contains("zaitun") -> "mediterania"
            teks.contains("vila") || teks.contains("villa") || teks.contains("mewah") -> "modern_villa"
            teks.contains("xeric") || teks.contains("kering") || teks.contains("kaktus") || teks.contains("kerikil") -> "kering_xeric"
            teks.contains("kampung") || teks.contains("asri") || teks.contains("tradisional") -> "kampung_asri"
            else -> "minimalis"
        }
        val template = RenderStyleTemplates.byId(templateId) ?: RenderStyleTemplates.ALL.first()
        val saran = template.paletTanamanIds
            .mapNotNull { id -> repository.getPlantById(id)?.commonName }
            .take(4)
        return template.id to saran
    }

    /** Ekstrak payload dari Android Share Sheet (ACTION_SEND). */
    fun parseShareIntent(intent: Intent?): SharedInspirationPayload? {
        if (intent == null || intent.action != Intent.ACTION_SEND) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf { it.isNotBlank() }
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim()?.takeIf { it.isNotBlank() }
        val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (text == null && streamUri == null) return null
        return SharedInspirationPayload(
            sharedText = text,
            imageUri = streamUri?.toString(),
            subject = subject
        )
    }
}
