package com.snsnursery.landscapein.ui.session

/**
 * Picker-consume: resolusi URI tampil foto lahan (murni, teruji JVM).
 *
 * Urutan: salinan milik aplikasi (file://) didahulukan bila [salinanAda],
 * fallback URI picker mentah sesi berjalan, terakhir mock per
 * [backgroundType]. Tanpa Context agar bisa dipakai uji JVM; pemanggil
 * Compose menentukan [salinanAda] via FotoProyekStore.keFile.
 */
object FotoLahanResolve {

    fun pilihUriTampil(
        fotoLahanPath: String?,
        customImageUri: String?,
        backgroundType: String,
        salinanAda: Boolean
    ): String {
        if (salinanAda && !fotoLahanPath.isNullOrBlank()) {
            return "file://salinan/$fotoLahanPath"
        }
        if (!customImageUri.isNullOrBlank()) return customImageUri
        return "content://landscapein.mock/lahan/$backgroundType"
    }
}
