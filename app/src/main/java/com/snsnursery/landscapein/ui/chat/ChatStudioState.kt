package com.snsnursery.landscapein.ui.chat

/**
 * Status chat studio alur LandscapeIN (ganti alur render-dulu).
 *
 * Enam langkah acuan: komposer, render, setuju atau revisi, kebutuhan,
 * kanvas 2.5D, penawaran lalu WA. Status ini murni Kotlin, tanpa Android,
 * agar mudah diuji di JVM. Bahasa Indonesia, tanpa em-dash.
 */
enum class FaseChat {
    /** Belum kirim, menunggu foto dan keinginan. */
    DIAM,

    /** Render berjalan, gelembung AI menampilkan status muat. */
    MEMUAT,

    /** Render berhasil, gelembung AI menampilkan foto hasil. */
    HASIL,

    /** Render gagal, gelembung AI menampilkan galat dan Coba lagi. */
    GAGAL,

    /** Kuota habis, gelembung AI menampilkan pesan kuota. */
    KUOTA_HABIS,

    /** Pengguna menekan Setuju, panel kebutuhan tampil. */
    DISETUJUI
}

/**
 * Satu baris kebutuhan read-only untuk panel chat.
 * Berisi jenis tanaman dan jumlah dari palet template x luas efektif.
 */
data class KebutuhanChat(
    val plantId: String,
    val namaUmum: String,
    val jumlah: Int
)

/**
 * State chat yang bisa diuji tanpa Compose.
 * Aturan kirim: foto wajib ada dan keinginan minimal 3 huruf.
 */
data class ChatStudioState(
    val fase: FaseChat = FaseChat.DIAM,
    val keinginan: String = "",
    val fotoAda: Boolean = false,
    val pesanGalat: String? = null,
    val kebutuhan: List<KebutuhanChat> = emptyList(),
    val disetujui: Boolean = false
) {
    /** Tombol Buat Taman aktif hanya bila foto ada dan keinginan cukup. */
    fun bisaKirim(): Boolean = fotoAda && keinginan.trim().length >= 3

    /** Transisi kirim ke muat, dipakai uji kirim lalu muat. */
    fun mulaiKirim(): ChatStudioState {
        require(bisaKirim()) { "Foto dan keinginan wajib ada sebelum kirim." }
        return copy(fase = FaseChat.MEMUAT, pesanGalat = null)
    }

    /** Render berhasil, simpan kebutuhan untuk panel read-only. */
    fun selesaiHasil(kebutuhanBaru: List<KebutuhanChat>): ChatStudioState =
        copy(fase = FaseChat.HASIL, kebutuhan = kebutuhanBaru, pesanGalat = null)

    /** Render gagal dengan pesan yang layak tampil. */
    fun selesaiGagal(pesan: String): ChatStudioState =
        copy(fase = FaseChat.GAGAL, pesanGalat = pesan)

    /** Kuota habis, tanpa tombol render ulang. */
    fun selesaiKuota(): ChatStudioState =
        copy(
            fase = FaseChat.KUOTA_HABIS,
            pesanGalat = "Kuota pratinjau habis. Coba lagi besok atau hubungi admin SNS Nursery."
        )

    /** Setuju membuka panel kebutuhan read-only. */
    fun setuju(): ChatStudioState {
        require(fase == FaseChat.HASIL) { "Setuju hanya dari hasil render." }
        return copy(fase = FaseChat.DISETUJUI, disetujui = true)
    }
}
