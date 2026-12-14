package com.snsnursery.landscapein.auth

import com.snsnursery.landscapein.data.tenant.TierTenant
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Lane 2 — Tier kuota render. SATU-SATUNYA sumber kebenaran batas ada di
 * [QuotaPolicy]: Starter 3/hari + 30/bulan, Pro 10/hari + 120/bulan.
 * Modul lain DILARANG meng-hardcode angka jatah (termasuk 5/hari yang lama).
 */
enum class TierKuota {
    STARTER,
    PRO
}

/** Batas jatah render: harian + bulanan. */
data class BatasKuota(
    val harian: Int,
    val bulanan: Int
)

/**
 * Lane 2 — Kebijakan kuota render server-side, fail-closed.
 *
 * Single source untuk: batas per tier ([batasUntuk]), petakan tier tenant
 * ([tierUntukTenant]), kunci counter ([kunciHarian]/[kunciBulanan]), dan
 * penanggalan JAM SERVER ([tanggalHarianDariMillis]/[bulanDariMillis] dengan
 * zona eksplisit, default [ZONA_SERVER_DEFAULT]). Jam client (zona perangkat)
 * TIDAK PERNAH dipakai untuk ember counter: pemanggil wajib mengoper millis
 * jam server + zona server.
 *
 * Murni JVM (tanpa Android) agar teruji unit. Semua string UI memakai tanda
 * hubung biasa (-) tanpa em-dash.
 */
object QuotaPolicy {

    /** Zona jam server kanonis (WIB). */
    const val ZONA_SERVER_DEFAULT = "Asia/Jakarta"

    /** Starter: 3 render/hari + 30 render/bulan. */
    val STARTER = BatasKuota(harian = 3, bulanan = 30)

    /** Pro: 10 render/hari + 120 render/bulan. */
    val PRO = BatasKuota(harian = 10, bulanan = 120)

    /** Batas untuk tier kuota. */
    fun batasUntuk(tier: TierKuota): BatasKuota = when (tier) {
        TierKuota.STARTER -> STARTER
        TierKuota.PRO -> PRO
    }

    /**
     * Petakan tier tenant (lane-1) ke tier kuota: GRATIS = Starter,
     * PRO dan ENTERPRISE = Pro.
     */
    fun tierUntukTenant(tier: TierTenant): TierKuota = when (tier) {
        TierTenant.GRATIS -> TierKuota.STARTER
        TierTenant.PRO -> TierKuota.PRO
        TierTenant.ENTERPRISE -> TierKuota.PRO
    }

    /** Batas untuk tier tenant lane-1. */
    fun batasUntukTenant(tier: TierTenant): BatasKuota = batasUntuk(tierUntukTenant(tier))

    /**
     * Kunci counter harian: unik per pengguna per hari server per tier.
     * Tier menjadi bagian kunci agar naik/turun tier memakai ember sendiri
     * (anti bocor antar tier).
     */
    fun kunciHarian(uid: String, tanggal: String, tier: TierKuota = TierKuota.STARTER): String {
        val uidAman = uid.trim().ifBlank { "anonim" }.take(80)
        val tanggalAman = tanggal.trim().ifBlank { "tanpa-tanggal" }.take(10)
        return "render_quota_${tier.name.lowercase()}_${uidAman}_${tanggalAman}"
    }

    /** Kunci counter bulanan: unik per pengguna per bulan server per tier. */
    fun kunciBulanan(uid: String, bulan: String, tier: TierKuota = TierKuota.STARTER): String {
        val uidAman = uid.trim().ifBlank { "anonim" }.take(80)
        val bulanAman = bulan.trim().ifBlank { "tanpa-bulan" }.take(7)
        return "render_quota_bulanan_${tier.name.lowercase()}_${uidAman}_${bulanAman}"
    }

    /**
     * Tanggal hari server "yyyy-MM-dd" dari millis JAM SERVER pada [zonaId].
     * Zona wajib eksplisit: default zona server kanonis, bukan zona perangkat.
     */
    fun tanggalHarianDariMillis(serverMillis: Long, zonaId: String = ZONA_SERVER_DEFAULT): String {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        format.timeZone = TimeZone.getTimeZone(zonaId)
        return format.format(Date(serverMillis))
    }

    /** Bulan server "yyyy-MM" dari millis JAM SERVER pada [zonaId]. */
    fun bulanDariMillis(serverMillis: Long, zonaId: String = ZONA_SERVER_DEFAULT): String {
        val format = SimpleDateFormat("yyyy-MM", Locale.US)
        format.timeZone = TimeZone.getTimeZone(zonaId)
        return format.format(Date(serverMillis))
    }

    /** True bila masih boleh render pada tier ini (harian DAN bulanan belum habis). */
    fun bolehRender(terpakaiHarian: Int, terpakaiBulanan: Int, tier: TierKuota): Boolean {
        val batas = batasUntuk(tier)
        if (terpakaiHarian.coerceAtLeast(0) >= batas.harian.coerceAtLeast(0)) return false
        if (terpakaiBulanan.coerceAtLeast(0) >= batas.bulanan.coerceAtLeast(0)) return false
        return true
    }

    /** Sisa jatah hari ini (tidak pernah negatif). */
    fun sisaHarian(terpakaiHarian: Int, tier: TierKuota): Int =
        (batasUntuk(tier).harian.coerceAtLeast(0) - terpakaiHarian.coerceAtLeast(0)).coerceAtLeast(0)

    /** Sisa jatah bulan ini (tidak pernah negatif). */
    fun sisaBulanan(terpakaiBulanan: Int, tier: TierKuota): Int =
        (batasUntuk(tier).bulanan.coerceAtLeast(0) - terpakaiBulanan.coerceAtLeast(0)).coerceAtLeast(0)

    /**
     * Pesan ramah saat jatah habis: menyebut nama, sisa batas tier, dan ajakan
     * upgrade. Tanpa em-dash agar konsisten dengan string UI lain.
     */
    fun pesanHabis(displayName: String, tier: TierKuota): String {
        val nama = displayName.trim().ifBlank { "Kak" }.take(60)
        val batas = batasUntuk(tier)
        val saran = if (tier == TierKuota.STARTER) {
            " Naik ke Pro untuk 10x sehari dan 120x sebulan."
        } else {
            " Jatah Pro direset otomatis. Untuk kebutuhan mendesak, hubungi admin SNS Nursery."
        }
        val namaTier = if (tier == TierKuota.STARTER) "Starter" else "Pro"
        return "Halo $nama, jatah render periode ini sudah habis " +
            "($namaTier ${batas.harian}x sehari, ${batas.bulanan}x sebulan).$saran"
    }

    /** Pesan ajakan upgrade untuk dialog kuota (fail-closed hanya tampil sisa + ini). */
    fun pesanButuhUpgrade(tier: TierKuota): String = when (tier) {
        TierKuota.STARTER -> "Naik ke Pro: 10 render sehari dan 120 render sebulan. " +
            "Hubungi admin SNS Nursery untuk upgrade."
        TierKuota.PRO -> "Jatah Pro habis. Jatah direset otomatis besok dan awal bulan. " +
            "Untuk kebutuhan mendesak, hubungi admin SNS Nursery."
    }
}
