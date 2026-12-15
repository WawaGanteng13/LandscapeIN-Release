package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.tenant.StatusTenant
import com.snsnursery.landscapein.data.tenant.Tenant
import com.snsnursery.landscapein.data.tenant.TenantRegistry
import com.snsnursery.landscapein.data.tenant.TierTenant
import com.snsnursery.landscapein.ui.quotation.ProposalTersimpan
import com.snsnursery.landscapein.ui.quotation.ProposalTenantStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.UUID

/**
 * Lane 5 RED — Isolasi tenant untuk proposal: data per-tenant terpisah,
 * tulis tanpa tenant valid DITOLAK.
 *
 * Kontrak: proposal tenant A tidak terlihat dari tenant B; proyek dalam
 * tenant yang sama juga terisolasi; tenant tak-terdaftar/kosong/
 * ditangguhkan melempar IllegalArgumentException (tanpa dialihkan diam-diam).
 */
class ProposalTenantIsolationTest {

    private lateinit var akar: File

    @Before
    fun setup() {
        TenantRegistry.resetKeBawaan()
        akar = File(System.getProperty("java.io.tmpdir"), "uji-lane5-${UUID.randomUUID()}")
        akar.mkdirs()
    }

    private fun store() = ProposalTenantStore(akar)

    private fun proposal(tenant: String, proyek: String, id: String) = ProposalTersimpan(
        id = id,
        nomor = "SNS-2026-0001",
        tenantId = tenant,
        projectId = proyek,
        isiJson = """{"id":"$id"}"""
    )

    @Test
    fun `data per tenant terpisah`() {
        TenantRegistry.daftarkan(Tenant(id = "t-awu", tier = TierTenant.PRO))
        TenantRegistry.daftarkan(Tenant(id = "t-bayu", tier = TierTenant.GRATIS))
        val s = store()
        s.simpan(proposal("t-awu", "prj-1", "id-awu-1"))
        assertEquals(1, s.muat("t-awu", "prj-1").size)
        assertTrue("tenant lain tidak kecipratan", s.muat("t-bayu", "prj-1").isEmpty())
        assertEquals("id-awu-1", s.muat("t-awu", "prj-1").single().id)
    }

    @Test
    fun `data per proyek terpisah dalam tenant yang sama`() {
        TenantRegistry.daftarkan(Tenant(id = "t-awu"))
        val s = store()
        s.simpan(proposal("t-awu", "prj-1", "id-1"))
        s.simpan(proposal("t-awu", "prj-2", "id-2"))
        assertEquals(listOf("id-1"), s.muat("t-awu", "prj-1").map { it.id })
        assertEquals(listOf("id-2"), s.muat("t-awu", "prj-2").map { it.id })
    }

    @Test
    fun `tulis dan baca tanpa tenant valid ditolak`() {
        val s = store()
        assertDitolak("tenant kosong") { s.simpan(proposal("", "prj-1", "id-x")) }
        assertDitolak("tenant asing") { s.simpan(proposal("asing", "prj-1", "id-x")) }
        assertDitolak("baca tenant asing") { s.muat("asing", "prj-1") }
        assertDitolak("hapus tenant asing") { s.hapus("asing", "prj-1", "id-x") }
        assertDitolak("projectId kosong") {
            s.simpan(proposal(TenantRegistry.DEFAULT_TENANT_ID, "", "id-x"))
        }
    }

    @Test
    fun `tenant ditangguhkan ditolak tulis tapi isi lama tetap terbaca`() {
        TenantRegistry.daftarkan(Tenant(id = "t-beku", status = StatusTenant.DITANGGUHKAN))
        val s = store()
        assertDitolak("tulis tenant ditangguhkan") {
            s.simpan(proposal("t-beku", "prj-1", "id-beku"))
        }
        assertTrue(s.muat(TenantRegistry.DEFAULT_TENANT_ID, "prj-9").isEmpty())
    }

    @Test
    fun `hapus hanya berlaku di lingkup sendiri`() {
        TenantRegistry.daftarkan(Tenant(id = "t-awu"))
        TenantRegistry.daftarkan(Tenant(id = "t-bayu"))
        val s = store()
        s.simpan(proposal("t-awu", "prj-1", "id-hapus"))
        s.simpan(proposal("t-bayu", "prj-1", "id-hapus"))
        assertTrue(s.hapus("t-awu", "prj-1", "id-hapus"))
        assertTrue(s.muat("t-awu", "prj-1").isEmpty())
        assertEquals("milik tenant lain utuh", 1, s.muat("t-bayu", "prj-1").size)
        assertFalse(s.hapus("t-awu", "prj-1", "id-tak-ada"))
    }

    @Test
    fun `path traversal pada id ditolak`() {
        TenantRegistry.daftarkan(Tenant(id = "t-awu"))
        val s = store()
        assertDitolak("projectId traversal") {
            s.simpan(proposal("t-awu", "../kabur", "id-x"))
        }
        assertDitolak("proposalId traversal") {
            s.simpan(proposal("t-awu", "prj-1", "../../kabur"))
        }
    }

    private fun assertDitolak(konteks: String, blok: () -> Unit) {
        try {
            blok()
        } catch (e: IllegalArgumentException) {
            return
        }
        fail("diharapkan IllegalArgumentException: $konteks")
    }
}
