package com.snsnursery.landscapein.data.sync

import android.content.Context
import com.snsnursery.landscapein.data.local.entity.ChatTurnEntity
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

/**
 * Sync backup app — dorong snapshot proyek ke proxy /v1/sync (default MATI).
 * Offline-first: lokal = kebenaran, cloud = cadangan. JANGAN auto-sync
 * agresif: aktif hanya bila [diaktifkan] true + debounce 30 dtk +
 * wifi-only opsional. Konflik server-lebih-baru (409) = ambil snapshot
 * server (last-write-wins, lokal tak ditimpa diam-diam: pemanggil putuskan).
 * Foto mentah >2MB TIDAK ikut (metadata + thumbnail saja).
 * Kuota app 0 untuk tes (tanpa jaringan di uji).
 */
class SyncWorker(
    private val context: Context,
    private val basisUrl: String,
    private val rahasia: () -> String,
    private val tenantId: String = com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID,
    private val ruang: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {

    /** Default MATI sampai stabil. */
    var diaktifkan: Boolean = false

    /** Wifi-only opsional (default true = hemat kuota). */
    var hanyaWifi: Boolean = true

    /** Debounce antar push (ms). */
    var jedaDebounceMs: Long = 30_000L

    private var kerja: Job? = null
    private var terakhirJalan: Long = 0L

    /** Bangun snapshot dari entitas Room (tanpa foto mentah >2MB). */
    fun bangunSnapshot(
        proyek: ProjectEntity,
        turns: List<ChatTurnEntity>,
        rendersJson: String = "[]",
        ukuranFotoTerbesar: Long = 0L
    ): KontrakSync.SnapshotProyek {
        val turnsBersih = turns.joinToString(",", "[", "]") { t ->
            "{\"turnId\":\"${jsonAman(t.turnId)}\",\"role\":\"${jsonAman(t.role)}\",\"ts\":${t.timestamp}}"
        }
        return KontrakSync.SnapshotProyek(
            projectId = proyek.id,
            tenantId = proyek.tenantId.ifBlank { tenantId },
            updatedAt = maxOf(proyek.updatedAt, turns.maxOfOrNull { it.timestamp } ?: 0L),
            proyekJson = "{\"nama\":\"${jsonAman(proyek.clientName)}\",\"luas\":${proyek.areaSqm}}",
            turnsJson = turnsBersih,
            rendersJson = rendersJson,
            fotoTerbesarByte = ukuranFotoTerbesar
        )
    }

    /** Escape minimal agar kutip/backslash tak merusak JSON rakitan. */
    fun jsonAman(teks: String): String =
        teks.replace("\\", "\\\\").replace("\"", "\\\"")

    /**
     * Antre push dengan debounce. Tanpa jaringan di sini = validasi +
     * penjadwalan saja; eksekusi HTTP di [dorongSekarang].
     * Kembalikan false bila dimatikan / debounce / foto raksasa.
     */
    fun antrePush(snapshot: KontrakSync.SnapshotProyek): Boolean {
        if (!diaktifkan) return false
        if (!KontrakSync.validPush(snapshot)) return false
        if (snapshot.fotoTerbesarByte > KontrakSync.BATAS_FOTO_BYTE) return false
        val kini = System.currentTimeMillis()
        if (kini - terakhirJalan < jedaDebounceMs) return false
        terakhirJalan = kini
        kerja?.cancel()
        kerja = ruang.launch {
            delay(jedaDebounceMs)
            runCatching { dorongSekarang(snapshot) }
        }
        return true
    }

    /** Eksekusi HTTP push (dipanggil terjadwal; suspend untuk uji). */
    suspend fun dorongSekarang(snapshot: KontrakSync.SnapshotProyek): HasilPush {
        val url = URL("$basisUrl/v1/sync/push")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Proxy-Secret", rahasia())
            setRequestProperty("X-Tenant-Id", snapshot.tenantId)
            doOutput = true
        }
        val badan = "{\"projectId\":\"${snapshot.projectId}\"," +
            "\"tenantId\":\"${snapshot.tenantId}\",\"updatedAt\":${snapshot.updatedAt}," +
            "\"proyekJson\":${snapshot.proyekJson}," +
            "\"turnsJson\":${snapshot.turnsJson}," +
            "\"rendersJson\":${snapshot.rendersJson}," +
            "\"fotoTerbesarByte\":${snapshot.fotoTerbesarByte}}"
        conn.outputStream.use { it.write(badan.toByteArray(Charsets.UTF_8)) }
        return when (conn.responseCode) {
            200 -> HasilPush.Terkirim(snapshot.updatedAt)
            409 -> HasilPush.ServerLebihBaru
            else -> HasilPush.Gagal(conn.responseCode)
        }
    }

    /** Tarik snapshot terbaru proyek dari server (suspend untuk uji). */
    suspend fun tarikSekarang(projectId: String): String? {
        val url = URL("$basisUrl/v1/sync/pull")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Proxy-Secret", rahasia())
            setRequestProperty("X-Tenant-Id", tenantId)
            doOutput = true
        }
        conn.outputStream.use {
            it.write("{\"projectId\":\"$projectId\"}".toByteArray(Charsets.UTF_8))
        }
        if (conn.responseCode != 200) return null
        return conn.inputStream.bufferedReader().readText()
    }

    sealed interface HasilPush {
        data class Terkirim(val updatedAt: Long) : HasilPush
        data object ServerLebihBaru : HasilPush
        data class Gagal(val kode: Int) : HasilPush
    }
}
