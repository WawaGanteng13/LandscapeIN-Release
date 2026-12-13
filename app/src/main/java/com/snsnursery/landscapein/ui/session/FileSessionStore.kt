package com.snsnursery.landscapein.ui.session

import android.content.Context
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.ui.ai.GunaZona
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaTanam
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * D10 — Implementasi file nyata [SessionStore] di internal storage
 * (`filesDir/session/chat_session.json`), memakai org.json bawaan Android.
 * Semua IO dibungkus runCatching: gagal tulis/baca = diam (perilaku lama).
 * Bitmap TIDAK disimpan di sini — hanya URI/nama (lihat [RenderPngStore]).
 */
class FileSessionStore : SessionStore {

    private val berkas: File

    /** Produksi: berkas global lama (`session/chat_session.json`). */
    constructor(context: Context) : this(
        File(File(context.filesDir, "session").apply { mkdirs() }, "chat_session.json")
    )

    /** Lane 1: berkas lingkup tenant/proyek (mis. `tenants/{t}/{p}/chat_session.json`). */
    constructor(berkas: File) {
        berkas.parentFile?.mkdirs()
        this.berkas = berkas
    }

    override fun save(snapshot: ChatSessionSnapshot) {
        runCatching {
            val o = JSONObject()
                .put("keinginan", snapshot.keinginan)
                .put("templateIdPilih", snapshot.templateIdPilih)
                .put("referensiUri", snapshot.referensiUri)
                .put("fotoUri", snapshot.fotoUri)
                .put("fotoPath", snapshot.fotoPath)
                .put("backgroundType", snapshot.backgroundType)
                .put("polygon", TitikPolygon.keString(snapshot.polygonAreaTanam))
                .put("renderDisetujui", snapshot.renderDisetujui)
                .put("workflowStep", snapshot.workflowStep)
                .put("yardAreaSqm", snapshot.yardAreaSqm.toDouble())
                .put("placed", ElemenJson.keArray(snapshot.placedElements))
                .put("zona", ZonaJson.keArray(snapshot.daftarZonaTanam))
                .put("render", RenderJson.keArray(snapshot.daftarRenderTersimpan))
            berkas.writeText(o.toString())
        }
    }

    override fun load(): ChatSessionSnapshot? {
        if (!berkas.exists()) return null
        return runCatching {
            val o = JSONObject(berkas.readText())
            ChatSessionSnapshot(
                keinginan = o.optString("keinginan"),
                templateIdPilih = o.optString("templateIdPilih").ifBlank { null },
                referensiUri = o.optString("referensiUri").ifBlank { null },
                fotoUri = o.optString("fotoUri").ifBlank { null },
                fotoPath = o.optString("fotoPath").ifBlank { null },
                backgroundType = o.optString("backgroundType").ifBlank { "kosong" },
                polygonAreaTanam = TitikPolygon.dariString(o.optString("polygon")),
                renderDisetujui = o.optBoolean("renderDisetujui", false),
                workflowStep = o.optInt("workflowStep", 6),
                yardAreaSqm = o.optDouble("yardAreaSqm", 8.5).toFloat(),
                placedElements = ElemenJson.dariArray(o.optJSONArray("placed")),
                daftarZonaTanam = ZonaJson.dariArray(o.optJSONArray("zona")),
                daftarRenderTersimpan = RenderJson.dariArray(o.optJSONArray("render"))
            )
        }.getOrNull()
    }

    override fun clear() {
        runCatching { berkas.delete() }
    }
}

/** Serialisasi titik polygon "x,y;x,y" (cermin AreaTanamHelper tanpa dependensi). */
private object TitikPolygon {
    fun keString(polygon: List<TitikAreaTanam>): String =
        polygon.joinToString(";") { "${it.xRatio},${it.yRatio}" }

    fun dariString(teks: String?): List<TitikAreaTanam> {
        if (teks.isNullOrBlank()) return emptyList()
        return teks.split(";").mapNotNull { seg ->
            val (x, y) = seg.split(",").mapNotNull { it.toFloatOrNull() }
                .let { if (it.size == 2) it[0] to it[1] else return@mapNotNull null }
            runCatching { TitikAreaTanam(x, y) }.getOrNull()
        }
    }
}

/** Serialisasi elemen kanvas + PlantItem penuh (mandiri tanpa katalog). */
private object ElemenJson {
    fun keArray(daftar: List<PlacedElement>): JSONArray {
        val a = JSONArray()
        daftar.forEach { el ->
            a.put(
                JSONObject()
                    .put("id", el.id)
                    .put("plant", TanamanJson.keObject(el.plant))
                    .put("x", el.xRatio.toDouble())
                    .put("y", el.yRatio.toDouble())
                    .put("skala", el.scale.toDouble())
                    .put("rotasi", el.rotation.toDouble())
                    .put("z", el.zIndex)
                    .put("catatan", el.customNotes)
                    .put("fotoUri", el.customPhotoUri)
                    .put("kunci", el.isLocked)
            )
        }
        return a
    }

    fun dariArray(a: JSONArray?): List<PlacedElement> {
        if (a == null) return emptyList()
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            runCatching {
                PlacedElement(
                    id = o.optString("id"),
                    plant = TanamanJson.dariObject(o.optJSONObject("plant")),
                    xRatio = o.optDouble("x", 0.5).toFloat(),
                    yRatio = o.optDouble("y", 0.65).toFloat(),
                    scale = o.optDouble("skala", 1.0).toFloat(),
                    rotation = o.optDouble("rotasi", 0.0).toFloat(),
                    zIndex = o.optInt("z", 1),
                    customNotes = o.optString("catatan"),
                    customPhotoUri = o.optString("fotoUri").ifBlank { null },
                    isLocked = o.optBoolean("kunci", false)
                ).takeIf { it.id.isNotBlank() && it.plant.id.isNotBlank() }
            }.getOrNull()
        }.filterNotNull()
    }
}

/** Serialisasi PlantItem penuh agar restore tak bergantung katalog. */
private object TanamanJson {
    fun keObject(p: PlantItem): JSONObject = JSONObject()
        .put("id", p.id)
        .put("botani", p.botanicalName)
        .put("nama", p.commonName)
        .put("kategori", p.category.name)
        .put("harga", p.priceIdr)
        .put("stok", p.currentStock)
        .put("densitas", p.densityPerSqm)
        .put("spacing", p.spacingCm)
        .put("cahaya", p.sunlight.name)
        .put("air", p.waterNeed.name)
        .put("lingkungan", p.environment.name)
        .put("tahanKering", p.droughtTolerant)
        .put("bunga", p.floweringNotes)
        .put("deskripsi", p.description)
        .put("drawable", p.drawableResId)
        .put("internal", p.isInternalInventory)
        .put("butuhAdmin", p.needsAdminQuote)
        .put("catatanSumber", p.externalSourceNote)

    fun dariObject(o: JSONObject?): PlantItem {
        val j = o ?: JSONObject()
        return PlantItem(
            id = j.optString("id"),
            botanicalName = j.optString("botani", j.optString("id")),
            commonName = j.optString("nama", j.optString("id")),
            category = runCatching {
                enumValueOf<PlantCategory>(j.optString("kategori").ifBlank { "SHRUB_PERDU" })
            }.getOrDefault(PlantCategory.SHRUB_PERDU),
            priceIdr = j.optLong("harga", 0L),
            currentStock = j.optInt("stok", 0),
            densityPerSqm = j.optInt("densitas", 1),
            spacingCm = j.optInt("spacing", 25),
            sunlight = runCatching {
                enumValueOf<com.snsnursery.landscapein.data.model.SunlightRequirement>(
                    j.optString("cahaya").ifBlank { "FULL_SUN" }
                )
            }.getOrDefault(com.snsnursery.landscapein.data.model.SunlightRequirement.FULL_SUN),
            waterNeed = runCatching {
                enumValueOf<com.snsnursery.landscapein.data.model.WaterRequirement>(
                    j.optString("air").ifBlank { "MODERATE" }
                )
            }.getOrDefault(com.snsnursery.landscapein.data.model.WaterRequirement.MODERATE),
            environment = runCatching {
                enumValueOf<com.snsnursery.landscapein.data.model.EnvironmentType>(
                    j.optString("lingkungan").ifBlank { "OUTDOOR" }
                )
            }.getOrDefault(com.snsnursery.landscapein.data.model.EnvironmentType.OUTDOOR),
            droughtTolerant = j.optBoolean("tahanKering", false),
            floweringNotes = j.optString("bunga"),
            description = j.optString("deskripsi"),
            drawableResId = j.optInt("drawable", 0),
            sampleCalculationTip = j.optString("tip", ""),
            isInternalInventory = j.optBoolean("internal", true),
            needsAdminQuote = j.optBoolean("butuhAdmin", false),
            externalSourceNote = j.optString("catatanSumber")
        )
    }
}

/** Serialisasi zona tanam (id + label + guna + polygon + plant + tebal). */
private object ZonaJson {
    fun keArray(daftar: List<ZonaTanam>): JSONArray {
        val a = JSONArray()
        daftar.forEach { z ->
            a.put(
                JSONObject()
                    .put("id", z.id)
                    .put("label", z.label)
                    .put("guna", z.guna.name)
                    .put("polygon", TitikPolygon.keString(z.polygon))
                    .put("plantId", z.plantId)
                    .put("tebalMediaCm", z.tebalMediaCm?.toDouble())
            )
        }
        return a
    }

    fun dariArray(a: JSONArray?): List<ZonaTanam> {
        if (a == null) return emptyList()
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            runCatching {
                ZonaTanam(
                    id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    label = o.optString("label").ifBlank { "Zona 1" },
                    guna = runCatching {
                        enumValueOf<GunaZona>(o.optString("guna").ifBlank { "TANAM" })
                    }.getOrDefault(GunaZona.TANAM),
                    polygon = TitikPolygon.dariString(o.optString("polygon")),
                    plantId = o.optString("plantId").ifBlank { null },
                    tebalMediaCm = o.optDouble("tebalMediaCm", Double.NaN)
                        .let { if (it.isNaN()) null else it.toFloat() }
                )
            }.getOrNull()
        }.filterNotNull()
    }
}

/** Serialisasi metadata render (foto + template + nama PNG). */
private object RenderJson {
    fun keArray(daftar: List<RenderTersimpan>): JSONArray {
        val a = JSONArray()
        daftar.forEach { m ->
            a.put(
                JSONObject()
                    .put("fotoLahan", m.fotoLahan)
                    .put("templateId", m.templateId)
                    .put("namaPng", m.namaPng)
            )
        }
        return a
    }

    fun dariArray(a: JSONArray?): List<RenderTersimpan> {
        if (a == null) return emptyList()
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            RenderTersimpan(
                fotoLahan = o.optString("fotoLahan"),
                templateId = o.optString("templateId"),
                namaPng = o.optString("namaPng")
            )
        }
    }
}
