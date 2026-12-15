package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import android.graphics.Color
import com.snsnursery.landscapein.auth.IzinRender
import com.snsnursery.landscapein.auth.RenderQuotaGate
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.ai.ZonaTanam
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/**
 * F3-UI orkestrasi painter: rencana tahap dari zona + eksekusi
 * berantai (base tahap-N = output tahap N-1) + progres + batal +
 * fallback 1-tahap. Murni JVM + suspend, teruji via mock transport.
 *
 * Tiap tahap = satu inpainting zona lewat [TahapZona.permintaanTahap2]
 * (jalur Ganti-AI) + komposit [KompositRevisi.gabung]. Gagal di
 * tengah = berhenti jujur (null); batal = CancellationException
 * dibiarkan merambat (pemanggil: Job.cancel).
 */
object PelukisBertahap {

    /** Mask + identitas satu zona terurut painter. */
    data class RencanaMask(
        val zonaId: String,
        val label: String,
        val mask: Bitmap
    )

    /** Satu tahap siap eksekusi (mask + nama + referensi). */
    data class TahapSiap(
        val namaA: String,
        val namaB: String,
        val mask: Bitmap,
        val referensi: Bitmap,
        val tetangga: List<String> = emptyList(),
        val zonaId: String = ""
    )

    /**
     * Susun rencana: urut back-to-front ([TahapZona]) + mask polygon
     * + dilasi 5% + overlap bawah. Zona degenerate dilewati.
     */
    fun rencanakan(w: Int, h: Int, zonas: List<ZonaTanam>): List<RencanaMask> {
        val urutan = TahapZona.urutBelakangKeDepan(zonas.map { it.id to it.polygon })
        val peta = zonas.associateBy { it.id }
        return urutan.mapNotNull { id ->
            val zona = peta[id] ?: return@mapNotNull null
            if (zona.polygon.size < 3) return@mapNotNull null
            val lebarPx = (zona.polygon.maxOf { it.xRatio } -
                zona.polygon.minOf { it.xRatio }) * w
            val mask = MaskZona.rasterPolygon(
                w, h, zona.polygon,
                MaskGanti.dilasiUntukLebar(lebarPx)
            )
            val penuh = MaskZona.overlapBawah(mask, zona.polygon, w, h, fraksi = 0.2f)
            RencanaMask(zonaId = id, label = zona.label, mask = penuh)
        }
    }

    /**
     * Jalankan [tahap] berantai dari [dasar]; [onProgres] dipanggil
     * tiap tahap selesai. Kembalikan bitmap akhir, atau null bila
     * gagal/kuota di tengah. Daftar kosong = fallback 1-tahap
     * seluruh gambar ([namaBFallback] + [referensiFallback]).
     *
     * Lane 4: tiap tahap lewat gerbang kuota + katalog bila [repository]
     * dan [izin] diisi (produksi); tanpa keduanya perilaku lama
     * (backend langsung, untuk uji mock). Id katalog per tahap diisi
     * pemanggil via [idsTerkaitUntuk] (mis. plantId zona).
     */
    suspend fun jalankan(
        backend: AiRenderBackend,
        dasar: Bitmap,
        tahap: List<TahapSiap>,
        namaBFallback: String = "Taman",
        referensiFallback: Bitmap? = null,
        onProgres: (selesai: Int, total: Int) -> Unit = { _, _ -> },
        repository: SnsNurseryRepository? = null,
        idsTerkaitUntuk: (TahapSiap) -> List<String> = { emptyList() },
        izin: IzinRender? = null,
        catatBerhasil: suspend () -> Unit = {}
    ): Bitmap? {
        val kerja = tahap.ifEmpty {
            listOf(
                TahapSiap(
                    namaA = "lahan",
                    namaB = namaBFallback,
                    mask = maskPenuh(dasar.width, dasar.height),
                    referensi = referensiFallback ?: dasar
                )
            )
        }
        var base = dasar
        for ((indeks, siap) in kerja.withIndex()) {
            coroutineContext.ensureActive()
            val minta = TahapZona.permintaanTahap2(
                base, siap.mask, siap.referensi, siap.namaA, siap.namaB, siap.tetangga
            )
            when (val hasil = if (repository != null && izin != null) {
                RenderQuotaGate.renderGantiTervalidasiKuota(
                    backend = backend,
                    request = minta,
                    idsTerkait = idsTerkaitUntuk(siap),
                    repository = repository,
                    izin = izin,
                    catatBerhasil = catatBerhasil
                )
            } else {
                backend.renderGanti(minta)
            }) {
                is RenderResult.Sukses -> {
                    base = KompositRevisi.gabung(base, hasil.bitmap, siap.mask, featherPx = 8)
                    onProgres(indeks + 1, kerja.size)
                }
                else -> return null
            }
        }
        return base
    }

    /**
     * Susun tahap siap dari [rencana]: nama + referensi per zona lewat
     * resolver pemanggil. Zona tak terpecahkan (tanpa nama/referensi)
     * DILEWATI jujur (kembali di daftar kedua), bukan dihalusinasi.
     */
    fun susunTahap(
        rencana: List<RencanaMask>,
        namaBUntuk: (zonaId: String) -> String?,
        referensiUntuk: (zonaId: String) -> Bitmap?,
        tetanggaUntuk: (zonaId: String) -> List<String> = { emptyList() }
    ): Pair<List<TahapSiap>, List<String>> {
        val siap = mutableListOf<TahapSiap>()
        val lewati = mutableListOf<String>()
        for (tahap in rencana) {
            val namaB = namaBUntuk(tahap.zonaId)
            val referensi = referensiUntuk(tahap.zonaId)
            if (namaB.isNullOrBlank() || referensi == null) {
                lewati += tahap.zonaId
                continue
            }
            siap += TahapSiap(
                namaA = "zona ${tahap.label}",
                namaB = namaB,
                mask = tahap.mask,
                referensi = referensi,
                tetangga = tetanggaUntuk(tahap.zonaId),
                zonaId = tahap.zonaId
            )
        }
        return siap to lewati
    }

    /** Mask putih penuh [w]x[h] untuk fallback 1-tahap. */
    fun maskPenuh(w: Int, h: Int): Bitmap {
        val keluar = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        keluar.eraseColor(Color.WHITE)
        return keluar
    }

    /** Koordinat piksel putih pertama, atau null bila mask kosong. */
    fun putihPertama(mask: Bitmap): Pair<Int, Int>? {
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                if (Color.red(mask.getPixel(x, y)) > 127) return x to y
            }
        }
        return null
    }
}
