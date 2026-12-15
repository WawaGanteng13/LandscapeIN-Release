package com.snsnursery.landscapein.auth

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Jatah render harian per pengguna (per [AppUser.uid]).
 *
 * Lane 2 — Angka jatah BUKAN di sini: satu-satunya sumber kebenaran adalah
 * [QuotaPolicy] (Starter 3/hari + 30/bulan, Pro 10/hari + 120/bulan).
 * Objek ini hanya jembatan kompatibilitas: default batas = Starter, dan
 * penanggalan lokal hanya untuk cache tampilan (ember resmi memakai jam
 * server lewat [QuotaPolicy.tanggalHarianDariMillis]).
 *
 * Murni logika JVM tanpa Android/Jaringan: kunci kuota = uid + tanggal
 * lokal ("yyyy-MM-dd"), reset otomatis tiap ganti hari karena tanggal
 * menjadi bagian kunci. Penyimpanan DataStore ada di
 * [com.snsnursery.landscapein.data.prefs.UserPrefsRepository]; objek ini hanya hitung.
 *
 * Semua string UI memakai tanda hubung biasa (-) tanpa em-dash.
 */
object RenderQuota {

    /**
     * Batas default render per pengguna per hari = jatah Starter lane-2.
     * Dipertahankan sebagai nama untuk kompatibilitas; NILAI dari QuotaPolicy.
     */
    val BATAS_HARIAN_DEFAULT: Int get() = QuotaPolicy.STARTER.harian

    /** Format tanggal kunci kuota: "yyyy-MM-dd" zona lokal perangkat. */
    fun tanggalDariMillis(sekarangMillis: Long): String {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        format.timeZone = TimeZone.getDefault()
        return format.format(Date(sekarangMillis))
    }

    /** Tanggal hari ini untuk kunci kuota. */
    fun tanggalHariIni(): String = tanggalDariMillis(System.currentTimeMillis())

    /**
     * Kunci penyimpanan hitungan render. Unik per pengguna per hari sehingga
     * reset harian terjadi otomatis dan pemakaian antar pengguna terisolasi.
     */
    fun kunciKuota(uid: String, tanggal: String): String {
        val uidAman = uid.trim().ifBlank { "anonim" }.take(80)
        val tanggalAman = tanggal.trim().ifBlank { "tanpa-tanggal" }.take(10)
        return "render_quota_${uidAman}_${tanggalAman}"
    }

    /** Sisa jatah hari ini (tidak pernah negatif). */
    fun sisa(terpakai: Int, batas: Int = BATAS_HARIAN_DEFAULT): Int =
        (batas.coerceAtLeast(0) - terpakai.coerceAtLeast(0)).coerceAtLeast(0)

    /** True bila pengguna masih boleh render hari ini. */
    fun bolehRender(terpakai: Int, batas: Int = BATAS_HARIAN_DEFAULT): Boolean =
        terpakai.coerceAtLeast(0) < batas.coerceAtLeast(0)

    /**
     * Pesan ramah saat jatah habis: menyebut nama, batas, dan kapan reset.
     * Tanpa em-dash agar konsisten dengan string UI lain.
     */
    fun pesanHabis(
        displayName: String,
        batas: Int = BATAS_HARIAN_DEFAULT
    ): String {
        val nama = displayName.trim().ifBlank { "Kak" }.take(60)
        return "Halo $nama, jatah render hari ini ($batas" +
            "x) sudah habis. Jatah direset otomatis besok. " +
            "Untuk kebutuhan mendesak, hubungi admin SNS Nursery."
    }

    /** Pesan gerbang saat render diminta tanpa login. */
    const val PESAN_WAJIB_MASUK =
        "Masuk dulu dengan akun Google atau akun lokal untuk memakai render. " +
            "Login menandai jatah harian tiap pengguna."
}

/**
 * Hasil pemeriksaan gerbang render sebelum backend dipanggil.
 *
 * @param diizinkan true bila render boleh jalan (kuota masih ada).
 * @param pesanHabis pesan ramah untuk UI bila [diizinkan] false.
 * @param sisa sisa jatah hari ini untuk indikator UI (0 bila habis).
 */
data class IzinRender(
    val diizinkan: Boolean,
    val pesanHabis: String = "",
    val sisa: Int = 0
)
