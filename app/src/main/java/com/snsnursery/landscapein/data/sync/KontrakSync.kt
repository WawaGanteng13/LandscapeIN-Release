package com.snsnursery.landscapein.data.sync

/**
 * Sync backup — kontrak push/pull via proxy /v1/sync (lapis app, additive).
 * Offline-first: lokal = kebenaran, cloud = cadangan. Default MATI sampai
 * stabil (JANGAN auto-sync agresif). Konflik = last-write-wins via updatedAt.
 * Foto mentah >2MB TIDAK disync (metadata + thumbnail saja).
 */
object KontrakSync {

    /** Batas foto mentah ikut sync (byte). Di atas ini: metadata saja. */
    const val BATAS_FOTO_BYTE = 2 * 1024 * 1024

    /** Status sinkron selaras kolom Room (0=local, 1=dirty, 2=synced). */
    const val LOCAL = 0
    const val DIRTY = 1
    const val SYNCED = 2

    data class SnapshotProyek(
        val projectId: String,
        val tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID,
        val updatedAt: Long = System.currentTimeMillis(),
        val proyekJson: String = "{}",
        val turnsJson: String = "[]",
        val rendersJson: String = "[]",
        /** Ukuran foto mentah terbesar dalam snapshot (byte). */
        val fotoTerbesarByte: Long = 0L
    )

    /** Saring foto mentah: true = boleh ikut push. */
    fun fotoBolehSync(ukuranByte: Long): Boolean = ukuranByte in 1..BATAS_FOTO_BYTE

    /**
     * Last-write-wins: true = snapshot A menang atas B.
     * Seri updatedAt = A menang bila projectId sama (idempotent retry).
     */
    fun aMenang(a: SnapshotProyek, b: SnapshotProyek): Boolean {
        if (a.projectId != b.projectId) return false
        return a.updatedAt >= b.updatedAt
    }

    /** Validasi push: id + tenant wajib, JSON wajib parse-able minimal. */
    fun validPush(s: SnapshotProyek): Boolean {
        if (s.projectId.isBlank() || s.tenantId.isBlank()) return false
        if (s.updatedAt <= 0L) return false
        return s.proyekJson.isNotBlank() && s.turnsJson.isNotBlank()
    }
}
