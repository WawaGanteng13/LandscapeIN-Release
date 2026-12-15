package com.snsnursery.landscapein.ui.quotation

import com.snsnursery.landscapein.data.tenant.TenantRegistry
import java.io.File

/**
 * Lane 5 — Penyimpanan proposal terisolasi per tenant + proyek.
 *
 * Layout: `{akar}/tenants/{tenantId}/{projectId}/proposal_{id}.json`.
 * Semua tulis/baca/hapus melewati [TenantRegistry.requireValid]: tenant
 * tak-terdaftar, kosong, atau ditangguhkan DITOLAK dengan
 * [IllegalArgumentException] (tanpa dialihkan diam-diam ke tenant lain).
 *
 * Murni JVM + file biasa (tanpa Android/JSON framework) agar teruji unit
 * cepat. File ditulis sendiri oleh store ini, jadi parser hanya perlu
 * membaca format yang ia tulis.
 */
data class ProposalTersimpan(
    val id: String,
    val nomor: String,
    val tenantId: String,
    val projectId: String,
    val isiJson: String
)

class ProposalTenantStore(private val akar: File) {

    /** Simpan proposal ke lingkup tenant/proyek. Menimpa ID yang sama. */
    fun simpan(p: ProposalTersimpan) {
        val tenant = TenantRegistry.requireValid(p.tenantId).id.trim()
        val proyek = proyekAman(p.projectId)
        val id = idAman(p.id)
        val dir = dirLingkup(tenant, proyek)
        dir.mkdirs()
        File(dir, "proposal_$id.json").writeText(
            """{"id":"${lepas(id)}","nomor":"${lepas(p.nomor)}","tenantId":"${lepas(tenant)}","projectId":"${lepas(proyek)}","isiJson":"${lepas(p.isiJson)}"}"""
        )
    }

    /** Muat semua proposal di lingkup tenant/proyek (kosong bila belum ada). */
    fun muat(tenantId: String, projectId: String): List<ProposalTersimpan> {
        val tenant = TenantRegistry.requireValid(tenantId).id.trim()
        val proyek = proyekAman(projectId)
        val dir = dirLingkup(tenant, proyek)
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.startsWith("proposal_") && f.name.endsWith(".json") }
            ?.mapNotNull { runCatching { baca(it.readText()) }.getOrNull() }
            ?.sortedBy { it.id }
            ?: emptyList()
    }

    /** Hapus satu proposal di lingkupnya; false bila tidak ada. */
    fun hapus(tenantId: String, projectId: String, proposalId: String): Boolean {
        val tenant = TenantRegistry.requireValid(tenantId).id.trim()
        val proyek = proyekAman(projectId)
        val id = idAman(proposalId)
        return File(dirLingkup(tenant, proyek), "proposal_$id.json").delete()
    }

    private fun dirLingkup(tenant: String, proyek: String): File =
        File(File(File(akar, "tenants"), tenant), proyek)

    private fun proyekAman(projectId: String): String {
        val p = projectId.trim()
        require(p.isNotBlank()) { "projectId kosong" }
        require(p.length <= 120 && '/' !in p && '\\' !in p && ".." !in p) {
            "projectId tidak valid: '$p'"
        }
        return p
    }

    private fun idAman(id: String): String {
        val v = id.trim()
        require(v.isNotBlank()) { "proposalId kosong" }
        require(v.length <= 120 && '/' !in v && '\\' !in v && ".." !in v) {
            "proposalId tidak valid: '$v'"
        }
        return v
    }

    private fun lepas(teks: String): String = teks
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t")

    private fun baca(json: String): ProposalTersimpan {
        fun ambil(kunci: String): String {
            val pola = Regex("\"" + kunci + "\":\"((?:[^\"\\\\]|\\\\.)*)\"")
            val mentah = pola.find(json)?.groupValues?.getOrNull(1)
                ?: throw IllegalArgumentException("medan $kunci hilang")
            return bukaLepas(mentah)
        }
        val id = ambil("id")
        val nomor = ambil("nomor")
        val tenant = ambil("tenantId")
        val proyek = ambil("projectId")
        val isi = ambil("isiJson")
        return ProposalTersimpan(id, nomor, tenant, proyek, isi)
    }

    /** Balikan [lepas]: pindai char demi char agar urutan escape selalu benar. */
    private fun bukaLepas(mentah: String): String {
        val sb = StringBuilder(mentah.length)
        var i = 0
        while (i < mentah.length) {
            val c = mentah[i]
            if (c == '\\' && i + 1 < mentah.length) {
                when (mentah[i + 1]) {
                    '\\' -> sb.append('\\')
                    '"' -> sb.append('"')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> { sb.append('\\'); sb.append(mentah[i + 1]) }
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}
