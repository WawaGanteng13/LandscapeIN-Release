package com.snsnursery.landscapein

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.data.tenant.StatusTenant
import com.snsnursery.landscapein.data.tenant.Tenant
import com.snsnursery.landscapein.data.tenant.TenantRegistry
import com.snsnursery.landscapein.data.tenant.TierTenant
import com.snsnursery.landscapein.ui.session.ChatSessionSnapshot
import com.snsnursery.landscapein.ui.session.FileProjectScopedStores
import com.snsnursery.landscapein.ui.session.MigrasiLingkupProyek
import com.snsnursery.landscapein.ui.session.RenderTersimpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

/**
 * Lane 1 RED — Fondasi tenant + project store terisolasi.
 *
 * Kontrak: TenantRegistry (id, tier, status) + ProjectScopedStores
 * (sesi/riwayat/png/lampiran scoped per tenantId/projectId, file-based
 * sehingga survive restart). Semua tulis tanpa tenantId valid DITOLAK.
 * Migrasi data lama (session/chat_session.json, render/history.json +
 * PNG) berjalan idempoten: tanpa duplikat, tanpa hilang.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TenantProjectStoreTest {

    private lateinit var akar: File

    @Before
    fun setup() {
        TenantRegistry.resetKeBawaan()
        val context = ApplicationProvider.getApplicationContext<Context>()
        akar = File(context.filesDir, "uji-lane1-${UUID.randomUUID()}")
        akar.mkdirs()
    }

    private fun stores() = FileProjectScopedStores(akar)

    // ---- TenantRegistry ----

    @Test
    fun `registry bawaan berisi sns-pusat aktif`() {
        val t = TenantRegistry.requireValid(TenantRegistry.DEFAULT_TENANT_ID)
        assertEquals("sns-pusat", t.id)
        assertEquals(StatusTenant.AKTIF, t.status)
    }

    @Test
    fun `tulis tanpa tenant valid ditolak`() {
        // tenant kosong / tak terdaftar / ditangguhkan -> requireValid melempar.
        assertDitolak("") {
            TenantRegistry.requireValid("")
        }
        assertDitolak("tak-terdaftar") {
            TenantRegistry.requireValid("tak-terdaftar")
        }
        TenantRegistry.daftarkan(
            Tenant(id = "t-beku", tier = TierTenant.PRO, status = StatusTenant.DITANGGUHKAN)
        )
        assertFalse(TenantRegistry.valid("t-beku"))
        assertDitolak("ditangguhkan") {
            TenantRegistry.requireValid("t-beku")
        }
    }

    @Test
    fun `akses store tanpa tenant valid ditolak`() {
        val s = stores()
        assertDitolak("sesi tenant kosong") { s.sesi("", "p1") }
        assertDitolak("sesi tenant asing") { s.sesi("asing", "p1") }
        assertDitolak("riwayat tenant asing") { s.riwayatRender("asing", "p1") }
        assertDitolak("png tenant asing") { s.pngRender("asing", "p1") }
        assertDitolak("lampiran tenant asing") { s.lampiran("asing", "p1") }
        assertDitolak("projectId kosong") { s.sesi(TenantRegistry.DEFAULT_TENANT_ID, "") }
    }

    // ---- Isolasi 2 tenant x 2 proyek + survive restart ----

    @Test
    fun `dua tenant dua proyek terisolasi dan survive restart`() {
        TenantRegistry.daftarkan(Tenant(id = "t-awu", tier = TierTenant.PRO))
        TenantRegistry.daftarkan(Tenant(id = "t-bayu", tier = TierTenant.GRATIS))

        val tenants = listOf("t-awu", "t-bayu")
        val proyek = listOf("prj-1", "prj-2")
        val s = stores()
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)

        // Tulis lampiran + history berbeda per lingkup.
        for (t in tenants) {
            for (p in proyek) {
                val kunci = "$t/$p"
                s.sesi(t, p).save(ChatSessionSnapshot(keinginan = "keinginan-$kunci"))
                s.riwayatRender(t, p).simpan(
                    listOf(RenderTersimpan("foto-$kunci", "template-$kunci", "render_0.png"))
                )
                s.pngRender(t, p).simpan("render_0.png", bitmap)
                s.lampiran(t, p).simpan("uri-lampiran-$kunci")
            }
        }

        // Simulasi restart: instance baru di atas direktori yang sama.
        val r = FileProjectScopedStores(akar)
        for (t in tenants) {
            for (p in proyek) {
                val kunci = "$t/$p"
                assertEquals(
                    "sesi $kunci", "keinginan-$kunci", r.sesi(t, p).load()?.keinginan
                )
                assertEquals(
                    "riwayat $kunci",
                    "template-$kunci",
                    r.riwayatRender(t, p).muat().single().templateId
                )
                assertTrue(
                    "png $kunci",
                    r.pngRender(t, p).muat("render_0.png") != null
                )
                assertEquals(
                    "lampiran $kunci", "uri-lampiran-$kunci", r.lampiran(t, p).ambil()
                )
            }
        }
    }

    @Test
    fun `ganti proyek tidak menghapus history proyek lain`() {
        TenantRegistry.daftarkan(Tenant(id = "t-awu"))
        val s = stores()
        s.sesi("t-awu", "prj-1").save(ChatSessionSnapshot(keinginan = "tetap-ada"))
        s.riwayatRender("t-awu", "prj-1").simpan(
            listOf(RenderTersimpan("f1", "tpl-1", "render_0.png"))
        )
        s.lampiran("t-awu", "prj-1").simpan("uri-1")

        // "Ganti" ke proyek lain: tulis + baca lingkup prj-2.
        s.sesi("t-awu", "prj-2").save(ChatSessionSnapshot(keinginan = "proyek-kedua"))
        assertEquals("proyek-kedua", s.sesi("t-awu", "prj-2").load()?.keinginan)

        // Lingkup prj-1 utuh: tidak hilang, tidak tercampur.
        assertEquals("tetap-ada", s.sesi("t-awu", "prj-1").load()?.keinginan)
        assertEquals("tpl-1", s.riwayatRender("t-awu", "prj-1").muat().single().templateId)
        assertEquals("uri-1", s.lampiran("t-awu", "prj-1").ambil())
        // Lingkup prj-2 tidak kecipratan data prj-1.
        assertTrue(s.riwayatRender("t-awu", "prj-2").muat().isEmpty())
        assertNull(s.lampiran("t-awu", "prj-2").ambil())
    }

    @Test
    fun `tidak ada berkas demo tertulis dari store lingkup`() {
        TenantRegistry.daftarkan(Tenant(id = "t-awu"))
        val s = stores()
        s.sesi("t-awu", "prj-1").save(ChatSessionSnapshot(keinginan = "x"))
        s.lampiran("t-awu", "prj-1").simpan("uri-x")
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        s.pngRender("t-awu", "prj-1").simpan("render_0.png", bitmap)

        val semua = akar.walkTopDown().map { it.name }.toList()
        assertTrue(
            "tak ada path demo: $semua",
            semua.none { it.contains("project-demo-001") }
        )
    }

    // ---- Migrasi data lama ----

    @Test
    fun `migrasi legacy berjalan tanpa duplikat dan tanpa hilang`() {
        TenantRegistry.daftarkan(Tenant(id = "t-awu"))
        // Data lama global (format lama): session + render + png.
        File(akar, "session").mkdirs()
        val sesiLegacy = """{"keinginan":"warisan","templateIdPilih":"","referensiUri":""}"""
        File(akar, "session/chat_session.json").writeText(sesiLegacy)
        File(akar, "render").mkdirs()
        val riwayatLegacy = """[{"fotoLahan":"f-lama","templateId":"tpl-lama","namaPng":"render_0.png"}]"""
        File(akar, "render/history.json").writeText(riwayatLegacy)
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        File(akar, "render/render_0.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }

        val pertama = MigrasiLingkupProyek.migrasi(akar, "t-awu", "prj-lama")
        assertTrue("sesi termigrasi", pertama.sesi)
        assertTrue("riwayat termigrasi", pertama.riwayat)
        assertEquals("png termigrasi", 1, pertama.png)

        val s = stores()
        assertEquals("warisan", s.sesi("t-awu", "prj-lama").load()?.keinginan)
        assertEquals("tpl-lama", s.riwayatRender("t-awu", "prj-lama").muat().single().templateId)
        assertTrue(s.pngRender("t-awu", "prj-lama").muat("render_0.png") != null)

        // Berkas legacy TIDAK hilang (sumber tetap ada).
        assertTrue(File(akar, "session/chat_session.json").exists())
        assertEquals(sesiLegacy, File(akar, "session/chat_session.json").readText())
        assertTrue(File(akar, "render/history.json").exists())

        // Migrasi kedua idempoten: tidak menimpa, tidak duplikat.
        s.riwayatRender("t-awu", "prj-lama").simpan(
            listOf(RenderTersimpan("f-baru", "tpl-baru", "render_0.png"))
        )
        val kedua = MigrasiLingkupProyek.migrasi(akar, "t-awu", "prj-lama")
        assertFalse("sesi tak ditimpa", kedua.sesi)
        assertFalse("riwayat tak ditimpa", kedua.riwayat)
        assertEquals("tpl-baru", s.riwayatRender("t-awu", "prj-lama").muat().single().templateId)
        assertEquals("warisan", s.sesi("t-awu", "prj-lama").load()?.keinginan)
    }

    @Test
    fun `migrasi tanpa tenant valid ditolak`() {
        assertDitolak("migrasi tenant asing") {
            MigrasiLingkupProyek.migrasi(akar, "asing", "prj-x")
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
