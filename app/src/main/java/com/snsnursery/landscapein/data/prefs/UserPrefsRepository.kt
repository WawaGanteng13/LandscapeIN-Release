package com.snsnursery.landscapein.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.snsnursery.landscapein.auth.AppUser
import com.snsnursery.landscapein.auth.QuotaPolicy
import com.snsnursery.landscapein.auth.RenderQuota
import com.snsnursery.landscapein.auth.TierKuota
import com.snsnursery.landscapein.data.model.ExperienceMode
import com.snsnursery.landscapein.data.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.snsPrefsDataStore by preferencesDataStore(name = UserPrefsRepository.STORE_NAME)

/**
 * G2 — Preferensi persisten (DataStore Preferences 1.1.7):
 * role aktif, luas default, toggle jasa/kompos/drainase, nomor WhatsApp CS (G5),
 * dan nama perusahaan tenant. Nilai default = perilaku aplikasi saat ini (tanpa perubahan UX).
 */
class UserPrefsRepository(private val dataStore: DataStore<Preferences>) {

    val activeRole: Flow<UserRole> = dataStore.data.map { prefs ->
        val name = prefs[KEY_ROLE] ?: DEFAULT_ROLE_NAME
        runCatching { UserRole.valueOf(name) }.getOrDefault(UserRole.CLIENT)
    }

    val experienceMode: Flow<ExperienceMode> = dataStore.data.map { prefs ->
        val name = prefs[KEY_EXPERIENCE_MODE] ?: ExperienceMode.PEMULA.name
        runCatching { ExperienceMode.valueOf(name) }.getOrDefault(ExperienceMode.PEMULA)
    }

    val defaultAreaSqm: Flow<Float> = dataStore.data.map { it[KEY_AREA_SQM] ?: DEFAULT_AREA_SQM }

    val includeInstallation: Flow<Boolean> =
        dataStore.data.map { it[KEY_INCLUDE_INSTALLATION] ?: true }

    val includeSoilCompost: Flow<Boolean> =
        dataStore.data.map { it[KEY_INCLUDE_SOIL] ?: true }

    val includeDrainage: Flow<Boolean> =
        dataStore.data.map { it[KEY_INCLUDE_DRAINAGE] ?: true }

    /** Nomor CS WhatsApp tanpa '+', format wa.me (default = nomor hardcoded lama agar UX tak berubah). */
    val csWhatsappNumber: Flow<String> =
        dataStore.data.map { it[KEY_CS_WHATSAPP] ?: DEFAULT_CS_WHATSAPP }

    val tenantCompanyName: Flow<String> =
        dataStore.data.map { it[KEY_TENANT_COMPANY] ?: DEFAULT_TENANT_COMPANY }

    /** G3 — Counter nomor proposal runut `SNS-TAHUN-XXXX` (1..9999, melingkar). */
    val proposalSequence: Flow<Int> =
        dataStore.data.map { it[KEY_PROPOSAL_SEQ] ?: 0 }

    /**
     * Folder proyek — id proyek aktif. Kosong = proyek demo bawaan.
     * Ganti proyek = muat snapshot + turns + elemen proyek itu.
     */
    val activeProjectId: Flow<String> =
        dataStore.data.map { it[KEY_ACTIVE_PROJECT].orEmpty() }

    /**
     * Lane 1 — tenant aktif. Kosong = tenant bawaan.
     * Ditulis saat tenant dipilih; dibaca ViewModel untuk lingkup store.
     */
    val activeTenantId: Flow<String> = dataStore.data.map {
        it[KEY_ACTIVE_TENANT].orEmpty()
            .ifBlank { com.snsnursery.landscapein.data.tenant.TenantRegistry.DEFAULT_TENANT_ID }
    }

    // ---- Login Google LandscapeIN: sesi persisten per pengguna ----

    /**
     * Pengguna yang sedang masuk, atau null bila belum login. Disimpan di
     * DataStore yang sama sehingga sesi bertahan antar restart dan tetap
     * terbaca offline (tanpa jaringan, tanpa kunci).
     */
    val authUser: Flow<AppUser?> = dataStore.data.map { prefs ->
        val uid = prefs[KEY_AUTH_UID].orEmpty()
        if (uid.isBlank()) {
            null
        } else {
            AppUser(
                uid = uid,
                displayName = prefs[KEY_AUTH_NAMA].orEmpty().ifBlank { "Pengguna" },
                email = prefs[KEY_AUTH_EMAIL].orEmpty(),
                photoUrl = prefs[KEY_AUTH_FOTO]?.ifBlank { null },
                provider = prefs[KEY_AUTH_PROVIDER].orEmpty().ifBlank { AppUser.PROVIDER_DEV }
            )
        }
    }

    /** Simpan sesi login (dipakai akun Google maupun akun lokal dev). */
    suspend fun saveAuthUser(user: AppUser) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTH_UID] = user.uid.take(120)
            prefs[KEY_AUTH_NAMA] = user.displayName.take(60)
            prefs[KEY_AUTH_EMAIL] = user.email.take(120)
            if (user.photoUrl.isNullOrBlank()) {
                prefs.remove(KEY_AUTH_FOTO)
            } else {
                prefs[KEY_AUTH_FOTO] = user.photoUrl.take(500)
            }
            prefs[KEY_AUTH_PROVIDER] = user.provider.take(20)
        }
    }

    /** Hapus sesi login (logout). Hitungan kuota per uid tetap tersimpan. */
    suspend fun clearAuthUser() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_AUTH_UID)
            prefs.remove(KEY_AUTH_NAMA)
            prefs.remove(KEY_AUTH_EMAIL)
            prefs.remove(KEY_AUTH_FOTO)
            prefs.remove(KEY_AUTH_PROVIDER)
        }
    }

    // ---- Jatah render per uid (lokal, reset otomatis harian) ----

    /**
     * Hasil pencatatan satu render berhasil: hitungan terbaru + sisa hari ini.
     * [diizinkan] false berarti pemakaian sudah di batas (tidak ditambah).
     */
    data class HasilCatatRender(
        val terpakai: Int,
        val sisa: Int,
        val diizinkan: Boolean
    )

    /**
     * Baca hitungan render [uid] pada [tanggal] ("yyyy-MM-dd"). Kunci unik
     * per pengguna per hari per tier: reset harian otomatis, isolasi antar
     * pengguna dan antar tier. Lane 2: batas default = Starter via QuotaPolicy.
     */
    suspend fun renderTerpakai(
        uid: String,
        tanggal: String = RenderQuota.tanggalHariIni(),
        batas: Int = RenderQuota.BATAS_HARIAN_DEFAULT,
        tier: TierKuota = TierKuota.STARTER
    ): Int {
        val kunci = intPreferencesKey(QuotaPolicy.kunciHarian(uid, tanggal, tier))
        return dataStore.data.map { it[kunci] ?: 0 }.first()
            .coerceAtLeast(0).coerceAtMost(batas.coerceAtLeast(0))
    }

    /**
     * Lane 2 — baca hitungan BULANAN [uid] pada [bulan] ("yyyy-MM") per tier.
     * Ember resmi dihitung server dari jam server; cache lokal ini hanya
     * untuk tampilan sisa saat proxy tak terjangkau (tetap fail-closed:
     * tak-terjangkau = ditolak, bukan diloloskan).
     */
    suspend fun renderTerpakaiBulanan(
        uid: String,
        bulan: String,
        tier: TierKuota = TierKuota.STARTER
    ): Int {
        val kunci = intPreferencesKey(QuotaPolicy.kunciBulanan(uid, bulan, tier))
        val batas = QuotaPolicy.batasUntuk(tier).bulanan
        return dataStore.data.map { it[kunci] ?: 0 }.first()
            .coerceAtLeast(0).coerceAtMost(batas.coerceAtLeast(0))
    }

    /**
     * Catat satu render berhasil untuk [uid]: tambah SATU ke ember harian
     * [tanggal] DAN ember bulanan [bulan] dalam satu edit atomik.
     * Bila salah satu sudah di batas, hitungan TIDAK ditambah
     * ([diizinkan] = false).
     */
    suspend fun catatRender(
        uid: String,
        tanggal: String = RenderQuota.tanggalHariIni(),
        tier: TierKuota = TierKuota.STARTER,
        bulan: String = bulanBerjalan()
    ): HasilCatatRender {
        val batasTier = QuotaPolicy.batasUntuk(tier)
        val amanHarian = batasTier.harian.coerceAtLeast(0)
        val amanBulanan = batasTier.bulanan.coerceAtLeast(0)
        val kunciHarian = intPreferencesKey(QuotaPolicy.kunciHarian(uid, tanggal, tier))
        val kunciBulanan = intPreferencesKey(QuotaPolicy.kunciBulanan(uid, bulan, tier))
        var hasil = HasilCatatRender(terpakai = 0, sisa = amanHarian, diizinkan = false)
        dataStore.edit { prefs ->
            val kiniHarian = (prefs[kunciHarian] ?: 0).coerceAtLeast(0)
            val kiniBulanan = (prefs[kunciBulanan] ?: 0).coerceAtLeast(0)
            if (kiniHarian < amanHarian && kiniBulanan < amanBulanan) {
                val baruHarian = kiniHarian + 1
                prefs[kunciHarian] = baruHarian
                prefs[kunciBulanan] = kiniBulanan + 1
                hasil = HasilCatatRender(
                    terpakai = baruHarian,
                    sisa = QuotaPolicy.sisaHarian(baruHarian, tier),
                    diizinkan = true
                )
            } else {
                hasil = HasilCatatRender(
                    terpakai = kiniHarian.coerceAtMost(amanHarian),
                    sisa = QuotaPolicy.sisaHarian(kiniHarian, tier),
                    diizinkan = false
                )
            }
        }
        return hasil
    }

    suspend fun setActiveRole(role: UserRole) {
        dataStore.edit { it[KEY_ROLE] = role.name }
    }

    suspend fun setExperienceMode(mode: ExperienceMode) {
        dataStore.edit { it[KEY_EXPERIENCE_MODE] = mode.name }
    }

    suspend fun setDefaultAreaSqm(areaSqm: Float) {
        dataStore.edit { it[KEY_AREA_SQM] = areaSqm.coerceIn(1.0f, 250.0f) }
    }

    suspend fun setIncludeInstallation(enabled: Boolean) {
        dataStore.edit { it[KEY_INCLUDE_INSTALLATION] = enabled }
    }

    suspend fun setIncludeSoilCompost(enabled: Boolean) {
        dataStore.edit { it[KEY_INCLUDE_SOIL] = enabled }
    }

    suspend fun setIncludeDrainage(enabled: Boolean) {
        dataStore.edit { it[KEY_INCLUDE_DRAINAGE] = enabled }
    }

    suspend fun setCsWhatsappNumber(digits: String) {
        val normalized = digits.filter { it.isDigit() }
        if (normalized.isNotBlank()) dataStore.edit { it[KEY_CS_WHATSAPP] = normalized }
    }

    suspend fun setTenantCompanyName(name: String) {
        if (name.isNotBlank()) dataStore.edit { it[KEY_TENANT_COMPANY] = name }
    }

    /** Naikkan dan kembalikan nomor urut proposal berikutnya (1..9999). */
    suspend fun nextProposalSequence(): Int {
        var next = 1
        dataStore.edit { prefs ->
            val current = prefs[KEY_PROPOSAL_SEQ] ?: 0
            next = (current % 9999) + 1
            prefs[KEY_PROPOSAL_SEQ] = next
        }
        return next
    }

    /** Folder proyek — tetapkan proyek aktif (id kosong = demo bawaan). */
    suspend fun setActiveProjectId(projectId: String) {
        dataStore.edit { prefs ->
            if (projectId.isBlank()) prefs.remove(KEY_ACTIVE_PROJECT)
            else prefs[KEY_ACTIVE_PROJECT] = projectId.take(64)
        }
    }

    /** Lane 1 — tetapkan tenant aktif (kosong = bawaan). */
    suspend fun setActiveTenantId(tenantId: String) {
        dataStore.edit { prefs ->
            if (tenantId.isBlank()) prefs.remove(KEY_ACTIVE_TENANT)
            else prefs[KEY_ACTIVE_TENANT] = tenantId.take(64)
        }
    }

    /** Bulan kalender lokal "yyyy-MM" untuk cache bulanan (ember resmi ikut jam server). */
    fun bulanBerjalan(): String {
        val format = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US)
        format.timeZone = java.util.TimeZone.getDefault()
        return format.format(java.util.Date())
    }

    /**
     * Lane 2 — tier kuota aktif dari tenant aktif lane-1 (GRATIS = Starter).
     * Tenant tak-terdaftar = Starter (fail-closed ke batas terkecil).
     */
    suspend fun tierKuotaAktif(): TierKuota {
        val tenantId = activeTenantId.first()
        val tier = runCatching {
            com.snsnursery.landscapein.data.tenant.TenantRegistry.ambil(tenantId)?.tier
        }.getOrNull() ?: com.snsnursery.landscapein.data.tenant.TierTenant.GRATIS
        return QuotaPolicy.tierUntukTenant(tier)
    }

    companion object {        const val STORE_NAME = "sns_settings"
        const val DEFAULT_ROLE_NAME = "CLIENT"
        const val DEFAULT_AREA_SQM = 8.5f
        const val DEFAULT_CS_WHATSAPP = "6281977358208"
        const val DEFAULT_TENANT_COMPANY = "LandscapeIN"

        private val KEY_ROLE = stringPreferencesKey("active_role")
        private val KEY_EXPERIENCE_MODE = stringPreferencesKey("experience_mode")
        private val KEY_AREA_SQM = floatPreferencesKey("default_area_sqm")
        private val KEY_INCLUDE_INSTALLATION = booleanPreferencesKey("include_installation")
        private val KEY_INCLUDE_SOIL = booleanPreferencesKey("include_soil_compost")
        private val KEY_INCLUDE_DRAINAGE = booleanPreferencesKey("include_drainage")
        private val KEY_CS_WHATSAPP = stringPreferencesKey("cs_whatsapp_number")
        private val KEY_TENANT_COMPANY = stringPreferencesKey("tenant_company")
        private val KEY_PROPOSAL_SEQ = intPreferencesKey("proposal_sequence")
        // Folder proyek: id proyek aktif (kosong = demo bawaan).
        private val KEY_ACTIVE_PROJECT = stringPreferencesKey("active_project_id")
        // Lane 1: id tenant aktif (kosong = tenant bawaan).
        private val KEY_ACTIVE_TENANT = stringPreferencesKey("active_tenant_id")
        // Login: sesi pengguna (uid kosong = belum login).
        private val KEY_AUTH_UID = stringPreferencesKey("auth_uid")
        private val KEY_AUTH_NAMA = stringPreferencesKey("auth_nama")
        private val KEY_AUTH_EMAIL = stringPreferencesKey("auth_email")
        private val KEY_AUTH_FOTO = stringPreferencesKey("auth_foto")
        private val KEY_AUTH_PROVIDER = stringPreferencesKey("auth_provider")

        fun fromContext(context: Context): UserPrefsRepository =
            UserPrefsRepository(context.snsPrefsDataStore)
    }
}
