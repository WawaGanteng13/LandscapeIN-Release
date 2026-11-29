package com.snsnursery.landscapein.ui.session

import android.graphics.Bitmap

/**
 * T3 — Kontrak penyimpanan PNG render (maks 3 turn).
 * Implementasi file (internal storage) atau in-memory untuk uji.
 * Nama file ditentukan ViewModel (mis. "render_0.png").
 */
interface RenderPngStore {
    fun simpan(nama: String, bitmap: Bitmap)
    fun muat(nama: String): Bitmap?
    fun hapus(nama: String)
    fun hapusSemua()
    fun simpanSprite(nama: String, bitmap: Bitmap): String? = null
}
