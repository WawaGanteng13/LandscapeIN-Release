package com.snsnursery.landscapein.ui.ai

import com.snsnursery.landscapein.ai.render.RenderStyleTemplates

/**
 * Fase A: ikut-referensi.
 *
 * Bila foto referensi terpasang dan pengguna tak memilih template, status
 * tampil sebagai "mengikuti foto referensi" - tanpa default minimalis
 * diam-diam. Galeri template tetap eksplisit dan opsional.
 *
 * Murni Kotlin/JVM: tanpa Android, tanpa jaringan, tanpa kunci.
 */
object IkutReferensi {

    /** Status jujur saat render mengikuti foto referensi. Tanpa em-dash. */
    const val TEKS_STATUS_IKUT = "mengikuti foto referensi"

    /** Mode render efektif dari kombinasi referensi + pilihan template. */
    sealed interface ModeRender {
        /** Render mengikuti foto referensi (tanpa template eksplisit). */
        data object IkutReferensi : ModeRender

        /** Render memakai template eksplisit pilihan pengguna. */
        data class Template(val templateId: String) : ModeRender

        /** Belum bisa render: tanpa referensi dan tanpa template. */
        data object BelumPilih : ModeRender
    }

    /**
     * Tentukan mode render: template eksplisit menang; bila kosong dan
     * referensi terpasang maka ikut-referensi; bila keduanya kosong maka
     * belum-pilih (bukan default diam-diam ke gaya mana pun).
     */
    fun tentukanMode(referensiTerpasang: Boolean, templateDipilihId: String?): ModeRender =
        if (!templateDipilihId.isNullOrBlank()) {
            ModeRender.Template(templateDipilihId)
        } else if (referensiTerpasang) {
            ModeRender.IkutReferensi
        } else {
            ModeRender.BelumPilih
        }

    /**
     * Id template efektif dari mode: eksplisit menang, ikut-referensi ke
     * id ikut-referensi, belum-pilih ke default (null bila tanpa default).
     * Default tidak ditulis ke state pilihan agar ikut-referensi tak rusak.
     */
    fun idEfektif(mode: ModeRender, defaultTemplateId: String?): String? = when (mode) {
        is ModeRender.Template -> mode.templateId
        is ModeRender.IkutReferensi -> RenderStyleTemplates.ID_IKUT_REFERENSI
        is ModeRender.BelumPilih -> defaultTemplateId
    }

    /**
     * Status tampilan di layar Render: teks "mengikuti foto referensi" hanya
     * bila referensi terpasang dan template kosong; else null (pemanggil
     * menampilkan label template atau ajakan memilih).
     */
    fun statusTampilan(referensiTerpasang: Boolean, templateDipilihId: String?): String? =
        if (referensiTerpasang && templateDipilihId.isNullOrBlank()) TEKS_STATUS_IKUT else null

    /**
     * Petunjuk tombol primer Render Taman. Tanpa em-dash.
     *
     * @param namaTemplate nama gaya terpilih bila ada (mis. "Minimalis").
     */
    fun teksHintPrimer(
        fotoTerpasang: Boolean,
        referensiTerpasang: Boolean,
        templateDipilihId: String?,
        namaTemplate: String? = null,
        namaDefault: String? = null,
    ): String {
        if (!fotoTerpasang) {
            return "Tambahkan foto lahan lewat tombol tambah di bawah."
        }
        return when (val mode = tentukanMode(referensiTerpasang, templateDipilihId)) {
            is ModeRender.IkutReferensi ->
                "Mengikuti foto referensi. Ketuk untuk pratinjau render."
            is ModeRender.Template ->
                "Gaya: ${namaTemplate ?: mode.templateId}. Ketuk untuk pratinjau render."
            is ModeRender.BelumPilih ->
                if (namaDefault != null) {
                    "Gaya: $namaDefault (otomatis). Ketuk untuk pratinjau render."
                } else {
                    "Pilih gaya atau pasang foto referensi, lalu ketuk render."
                }
        }
    }
}
