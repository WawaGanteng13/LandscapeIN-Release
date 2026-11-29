package com.snsnursery.landscapein.ui.inspiration

import android.content.Context
import android.net.Uri
import com.snsnursery.landscapein.data.model.SumberInspirasi
import com.snsnursery.landscapein.data.model.UserInspiration
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Penyimpanan lokal papan inspirasi pengguna (`user_inspirations.json`)
 * beserta penyalin gambar galeri/share ke `filesDir/inspirations/` agar
 * tetap terbaca setelah aplikasi ditutup-buka.
 */
interface InspirationStore {
    fun loadAll(): List<UserInspiration>
    fun saveAll(items: List<UserInspiration>)
}

class FileInspirationStore(
    private val jsonFile: File
) : InspirationStore {

    constructor(context: Context) : this(File(context.filesDir, FILE_NAME))

    override fun loadAll(): List<UserInspiration> {
        if (!jsonFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(jsonFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val sumber = runCatching {
                        SumberInspirasi.valueOf(obj.optString("sumber", SumberInspirasi.GALERI.name))
                    }.getOrDefault(SumberInspirasi.GALERI)
                    val paletteArr = obj.optJSONArray("palette") ?: JSONArray()
                    val palette = buildList {
                        for (j in 0 until paletteArr.length()) {
                            val v = paletteArr.optString(j)
                            if (v.isNotBlank()) add(v)
                        }
                    }
                    add(
                        UserInspiration(
                            id = obj.optString("id"),
                            judul = obj.optString("judul", "Inspirasi Taman"),
                            sumber = sumber,
                            sourceUrl = obj.optString("sourceUrl").takeIf { it.isNotBlank() },
                            imageUri = obj.optString("imageUri").takeIf { it.isNotBlank() },
                            detectedStyleId = obj.optString("detectedStyleId").takeIf { it.isNotBlank() },
                            styleLabel = obj.optString("styleLabel", "Referensi Gaya Pengguna"),
                            plantPaletteSuggestions = palette,
                            catatan = obj.optString("catatan"),
                            createdAtMillis = obj.optLong("createdAtMillis", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveAll(items: List<UserInspiration>) {
        runCatching {
            jsonFile.parentFile?.mkdirs()
            val arr = JSONArray()
            items.forEach { item ->
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("judul", item.judul)
                    put("sumber", item.sumber.name)
                    put("sourceUrl", item.sourceUrl.orEmpty())
                    put("imageUri", item.imageUri.orEmpty())
                    put("detectedStyleId", item.detectedStyleId.orEmpty())
                    put("styleLabel", item.styleLabel)
                    put("palette", JSONArray(item.plantPaletteSuggestions))
                    put("catatan", item.catatan)
                    put("createdAtMillis", item.createdAtMillis)
                }
                arr.put(obj)
            }
            jsonFile.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    companion object {
        const val FILE_NAME = "user_inspirations.json"

        /** Salin URI gambar dari galeri/share ke direktori internal aplikasi agar permanen. */
        fun copyImageToInternal(context: Context, uriString: String, inspirationId: String): String? {
            if (uriString.startsWith("http://", true) || uriString.startsWith("https://", true)) {
                return uriString
            }
            return runCatching {
                val parsed = Uri.parse(uriString)
                val dir = File(context.filesDir, "inspirations").apply { mkdirs() }
                val dest = File(dir, "insp_$inspirationId.jpg")
                context.contentResolver.openInputStream(parsed)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                } ?: return null
                Uri.fromFile(dest).toString()
            }.getOrNull() ?: uriString
        }
    }
}
