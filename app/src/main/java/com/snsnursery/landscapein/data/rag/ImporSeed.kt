package com.snsnursery.landscapein.data.rag

/**
 * RAG impor seed: parse CSV ekspor sheet Database Tanaman SNS.
 * Kolom HARGA (HPP, grosir, jual) SENGAJA DIABAIKAN TOTAL — tidak dibaca,
 * tidak disimpan, tidak masuk repo (arahan pemilik). Hanya kolom
 * identitas: id, genus, sub-genus, nama, kategori, size pot, foto ref.
 * Murni JVM (baca string), tanpa IO file di sini — pemanggil baca file.
 */
object ImporSeed {

    /** Indeks kolom yang dipakai (0-based, format ekspor sheet). */
    const val KOLOM_FOTO = 1
    const val KOLOM_GENUS = 2
    const val KOLOM_SUB_GENUS = 3
    const val KOLOM_NAMA = 4
    const val KOLOM_KATEGORI = 5
    const val KOLOM_SIZE = 6

    /**
     * Parse isi CSV (sudah dibaca sebagai teks) menjadi dokumen.
     * Baris header (kolom pertama "No Foto") dilewati; baris tanpa
     * nama dilewati; id = "seed-<nomor>" dari kolom pertama bila
     * numerik else hash nama.
     */
    fun parseCsv(isi: String, tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID): List<DokumenTanaman> {
        val baris = isi.lines()
        val terpakai = mutableSetOf<String>()
        return baris.drop(1).mapNotNull { mentah ->
            val kolom = pecahCsv(mentah)
            if (kolom.size <= KOLOM_SIZE) return@mapNotNull null
            val nama = kolom[KOLOM_NAMA].trim().trim('"')
            if (nama.isBlank()) return@mapNotNull null
            if (nama.equals("Jenis/Nama Barang", ignoreCase = true)) return@mapNotNull null
            val nomor = kolom[0].trim().trim('"')
            var id = if (nomor.all { it.isDigit() } && nomor.isNotBlank()) {
                "seed-$nomor"
            } else {
                "seed-" + nama.hashCode().toString().replace("-", "m")
            }
            // Nomor sheet bisa duplikat: sufiks -b, -c agar id unik.
            val dasar = id
            var ke = 0
            while (!terpakai.add(id)) {
                ke++
                id = "$dasar-${'a' + ke}"
            }
            DokumenTanaman(
                id = id,
                genus = kolom[KOLOM_GENUS].trim().trim('"'),
                subGenus = kolom[KOLOM_SUB_GENUS].trim().trim('"'),
                nama = nama,
                kategori = kolom[KOLOM_KATEGORI].trim().trim('"'),
                sizePotCm = 0,
                fotoRef = kolom[KOLOM_FOTO].trim().trim('"'),
                tenantId = tenantId
            )
        }
    }

    /**
     * Pecah satu baris CSV dengan kutip ganda ("" = kutip literal).
     * Tanpa dependensi eksternal agar murni JVM.
     */
    fun pecahCsv(baris: String): List<String> {
        val hasil = mutableListOf<String>()
        val kini = StringBuilder()
        var dalamKutip = false
        var i = 0
        while (i < baris.length) {
            val c = baris[i]
            when {
                c == '"' -> {
                    if (dalamKutip && i + 1 < baris.length && baris[i + 1] == '"') {
                        kini.append('"')
                        i++
                    } else {
                        dalamKutip = !dalamKutip
                    }
                }
                c == ',' && !dalamKutip -> {
                    hasil += kini.toString()
                    kini.clear()
                }
                else -> kini.append(c)
            }
            i++
        }
        hasil += kini.toString()
        return hasil
    }
}
