package com.snsnursery.landscapein.ai.render

import android.content.Context
import org.json.JSONArray

/**
 * Pemuatan seed JSON `assets/render_templates.json`.
 *
 * Seed ini adalah cermin [RenderStyleTemplates] untuk backend kelak
 * (Firebase/Firestore): backend produksi bisa menelan file yang sama tanpa
 * mengubah kontrak data. Parser memakai `org.json` bawaan Android agar tanpa
 * dependensi baru.
 */
object RenderTemplateSeed {

    /** Nama file seed di `src/main/assets`. */
    const val NAMA_FILE = "render_templates.json"

    /** Baca seed dari assets lalu parse menjadi daftar template. */
    fun muat(context: Context): List<RenderStyleTemplate> {
        val json = context.assets.open(NAMA_FILE).bufferedReader().use { it.readText() }
        return parse(json)
    }

    /** Parse teks JSON menjadi daftar template. Lempar bila struktur tak valid. */
    fun parse(json: String): List<RenderStyleTemplate> {
        val array = JSONArray(json)
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            val palet = o.getJSONArray("paletTanamanIds")
            RenderStyleTemplate(
                id = o.getString("id"),
                namaIndonesia = o.getString("namaIndonesia"),
                promptRenderInggris = o.getString("promptRenderInggris"),
                paletTanamanIds = List(palet.length(), palet::getString),
                biayaMinPerM2Idr = o.getLong("biayaMinPerM2Idr"),
                biayaMaksPerM2Idr = o.getLong("biayaMaksPerM2Idr")
            )
        }
    }
}
