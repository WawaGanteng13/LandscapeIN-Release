package com.snsnursery.landscapein.auth

/**
 * Lane 2 — Counter kuota server-side (cermin JVM dari transaksi Firestore di
 * proxy `proxy/kuota-server.js`).
 *
 * Kontrak enforcement:
 * - Counter harian + bulanan per pengguna per tier; tier bagian dari kunci
 *   (ember terpisah, anti bocor antar tier).
 * - SATU blok transaksi per konsumsi ([konsumsi] terkunci penuh): baca +
 *   tambah + catat idempotensi atomik, anti double-spend dan anti balap.
 * - Kunci idempotensi per request: replay kunci yang sama mengembalikan hasil
 *   tersimpan TANPA hitungan ganda (aman untuk retry jaringan).
 * - Hari/bulan dari JAM SERVER ([jamServerMillis] + [zonaServer]), bukan jam
 *   client: client yang memutar jam perangkat tidak mendapat slot tambahan.
 * - Fail-closed: uid kosong, tier tak dikenal, atau galat apa pun =
 *   DITOLAK ([diizinkan] false), bukan lolos diam-diam.
 *
 * Murni JVM (tanpa Android/Jaringan) agar teruji unit, termasuk uji race.
 */
data class KuotaStatus(
    val diizinkan: Boolean,
    val sisaHarian: Int,
    val sisaBulanan: Int,
    val butuhUpgrade: Boolean,
    val hariServer: String,
    val bulanServer: String
)

/** Hasil satu konsumsi: status terbaru + apakah hitungan bertambah. */
data class HasilKonsumsi(
    val diizinkan: Boolean,
    val sisaHarian: Int,
    val sisaBulanan: Int,
    val butuhUpgrade: Boolean,
    val hariServer: String,
    val bulanServer: String,
    val hitunganBaru: Boolean
)

class PenghitungKuotaServer(
    private val jamServerMillis: () -> Long = { System.currentTimeMillis() },
    private val zonaServer: String = QuotaPolicy.ZONA_SERVER_DEFAULT
) {

    private val pakaiHarian = HashMap<String, Int>()
    private val pakaiBulanan = HashMap<String, Int>()
    private val hasilPerKunci = HashMap<String, HasilKonsumsi>()

    /**
     * Periksa status tanpa memakai kuota. Fail-closed: uid kosong = ditolak.
     */
    @Synchronized
    fun periksa(uid: String, tier: TierKuota): KuotaStatus {
        val kunci = uid.trim()
        if (kunci.isBlank()) {
            return KuotaStatus(
                diizinkan = false,
                sisaHarian = 0,
                sisaBulanan = 0,
                butuhUpgrade = false,
                hariServer = hariKini(),
                bulanServer = bulanKini()
            )
        }
        val hari = hariKini()
        val bulan = bulanKini()
        val harian = pakaiHarian.getOrDefault(kunciHarian(kunci, hari, tier), 0)
        val bulanan = pakaiBulanan.getOrDefault(kunciBulanan(kunci, bulan, tier), 0)
        val boleh = QuotaPolicy.bolehRender(harian, bulanan, tier)
        return KuotaStatus(
            diizinkan = boleh,
            sisaHarian = QuotaPolicy.sisaHarian(harian, tier),
            sisaBulanan = QuotaPolicy.sisaBulanan(bulanan, tier),
            butuhUpgrade = !boleh,
            hariServer = hari,
            bulanServer = bulan
        )
    }

    /**
     * Konsumsi satu jatah render dalam SATU transaksi terkunci.
     *
     * - Kunci idempotensi yang pernah sukses dikembalikan apa adanya tanpa
     *   hitungan ganda (retry aman).
     * - Kunci yang pernah ditolak dicoba lagi (slot mungkin sudah reset hari
     *   baru): hanya dihitung bila kini diizinkan.
     * - uid kosong selalu ditolak fail-closed.
     *
     * @param kunciIdempotensi unik per request render (mis. UUID per tombol).
     */
    @Synchronized
    fun konsumsi(uid: String, tier: TierKuota, kunciIdempotensi: String): HasilKonsumsi {
        val kunci = uid.trim()
        val idem = kunciIdempotensi.trim()
        if (kunci.isBlank()) {
            return HasilKonsumsi(
                diizinkan = false,
                sisaHarian = 0,
                sisaBulanan = 0,
                butuhUpgrade = false,
                hariServer = hariKini(),
                bulanServer = bulanKini(),
                hitunganBaru = false
            )
        }
        // Replay: kunci sukses sebelumnya = hasil tersimpan, tanpa hitung ganda.
        // Kunci yang dulu DITOLAK boleh dicoba lagi (bisa beda hari server).
        val tersimpan = hasilPerKunci[idem]
        if (tersimpan != null && tersimpan.diizinkan) {
            return tersimpan.copy(hitunganBaru = false)
        }
        val status = periksa(kunci, tier)
        if (!status.diizinkan) {
            val tolak = HasilKonsumsi(
                diizinkan = false,
                sisaHarian = status.sisaHarian,
                sisaBulanan = status.sisaBulanan,
                butuhUpgrade = true,
                hariServer = status.hariServer,
                bulanServer = status.bulanServer,
                hitunganBaru = false
            )
            if (idem.isNotBlank()) hasilPerKunci[idem] = tolak
            return tolak
        }
        val kunciH = kunciHarian(kunci, status.hariServer, tier)
        val kunciB = kunciBulanan(kunci, status.bulanServer, tier)
        pakaiHarian[kunciH] = pakaiHarian.getOrDefault(kunciH, 0) + 1
        pakaiBulanan[kunciB] = pakaiBulanan.getOrDefault(kunciB, 0) + 1
        val sesudah = periksa(kunci, tier)
        val hasil = HasilKonsumsi(
            diizinkan = true,
            sisaHarian = sesudah.sisaHarian,
            sisaBulanan = sesudah.sisaBulanan,
            butuhUpgrade = false,
            hariServer = sesudah.hariServer,
            bulanServer = sesudah.bulanServer,
            hitunganBaru = true
        )
        if (idem.isNotBlank()) hasilPerKunci[idem] = hasil
        return hasil
    }

    /** Reset seluruh counter (dipakai tiap uji agar terisolasi). */
    @Synchronized
    fun reset() {
        pakaiHarian.clear()
        pakaiBulanan.clear()
        hasilPerKunci.clear()
    }

    private fun hariKini(): String =
        QuotaPolicy.tanggalHarianDariMillis(jamServerMillis(), zonaServer)

    private fun bulanKini(): String =
        QuotaPolicy.bulanDariMillis(jamServerMillis(), zonaServer)

    private fun kunciHarian(uid: String, hari: String, tier: TierKuota): String =
        QuotaPolicy.kunciHarian(uid, hari, tier)

    private fun kunciBulanan(uid: String, bulan: String, tier: TierKuota): String =
        QuotaPolicy.kunciBulanan(uid, bulan, tier)
}
