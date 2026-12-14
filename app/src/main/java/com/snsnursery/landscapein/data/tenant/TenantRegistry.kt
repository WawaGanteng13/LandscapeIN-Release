package com.snsnursery.landscapein.data.tenant

/**
 * Lane 1 — Fondasi tenant terisolasi. Satu-satunya sumber kebenaran untuk
 * id tenant: JANGAN hardcode string "sns-pusat" di modul lain, pakai
 * [TenantRegistry.DEFAULT_TENANT_ID].
 *
 * Murni JVM (tanpa Android) agar teruji unit. [requireValid] dipakai di
 * semua pintu tulis: tenant tak-terdaftar / kosong / ditangguhkan =
 * [IllegalArgumentException] (tulis DITOLAK, bukan diam-diam ke tenant lain).
 */
enum class TierTenant {
    GRATIS,
    PRO,
    ENTERPRISE
}

enum class StatusTenant {
    /** Boleh baca + tulis. */
    AKTIF,
    /** Baca boleh (UI memutuskan), tulis DITOLAK. */
    DITANGGUHKAN
}

data class Tenant(
    val id: String,
    val tier: TierTenant = TierTenant.GRATIS,
    val status: StatusTenant = StatusTenant.AKTIF
)

object TenantRegistry {

    /** Id tenant bawaan (SNS pusat). Nilai sama dengan seed lama, kini tunggal di sini. */
    const val DEFAULT_TENANT_ID = "sns-pusat"

    private val tenants = LinkedHashMap<String, Tenant>()

    init {
        resetKeBawaan()
    }

    /** Kembalikan ke seed bawaan (dipakai tiap test agar terisolasi). */
    @Synchronized
    fun resetKeBawaan() {
        tenants.clear()
        tenants[DEFAULT_TENANT_ID] = Tenant(id = DEFAULT_TENANT_ID)
    }

    /**
     * Daftarkan tenant. Kembalikan false bila id kosong (tanpa melempar,
     * agar pemanggil UI bisa menampilkan pesan jujur).
     */
    @Synchronized
    fun daftarkan(tenant: Tenant): Boolean {
        val id = tenant.id.trim()
        if (id.isBlank()) return false
        tenants[id] = tenant.copy(id = id)
        return true
    }

    @Synchronized
    fun ambil(id: String): Tenant? = tenants[id.trim()]

    @Synchronized
    fun semua(): List<Tenant> = tenants.values.toList()

    /** True hanya bila terdaftar DAN status AKTIF. */
    fun valid(id: String): Boolean = ambil(id)?.status == StatusTenant.AKTIF

    /**
     * Pintu tulis: kembalikan [Tenant] bila valid, else lempar
     * [IllegalArgumentException]. Pesan menyebut id yang ditolak.
     */
    fun requireValid(id: String): Tenant {
        val kunci = id.trim()
        val tenant = ambil(kunci)
        require(tenant != null && tenant.status == StatusTenant.AKTIF) {
            "tenantId tidak valid/aktif: '$kunci'"
        }
        return tenant
    }
}
