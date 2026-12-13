package com.snsnursery.landscapein.data.project

import com.snsnursery.landscapein.data.tenant.TenantRegistry
import org.json.JSONObject
import java.io.File

/**
 * Lane 1 — Kontrak lampiran render per proyek, TERIKAT pada satu lingkup
 * tenant/proyek. Persisten (file JSON), bukan in-memory, agar selamat dari
 * restart aplikasi. Dibuat lewat pintu yang memvalidasi tenant
 * ([TenantRegistry.requireValid]) sehingga tulis tanpa tenant valid DITOLAK
 * saat konstruksi.
 *
 * Berkas: `tenants/{tenant}/{proyek}/lampiran.json` di bawah akar filesDir.
 */
interface LampiranProyekStore {
    fun simpan(uri: String)
    fun ambil(): String?
    fun hapus()
}

/** Implementasi file nyata [LampiranProyekStore] di internal storage. */
class FileLampiranProyekStore(
    akar: File,
    tenantId: String,
    projectId: String
) : LampiranProyekStore {

    private val tenant = TenantRegistry.requireValid(tenantId).id.trim()
    private val proyek = projectId.trim().also {
        require(it.isNotBlank()) { "projectId kosong" }
    }
    private val berkas: File = File(dirLingkup(akar, tenant, proyek), "lampiran.json")

    override fun simpan(uri: String) {
        runCatching {
            berkas.parentFile?.mkdirs()
            berkas.writeText(JSONObject().put("uri", uri).toString())
        }
    }

    override fun ambil(): String? {
        if (!berkas.exists()) return null
        return runCatching {
            JSONObject(berkas.readText()).optString("uri").ifBlank { null }
        }.getOrNull()
    }

    override fun hapus() {
        runCatching { berkas.delete() }
    }

    companion object {
        /**
         * Direktori lingkup tenant/proyek, disanitasi (huruf/digit/strip;
         * traversal ".." mustahil lolos karena hanya karakter aman dipakai).
         */
        fun dirLingkup(akar: File, tenantId: String, projectId: String): File =
            File(
                File(File(akar, "tenants"), aman(tenantId)),
                aman(projectId)
            )

        fun aman(id: String): String {
            val bersih = id.map { c ->
                if (c.isLetterOrDigit() || c == '-') c else '-'
            }.joinToString("").trim('-')
            return bersih.ifBlank { "demo" }
        }
    }
}
