package com.snsnursery.landscapein.ui.session

/**
 * Kontrak penyimpanan sesi chat (0.5a). Implementasi file (JSON) atau
 * in-memory untuk uji. Panggil sinkron; implementasi file yang mengatur
 * thread-nya sendiri bila perlu.
 */
interface SessionStore {
    fun save(snapshot: ChatSessionSnapshot)
    fun load(): ChatSessionSnapshot?
    fun clear()
}
