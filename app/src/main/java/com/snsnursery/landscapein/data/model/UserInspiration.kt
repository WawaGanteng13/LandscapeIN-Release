package com.snsnursery.landscapein.data.model

/**
 * Sumber inspirasi taman yang ditambahkan pengguna secara mandiri.
 */
enum class SumberInspirasi(val label: String) {
    PINTEREST("Pinterest"),
    TAUTAN_WEB("Tautan Web"),
    GALERI("Galeri Foto")
}

/**
 * Satu item inspirasi pengguna (dari Pinterest, tautan web, atau foto galeri).
 * Selalu diberi label jujur "Referensi Gaya Pengguna" (tanpa stok/harga palsu).
 */
data class UserInspiration(
    val id: String,
    val judul: String,
    val sumber: SumberInspirasi,
    val sourceUrl: String? = null,
    val imageUri: String? = null,
    val detectedStyleId: String? = null,
    val styleLabel: String = "Referensi Gaya Pengguna",
    val plantPaletteSuggestions: List<String> = emptyList(),
    val catatan: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Payload mentah dari Android Share Sheet (ACTION_SEND dari Pinterest/browser/galeri).
 */
data class SharedInspirationPayload(
    val sharedText: String? = null,
    val imageUri: String? = null,
    val subject: String? = null
)
