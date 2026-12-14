package com.snsnursery.landscapein.auth

import org.json.JSONObject

/**
 * Lane 2 — Klien kuota ke proxy backend (`POST /v1/quota/periksa` dan
 * `POST /v1/quota/pakai`).
 *
 * Kontrak enforcement:
 * - Setiap panggilan menyertakan token Firebase App Check
 *   ([X-Firebase-Appcheck]) + id pengguna; proxy menolak tanpa token valid
 *   (401) dan memverifikasi App Check sebelum membaca counter.
 * - Jam server dipakai: respons membawa `hariServer`, `bulanServer`, dan
 *   `kiniServerMillis`; client TIDAK menghitung hari/bulan dari jam perangkat.
 * - Fail-closed: galat jaringan, respons tak-valid, atau status tak dikenal =
 *   DITOLAK ([diizinkan] false) dengan pesan jujur + sisa terakhir yang
 *   diketahui (0 bila tak ada). Client hanya tampil sisa + dialog upgrade,
 *   tidak pernah meloloskan diam-diam.
 *
 * Murni suspend + injeksi transport agar teruji unit tanpa jaringan.
 */
data class HasilPeriksaKuota(
    val diizinkan: Boolean,
    val sisaHarian: Int,
    val sisaBulanan: Int,
    val butuhUpgrade: Boolean,
    val pesan: String,
    val hariServer: String = "",
    val bulanServer: String = ""
)

/** Transport HTTP yang diinjeksikan (produksi: HttpURLConnection + token App Check). */
fun interface TransportKuota {
    suspend fun pos(path: String, badanJson: String, header: Map<String, String>): TransportHasil
}

/** Hasil mentah transport: kode HTTP + badan teks. */
data class TransportHasil(val kode: Int, val badan: String)

class QuotaProxyClient(
    private val transport: TransportKuota,
    private val ambilTokenAppCheck: suspend () -> String? = { null }
) {

    /**
     * Periksa sisa ke server. Fail-closed pada: tanpa token App Check,
     * galat transport, kode non-200, atau badan tak-valid.
     */
    suspend fun periksa(uid: String, tier: TierKuota): HasilPeriksaKuota {
        val token = runCatching { ambilTokenAppCheck() }.getOrNull().orEmpty()
        if (token.isBlank()) {
            return tolak("Verifikasi perangkat gagal (App Check). Periksa koneksi lalu coba lagi.")
        }
        val hasil = runCatching {
            transport.pos(
                "/v1/quota/periksa",
                "{\"uid\":\"${aman(uid)}\",\"tier\":\"${tier.name}\"}",
                mapOf("X-Firebase-Appcheck" to token)
            )
        }.getOrNull() ?: return tolak("Tidak dapat menghubungi server kuota. Coba lagi.")
        if (hasil.kode != 200) {
            return tolak(pesanUntukKode(hasil.kode, tier))
        }
        return bacaBadan(hasil.badan, tier)
            ?: tolak("Respons server kuota tidak valid. Coba lagi.")
    }

    /**
     * Pakai satu jatah ke server dengan kunci idempotensi (retry aman, anti
     * double-spend di sisi server). Fail-closed sama seperti [periksa].
     */
    suspend fun pakai(uid: String, tier: TierKuota, kunciIdempotensi: String): HasilPeriksaKuota {
        val token = runCatching { ambilTokenAppCheck() }.getOrNull().orEmpty()
        if (token.isBlank()) {
            return tolak("Verifikasi perangkat gagal (App Check). Periksa koneksi lalu coba lagi.")
        }
        val hasil = runCatching {
            transport.pos(
                "/v1/quota/pakai",
                "{\"uid\":\"${aman(uid)}\",\"tier\":\"${tier.name}\"," +
                    "\"kunci\":\"${aman(kunciIdempotensi)}\"}",
                mapOf("X-Firebase-Appcheck" to token)
            )
        }.getOrNull() ?: return tolak("Tidak dapat menghubungi server kuota. Coba lagi.")
        if (hasil.kode == 429) {
            return bacaBadan(hasil.badan, tier)?.copy(diizinkan = false, butuhUpgrade = true)
                ?: tolak(QuotaPolicy.pesanHabis("", tier))
        }
        if (hasil.kode != 200) {
            return tolak(pesanUntukKode(hasil.kode, tier))
        }
        return bacaBadan(hasil.badan, tier)
            ?: tolak("Respons server kuota tidak valid. Coba lagi.")
    }

    private fun bacaBadan(badan: String, tier: TierKuota): HasilPeriksaKuota? = runCatching {
        val json = JSONObject(badan)
        if (!json.has("diizinkan") || !json.has("sisaHarian") || !json.has("sisaBulanan")) {
            return null
        }
        val diizinkan = json.getBoolean("diizinkan")
        HasilPeriksaKuota(
            diizinkan = diizinkan,
            sisaHarian = json.getInt("sisaHarian").coerceAtLeast(0),
            sisaBulanan = json.getInt("sisaBulanan").coerceAtLeast(0),
            butuhUpgrade = json.optBoolean("butuhUpgrade", !diizinkan),
            pesan = json.optString("pesan").ifBlank {
                if (diizinkan) "" else QuotaPolicy.pesanHabis("", tier)
            },
            hariServer = json.optString("hariServer"),
            bulanServer = json.optString("bulanServer")
        )
    }.getOrNull()

    private fun pesanUntukKode(kode: Int, tier: TierKuota): String = when (kode) {
        401 -> "Verifikasi perangkat ditolak server. Perbarui aplikasi lalu coba lagi."
        429 -> QuotaPolicy.pesanHabis("", tier)
        in 500..599 -> "Server kuota sibuk, coba lagi beberapa saat. Jatah tidak berkurang."
        else -> "Pemeriksaan kuota gagal (kode $kode). Jatah tidak berkurang, coba lagi."
    }

    private fun tolak(pesan: String) = HasilPeriksaKuota(
        diizinkan = false,
        sisaHarian = 0,
        sisaBulanan = 0,
        butuhUpgrade = false,
        pesan = pesan
    )

    private fun aman(teks: String): String =
        teks.replace("\\", "\\\\").replace("\"", "\\\"").take(120)
}
