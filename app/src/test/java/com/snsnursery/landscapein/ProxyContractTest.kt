package com.snsnursery.landscapein

import com.snsnursery.landscapein.auth.AiBillingProxyClient
import com.snsnursery.landscapein.auth.ProxyContract
import com.snsnursery.landscapein.auth.TransportHasil
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane 5 RED — Kontrak proxy backend AI + billing per-tenant.
 *
 * Kontrak: SATU sumber kebenaran untuk path, header App Check, medan wajib,
 * dan pemetaan status (401 tanpa token, 400 medan hilang, 429 kuota habis,
 * 200 lolos). Render AI lewat proxy selalu mock lokal tanpa kunci berbayar:
 * badan request TIDAK PERNAH membawa kunci API.
 */
class ProxyContractTest {

    @Test
    fun `path ai dan billing terdaftar di bawah v1`() {
        assertTrue(ProxyContract.PATH_AI_RENDER.startsWith("/v1/"))
        assertTrue(ProxyContract.PATH_BILLING_CATAT.startsWith("/v1/"))
        assertTrue(ProxyContract.PATH_BILLING_PERIKSA.startsWith("/v1/"))
        assertEquals(3, setOf(
            ProxyContract.PATH_AI_RENDER,
            ProxyContract.PATH_BILLING_CATAT,
            ProxyContract.PATH_BILLING_PERIKSA
        ).size)
    }

    @Test
    fun `header app check konsisten kanonis`() {
        assertEquals("X-Firebase-Appcheck", ProxyContract.HEADER_APP_CHECK)
    }

    @Test
    fun `medan wajib ai render terdeteksi bila hilang`() {
        val lengkap = mapOf(
            "tenantId" to "t-awu", "projectId" to "prj-1",
            "proposalId" to "id-1", "gaya" to "tropis"
        )
        assertTrue(ProxyContract.medanHilang(lengkap, ProxyContract.AI_RENDER_WAJIB).isEmpty())
        val hilang = ProxyContract.medanHilang(
            mapOf("tenantId" to "t-awu"), ProxyContract.AI_RENDER_WAJIB
        )
        assertTrue(hilang.contains("proposalId"))
        assertTrue(hilang.contains("gaya"))
    }

    @Test
    fun `medan wajib billing catat terdeteksi bila hilang`() {
        val hilang = ProxyContract.medanHilang(
            mapOf("tenantId" to "t-awu", "fitur" to "render"),
            ProxyContract.BILLING_CATAT_WAJIB
        )
        assertTrue(hilang.contains("jumlah"))
        assertTrue(hilang.contains("kunci"))
    }

    @Test
    fun `pemetaan status jujur 401 400 429 200`() {
        assertEquals(401, ProxyContract.kodeUntuk(tokenAda = false, medanLengkap = true, kuotaCukup = true))
        assertEquals(400, ProxyContract.kodeUntuk(tokenAda = true, medanLengkap = false, kuotaCukup = true))
        assertEquals(429, ProxyContract.kodeUntuk(tokenAda = true, medanLengkap = true, kuotaCukup = false))
        assertEquals(200, ProxyContract.kodeUntuk(tokenAda = true, medanLengkap = true, kuotaCukup = true))
    }

    @Test
    fun `ai render mock tanpa token fail-closed tanpa jaringan`() = runTest {
        var dipanggil = 0
        val klien = AiBillingProxyClient(
            transport = { _, _, _ -> dipanggil++; TransportHasil(200, "{}") },
            ambilTokenAppCheck = { null }
        )
        val hasil = klien.renderMock("t-awu", "prj-1", "id-1", "tropis")
        assertFalse(hasil.ok)
        assertEquals(0, dipanggil)
    }

    @Test
    fun `ai render mock lolos tanpa membawa kunci api`() = runTest {
        var badanLihat = ""
        var pathLihat = ""
        val klien = AiBillingProxyClient(
            transport = { path, badan, _ ->
                pathLihat = path; badanLihat = badan
                TransportHasil(200, """{"ok":true,"mock":true,"renderId":"r-1","pesan":""}""")
            },
            ambilTokenAppCheck = { "token-uji" }
        )
        val hasil = klien.renderMock("t-awu", "prj-1", "id-1", "tropis")
        assertTrue(hasil.ok)
        assertTrue("harus mock lokal: $hasil", hasil.mock)
        assertEquals(ProxyContract.PATH_AI_RENDER, pathLihat)
        assertFalse("badan tak boleh membawa kunci: $badanLihat", badanLihat.contains("key", ignoreCase = true))
    }

    @Test
    fun `catat billing tanpa token ditolak`() = runTest {
        val klien = AiBillingProxyClient(
            transport = { _, _, _ -> TransportHasil(200, "{}") },
            ambilTokenAppCheck = { " " }
        )
        val hasil = klien.catatBilling("t-awu", "render", 1, "k-1")
        assertFalse(hasil.ok)
    }
}
