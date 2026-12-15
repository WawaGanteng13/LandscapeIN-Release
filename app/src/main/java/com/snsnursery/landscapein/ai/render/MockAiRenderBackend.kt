package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import kotlin.random.Random

/**
 * Backend render tiruan UNTUK DEV/TEST LOKAL SAJA.
 *
 * Meniru perilaku backend AI asli: latensi 2–4 detik per render, kuota
 * terbatas, dan hasil berupa bitmap — tetapi bitmapnya adalah placeholder
 * berlabel nama template yang digambar lokal via [Canvas], BUKAN hasil AI.
 * Tidak ada panggilan jaringan apa pun di sini.
 *
 * TODO(G1-hybrid-C): ganti dengan implementasi Firebase + Blaze
 * ([AiRenderBackend]) begitu billing Blaze tersedia; hapus kelas ini dari
 * build rilis dan jangan jadikan fallback diam-diam.
 *
 * @param sisaKuotaAwal berapa kali render diizinkan sebelum [RenderResult.KuotaHabis].
 *   Default = jatah harian Pro lane-2 ([QuotaPolicy.PRO]) agar sejajar single source.
 * @param rentangLatensiMs rentang tiruan latensi jaringan per render.
 * @param penundaLatensi titik injeksi jeda (test mengoper lambda perekam/no-op).
 * @param acak sumber acak latensi (test boleh mengoper [Random] berseed).
 */
class MockAiRenderBackend(
    sisaKuotaAwal: Int = com.snsnursery.landscapein.auth.QuotaPolicy.PRO.harian,
    private val rentangLatensiMs: LongRange = 2_000L..4_000L,
    private val penundaLatensi: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
    private val acak: Random = Random.Default
) : AiRenderBackend {

    private var sisaKuota: Int = sisaKuotaAwal

    override suspend fun render(request: RenderRequest): RenderResult {
        if (sisaKuota <= 0) {
            return RenderResult.KuotaHabis(PESAN_KUOTA_MOCK_HABIS)
        }
        // Fase A: mode ikut-referensi butuh foto referensi, tanpa palet template.
        if (RenderStyleTemplates.isIkutReferensi(request.templateId)) {
            if (request.fotoInspirasi == null) {
                return RenderResult.Gagal(
                    "Pasang foto referensi dulu agar render bisa mengikuti referensi."
                )
            }
            penundaLatensi(tiruLatensiMs())
            sisaKuota--
            val ikut = RenderStyleTemplate(
                id = RenderStyleTemplates.ID_IKUT_REFERENSI,
                namaIndonesia = RenderStyleTemplates.NAMA_IKUT_REFERENSI,
                promptRenderInggris = RenderStyleTemplates.promptIkutReferensi(),
                paletTanamanIds = emptyList(),
                biayaMinPerM2Idr = 0L,
                biayaMaksPerM2Idr = 0L
            )
            val bitmap = buatBitmapPlaceholder(ikut)
            return RenderResult.Sukses(
                bitmap = bitmap,
                templateId = ikut.id,
                label = "Pratinjau Ikut Referensi (mock - bukan hasil AI)"
            )
        }
        val template = RenderStyleTemplates.byId(request.templateId)
            ?: return RenderResult.Gagal(
                "Gaya '${request.templateId}' tidak dikenal. Pilih ulang gaya render."
            )
        penundaLatensi(tiruLatensiMs())
        sisaKuota--
        val bitmap = buatBitmapPlaceholder(template)
        return RenderResult.Sukses(
            bitmap = bitmap,
            templateId = template.id,
            label = "Pratinjau ${template.namaIndonesia} (mock - bukan hasil AI)"
        )
    }

    /**
     * Revisi mock R2: kembalikan gambar dasar apa adanya dengan label revisi.
     * Kuota tetap dihitung agar alur 2-turn bisa diuji lokal tanpa jaringan.
     */
    override suspend fun renderLanjutan(
        gambarDasar: Bitmap,
        fotoReferensi: Uri?,
        instruksi: String
    ): RenderResult {
        if (instruksi.trim().isEmpty()) {
            return RenderResult.Gagal(
                "Tulis instruksi revisi dulu, mis. tambah teduh di sisi kanan."
            )
        }
        if (sisaKuota <= 0) {
            return RenderResult.KuotaHabis(PESAN_KUOTA_MOCK_HABIS)
        }
        penundaLatensi(tiruLatensiMs())
        sisaKuota--
        return RenderResult.Sukses(
            bitmap = gambarDasar,
            templateId = GeminiImageBackend.TEMPLATE_REVISI,
            label = "Revisi pratinjau (mock - bukan hasil AI)"
        )
    }

    /**
     * Ganti mock: kembalikan gambar dasar apa adanya dengan label ganti.
     * Kuota tetap dihitung agar alur ganti-via-AI bisa diuji lokal.
     */
    override suspend fun renderGanti(request: GantiRequest): RenderResult {
        if (sisaKuota <= 0) {
            return RenderResult.KuotaHabis(PESAN_KUOTA_MOCK_HABIS)
        }
        penundaLatensi(tiruLatensiMs())
        sisaKuota--
        return RenderResult.Sukses(
            bitmap = request.gambarDasar,
            templateId = GeminiImageBackend.TEMPLATE_GANTI,
            label = "Ganti ${request.namaA} menjadi ${request.namaB} (mock - bukan hasil AI)"
        )
    }

    /** Kembalikan sisa kuota saat ini (untuk indikator UI/test). */
    fun sisaKuota(): Int = sisaKuota

    /** Isi ulang kuota, mis. setelah simulasi reset harian di test. */
    fun isiUlangKuota(jumlah: Int) {
        sisaKuota = jumlah
    }

    private fun tiruLatensiMs(): Long {
        val awal = rentangLatensiMs.first
        val akhir = rentangLatensiMs.last
        return if (awal >= akhir) awal else acak.nextLong(awal, akhir + 1)
    }

    /**
     * Gambar placeholder 640x480 berlabel nama template. Warna dasar
     * diturunkan dari id template agar tiap gaya terlihat berbeda.
     */
    fun buatBitmapPlaceholder(template: RenderStyleTemplate): Bitmap {
        val lebar = 640
        val tinggi = 480
        val bitmap = Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val hue = ((template.id.hashCode() % 360 + 360) % 360).toFloat()
        canvas.drawColor(Color.HSVToColor(floatArrayOf(hue, 0.45f, 0.32f)))

        val catDasar = Paint().apply {
            color = Color.HSVToColor(floatArrayOf(hue, 0.35f, 0.22f))
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, tinggi * 0.62f, lebar.toFloat(), tinggi.toFloat(), catDasar)

        val catTeks = Paint().apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            textSize = 44f
            setShadowLayer(6f, 2f, 2f, Color.BLACK)
        }
        canvas.drawText(
            template.namaIndonesia.uppercase(),
            lebar / 2f,
            tinggi / 2f,
            catTeks
        )
        catTeks.textSize = 24f
        canvas.drawText(
            "PRATINJAU MOCK - BUKAN HASIL AI",
            lebar / 2f,
            tinggi / 2f + 44f,
            catTeks
        )
        return bitmap
    }
}
