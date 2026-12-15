package com.snsnursery.landscapein.auth

import com.snsnursery.landscapein.data.prefs.UserPrefsRepository
import kotlinx.coroutines.flow.first

/**
 * Lane 4: satu pembangun izin + pencatat render tier-aware (lane-2,
 * fail-closed) untuk SEMUA jalur render. Diekstrak dari ChatStudioScreen
 * agar dialog ganti di MainActivity memakai gerbang kuota + katalog yang
 * sama tanpa menduplikasi logika.
 *
 * Tanpa prefs (uji) selalu diizinkan; produksi membaca uid, tier tenant
 * aktif, dan hitungan dari DataStore. Gagal baca = DITOLAK agar kegagalan
 * tak pernah meloloskan render diam-diam. Enforcement resmi di server via
 * [quotaClient] bila ada: server menolak = render tidak jalan; galat
 * server = ditolak juga.
 */
suspend fun izinDanCatatRender(
    prefs: UserPrefsRepository?,
    quotaClient: QuotaProxyClient? = null
): Pair<IzinRender, suspend () -> Unit> {
    if (prefs == null) {
        return IzinRender(diizinkan = true, sisa = Int.MAX_VALUE) to {}
    }
    return try {
        val akses = prefs.authUser.first()
        val uid = akses?.uid.orEmpty()
        val tier = prefs.tierKuotaAktif()
        quotaClient?.let { klien ->
            val srv = klien.periksa(uid, tier)
            if (!srv.diizinkan) {
                return IzinRender(
                    diizinkan = false,
                    pesanHabis = srv.pesan.ifBlank {
                        QuotaPolicy.pesanHabis(akses?.displayName.orEmpty(), tier)
                    },
                    sisa = srv.sisaHarian
                ) to {}
            }
            return IzinRender(
                diizinkan = true,
                sisa = srv.sisaHarian
            ) to {
                klien.pakai(uid, tier, java.util.UUID.randomUUID().toString())
                prefs.catatRender(uid, tier = tier)
            }
        }
        val terpakaiHarian = prefs.renderTerpakai(uid, tier = tier)
        val terpakaiBulanan = prefs.renderTerpakaiBulanan(uid, prefs.bulanBerjalan(), tier)
        IzinRender(
            diizinkan = QuotaPolicy.bolehRender(terpakaiHarian, terpakaiBulanan, tier),
            pesanHabis = QuotaPolicy.pesanHabis(akses?.displayName.orEmpty(), tier),
            sisa = QuotaPolicy.sisaHarian(terpakaiHarian, tier)
        ) to { prefs.catatRender(uid, tier = tier) }
    } catch (t: java.io.IOException) {
        // Fail-closed: penyimpanan tak terbaca = render ditahan, bukan diloloskan.
        IzinRender(
            diizinkan = false,
            pesanHabis = "Jatah render tak dapat diperiksa offline. " +
                "Sambungkan internet lalu coba lagi.",
            sisa = 0
        ) to {}
    }
}
