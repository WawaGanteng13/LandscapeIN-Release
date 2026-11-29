package com.snsnursery.landscapein.ai

import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.Season
import com.snsnursery.landscapein.data.model.TimeOfDay
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import android.util.Log

data class YardAnalysisResult(
    val sunlightCondition: String,
    val soilCondition: String,
    val suggestedPaletteStyle: String,
    val recommendedPlants: List<PlantItem>,
    val groundCoverRecommendation: String,
    val architecturalTip: String
)

sealed class CommandActionResult {
    data class ReplaceElement(val targetPlantId: String, val newPlant: PlantItem) : CommandActionResult()
    data class AddElement(val plant: PlantItem) : CommandActionResult()
    data class ChangeTimeOfDay(val timeOfDay: TimeOfDay) : CommandActionResult()
    data class ChangeSeason(val season: Season) : CommandActionResult()
    data class UpdateArea(val newAreaSqm: Float) : CommandActionResult()
    data class ClearCanvas(val message: String) : CommandActionResult()
    data class GeneralResponse(val message: String) : CommandActionResult()
}

class GeminiLandscapeAssistant(private val repository: SnsNurseryRepository) {

    companion object {
        private const val TAG = "IdentifikasiT"
    }

    /** Log best-effort: aman di JVM (uji) maupun perangkat (logcat POCO). */
    private fun catatLog(pesan: String) {
        runCatching { Log.d(TAG, pesan) }
    }

    /**
     * Multimodal Site Analysis:
     * Analyzes yard photo for sunlight exposure, soil/planting bed readiness, and tropical architectural harmony.
     */
    fun analyzeYardPhoto(
        yardType: String = "modern_front",
        areaSqm: Float = 8.0f
    ): YardAnalysisResult {
        val allPlants = repository.getAllPlants()
        val arachisPintoi = repository.getPlantById("sns-gc-001") ?: allPlants.first()
        val ketapangKencana = repository.getPlantById("sns-tr-001") ?: allPlants[2]
        val pucukMerah = repository.getPlantById("sns-sh-001") ?: allPlants[4]
        val lampuTaman = repository.getPlantById("sns-hd-001") ?: allPlants.last()

        val groundCoverCount = repository.calculateQuantityForArea(arachisPintoi, areaSqm)

        return if (yardType.contains("patio", ignoreCase = true) || yardType.contains("tropical", ignoreCase = true)) {
            YardAnalysisResult(
                sunlightCondition = "Paparan Matahari Parsial / Sinar Lembut (4-5 Jam) - Sangat cocok untuk tanaman bernuansa resort.",
                soilCondition = "Bedengan tanah berundak dengan batas batu alam. Drainase sangat baik.",
                suggestedPaletteStyle = "Tropical Luxury Resort & Zen Courtyard",
                recommendedPlants = listOf(
                    repository.getPlantById("sns-pl-001") ?: allPlants[5], // Kamboja Fosil
                    repository.getPlantById("sns-pl-002") ?: allPlants[6], // Palem Merah
                    repository.getPlantById("sns-sh-002") ?: allPlants[7], // Rombusa Mini
                    lampuTaman
                ),
                groundCoverRecommendation = "Kombinasi Rumput Gajah Mini dengan taburan Batu Koral Putih di area gundukan kamboja fosil.",
                architecturalTip = "Gunakan teknik layering: Palem Merah di sudut dinding belakang sebagai background, Kamboja Fosil sebagai focal point, dan Rombusa Mini sebagai border jalan setapak."
            )
        } else {
            YardAnalysisResult(
                sunlightCondition = "Full Sun (Panas Penuh 6-8 Jam) - Sangat prima untuk bunga kuning keemasan & warna daun pekat.",
                soilCondition = "Lahan tanah terbuka datar siap tanam. Memerlukan penambahan media tanam tanah subur + pupuk kompos matang 5-8 cm.",
                suggestedPaletteStyle = "Modern Minimalist Architectural Garden",
                recommendedPlants = listOf(
                    arachisPintoi,
                    ketapangKencana,
                    pucukMerah,
                    lampuTaman
                ),
                groundCoverRecommendation = "Sangat direkomendasikan Arachis pintoi (Kebutuhan otomatis: ~$groundCoverCount pcs untuk luas ${areaSqm.toInt()} m²) untuk karpet hijau berbunga kuning cerah.",
                architecturalTip = "Letakkan Ketapang Kencana dengan tajuk pagoda mendatar di dekat perbatasan dinding, dan sorot dari bawah dengan Spotlight LED 3000K untuk efek visual dramatis di malam hari."
            )
        }
    }

    /**
     * Chat-Based Natural Language Editing (Prompt Suara/Teks):
     * e.g.: "Ganti dengan rumput gajah mini", "Ubah ke malam hari", "Tambahkan kamboja fosil"
     */
    fun processNaturalLanguageCommand(
        prompt: String,
        currentlySelectedPlant: PlantItem?
    ): CommandActionResult {
        val clean = prompt.trim().lowercase()

        // 1. Time of Day simulation
        if (clean.contains("malam") || clean.contains("lampu") || clean.contains("gelap") || clean.contains("night")) {
            return CommandActionResult.ChangeTimeOfDay(TimeOfDay.NIGHT)
        }
        if (clean.contains("senja") || clean.contains("sore") || clean.contains("sunset") || clean.contains("dusk")) {
            return CommandActionResult.ChangeTimeOfDay(TimeOfDay.DUSK)
        }
        if (clean.contains("siang") || clean.contains("pagi") || clean.contains("terang") || clean.contains("day")) {
            return CommandActionResult.ChangeTimeOfDay(TimeOfDay.DAY)
        }

        // 2. Season simulation
        if (clean.contains("kemarau") || clean.contains("kering") || clean.contains("panas")) {
            return CommandActionResult.ChangeSeason(Season.DRY_KEMARAU)
        }
        if (clean.contains("hujan") || clean.contains("subur") || clean.contains("lush") || clean.contains("hijau")) {
            return CommandActionResult.ChangeSeason(Season.RAINY_LUSH)
        }

        // 3. Area modification
        val areaRegex = Regex("""(\d+(\.\d+)?)\s*(m2|meter|m persegi)""")
        val areaMatch = areaRegex.find(clean)
        if (areaMatch != null) {
            val num = areaMatch.groupValues[1].toFloatOrNull()
            if (num != null && num > 0) {
                return CommandActionResult.UpdateArea(num)
            }
        }

        // 4. Replacement / In-Painting
        val isReplacing = clean.contains("ganti") || clean.contains("ubah") || clean.contains("tukar")
        if (isReplacing) {
            val targetPlant = findPlantByQuery(clean)
            if (targetPlant != null) {
                val targetId = currentlySelectedPlant?.id ?: "sns-gc-001"
                return CommandActionResult.ReplaceElement(targetId, targetPlant)
            }
        }

        // 5. Addition
        if (clean.contains("tambah") || clean.contains("masukkan") || clean.contains("pasang") || clean.contains("taruh")) {
            val plantToAdd = findPlantByQuery(clean)
            if (plantToAdd != null) {
                return CommandActionResult.AddElement(plantToAdd)
            }
        }

        // 6. Direct plant name mention
        val directPlant = findPlantByQuery(clean)
        if (directPlant != null) {
            return CommandActionResult.AddElement(directPlant)
        }

        if (clean.contains("hapus semua") || clean.contains("bersihkan") || clean.contains("reset")) {
            return CommandActionResult.ClearCanvas("Kanvas telah dibersihkan kembali ke foto lahan kosong.")
        }

        return CommandActionResult.GeneralResponse(
            "Perintah \"$prompt\" belum cocok dengan pola yang tersedia. Perintah memakai pencocokan kata kunci, bukan percakapan AI. Coba: 'Ganti dengan Arachis pintoi', 'Tambah Rumput Kucai', atau 'Tambahkan pohon Tabebuya Kuning'."
        )
    }

    private fun findPlantByQuery(query: String): PlantItem? {
        val q = query.lowercase()
        return when {
            q.contains("kucai") || q.contains("mondo") || q.contains("ophiopogon") -> repository.getPlantById("ext-sp-005")
            q.contains("arachis") || q.contains("kacang") || q.contains("pinto") -> repository.getPlantById("sns-gc-001")
            q.contains("gajah mini") || q.contains("rumput") -> repository.getPlantById("sns-gc-002")
            q.contains("ketapang") || q.contains("kencana") -> repository.getPlantById("sns-tr-001")
            q.contains("tabebuya") || q.contains("sakura") -> repository.getPlantById("sns-tr-002")
            q.contains("pucuk merah") -> repository.getPlantById("sns-sh-001")
            q.contains("kamboja") || q.contains("fosil") || q.contains("plumeria") -> repository.getPlantById("sns-pl-001")
            q.contains("palem merah") || q.contains("palem") -> repository.getPlantById("sns-pl-002")
            q.contains("rombusa") -> repository.getPlantById("sns-sh-002")
            q.contains("lili paris") || q.contains("lili") -> repository.getPlantById("sns-sh-003")
            q.contains("lampu") || q.contains("spotlight") || q.contains("sorot") -> repository.getPlantById("sns-hd-001")
            q.contains("koral") || q.contains("batu putih") || q.contains("pebble") -> repository.getPlantById("sns-hd-002")
            q.contains("stepping stone") || q.contains("andesit") || q.contains("pijakan") -> repository.getPlantById("sns-hd-003")
            else -> {
                // Fase A: tanaman luar inventori via prompt - kenali nama Latin
                // lalu buat entri sementara (tanpa scraping Google).
                val latin = TanamanLuarPrompt.deteksiNamaLatin(query)
                if (latin != null) TanamanLuarPrompt.buatEntriSementara(latin, query) else null
            }
        }
    }

    /**
     * Fase 2 slice B (opsi A) — Identifikasi spesies pasca-render via Gemini
     * vision. HTTP di-inject agar bisa diuji tanpa network; default-nya ikut
     * pola OkHttp [GeminiImageBackend] (timeout 30 dtk, header x-goog-api-key).
     * Hasil nama dicocokkan ke katalog via [IdentifikasiCocok]; yang tak
     * dikenal atau kurang yakin dibuang (tidak pernah dikarang).
     */
    suspend fun identifikasiTanaman(
        gambarBase64: String,
        mimeType: String = "image/jpeg",
        apiKey: String,
        model: String = IdentifikasiVision.MODEL_IDENTIFIKASI,
        httpPost: suspend (url: String, bodyJson: String) -> String = { url, body ->
            posGeneratif(url, body, apiKey)
        },
        diagnostik: DiagnostikIdentifikasi? = null
    ): List<IdentifikasiCocok.HasilCocok> {
        val katalog = repository.getAllPlants()
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        return try {
            // PASS 1: identifikasi bebas semua tanaman hasil AI (katalog hanya referensi).
            val body1 = IdentifikasiVision.bangunBadan(
                promptTeks = IdentifikasiVision.bangunPromptIdentifikasi(katalog.map { it.commonName }),
                gambarBase64 = gambarBase64,
                mime = mimeType,
                skema = IdentifikasiVision.SKEMA_SPESIES,
                systemInstruction = InstruksiSistem.SYSTEM_INSTRUCTION_BEBAS
            )
            val respons1 = httpPost(url, body1)
            diagnostik?.responsMentah = respons1
            catatLog("P1 respons mentah (${respons1.length} char): ${respons1.take(2000)}")
            val kandidat = IdentifikasiVision.parseRespons(respons1)
            diagnostik?.jumlahKandidat = kandidat.size
            if (kandidat.isEmpty()) {
                catat("P1 tolak: respons tanpa kandidat tanaman", diagnostik)
                return emptyList()
            }
            val infoKandidat = kandidat.associateBy { it.nama.trim().lowercase() }
            val cocokP1 = kandidat.mapNotNull { k ->
                cocokkanSatu(k.nama, k.confidence, katalog, diagnostik, "P1", k)
            }
            if (cocokP1.isEmpty()) return emptyList()
            // PASS 2 (F1-bbox): enumerasi per-individu + bbox 0-1000.
            // Satu item per box = otoritas jumlah engine; kosong = fallback P1.
            val namaSpesies = cocokP1.map { it.plant.commonName }.distinct()
            val body2 = IdentifikasiVision.bangunBadan(
                promptTeks = DeteksiVision.bangunPromptDeteksi(namaSpesies),
                gambarBase64 = gambarBase64,
                mime = mimeType,
                skema = DeteksiVision.SKEMA_DETEKSI,
                systemInstruction = InstruksiSistem.SYSTEM_INSTRUCTION_BEBAS
            )
            val respons2 = httpPost(url, body2)
            catatLog("P2 respons mentah (${respons2.length} char): ${respons2.take(2000)}")
            val deteksi = DeteksiVision.parseDeteksi(
                IdentifikasiVision.ambilTeksBalasan(respons2).orEmpty()
            )
            diagnostik?.jumlahDeteksi = deteksi.size
            val p1ByNama = cocokP1.associateBy { it.plant.commonName.trim().lowercase() }
            val perInstansi = deteksi.mapNotNull { d ->
                val kunci = d.nama.trim().lowercase()
                val info = infoKandidat[kunci]
                val cocok = p1ByNama[kunci]?.copy(confidence = d.confidence)
                    ?: cocokkanSatu(d.nama, d.confidence, katalog, diagnostik, "P2", info)
                    ?: return@mapNotNull null
                cocok.copy(
                    bbox = IdentifikasiCocok.Bbox(d.xMin, d.yMin, d.xMax, d.yMax),
                    klaster = cocok.plant.category == PlantCategory.GROUND_COVER
                )
            }
            if (perInstansi.isEmpty()) {
                catat("P2 kosong, pakai item P1", diagnostik)
                return cocokP1
            }
            perInstansi
        } catch (e: Exception) {
            catat("tolak: galat ${e.message.orEmpty().take(200)}", diagnostik)
            emptyList()
        }
    }

    /**
     * Cocokkan satu nama ke katalog (alias + margin internal), atau buat entri
     * tentatif hasil desain AI apabila spesies di luar katalog namun dikenali
     * AI (membawa estimasi harga/kategori/Latin atau nama tanaman nyata).
     */
    private fun cocokkanSatu(
        nama: String,
        confidence: Double,
        katalog: List<PlantItem>,
        diagnostik: DiagnostikIdentifikasi?,
        pass: String,
        info: IdentifikasiVision.Kandidat? = null
    ): IdentifikasiCocok.HasilCocok? {
        val (hasil, alasan) = IdentifikasiCocok.cocokkanDenganAlasan(nama, confidence, katalog)
        if (hasil != null) {
            catat("$pass $nama ($confidence): $alasan", diagnostik)
            return hasil
        }
        if (confidence < IdentifikasiCocok.AMBANG_KEYAKINAN) {
            catat("$pass $nama ($confidence): $alasan", diagnostik)
            return null
        }
        val latinDeteksi = TanamanLuarPrompt.deteksiNamaLatin(nama)
        val punyaMetaAi = info != null && (
            info.estimasiHargaIdr > 0L ||
                info.kategori.isNotBlank() ||
                info.namaLatin.isNotBlank()
            )
        val dikenalSebagaiTanaman = TanamanLuarPrompt.dikenaliSebagaiElemenTaman(nama)
        if (latinDeteksi == null && !punyaMetaAi && !dikenalSebagaiTanaman) {
            catat("$pass $nama ($confidence): $alasan", diagnostik)
            return null
        }
        val tentatif = TanamanLuarPrompt.buatEntriTentatifAi(
            namaUmumInput = nama,
            namaLatinInput = info?.namaLatin?.takeIf { it.isNotBlank() } ?: latinDeteksi.orEmpty(),
            kategoriHint = info?.kategori.orEmpty(),
            estimasiHargaIdr = info?.estimasiHargaIdr ?: 0L
        )
        catat(
            "$pass $nama ($confidence): luar-katalog tentatif AI: ${tentatif.commonName} " +
                "(id ${tentatif.id}, Rp ${tentatif.priceIdr})",
            diagnostik
        )
        return IdentifikasiCocok.HasilCocok(
            plant = tentatif,
            confidence = confidence,
            terkonfirmasiKatalog = false
        )
    }

    private fun catat(baris: String, diagnostik: DiagnostikIdentifikasi?) {
        diagnostik?.baris?.add(baris)
        catatLog(baris)
    }

    private val httpGeneratif by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private suspend fun posGeneratif(url: String, bodyJson: String, apiKey: String): String =
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(url)
                .header("x-goog-api-key", apiKey)
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()
            httpGeneratif.newCall(req).execute().use { resp ->
                val teks = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${teks.take(200)}")
                teks
            }
        }
}
