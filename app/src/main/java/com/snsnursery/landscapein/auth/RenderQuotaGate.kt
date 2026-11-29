package com.snsnursery.landscapein.auth

import com.snsnursery.landscapein.ai.render.RenderCatalogGate
import com.snsnursery.landscapein.ai.render.RenderRequest
import com.snsnursery.landscapein.ai.render.RenderResult
import com.snsnursery.landscapein.ai.render.AiRenderBackend
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository

/**
 * Gerbang kuota render per pengguna + anti-halusinasi katalog.
 *
 * Satu titik cek untuk SEMUA jalur render (dialog pra-render render-dulu
 * maupun seksi pratinjau dialog analisis): tolak lebih dulu bila
 * [IzinRender.diizinkan] false TANPA memanggil backend (tanpa jaringan,
 * tanpa memakai kuota backend), lalu kunci stok katalog lewat
 * [RenderCatalogGate], dan catat pemakaian hanya bila backend sukses.
 *
 * Murni suspend tanpa Android: [mintaIzin] dan [catatBerhasil] diinjeksikan
 * pemanggil (produksi: ViewModel + DataStore; uji: lambda in-memory).
 */
object RenderQuotaGate {

    /**
     * Render lewat [backend] hanya bila [izin] mengizinkan dan validasi
     * katalog lolos. Kembalikan Gagal berpesan ramah bila kuota habis.
     */
    suspend fun renderTervalidasiKuota(
        backend: AiRenderBackend,
        request: RenderRequest,
        repository: SnsNurseryRepository,
        izin: IzinRender,
        catatBerhasil: suspend () -> Unit = {}
    ): RenderResult = jalanDenganKuota(izin, catatBerhasil) {
        RenderCatalogGate.renderTervalidasi(backend, request, repository)
    }

    /**
     * Jalankan [blok] render apa pun (awal, revisi) di balik gerbang:
     * tolak tanpa jaringan bila kuota habis, catat hanya bila sukses.
     */
    suspend fun jalanDenganKuota(
        izin: IzinRender,
        catatBerhasil: suspend () -> Unit = {},
        blok: suspend () -> RenderResult
    ): RenderResult {
        if (!izin.diizinkan) {
            return RenderResult.Gagal(
                izin.pesanHabis.ifBlank { RenderQuota.pesanHabis("") }
            )
        }
        val hasil = blok()
        if (hasil is RenderResult.Sukses) {
            catatBerhasil()
        }
        return hasil
    }
}
