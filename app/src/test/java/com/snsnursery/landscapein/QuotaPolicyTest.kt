package com.snsnursery.landscapein

import com.snsnursery.landscapein.auth.QuotaPolicy
import com.snsnursery.landscapein.auth.TierKuota
import com.snsnursery.landscapein.data.tenant.TierTenant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * Lane 2 RED — QuotaPolicy sebagai SATU-SATUNYA sumber kebenaran batas tier.
 *
 * Matriks kontrak:
 * - Starter: 3 render/hari + 30 render/bulan.
 * - Pro: 10 render/hari + 120 render/bulan.
 * - GRATIS dipetakan ke Starter; PRO dan ENTERPRISE ke Pro.
 * - Tanpa hardcoded 5/hari di mana pun (batas hanya dari QuotaPolicy).
 * - Jam server (zona eksplisit) menentukan hari/bulan, bukan jam client.
 */
class QuotaPolicyTest {

    @Test
    fun `starter 3 per hari dan 30 per bulan`() {
        val batas = QuotaPolicy.batasUntuk(TierKuota.STARTER)
        assertEquals(3, batas.harian)
        assertEquals(30, batas.bulanan)
    }

    @Test
    fun `pro 10 per hari dan 120 per bulan`() {
        val batas = QuotaPolicy.batasUntuk(TierKuota.PRO)
        assertEquals(10, batas.harian)
        assertEquals(120, batas.bulanan)
    }

    @Test
    fun `tidak ada batas harian 5 dari mana pun`() {
        for (tier in TierKuota.values()) {
            val batas = QuotaPolicy.batasUntuk(tier)
            assertFalse("harian tier $tier tak boleh 5", batas.harian == 5)
            assertFalse("bulanan tier $tier tak boleh 5", batas.bulanan == 5)
        }
        for (tier in TierTenant.values()) {
            val batas = QuotaPolicy.batasUntukTenant(tier)
            assertFalse("harian tenant $tier tak boleh 5", batas.harian == 5)
        }
    }

    @Test
    fun `petakan tier tenant ke tier kuota`() {
        assertEquals(TierKuota.STARTER, QuotaPolicy.tierUntukTenant(TierTenant.GRATIS))
        assertEquals(TierKuota.PRO, QuotaPolicy.tierUntukTenant(TierTenant.PRO))
        assertEquals(TierKuota.PRO, QuotaPolicy.tierUntukTenant(TierTenant.ENTERPRISE))
    }

    @Test
    fun `batas tenant mengikuti petanya`() {
        val gratis = QuotaPolicy.batasUntukTenant(TierTenant.GRATIS)
        assertEquals(3, gratis.harian)
        assertEquals(30, gratis.bulanan)
        val pro = QuotaPolicy.batasUntukTenant(TierTenant.PRO)
        assertEquals(10, pro.harian)
        assertEquals(120, pro.bulanan)
    }

    @Test
    fun `matriks boleh render starter menolak pemakaian ke-4 harian`() {
        val tier = TierKuota.STARTER
        assertTrue(QuotaPolicy.bolehRender(terpakaiHarian = 0, terpakaiBulanan = 0, tier = tier))
        assertTrue(QuotaPolicy.bolehRender(terpakaiHarian = 2, terpakaiBulanan = 29, tier = tier))
        assertFalse(QuotaPolicy.bolehRender(terpakaiHarian = 3, terpakaiBulanan = 3, tier = tier))
        assertFalse(QuotaPolicy.bolehRender(terpakaiHarian = 3, terpakaiBulanan = 29, tier = tier))
    }

    @Test
    fun `matriks boleh render pro menolak pemakaian ke-11 harian dan ke-121 bulanan`() {
        val tier = TierKuota.PRO
        assertTrue(QuotaPolicy.bolehRender(terpakaiHarian = 9, terpakaiBulanan = 119, tier = tier))
        assertFalse(QuotaPolicy.bolehRender(terpakaiHarian = 10, terpakaiBulanan = 10, tier = tier))
        assertFalse(QuotaPolicy.bolehRender(terpakaiHarian = 0, terpakaiBulanan = 120, tier = tier))
    }

    @Test
    fun `batas bulanan menahan meski harian masih ada`() {
        assertFalse(
            QuotaPolicy.bolehRender(terpakaiHarian = 0, terpakaiBulanan = 30, tier = TierKuota.STARTER)
        )
        assertFalse(
            QuotaPolicy.bolehRender(terpakaiHarian = 1, terpakaiBulanan = 120, tier = TierKuota.PRO)
        )
    }

    @Test
    fun `sisa tidak pernah negatif`() {
        assertEquals(0, QuotaPolicy.sisaHarian(99, TierKuota.STARTER))
        assertEquals(0, QuotaPolicy.sisaBulanan(999, TierKuota.PRO))
        assertEquals(1, QuotaPolicy.sisaHarian(2, TierKuota.STARTER))
        assertEquals(111, QuotaPolicy.sisaBulanan(9, TierKuota.PRO))
    }

    @Test
    fun `kunci harian dan bulanan unik per pengguna dan periode`() {
        val harian = QuotaPolicy.kunciHarian("uid-1", "2026-12-14")
        val harianLain = QuotaPolicy.kunciHarian("uid-2", "2026-12-14")
        val harianBesok = QuotaPolicy.kunciHarian("uid-1", "2026-12-15")
        assertFalse(harian == harianLain)
        assertFalse(harian == harianBesok)
        assertFalse(harian == QuotaPolicy.kunciBulanan("uid-1", "2026-12"))
        assertTrue(harian.contains("uid-1") && harian.contains("2026-12-14"))
    }

    @Test
    fun `jam server menentukan hari bukan jam client`() {
        // 2026-12-14T17:30:00Z = 2026-12-15 00:30 WIB (lewat tengah malam server),
        // tetapi masih 2026-12-14 di UTC.
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 14, 17, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals("2026-12-15", QuotaPolicy.tanggalHarianDariMillis(utc, "Asia/Jakarta"))
        assertEquals("2026-12-14", QuotaPolicy.tanggalHarianDariMillis(utc, "UTC"))
        assertEquals("2026-12", QuotaPolicy.bulanDariMillis(utc, "Asia/Jakarta"))
    }

    @Test
    fun `pesan habis menyebut batas tier dan ajakan upgrade tanpa em-dash`() {
        val pesan = QuotaPolicy.pesanHabis("Wawa", TierKuota.STARTER)
        assertTrue(pesan.contains("Wawa"))
        assertTrue(pesan.contains("3"))
        assertTrue(pesan.contains("30"))
        assertFalse(pesan.contains("—"))
        assertTrue(QuotaPolicy.pesanButuhUpgrade(TierKuota.STARTER).contains("Pro"))
    }
}
