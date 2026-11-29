package com.snsnursery.landscapein.ui.ar

/**
 * G4 — Logika murni ketersediaan AR (tanpa dependensi ARCore/SceneView agar bisa diuji JVM).
 *
 * Alur di layar: `ArCoreApk.getInstance().checkAvailability(context)` menghasilkan status
 * [ArSupportStatus] (dipetakan dari `Availability.isSupported` / `isTransient`), lalu
 * [ArAvailabilityMapper.decide] menentukan apakah layar AR nyata dibuka atau degradasi
 * mulus ke kanvas 2.5D foto (perilaku lama yang sudah bagus).
 */
enum class ArSupportStatus {
    /** Perangkat + Play Services for AR siap → buka ARSceneView. */
    SUPPORTED,

    /** Pemeriksaan masih berjalan (UNKNOWN_CHECKING/TIMED_OUT) → tampilkan loading, coba lagi. */
    TRANSIENT_CHECKING,

    /** Tak mampu / tak terinstal / error → degradasi mulus ke kanvas 2.5D foto. */
    UNSUPPORTED,
}

/** Keputusan mode tampilan AR. */
sealed interface ArModeDecision {
    /** Buka ARSceneView nyata (plane detection + anchors + depth + light estimation). */
    data object UseArScene : ArModeDecision

    /** Tetap di kanvas 2.5D foto; [reason] ditampilkan sebagai penjelasan singkat. */
    data class FallbackPhotoCanvas(val reason: ArFallbackReason) : ArModeDecision

    /** Pemeriksaan ARCore belum final; tampilkan status memuat, bukan error. */
    data object CheckingAvailability : ArModeDecision
}

/** Alasan degradasi ke kanvas 2.5D (untuk pesan UI, bukan untuk logika bisnis lain). */
enum class ArFallbackReason {
    /** ARCore tidak didukung perangkat / dinonaktifkan. */
    NOT_SUPPORTED,

    /** Play Services for AR belum terinstal / perlu update, pengguna menolak memasang. */
    NOT_INSTALLED,

    /** Izin kamera ditolak, atau sesi AR gagal dibuat. */
    SESSION_UNAVAILABLE,
}

object ArAvailabilityMapper {

    /**
     * Petakan flag ARCore (`Availability.isSupported`, `Availability.isTransient`)
     * ke status internal. Aturan: transient selalu didahulukan (cek ulang),
     * lalu supported, sisanya unsupported.
     */
    fun fromArCoreFlags(isSupported: Boolean, isTransient: Boolean): ArSupportStatus =
        when {
            isTransient -> ArSupportStatus.TRANSIENT_CHECKING
            isSupported -> ArSupportStatus.SUPPORTED
            else -> ArSupportStatus.UNSUPPORTED
        }

    /** Keputusan mode dari status ketersediaan. */
    fun decide(status: ArSupportStatus): ArModeDecision = when (status) {
        ArSupportStatus.SUPPORTED -> ArModeDecision.UseArScene
        ArSupportStatus.TRANSIENT_CHECKING -> ArModeDecision.CheckingAvailability
        ArSupportStatus.UNSUPPORTED ->
            ArModeDecision.FallbackPhotoCanvas(ArFallbackReason.NOT_SUPPORTED)
    }

    /** Keputusan mode saat instalasi ARCore kurang (pengguna menolak update). */
    fun decideNotInstalled(): ArModeDecision =
        ArModeDecision.FallbackPhotoCanvas(ArFallbackReason.NOT_INSTALLED)

    /** Keputusan mode saat sesi AR gagal dibuat (mis. izin kamera ditolak). */
    fun decideSessionFailed(): ArModeDecision =
        ArModeDecision.FallbackPhotoCanvas(ArFallbackReason.SESSION_UNAVAILABLE)

    /** Apakah tombol/layar AR boleh ditawarkan pada status ini. */
    fun shouldOfferAr(status: ArSupportStatus): Boolean = status == ArSupportStatus.SUPPORTED
}
