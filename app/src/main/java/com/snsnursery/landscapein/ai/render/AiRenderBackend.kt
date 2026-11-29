package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import android.net.Uri

/**
 * Satu putaran render yang tersimpan di riwayat ViewModel.
 *
 * @param fotoLahan string Uri foto request putaran ini.
 * @param templateId id template yang dipakai (atau "revisi" untuk putaran lanjutan).
 * @param bitmap bitmap hasil putaran ini.
 */
data class RenderTurn(
    val fotoLahan: String,
    val templateId: String,
    val bitmap: android.graphics.Bitmap
)

/** Batas riwayat render yang disimpan ViewModel (putaran terbaru saja). */
const val MAKS_RIWAYAT_RENDER = 3

/**
 * Permintaan render visual lahan ke backend AI.
 *
 * @param fotoLahan foto lahan pengguna (sumber geometri yang wajib dijaga).
 * @param fotoInspirasi foto referensi opsional dari galeri inspirasi.
 * @param templateId salah satu id di [RenderStyleTemplates].
 * @param catatan catatan bebas pengguna, diteruskan apa adanya ke backend.
 * @param jumlahTanaman jumlah final per id tanaman dari chip pra-render
 *   (mis. "sns-gc-001" ke 50). Backend image-gen boleh mengabaikan peta ini
 *   untuk komposisi gambar; peta ini dipakai pemanggil untuk menerapkan
 *   jumlah ke kanvas dan quotation agar konsisten dengan konfirmasi pengguna.
 */
data class RenderRequest(
    val fotoLahan: Uri,
    val fotoInspirasi: Uri? = null,
    val templateId: String,
    val catatan: String = "",
    val jumlahTanaman: Map<String, Int> = emptyMap()
)

/**
 * Hasil render yang sealed agar pemanggil wajib menangani semua kasus:
 * sukses, gagal berpesan, dan kuota habis.
 */
sealed interface RenderResult {
    /** Render berhasil; [bitmap] adalah citra hasil (atau placeholder mock). */
    data class Sukses(
        val bitmap: Bitmap,
        val templateId: String,
        val label: String
    ) : RenderResult

    /** Render gagal; [pesan] layak tampil langsung ke pengguna. */
    data class Gagal(val pesan: String) : RenderResult

    /** Kuota render habis; [pesan] menjelaskan kapan pengguna bisa mencoba lagi. */
    data class KuotaHabis(val pesan: String) : RenderResult
}

/**
 * Kontrak backend render AI.
 *
 * Implementasi produksi (Firebase + Blaze, G1 hybrid-C) cukup mengimplementasikan
 * interface ini — pemanggil (dialog, ViewModel) tidak perlu berubah. Selama
 * Firebase/Blaze belum ada, satu-satunya implementasi adalah
 * [MockAiRenderBackend] untuk dev/test lokal tanpa jaringan.
 */
interface AiRenderBackend {
    /** Render [request] menjadi [RenderResult]. Implementasi boleh lambat (jaringan). */
    suspend fun render(request: RenderRequest): RenderResult

    /**
     * Render lanjutan (revisi): [gambarDasar] adalah hasil putaran sebelumnya,
     * [fotoReferensi] opsional sebagai acuan tambahan, [instruksi] adalah
     * revisi pengguna. Default menolak agar backend lama tetap kompilasi;
     * [GeminiImageBackend] dan [MockAiRenderBackend] menimpa dengan asli.
     */
    suspend fun renderLanjutan(
        gambarDasar: android.graphics.Bitmap,
        fotoReferensi: android.net.Uri?,
        instruksi: String
    ): RenderResult = RenderResult.Gagal(
        "Backend ini belum mendukung revisi. Ulangi render dari awal."
    )

    /**
     * Ganti-via-AI (§3): inpainting area [GantiRequest.mask] pada
     * [GantiRequest.gambarDasar] memakai [GantiRequest.referensiB].
     * Default menolak agar backend lama tetap kompilasi.
     */
    suspend fun renderGanti(request: GantiRequest): RenderResult = RenderResult.Gagal(
        "Backend ini belum mendukung ganti-via-AI. Tanaman diganti biasa."
    )
}

/**
 * Permintaan ganti-via-AI: 3 gambar berlabel (§3) + kosakata kunci.
 *
 * @param gambarDasar render terakhir yang disetujui (GAMBAR 1).
 * @param mask biner putih-di-hitam area tanaman A (GAMBAR 2).
 * @param referensiB foto referensi katalog tanaman B (GAMBAR 3).
 * @param namaA nama katalog tanaman yang diganti (exact-string).
 * @param namaB nama katalog tanaman pengganti (exact-string).
 * @param tetangga nama tetangga + struktur sebagai jangkar mati.
 * @param catatanPrompt instruksi chat bebas pengguna untuk detail gaya/ukuran.
 */
data class GantiRequest(
    val gambarDasar: Bitmap,
    val mask: Bitmap,
    val referensiB: Bitmap,
    val namaA: String,
    val namaB: String,
    val tetangga: List<String> = emptyList(),
    val catatanPrompt: String = ""
)
