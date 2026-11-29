package com.snsnursery.landscapein.ui.session

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/**
 * T3 — Implementasi file nyata: PNG render di internal storage
 * (`filesDir/render/`). Dipakai produksi; uji memakai fake in-memory.
 */
class FileRenderPngStore(context: Context) : RenderPngStore {

    private val dir: File = File(context.filesDir, "render").apply { mkdirs() }
    private val spriteDir: File = File(context.filesDir, "render_sprites").apply { mkdirs() }

    private fun berkas(nama: String): File = File(dir, nama.substringAfterLast('/'))
    private fun berkasSprite(nama: String): File = File(spriteDir, nama.substringAfterLast('/'))

    override fun simpan(nama: String, bitmap: Bitmap) {
        runCatching {
            berkas(nama).outputStream().use { keluar ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, keluar)
            }
        }
    }

    override fun muat(nama: String): Bitmap? {
        val f = berkas(nama)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    override fun hapus(nama: String) {
        runCatching { berkas(nama).delete() }
    }

    override fun hapusSemua() {
        runCatching { dir.listFiles()?.forEach { it.delete() } }
    }

    override fun simpanSprite(nama: String, bitmap: Bitmap): String? {
        val f = berkasSprite(nama)
        val ok = runCatching {
            f.outputStream().use { keluar ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, keluar)
            }
        }.getOrDefault(false)
        return if (ok && f.exists()) android.net.Uri.fromFile(f).toString() else null
    }
}
