package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `verify automatic plant requirement calculation for Arachis pintoi`() {
    val repository = SnsNurseryRepository()
    val arachis = repository.getPlantById("sns-gc-001")
    assertNotNull(arachis)

    // PRD: "kalkulasi otomatis kebutuhan kacang-kacangan Arachis pintoi 80-100 pcs untuk area spesifik (4-5 m2)"
    val countFor4Sqm = repository.calculateQuantityForArea(arachis!!, 4.0f)
    val countFor5Sqm = repository.calculateQuantityForArea(arachis, 5.0f)

    assertEquals(80, countFor4Sqm)
    assertEquals(100, countFor5Sqm)
  }

  @Test
  fun `verify strict predefined pricing and anti-hallucination quotation`() {
    val repository = SnsNurseryRepository()
    val arachis = repository.getPlantById("sns-gc-001")!!
    val ketapang = repository.getPlantById("sns-tr-001")!!

    val elements = listOf(
      PlacedElement(id = "1", plant = arachis, scale = 1.0f),
      PlacedElement(id = "2", plant = ketapang, scale = 1.0f)
    )

    val quotation = repository.calculateQuotation(
      placedElements = elements,
      areaSqm = 10f,
      includeInstallation = true,
      includeSoilCompost = true,
      includeDrainage = true
    )

    assertTrue("Quotation grand total must be strictly positive", quotation.grandTotal > 0)
    assertEquals(0, quotation.pendingExternalItemsCount)
  }

  @Test
  fun `verify external species triggers sourcing request`() {
    val repository = SnsNurseryRepository()
    val externalSpecies = repository.getAllExternalSpecies().first()

    val req = repository.addSourcingRequest(
      species = externalSpecies,
      clientName = "Bpk. Hendra Gunawan",
      clientPhone = "08123456789",
      qty = 2
    )

    assertNotNull(req.id)
    assertEquals("MENUNGGU_REVIEW_ADMIN", req.status)
    assertEquals(2, req.quantityRequested)
  }
}
