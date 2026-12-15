package com.snsnursery.landscapein.ui.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lane 3 — Satu gerbang foto fail-closed untuk SEMUA entry render
 * (foto lahan kamera/galeri maupun foto referensi).
 *
 * Aturan: hanya foto yang TERVERIFIKASI dan TANPA orang yang boleh render.
 * Orang ditolak karena semua prompt render menuntut no people; galat
 * deteksi, waktu habis, dan luring ditolak karena status orang tak
 * diketahui (fail-closed, bukan fail-open).
 *
 * Murni JVM + coroutines agar bisa diuji tanpa Android, jaringan,
 * kunci, maupun render AI. Tanpa em-dash di semua string.
 */
object PeoplePhotoGate {

    /** Batas waktu deteksi orang per foto. */
    const val BATAS_WAKTU_MS = 3000L

    /** Asal foto; referensi difilter gerbang yang sama dengan lahan. */
    enum class SumberFoto {
        LAHAN,
        REFERENSI
    }

    enum class Keputusan {
        LOLOS,
        TOLAK_ORANG,
        TOLAK_TAK_TERVERIFIKASI
    }

    data class Hasil(val bolehRender: Boolean, val keputusan: Keputusan)

    /**
     * Inti fail-closed: [adaOrang] null (tak diketahui) atau
     * [verifikasiOk] false (galat/luring) selalu ditolak.
     */
    fun nilai(adaOrang: Boolean?, verifikasiOk: Boolean): Hasil {
        if (!verifikasiOk || adaOrang == null) {
            return Hasil(false, Keputusan.TOLAK_TAK_TERVERIFIKASI)
        }
        if (adaOrang) return Hasil(false, Keputusan.TOLAK_ORANG)
        return Hasil(true, Keputusan.LOLOS)
    }

    /** Jalan pintas tak-terverifikasi untuk pemanggil yang sudah tahu gagal. */
    fun takTerverifikasi(): Hasil = Hasil(false, Keputusan.TOLAK_TAK_TERVERIFIKASI)

    /**
     * Bungkus [deteksi] suspend dengan batas waktu: sela, waktu habis,
     * atau nilai null (tak diketahui) = ditolak. Pembatalan coroutine
     * diteruskan, bukan ditelan.
     */
    suspend fun periksa(
        deteksi: suspend () -> Boolean,
        timeoutMs: Long = BATAS_WAKTU_MS
    ): Hasil {
        val adaOrang: Boolean = try {
            withTimeoutOrNull(timeoutMs) { deteksi() } ?: return takTerverifikasi()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return takTerverifikasi()
        }
        return nilai(adaOrang, verifikasiOk = true)
    }

    /**
     * Filter foto referensi: hanya yang lolos gerbang yang diteruskan ke
     * render. Satu gerbang untuk lahan dan referensi.
     */
    fun <T> saringReferensi(daftar: List<T>, putuskan: (T) -> Hasil): List<T> =
        daftar.filter { putuskan(it).bolehRender }

    /**
     * Override "Pakai saja" hanya untuk cacat kualitas (gelap, datar,
     * buram). Orang dan gagal-deteksi TAK bisa dioverride; penggantinya
     * blur/crop/ambil ulang.
     */
    fun bolehOverride(alasan: FotoCheck.Alasan): Boolean = when (alasan) {
        FotoCheck.Alasan.TERLALU_GELAP,
        FotoCheck.Alasan.TAK_BERVARIASI,
        FotoCheck.Alasan.BURAM -> true
        FotoCheck.Alasan.LAYAK,
        FotoCheck.Alasan.ADA_ORANG,
        FotoCheck.Alasan.DATA_TIDAK_VALID -> false
    }

    /**
     * Pesan jujur per keputusan untuk pengguna. Kosong bila lolos.
     * Bahasa Indonesia, tanda hubung biasa.
     */
    fun pesan(keputusan: Keputusan, sumber: SumberFoto = SumberFoto.LAHAN): String =
        when (keputusan) {
            Keputusan.LOLOS -> ""
            Keputusan.TOLAK_ORANG -> run {
                val objek = if (sumber == SumberFoto.REFERENSI) "referensi" else "lahan"
                "Ada orang di foto. Minta orang menjauh lalu ambil ulang foto $objek saja. " +
                    "Bila tak bisa dihindari, blur atau crop bagian orang lalu pilih foto lagi."
            }
            Keputusan.TOLAK_TAK_TERVERIFIKASI ->
                "Foto tidak terverifikasi (deteksi orang gagal atau luring). " +
                    "Ambil ulang dengan cahaya cukup, atau pilih foto lain yang jelas."
        }
}
