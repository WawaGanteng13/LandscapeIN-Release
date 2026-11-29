package com.snsnursery.landscapein.ai

/**
 * T1-a — kantong diagnostik satu lari identifikasi: respons mentah model,
 * jumlah kandidat terparse, dan satu baris alasan terima/tolak per kandidat.
 * Produksi mengisinya opsional; POCO membaca salinannya via logcat.
 */
class DiagnostikIdentifikasi {
    var responsMentah: String = ""
    var jumlahKandidat: Int = 0
    val baris: MutableList<String> = mutableListOf()
    /** F1-bbox — jumlah box valid pass deteksi (otoritas jumlah engine). */
    var jumlahDeteksi: Int = 0
}
