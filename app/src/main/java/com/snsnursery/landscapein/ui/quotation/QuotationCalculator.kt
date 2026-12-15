package com.snsnursery.landscapein.ui.quotation

import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.QuotationItem
import com.snsnursery.landscapein.data.model.QuotationSummary
import com.snsnursery.landscapein.ui.ai.RabZonaItem
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Lane 4: satu-satunya jalan agregasi quotation. Tanaman + jasa + media +
 * drainase + zona dirangkum di sini menjadi [QuotationSummary]; satu-satunya
 * pemanggil agregasi adalah [SnsNurseryRepository.calculateQuotation] yang
 * mendelegasikan ke [hitung].
 *
 * Murni Kotlin/JVM: tanpa Android, tanpa jaringan, tanpa kunci.
 * Semua string memakai tanda hubung biasa (-) dan tanpa em-dash.
 */
object QuotationCalculator {

    /** Tarif dasar per m2 sebelum pengali margin tenant. */
    const val TARIF_JASA_PER_M2 = 45_000L
    const val TARIF_MEDIA_PER_M2 = 35_000L
    const val TARIF_DRAINASE_PER_M2 = 25_000L

    /**
     * Hitung ringkasan dari hitungan per spesies yang sudah dikelompokkan.
     * Rumus identik dengan agregasi repository lama: harga satuan =
     * (priceIdr x margin) dipotong ke Long; jasa/media/drainase = luas
     * efektif x (tarif x margin) dipotong ke Long; luas efektif = max(2, luas).
     * Item menunggu harga admin (needsAdminQuote/priceIdr 0) dihitung tapi
     * subtotal 0; tentatif AI masuk total penuh.
     */
    fun hitung(
        groupedCounts: Map<String, Int>,
        plantLookup: (String) -> PlantItem?,
        areaSqm: Float,
        includeInstallation: Boolean = true,
        includeSoilCompost: Boolean = true,
        includeDrainage: Boolean = true,
        tenantMarginMultiplier: Float = 1.0f,
        zoneItems: List<RabZonaItem> = emptyList()
    ): QuotationSummary {
        var pendingExternalCount = 0
        var tentativeAiCount = 0
        val items = groupedCounts.mapNotNull { (plantId, qty) ->
            val plant = plantLookup(plantId) ?: return@mapNotNull null
            val isPendingPrice = plant.needsAdminQuote || plant.priceIdr <= 0L
            val isTentativeAi = !plant.isInternalInventory && !isPendingPrice
            if (isPendingPrice) {
                pendingExternalCount += qty
            }
            if (isTentativeAi) {
                tentativeAiCount += qty
            }
            val finalUnitPrice =
                if (isPendingPrice) 0L else (plant.priceIdr * tenantMarginMultiplier).toLong()
            QuotationItem(
                plant = plant,
                quantity = qty,
                unitPrice = finalUnitPrice,
                subtotal = finalUnitPrice * qty,
                isSourcingRequest = isPendingPrice,
                isAiTentative = isTentativeAi
            )
        }

        val totalPlantCost = items.sumOf { it.subtotal }
        val laborRatePerSqm = (TARIF_JASA_PER_M2 * tenantMarginMultiplier).toLong()
        val soilCompostRatePerSqm = (TARIF_MEDIA_PER_M2 * tenantMarginMultiplier).toLong()
        val drainageRatePerSqm = (TARIF_DRAINASE_PER_M2 * tenantMarginMultiplier).toLong()

        val effectiveArea = max(2f, areaSqm)
        val installationLaborCost =
            if (includeInstallation) (effectiveArea * laborRatePerSqm).toLong() else 0L
        val soilAndCompostCost =
            if (includeSoilCompost) (effectiveArea * soilCompostRatePerSqm).toLong() else 0L
        val drainageLayerCost =
            if (includeDrainage) (effectiveArea * drainageRatePerSqm).toLong() else 0L

        val zoneTotal = zoneItems.sumOf { it.biayaMaterial }
        val grandTotal = totalPlantCost + installationLaborCost +
            soilAndCompostCost + drainageLayerCost + zoneTotal
        val estimatedDays = max(1, (effectiveArea / 10f).roundToInt() + 1)

        return QuotationSummary(
            items = items,
            totalPlantCost = totalPlantCost,
            installationLaborCost = installationLaborCost,
            soilAndCompostCost = soilAndCompostCost,
            drainageLayerCost = drainageLayerCost,
            grandTotal = grandTotal,
            estimatedDays = estimatedDays,
            pendingExternalItemsCount = pendingExternalCount,
            tentativeAiItemsCount = tentativeAiCount,
            zoneTotal = zoneTotal
        )
    }

    /**
     * Luas dua desimal untuk presisi kanvas ("8.50"). Locale US agar
     * pemisah desimal selalu titik. NaN/negatif/infinite = "0.00".
     */
    fun formatLuasDuaDesimal(luasSqm: Float): String {
        if (!luasSqm.isFinite() || luasSqm < 0f) return "0.00"
        return String.format(Locale.US, "%.2f", luasSqm)
    }
}
