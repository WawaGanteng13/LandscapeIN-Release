package com.snsnursery.landscapein.ui.session

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * T3 — Penyimpanan metadata riwayat render (maks 3) sebagai JSON terpisah
 * (`filesDir/render/history.json`), memakai org.json bawaan Android.
 * Sengaja terpisah dari SessionStore (snapshot chat 0.5a) agar tidak
 * mengubah perilaku restore sesi yang sudah ada. Bitmap tetap di
 * [RenderPngStore] dengan nama file dari [RenderTersimpan.namaPng].
 */
interface RenderHistoryStore {
    fun simpan(daftar: List<RenderTersimpan>)
    fun muat(): List<RenderTersimpan>
    fun hapus()
}

/**
 * T3 — Implementasi file nyata [RenderHistoryStore] di internal storage.
 */
class RenderHistoryFile : RenderHistoryStore {

    private val berkas: File

    /** Produksi: berkas global lama (`render/history.json`). */
    constructor(context: Context) : this(
        File(File(context.filesDir, "render").apply { mkdirs() }, "history.json")
    )

    /** Lane 1: berkas lingkup tenant/proyek (mis. `tenants/{t}/{p}/history.json`). */
    constructor(berkas: File) {
        berkas.parentFile?.mkdirs()
        this.berkas = berkas
    }

    override fun simpan(daftar: List<RenderTersimpan>) {
        runCatching {
            val array = JSONArray()
            daftar.take(3).forEach { meta ->
                array.put(
                    JSONObject()
                        .put("fotoLahan", meta.fotoLahan)
                        .put("templateId", meta.templateId)
                        .put("namaPng", meta.namaPng)
                )
            }
            berkas.writeText(array.toString())
        }
    }

    override fun muat(): List<RenderTersimpan> {
        if (!berkas.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(berkas.readText())
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                RenderTersimpan(
                    fotoLahan = o.optString("fotoLahan"),
                    templateId = o.optString("templateId"),
                    namaPng = o.optString("namaPng")
                )
            }
        }.getOrDefault(emptyList())
    }

    override fun hapus() {
        runCatching { berkas.delete() }
    }
}
