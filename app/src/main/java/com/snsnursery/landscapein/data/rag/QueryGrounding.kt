package com.snsnursery.landscapein.data.rag

import com.snsnursery.landscapein.ai.IdentifikasiCocok

/**
 * RAG query sederhana: nama/genus/kategori + aturan tenantId.
 * Di atas cache lokal Room catalog_cache yang ADA (reuse, tanpa cache kedua).
 * Firestore query menyusul Desember; lapisan ini murni JVM agar teruji.
 */
object QueryTanaman {

    /** Cari nama di daftar seed (contains, case-insensitive). */
    fun cariNama(
        kata: String,
        daftar: List<DokumenTanaman>,
        tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID
    ): List<DokumenTanaman> {
        val k = kata.trim().lowercase()
        if (k.isBlank()) return emptyList()
        return daftar.filter { d ->
            d.tenantId == tenantId &&
                (d.nama.lowercase().contains(k) || d.genus.lowercase().contains(k))
        }
    }

    /** Saring per kategori (persis, case-insensitive). */
    fun saringKategori(
        kategori: String,
        daftar: List<DokumenTanaman>,
        tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID
    ): List<DokumenTanaman> {
        val k = kategori.trim().lowercase()
        if (k.isBlank()) return emptyList()
        return daftar.filter {
            it.tenantId == tenantId && it.kategori.lowercase() == k
        }
    }

    /** Saring per genus (persis, case-insensitive). */
    fun saringGenus(
        genus: String,
        daftar: List<DokumenTanaman>,
        tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID
    ): List<DokumenTanaman> {
        val g = genus.trim().lowercase()
        if (g.isBlank()) return emptyList()
        return daftar.filter {
            it.tenantId == tenantId && it.genus.lowercase() == g
        }
    }
}

/**
 * Grounding prompt: kosakata identifikasi DITARIK dari seed (ganti
 * hardcoded bila ada; alias T1 tetap). Rute anti-slop: spesies tak-dikenal
 * → cek seed → tak-ada → label jujur untuk sourcing (bukan karangan).
 */
object GroundingSeed {

    /** Daftar nama seed sebagai kosakata prompt (unik, urut). */
    fun kosakata(daftar: List<DokumenTanaman>): List<String> =
        daftar.map { it.nama }.filter { it.isNotBlank() }.distinct().sorted()

    /** Bangun penggal prompt grounding dari kosakata seed (dipotong aman). */
    fun penggalPrompt(daftar: List<DokumenTanaman>, maks: Int = 161): String {
        val kata = kosakata(daftar).take(maks.coerceIn(1, 500))
        if (kata.isEmpty()) return ""
        return "Kandidat spesies valid (jangan karang di luar daftar): " +
            kata.joinToString("; ") + "."
    }

    /**
     * Rute verifikasi anti-slop: nama AI → cocok katalog (alias T1 tetap)
     * → bila null, cek seed → hasil: Dikenal / TakDikenal (sourcing).
     */
    sealed interface HasilVerifikasi {
        data class Dikenal(val alasan: String) : HasilVerifikasi
        data class TakDikenal(val alasan: String) : HasilVerifikasi
    }

    fun verifikasi(
        namaAi: String,
        confidence: Double,
        katalog: List<com.snsnursery.landscapein.data.model.PlantItem>,
        seed: List<DokumenTanaman>
    ): HasilVerifikasi {
        val (hasil, alasan) = IdentifikasiCocok.cocokkanDenganAlasan(namaAi, confidence, katalog)
        if (hasil != null) return HasilVerifikasi.Dikenal(alasan)
        val token = namaAi.lowercase().split(Regex("[^a-z]+")).filter { it.length > 2 }
        val kena = seed.filter { d ->
            val s = "${d.nama} ${d.genus}".lowercase()
            token.any { s.contains(it) }
        }
        return if (kena.isEmpty()) {
            HasilVerifikasi.TakDikenal(
                "$alasan; seed: tanpa kandidat → antre sourcing + label jujur"
            )
        } else {
            HasilVerifikasi.Dikenal(
                "$alasan; seed kandidat: ${kena.take(3).joinToString(", ") { it.nama }}"
            )
        }
    }
}
