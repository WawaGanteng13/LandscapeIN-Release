package com.snsnursery.landscapein.data.rag

/**
 * RAG seed — skema koleksi Firestore `tanaman` (local-first, siap-cloud).
 * Kolom harga SENGAJA DIABAIKAN (arahan pemilik: jangan commit data harga).
 * updatedAt epoch-ms; tenantId + syncStatus mengikuti pola cloud-ready Room.
 */
data class DokumenTanaman(
    val id: String,
    val genus: String = "",
    val subGenus: String = "",
    val nama: String = "",
    val kategori: String = "",
    val sizePotCm: Int = 0,
    val fotoRef: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID,
    val syncStatus: Int = 0
) {
    fun valid(): Boolean = id.isNotBlank() && nama.isNotBlank()
}

/** Nama koleksi Firestore. */
const val KOLEKSI_TANAMAN = "tanaman"

/**
 * Validasi seed: 161 baris, 26 genus, tanpa harga, id unik.
 * Kembalikan daftar masalah (kosong = lolos).
 */
object ValidasiSeed {

    const val TARGET_BARIS = 161
    const val TARGET_GENUS = 26

    fun validasi(daftar: List<DokumenTanaman>): List<String> {
        val masalah = mutableListOf<String>()
        if (daftar.size != TARGET_BARIS) {
            masalah += "baris ${daftar.size}, target $TARGET_BARIS"
        }
        val genus = daftar.map { it.genus.ifBlank { "(kosong)" } }.toSet()
        if (genus.size != TARGET_GENUS) {
            masalah += "genus ${genus.size}, target $TARGET_GENUS"
        }
        val ganda = daftar.groupingBy { it.id }.eachCount().filter { it.value > 1 }.keys
        if (ganda.isNotEmpty()) masalah += "id ganda: ${ganda.take(5).joinToString(",")}"
        val takValid = daftar.filterNot { it.valid() }
        if (takValid.isNotEmpty()) masalah += "${takValid.size} baris tanpa id/nama"
        return masalah
    }
}
