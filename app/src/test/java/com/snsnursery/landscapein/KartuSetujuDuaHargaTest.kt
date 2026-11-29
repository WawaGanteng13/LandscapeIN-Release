package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.ui.chat.KartuSetujuDua
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * U3 pending-state (REVISI lead 26 Nov): harga cache BUKAN final.
 * Semua baris bertanda menunggu (konfirmasi admin bila ada harga,
 * menunggu update harga bila kosong/eksternal). Estimasi header ikut
 * pending. Alur goal tidak diblokir: tombol Setuju tetap aktif.
 * Harga katalog menunggu update pemilik; jalur update via update-admin
 * yang ada (updateInternalPrice/updateSourcingRequestStatus).
 * Kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KartuSetujuDuaHargaTest {

    @get:Rule
    val compose = createComposeRule()

    private fun tanaman(
        nama: String,
        harga: Long,
        stok: Int,
        admin: Boolean = false
    ) = PlantItem(
        id = "id-$nama", botanicalName = nama, commonName = nama,
        category = PlantCategory.SHRUB_PERDU, priceIdr = harga,
        currentStock = stok, densityPerSqm = 1, spacingCm = 30,
        sunlight = SunlightRequirement.FULL_SUN,
        floweringNotes = "", description = "", drawableResId = 0,
        sampleCalculationTip = "",
        isInternalInventory = !admin,
        needsAdminQuote = admin,
        externalSourceNote = if (admin) "Menunggu penawaran admin." else ""
    )

    @Test
    fun harga_cache_bertanda_menunggu_bukan_final() {
        val daftar = listOf(
            IdentifikasiCocok.HasilCocok(tanaman("Kamboja", 150000, 5), 0.9)
        )
        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar, dikecualikan = emptySet(),
                estimasi = 150000, hargaPending = true,
                onAlihkan = {}, onSetuju = {}, onLihatKanvas = {},
                bentangAwal = true
            )
        }
        compose.onNodeWithText("menunggu konfirmasi admin", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Stok 5", substring = true).assertIsDisplayed()
    }

    @Test
    fun harga_kosong_tampil_menunggu_update_harga() {
        val daftar = listOf(
            IdentifikasiCocok.HasilCocok(tanaman("Anggrek Langka", 0, 0, admin = true), 0.7)
        )
        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar, dikecualikan = emptySet(),
                estimasi = 0, hargaPending = true,
                onAlihkan = {}, onSetuju = {}, onLihatKanvas = {},
                bentangAwal = true
            )
        }
        compose.onNodeWithText("Menunggu harga admin", substring = true).assertIsDisplayed()
    }

    @Test
    fun estimasi_pending_tidak_klaim_angka_final() {
        val daftar = listOf(
            IdentifikasiCocok.HasilCocok(tanaman("Kamboja", 150000, 5), 0.9)
        )
        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar, dikecualikan = emptySet(),
                estimasi = 150000, hargaPending = true,
                onAlihkan = {}, onSetuju = {}, onLihatKanvas = {},
                bentangAwal = true
            )
        }
        compose.onNodeWithText("Estimasi menunggu harga admin", substring = true).assertIsDisplayed()
    }
}
