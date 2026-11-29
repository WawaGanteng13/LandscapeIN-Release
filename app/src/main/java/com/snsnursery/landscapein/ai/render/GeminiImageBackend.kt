package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * Hasil HTTP mentah dari pemanggilan generateContent.
 *
 * @param kode status HTTP (200 = sukses).
 * @param badan isi badan respons sebagai teks.
 */
data class HttpHasil(val kode: Int, val badan: String)

/**
 * Codec gambar untuk backend Gemini: kompresi foto sumber ke JPEG base64 dan
 * decode gambar hasil dari base64. Dipisah agar test bisa menyuntikkan palsu
 * tanpa jaringan dan tanpa decode bitmap nyata.
 */
open class CodecGambar(
    private val sisiMaks: Int = 1024,
    private val kualitasJpeg: Int = 80
) {
    /** Kecilkan [mentah] (sisi terpanjang <= [sisiMaks]) lalu encode JPEG base64. */
    open fun keJpegBase64(mentah: ByteArray): String? {
        val asli = BitmapFactory.decodeByteArray(mentah, 0, mentah.size) ?: return null
        val sisiTerpanjang = maxOf(asli.width, asli.height)
        val kecil = if (sisiTerpanjang <= sisiMaks) {
            asli
        } else {
            val skala = sisiMaks.toFloat() / sisiTerpanjang.toFloat()
            Bitmap.createScaledBitmap(
                asli,
                (asli.width * skala).toInt().coerceAtLeast(1),
                (asli.height * skala).toInt().coerceAtLeast(1),
                true
            )
        }
        ByteArrayOutputStream().use { keluar ->
            if (!kecil.compress(Bitmap.CompressFormat.JPEG, kualitasJpeg, keluar)) return null
            return Base64.encodeToString(keluar.toByteArray(), Base64.NO_WRAP)
        }
    }

    /** Kompres [bitmap] langsung ke JPEG base64 (dipakai render lanjutan). */
    open fun bitmapKeJpegBase64(bitmap: Bitmap): String? {
        val sisiTerpanjang = maxOf(bitmap.width, bitmap.height)
        val kecil = if (sisiTerpanjang <= sisiMaks) {
            bitmap
        } else {
            val skala = sisiMaks.toFloat() / sisiTerpanjang.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * skala).toInt().coerceAtLeast(1),
                (bitmap.height * skala).toInt().coerceAtLeast(1),
                true
            )
        }
        ByteArrayOutputStream().use { keluar ->
            if (!kecil.compress(Bitmap.CompressFormat.JPEG, kualitasJpeg, keluar)) return null
            return Base64.encodeToString(keluar.toByteArray(), Base64.NO_WRAP)
        }
    }

    /** Decode base64 gambar hasil menjadi [Bitmap], atau null bila tak valid. */
    open fun dariBase64(data: String): Bitmap? = runCatching {
        val bita = Base64.decode(data, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bita, 0, bita.size)
    }.getOrNull()
}

/**
 * Backend render AI langsung ke Gemini image-gen (REST generateContent) untuk
 * dev lokal. Kunci dev HANYA berasal dari `local.properties`
 * (`GEMINI_API_KEY=...`, via BuildConfig) dan tidak pernah dicetak, dicatat
 * log, atau ditulis ke kode/test/transkrip.
 *
 * Alur: foto lahan (+ foto inspirasi opsional) dimuat via [muatGambar],
 * dikompres/downscale ke JPEG base64, dikirim sebagai inlineData bersama
 * [RenderStyleTemplate.promptRenderInggris] + catatan, dengan
 * `responseModalities = [TEXT, IMAGE]` ke model [MODEL_GEMINI_IMAGE].
 * Gambar pertama pada respons di-decode base64 menjadi [Bitmap].
 *
 * Pola prompt komposit mengikuti acuan yang terbukti realistis: kunci detail
 * latar persis (dinding, perkerasan, kendaraan, tangga), jumlah dan ukuran
 * tanaman eksplisit dari template, rujukan foto referensi per spesies,
 * bersihkan clutter sementara menjadi tanaman, dan kunci daylight alami.
 * Firebase AI Logic produksi (G1 hybrid-C) tetap di luar skop kelas ini.
 *
 * @param apiKey kunci dev Gemini (wajib tidak kosong).
 * @param muatGambar pemuat bita gambar dari [Uri] (produksi: ContentResolver).
 * @param httpPost injeksi HTTP untuk test (default: OkHttp langsung, tanpa log).
 * @param codecGambar codec kompresi/decode (test boleh memakai palsu).
 */
class GeminiImageBackend(
    private val apiKey: String,
    private val muatGambar: (Uri) -> ByteArray? = { null },
    private val httpPost: (suspend (badanJson: String) -> HttpHasil)? = null,
    private val codecGambar: CodecGambar = CodecGambar(),
    private val model: String = MODEL_GEMINI_IMAGE
) : AiRenderBackend {

    override suspend fun render(request: RenderRequest): RenderResult {
        // Fase A: mode ikut-referensi memakai prompt referensi tanpa palet template.
        if (RenderStyleTemplates.isIkutReferensi(request.templateId)) {
            return renderIkutReferensi(request)
        }
        val template = RenderStyleTemplates.byId(request.templateId)
            ?: return RenderResult.Gagal(
                "Gaya '${request.templateId}' tidak dikenal. Pilih ulang gaya render."
            )
        if (apiKey.isBlank()) {
            return RenderResult.Gagal(
                "Kunci API Gemini belum diisi. Tambahkan kunci dev lalu coba lagi."
            )
        }
        val mentahLahan = muatGambar(request.fotoLahan)
            ?: return RenderResult.Gagal(
                "Foto lahan tidak terbaca. Pilih ulang foto lahan lalu coba lagi."
            )
        val fotoLahanB64 = codecGambar.keJpegBase64(mentahLahan)
            ?: return RenderResult.Gagal(
                "Foto lahan tidak terbaca. Pilih ulang foto lahan lalu coba lagi."
            )
        val lampiran = mutableListOf<Pair<String, String>>()
        lampiran += "image/jpeg" to fotoLahanB64
        request.fotoInspirasi?.let { uriInspirasi ->
            muatGambar(uriInspirasi)?.let { mentah ->
                codecGambar.keJpegBase64(mentah)?.let { b64 ->
                    lampiran += "image/jpeg" to b64
                }
            }
        }
        val badan = rakitBadanJson(template, lampiran, request.catatan)
        val hasil = try {
            posDenganCobaUlang(badan)
        } catch (t: Throwable) {
            return petakanGalat(t)
        }
        if (hasil.kode !in 200..299) {
            return petakanKodeHttp(hasil.kode, hasil.badan)
        }
        val dataGambar = cariDataGambar(hasil.badan)
            ?: return gagalTanpaGambar(hasil.badan)
        val bitmap = codecGambar.dariBase64(dataGambar)
            ?: return RenderResult.Gagal(
                "Hasil gambar tidak bisa dibaca. Ulangi render sekali lagi."
            )
        return RenderResult.Sukses(
            bitmap = bitmap,
            templateId = template.id,
            label = "Pratinjau ${template.namaIndonesia} (AI)"
        )
    }

    /**
     * Render lanjutan (revisi R2): gambar hasil putaran sebelumnya sebagai
     * lampiran utama, foto referensi opsional sebagai lampiran tambahan, dan
     * [instruksi] revisi sebagai teks. Pola kunci preserve-background sama
     * dengan render awal agar geometri dan latar tetap terjaga.
     */
    override suspend fun renderLanjutan(
        gambarDasar: Bitmap,
        fotoReferensi: Uri?,
        instruksi: String
    ): RenderResult {
        if (apiKey.isBlank()) {
            return RenderResult.Gagal(
                "Kunci API Gemini belum diisi. Tambahkan kunci dev lalu coba lagi."
            )
        }
        val bersih = instruksi.trim().take(500)
        if (bersih.isEmpty()) {
            return RenderResult.Gagal(
                "Tulis instruksi revisi dulu, mis. tambah teduh di sisi kanan."
            )
        }
        val dasarB64 = codecGambar.bitmapKeJpegBase64(gambarDasar)
            ?: return RenderResult.Gagal(
                "Gambar dasar tidak terbaca. Ulangi render dari awal."
            )
        val lampiran = mutableListOf<Pair<String, String>>()
        lampiran += "image/jpeg" to dasarB64
        fotoReferensi?.let { uriReferensi ->
            muatGambar(uriReferensi)?.let { mentah ->
                codecGambar.keJpegBase64(mentah)?.let { b64 ->
                    lampiran += "image/jpeg" to b64
                }
            }
        }
        val badan = rakitBadanRevisi(lampiran, bersih)
        val hasil = try {
            posDenganCobaUlang(badan)
        } catch (t: Throwable) {
            return petakanGalat(t)
        }
        if (hasil.kode !in 200..299) {
            return petakanKodeHttp(hasil.kode, hasil.badan)
        }
        val dataGambar = cariDataGambar(hasil.badan)
            ?: return gagalTanpaGambar(hasil.badan)
        val bitmap = codecGambar.dariBase64(dataGambar)
            ?: return RenderResult.Gagal(
                "Hasil gambar tidak bisa dibaca. Ulangi render sekali lagi."
            )
        return RenderResult.Sukses(
            bitmap = bitmap,
            templateId = TEMPLATE_REVISI,
            label = "Revisi pratinjau (AI)"
        )
    }

    /**
     * Ganti-via-AI (§3): 3 gambar berlabel (dasar + mask + referensi B)
     * + prompt locking. Cermin [renderLanjutan]; komposit feather
     * dikerjakan pemanggil via [KompositRevisi.gabung].
     */
    override suspend fun renderGanti(request: GantiRequest): RenderResult {
        if (apiKey.isBlank()) {
            return RenderResult.Gagal(
                "Kunci API Gemini belum diisi. Tambahkan kunci dev lalu coba lagi."
            )
        }
        val dasarB64 = codecGambar.bitmapKeJpegBase64(request.gambarDasar)
            ?: return RenderResult.Gagal(
                "Gambar dasar tidak terbaca. Ulangi render dari awal."
            )
        val maskB64 = codecGambar.bitmapKeJpegBase64(request.mask)
            ?: return RenderResult.Gagal(
                "Mask area ganti tidak terbaca. Pilih ulang tanaman lalu coba lagi."
            )
        val refB64 = codecGambar.bitmapKeJpegBase64(request.referensiB)
            ?: return RenderResult.Gagal(
                "Foto referensi pengganti tidak terbaca. Pilih tanaman lain."
            )
        val sys = com.snsnursery.landscapein.ai.InstruksiSistem
        val lampiran = listOf(
            sys.labelGambar(1, sys.PERAN_RENDER) to ("image/jpeg" to dasarB64),
            sys.labelGambar(2, sys.PERAN_PETA_ZONA) to ("image/jpeg" to maskB64),
            sys.labelGambar(3, sys.PERAN_REFERENSI) to ("image/jpeg" to refB64)
        )
        val promptGanti = if (request.catatanPrompt.isBlank()) {
            MaskGanti.rakitPromptGanti(request.namaA, request.namaB, request.tetangga)
        } else {
            MaskGanti.rakitPromptGanti(
                request.namaA,
                request.namaB,
                request.tetangga,
                request.catatanPrompt
            )
        }
        val badan = rakitBadanGanti(lampiran, promptGanti)
        val hasil = try {
            posDenganCobaUlang(badan)
        } catch (t: Throwable) {
            return petakanGalat(t)
        }
        if (hasil.kode !in 200..299) {
            return petakanKodeHttp(hasil.kode, hasil.badan)
        }
        val dataGambar = cariDataGambar(hasil.badan)
            ?: return gagalTanpaGambar(hasil.badan)
        val bitmap = codecGambar.dariBase64(dataGambar)
            ?: return RenderResult.Gagal(
                "Hasil gambar tidak bisa dibaca. Ulangi ganti sekali lagi."
            )
        return RenderResult.Sukses(
            bitmap = bitmap,
            templateId = TEMPLATE_GANTI,
            label = "Ganti ${request.namaA} menjadi ${request.namaB} (AI)"
        )
    }

    /**
     * Rakit badan ganti: tiap gambar didahului label teks (§3: 3 gambar
     * berlabel), prompt locking sebagai teks eksekusi terakhir (§5).
     */
    internal fun rakitBadanGanti(
        lampiran: List<Pair<String, Pair<String, String>>>,
        prompt: String
    ): String {
        val bagian = org.json.JSONArray()
        for ((label, gambar) in lampiran) {
            val (tipe, data) = gambar
            bagian.put(org.json.JSONObject().put("text", label))
            bagian.put(
                org.json.JSONObject().put(
                    "inlineData",
                    org.json.JSONObject().put("mimeType", tipe).put("data", data)
                )
            )
        }
        bagian.put(org.json.JSONObject().put("text", prompt))
        val isi = org.json.JSONObject().put("role", "user").put("parts", bagian)
        return org.json.JSONObject()
            .put("contents", org.json.JSONArray().put(isi))
            .put("systemInstruction", sistemJson())
            .put(
                "generationConfig",
                org.json.JSONObject().put(
                    "responseModalities",
                    org.json.JSONArray().put("TEXT").put("IMAGE")
                )
            )
            .toString()
    }

    /**
     * Rakit badan generateContent: prompt template + catatan sebagai teks,
     * foto sebagai inlineData, dan responseModalities TEXT + IMAGE.
     * Referensi resmi: POST /v1beta/models/{model}:generateContent dengan
     * contents[].parts[] berisi "text" dan "inlineData" ("mimeType", "data").
     */
    internal fun rakitBadanJson(
        template: RenderStyleTemplate,
        lampiran: List<Pair<String, String>>,
        catatan: String
    ): String {
        // Interleaved §5: label + gambar berurutan, teks eksekusi terakhir.
        // Peran: lampiran 1 = LAHAN, 2 = REFERENSI.
        val peran = listOf(
            com.snsnursery.landscapein.ai.InstruksiSistem.PERAN_LAHAN,
            com.snsnursery.landscapein.ai.InstruksiSistem.PERAN_REFERENSI
        )
        val bagian = JSONArray()
        for ((indeks, pasangan) in lampiran.withIndex()) {
            val (tipe, data) = pasangan
            val role = peran.getOrElse(indeks) { "LAMPIRAN" }
            bagian.put(
                JSONObject().put(
                    "text",
                    com.snsnursery.landscapein.ai.InstruksiSistem.labelGambar(indeks + 1, role)
                )
            )
            bagian.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject().put("mimeType", tipe).put("data", data)
                )
            )
        }
        bagian.put(JSONObject().put("text", rakitPrompt(template, catatan)))
        val isi = JSONObject().put("role", "user").put("parts", bagian)
        return JSONObject()
            .put("contents", JSONArray().put(isi))
            .put("systemInstruction", sistemJson())
            .put(
                "generationConfig",
                JSONObject().put(
                    "responseModalities",
                    JSONArray().put("TEXT").put("IMAGE")
                )
            )
            .toString()
    }

    /** Field systemInstruction terpisah dengan mode bebas desain impian klien. */
    private fun sistemJson(): JSONObject = JSONObject().put(
        "parts",
        JSONArray().put(
            JSONObject().put(
                "text",
                com.snsnursery.landscapein.ai.InstruksiSistem.SYSTEM_INSTRUCTION_BEBAS
            )
        )
    )

    /**
     * Fase A: render ikut-referensi - foto lahan + foto referensi wajib,
     * prompt mengikuti referensi. Tanpa palet template, tanpa default diam-diam.
     */
    private suspend fun renderIkutReferensi(request: RenderRequest): RenderResult {
        if (apiKey.isBlank()) {
            return RenderResult.Gagal(
                "Kunci API Gemini belum diisi. Tambahkan kunci dev lalu coba lagi."
            )
        }
        if (request.fotoInspirasi == null) {
            return RenderResult.Gagal(
                "Pasang foto referensi dulu agar render bisa mengikuti referensi."
            )
        }
        val mentahLahan = muatGambar(request.fotoLahan)
            ?: return RenderResult.Gagal(
                "Foto lahan tidak terbaca. Pilih ulang foto lahan lalu coba lagi."
            )
        val fotoLahanB64 = codecGambar.keJpegBase64(mentahLahan)
            ?: return RenderResult.Gagal(
                "Foto lahan tidak terbaca. Pilih ulang foto lahan lalu coba lagi."
            )
        val lampiran = mutableListOf<Pair<String, String>>()
        lampiran += "image/jpeg" to fotoLahanB64
        muatGambar(request.fotoInspirasi)?.let { mentah ->
            codecGambar.keJpegBase64(mentah)?.let { b64 ->
                lampiran += "image/jpeg" to b64
            }
        }
        if (lampiran.size < 2) {
            return RenderResult.Gagal(
                "Foto referensi tidak terbaca. Pilih ulang foto referensi lalu coba lagi."
            )
        }
        val badan = rakitBadanJsonIkutReferensi(lampiran, request.catatan)
        val hasil = try {
            posDenganCobaUlang(badan)
        } catch (t: Throwable) {
            return petakanGalat(t)
        }
        if (hasil.kode !in 200..299) {
            return petakanKodeHttp(hasil.kode, hasil.badan)
        }
        val dataGambar = cariDataGambar(hasil.badan)
            ?: return gagalTanpaGambar(hasil.badan)
        val bitmap = codecGambar.dariBase64(dataGambar)
            ?: return RenderResult.Gagal(
                "Hasil gambar tidak bisa dibaca. Ulangi render sekali lagi."
            )
        return RenderResult.Sukses(
            bitmap = bitmap,
            templateId = RenderStyleTemplates.ID_IKUT_REFERENSI,
            label = "Pratinjau Ikut Referensi (AI)"
        )
    }

    /** Rakit badan ikut-referensi: prompt referensi + catatan sebagai teks. */
    internal fun rakitBadanJsonIkutReferensi(
        lampiran: List<Pair<String, String>>,
        catatan: String
    ): String {
        val bagian = JSONArray()
        bagian.put(JSONObject().put("text", rakitPromptIkutReferensi(catatan)))
        for ((tipe, data) in lampiran) {
            bagian.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject().put("mimeType", tipe).put("data", data)
                )
            )
        }
        val isi = JSONObject().put("role", "user").put("parts", bagian)
        return JSONObject()
            .put("contents", JSONArray().put(isi))
            .put("systemInstruction", sistemJson())
            .put(
                "generationConfig",
                JSONObject().put(
                    "responseModalities",
                    JSONArray().put("TEXT").put("IMAGE")
                )
            )
            .toString()
    }

    /** Gabung prompt ikut-referensi dengan catatan pengguna. Tanpa em-dash. */
    internal fun rakitPromptIkutReferensi(catatan: String): String {
        val dasar = RenderStyleTemplates.promptIkutReferensi()
        val bebas = "Select any realistic ornamental plants, trees, palms, groundcovers, and garden materials that match the reference and dream garden freely without restricting to a fixed catalog."
        val tambahan = catatan.trim().take(500)
        return if (tambahan.isEmpty()) {
            "$dasar $bebas $KUNCI_LATAR_PRESERVE"
        } else {
            "$dasar $bebas $KUNCI_LATAR_PRESERVE Extra user note (preserve plot geometry, boundaries " +
                "and camera angle unchanged): $tambahan"
        }
    }

    /**
     * Gabungkan prompt Inggris template dengan catatan pengguna dan kunci
     * komposit: pertahankan detail latar persis, bersihkan clutter sementara,
     * dan kunci daylight alami. Bebas memilih tanaman terbaik sesuai impian klien.
     */
    internal fun rakitPrompt(template: RenderStyleTemplate, catatan: String): String {
        val dasar = template.promptRenderInggris.trim()
        val bebas = "Choose any realistic botanical species and landscape elements freely to realize the client's dream garden without being limited to a fixed inventory catalog."
        val tambahan = catatan.trim().take(500)
        return if (tambahan.isEmpty()) {
            "$dasar $bebas $KUNCI_LATAR_PRESERVE"
        } else {
            "$dasar $bebas $KUNCI_LATAR_PRESERVE Extra user note (preserve plot geometry, boundaries " +
                "and camera angle unchanged): $tambahan"
        }
    }

    /**
     * Prompt revisi R2: instruksi pengguna + kunci preserve-background yang
     * sama dengan render awal. Gambar dasar sudah membawa gaya template,
     * sehingga prompt hanya menegaskan revisi tanpa mengulang template G1a.
     */
    internal fun rakitPromptRevisi(instruksi: String): String {
        val bersih = instruksi.trim().take(500)
        return "Revise the attached render according to this instruction, " +
            "keeping the garden style already present. $KUNCI_LATAR_PRESERVE " +
            "Change ONLY what the instruction asks for; keep every other " +
            "pixel of the attached render identical. " +
            "Revision instruction (preserve plot geometry, boundaries " +
            "and camera angle unchanged): $bersih"
    }

    /** Rakit badan revisi: label + gambar berurutan, teks eksekusi terakhir. */
    internal fun rakitBadanRevisi(
        lampiran: List<Pair<String, String>>,
        instruksi: String
    ): String {
        // Peran: lampiran 1 = RENDER kini, 2 = REFERENSI.
        val sys = com.snsnursery.landscapein.ai.InstruksiSistem
        val peran = listOf(sys.PERAN_RENDER, sys.PERAN_REFERENSI)
        val bagian = JSONArray()
        for ((indeks, pasangan) in lampiran.withIndex()) {
            val (tipe, data) = pasangan
            val role = peran.getOrElse(indeks) { "LAMPIRAN" }
            bagian.put(
                JSONObject().put("text", sys.labelGambar(indeks + 1, role))
            )
            bagian.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject().put("mimeType", tipe).put("data", data)
                )
            )
        }
        bagian.put(JSONObject().put("text", rakitPromptRevisi(instruksi)))
        val isi = JSONObject().put("role", "user").put("parts", bagian)
        return JSONObject()
            .put("contents", JSONArray().put(isi))
            .put("systemInstruction", sistemJson())
            .put(
                "generationConfig",
                JSONObject().put(
                    "responseModalities",
                    JSONArray().put("TEXT").put("IMAGE")
                )
            )
            .toString()
    }

    /** Ambil data base64 gambar pertama dari parts respons, atau null. */
    internal fun cariDataGambar(badan: String): String? = runCatching {
        val kandidat = JSONObject(badan).optJSONArray("candidates") ?: return null
        for (i in 0 until kandidat.length()) {
            val bagian = kandidat.optJSONObject(i)
                ?.optJSONObject("content")
                ?.optJSONArray("parts") ?: continue
            for (j in 0 until bagian.length()) {
                val data = bagian.optJSONObject(j)
                    ?.optJSONObject("inlineData")
                    ?.optString("data")
                if (!data.isNullOrBlank()) return data
            }
        }
        null
    }.getOrNull()

    /**
     * Ambil alasan jujur saat respons 200 tidak membawa gambar:
     * blockReason, finishReason non-STOP, atau cuplikan balasan teks.
     * Null bila tidak ada petunjuk.
     */
    internal fun alasanTanpaGambar(badan: String): String? = runCatching {
        val json = JSONObject(badan)
        json.optJSONObject("promptFeedback")
            ?.optString("blockReason")
            .takeUnless { it.isNullOrBlank() }
            ?.let { return "filter $it" }
        val kandidat = json.optJSONArray("candidates") ?: return null
        for (i in 0 until kandidat.length()) {
            val k = kandidat.optJSONObject(i) ?: continue
            k.optString("finishReason")
                .takeUnless { it.isNullOrBlank() || it == "STOP" }
                ?.let { return it }
            val bagian = k.optJSONObject("content")?.optJSONArray("parts")
            if (bagian != null) {
                for (j in 0 until bagian.length()) {
                    val teks = bagian.optJSONObject(j)?.optString("text").orEmpty()
                    if (teks.isNotBlank()) return "balasan teks: " + teks.take(100)
                }
            }
        }
        null
    }.getOrNull()

    /** Gagal tanpa gambar dengan alasan jujur bila ada petunjuknya. */
    internal fun gagalTanpaGambar(badan: String): RenderResult.Gagal {
        val alasan = alasanTanpaGambar(badan)
        return if (alasan.isNullOrBlank()) {
            RenderResult.Gagal(
                "Model tidak mengembalikan gambar. Coba gaya lain atau ulangi render."
            )
        } else {
            RenderResult.Gagal(
                "Model tidak mengembalikan gambar ($alasan). Coba foto atau gaya lain."
            )
        }
    }

    /** Tandai badan galat kuota/batas laju tanpa membocorkan isi mentah ke UI. */
    internal fun berisiTandaKuota(badan: String): Boolean {
        if (badan.contains("RESOURCE_EXHAUSTED")) return true
        if (badan.contains("RATE_LIMIT")) return true
        return Regex("quota", RegexOption.IGNORE_CASE).containsMatchIn(badan)
    }

    /**
     * True bila badan galat menandai jatah harian habis (bukan batas laju
     * sesaat): metrik PerDay atau status RESOURCE_EXHAUSTED.
     */
    internal fun tandaHabisHarian(badan: String): Boolean {
        if (badan.contains("RESOURCE_EXHAUSTED")) return true
        if (badan.contains("PerDay")) return true
        return Regex("per day", RegexOption.IGNORE_CASE).containsMatchIn(badan)
    }

    /**
     * Petakan kode HTTP ke hasil: 429/batas laju vs habis dibedakan,
     * 401/404/402/5xx mendapat pesan spesifik. Satu-satunya tempat
     * pemetaan kode agar ketiga jalur konsisten.
     */
    internal fun petakanKodeHttp(kode: Int, badan: String): RenderResult {
        if (kode == 429 || berisiTandaKuota(badan)) {
            return if (tandaHabisHarian(badan)) {
                RenderResult.KuotaHabis(PESAN_KUOTA_HABIS)
            } else {
                RenderResult.KuotaHabis(PESAN_BATAS_LAJU)
            }
        }
        return when (kode) {
            401 -> RenderResult.Gagal(
                "Kunci API tidak valid. Periksa kunci dev lalu coba lagi."
            )
            402 -> RenderResult.Gagal(
                "Tagihan AI belum aktif. Isi kredit lalu coba lagi."
            )
            404 -> RenderResult.Gagal(
                "Model AI tidak ditemukan. Perbarui aplikasi lalu coba lagi."
            )
            in 500..599 -> RenderResult.Gagal(
                "Server AI sibuk, coba lagi beberapa saat."
            )
            else -> RenderResult.Gagal(
                "Render AI gagal (kode $kode). Periksa koneksi lalu coba lagi."
            )
        }
    }

    private fun petakanGalat(t: Throwable): RenderResult {
        if (t is java.net.SocketTimeoutException) {
            return RenderResult.Gagal(
                "Render kehabisan waktu, coba lagi."
            )
        }
        val pesan = t.message.orEmpty()
        if (pesan.contains("429") || berisiTandaKuota(pesan)) {
            return if (tandaHabisHarian(pesan)) {
                RenderResult.KuotaHabis(PESAN_KUOTA_HABIS)
            } else {
                RenderResult.KuotaHabis(PESAN_BATAS_LAJU)
            }
        }
        return RenderResult.Gagal(
            "Koneksi ke layanan render gagal. Periksa internet lalu coba lagi."
        )
    }

    /**
     * Kirim dengan satu kali coba ulang KHUSUS untuk 5xx atau IOException
     * (termasuk timeout). 4xx tidak pernah diulang. CancellationException
     * tidak ditangkap agar tombol Batal tetap berfungsi.
     */
    /**
     * Asesmen-3: model terakhir dipakai (mulai = primer). Berpindah ke
     * cadangan saat 404 model-mati; menempel per instans backend.
     */
    var modelTerakhirDipakai: String = model
        private set

    private suspend fun posDenganCobaUlang(badanJson: String): HttpHasil {
        val kirim: suspend () -> HttpHasil = { (httpPost ?: ::posHttpOkHttp)(badanJson) }
        try {
            val pertama = kirim()
            if (pertama.kode !in 500..599) {
                // Asesmen-3: 404 = model-mati → fallback sekunder sekali.
                if (pertama.kode == 404) {
                    val cadangan = com.snsnursery.landscapein.ai.ModelSehat.MODELS_IMAGE
                        .firstOrNull { it != modelTerakhirDipakai }
                    if (cadangan != null) {
                        modelTerakhirDipakai = cadangan
                        return kirim()
                    }
                }
                return pertama
            }
        } catch (t: java.io.IOException) {
            // Jatuh ke percobaan kedua di bawah.
        }
        return kirim()
    }

    private val klien: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .callTimeout(200, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Asesmen-3: health-check model saat start (GET models/{id},
     * gratis tanpa kuota). Dipanggil MainActivity sekali per sesi.
     */
    suspend fun cekKesehatan(): Map<String, Boolean> =
        com.snsnursery.landscapein.ai.ModelSehat.cekSemua({ url -> getHttp(url) })

    private suspend fun getHttp(url: String): HttpHasil = withContext(Dispatchers.IO) {
        runCatching {
            val permintaan = Request.Builder()
                .url(url)
                .header("x-goog-api-key", apiKey)
                .get()
                .build()
            klien.newCall(permintaan).execute().use { respons ->
                HttpHasil(respons.code, "")
            }
        }.getOrElse { HttpHasil(0, "") }
    }

    private suspend fun posHttpOkHttp(badanJson: String): HttpHasil =
        withContext(Dispatchers.IO) {
            val permintaan = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$modelTerakhirDipakai:generateContent")
                .header("x-goog-api-key", apiKey)
                .post(badanJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            klien.newCall(permintaan).execute().use { respons ->
                HttpHasil(respons.code, respons.body?.string().orEmpty())
            }
        }

    companion object {
        /** Model image-gen Gemini yang dipakai backend dev lokal ini. */
        // Migrasi Lite 25 Nov: 2.5-flash-image deprecated (shutdown Mar 2027).
        const val MODEL_GEMINI_IMAGE = "gemini-3.1-flash-lite-image"

        /** Id template untuk hasil revisi (bukan bagian paket G1a). */
        const val TEMPLATE_REVISI = "revisi"

        const val TEMPLATE_GANTI = "ganti-ai"

        /**
         * Kunci preserve-background komposit (pola acuan realistis):
         * dipakai render awal dan revisi agar latar dan geometri tetap sama.
         */
        const val KUNCI_LATAR_PRESERVE =
            "Keep every background detail exactly as in the source photo " +
                "(walls, pavement, vehicles, stairs, doors). Remove temporary clutter " +
                "(drying racks, tools, hoses) and replace those spots with planting. " +
                "Use natural daylight that matches the source photo."
    }
}
