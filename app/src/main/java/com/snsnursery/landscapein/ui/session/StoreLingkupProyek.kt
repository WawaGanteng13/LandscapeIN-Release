package com.snsnursery.landscapein.ui.session

import com.snsnursery.landscapein.data.project.FileLampiranProyekStore
import com.snsnursery.landscapein.data.project.LampiranProyekStore
import com.snsnursery.landscapein.data.tenant.TenantRegistry
import java.io.File

/**
 * Lane 1 — Kontrak baca/tulis lingkup tenant/proyek. Semua modul membaca dan
 * menulis sesi chat, riwayat render, PNG render, dan lampiran HANYA via
 * store ini. Implementasi file di internal storage dengan layout
 * `tenants/{tenant}/{proyek}/`, sehingga survive restart aplikasi dan
 * terisolasi antar proyek. Akses tanpa tenantId valid DITOLAK dengan
 * [IllegalArgumentException] (bukan dialihkan diam-diam).
 */
interface ProjectScopedStores {
    fun sesi(tenantId: String, projectId: String): SessionStore
    fun riwayatRender(tenantId: String, projectId: String): RenderHistoryStore
    fun pngRender(tenantId: String, projectId: String): RenderPngStore
    fun lampiran(tenantId: String, projectId: String): LampiranProyekStore
}

/** Implementasi file nyata [ProjectScopedStores] di internal storage. */
class FileProjectScopedStores(private val akar: File) : ProjectScopedStores {

    override fun sesi(tenantId: String, projectId: String): SessionStore =
        FileSessionStore(File(lingkup(tenantId, projectId), "chat_session.json"))

    override fun riwayatRender(tenantId: String, projectId: String): RenderHistoryStore =
        RenderHistoryFile(File(lingkup(tenantId, projectId), "history.json"))

    override fun pngRender(tenantId: String, projectId: String): RenderPngStore =
        FileRenderPngStore(lingkup(tenantId, projectId))

    override fun lampiran(tenantId: String, projectId: String): LampiranProyekStore =
        FileLampiranProyekStore(akar, tenantId, projectId)

    /** Validasi lingkup + direktori. Melempar bila tenant tak valid / proyek kosong. */
    private fun lingkup(tenantId: String, projectId: String): File {
        val tenant = TenantRegistry.requireValid(tenantId).id.trim()
        val proyek = projectId.trim()
        require(proyek.isNotBlank()) { "projectId kosong" }
        return FileLampiranProyekStore.dirLingkup(akar, tenant, proyek)
    }
}

/** Hasil migrasi data lama: sesi/riwayat = disalin sekarang; png = jumlah berkas disalin. */
data class HasilMigrasi(val sesi: Boolean, val riwayat: Boolean, val png: Int)

/**
 * Lane 1 — Migrasi data lama global ke lingkup tenant/proyek. Idempoten:
 * salin HANYA bila target belum ada (tanpa menimpa = tanpa duplikat) dan
 * sumber legacy TIDAK dihapus (tanpa hilang). Lingkup baru yang kosong
 * tetap kosong; migrasi hanya mengisi bila ada warisan.
 */
object MigrasiLingkupProyek {

    fun migrasi(akar: File, tenantId: String, projectId: String): HasilMigrasi {
        val tenant = TenantRegistry.requireValid(tenantId).id.trim()
        val proyek = projectId.trim()
        require(proyek.isNotBlank()) { "projectId kosong" }
        val dir = FileLampiranProyekStore.dirLingkup(akar, tenant, proyek)
        dir.mkdirs()

        val sesi = salinBilaPerlu(
            File(File(akar, "session"), "chat_session.json"),
            File(dir, "chat_session.json")
        )
        val riwayat = salinBilaPerlu(
            File(File(akar, "render"), "history.json"),
            File(dir, "history.json")
        )
        var png = 0
        File(akar, "render")
            .listFiles { f -> f.isFile && f.extension.lowercase() == "png" }
            ?.forEach { sumber ->
                if (salinBilaPerlu(sumber, File(dir, sumber.name))) png++
            }
        return HasilMigrasi(sesi, riwayat, png)
    }

    private fun salinBilaPerlu(sumber: File, target: File): Boolean {
        if (target.exists() || !sumber.exists()) return false
        return runCatching {
            target.parentFile?.mkdirs()
            sumber.copyTo(target, overwrite = false)
            true
        }.getOrDefault(false)
    }
}
