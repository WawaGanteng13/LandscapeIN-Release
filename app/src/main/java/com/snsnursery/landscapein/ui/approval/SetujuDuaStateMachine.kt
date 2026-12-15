package com.snsnursery.landscapein.ui.approval

import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.ai.IsiKlaster

/**
 * Lane 4: satu state machine murni untuk persetujuan SETUJU-2 (dipakai
 * dialog pra-kanvas dan kartu inline chat). Coret, jumlah, ganti spesies,
 * kunci peta, estimasi, dan harga pending dihitung di satu reducer tanpa
 * Android, tanpa jaringan.
 *
 * Semua string memakai tanda hubung biasa (-) dan tanpa em-dash.
 */
data class SetujuDuaState(
    val daftar: List<IdentifikasiCocok.HasilCocok> = emptyList(),
    val dikecualikan: Set<Int> = emptySet(),
    val jumlahManual: Map<Int, Int> = emptyMap(),
    val luasSqm: Float = 0f,
    val disetujui: Boolean = false
)

sealed interface SetujuDuaEvent {
    data class Alihkan(val indeks: Int) : SetujuDuaEvent
    data class UbahJumlah(val indeks: Int, val jumlah: Int) : SetujuDuaEvent
    data class GantiSpesies(val indeks: Int, val pengganti: PlantItem) : SetujuDuaEvent
    data class AturLuas(val luasSqm: Float) : SetujuDuaEvent
    data object Setuju : SetujuDuaEvent
    data object BukaKembali : SetujuDuaEvent
}

object SetujuDuaStateMachine {

    /** Batas jumlah manual per baris, sama seperti perilaku U5 lama (1..99). */
    const val JUMLAH_MIN = 1
    const val JUMLAH_MAKS = 99

    fun reduce(state: SetujuDuaState, event: SetujuDuaEvent): SetujuDuaState = when (event) {
        is SetujuDuaEvent.Alihkan -> {
            val kecuali = state.dikecualikan.toMutableSet()
            if (!kecuali.add(event.indeks)) kecuali.remove(event.indeks)
            state.copy(dikecualikan = kecuali)
        }
        is SetujuDuaEvent.UbahJumlah -> state.copy(
            jumlahManual = state.jumlahManual +
                (event.indeks to event.jumlah.coerceIn(JUMLAH_MIN, JUMLAH_MAKS))
        )
        is SetujuDuaEvent.GantiSpesies -> {
            if (event.indeks !in state.daftar.indices) state
            else {
                val daftar = state.daftar.toMutableList()
                val lama = daftar[event.indeks]
                daftar[event.indeks] = lama.copy(plant = event.pengganti)
                state.copy(daftar = daftar)
            }
        }
        is SetujuDuaEvent.AturLuas -> state.copy(luasSqm = event.luasSqm)
        SetujuDuaEvent.Setuju -> state.copy(disetujui = true)
        SetujuDuaEvent.BukaKembali -> state.copy(disetujui = false)
    }

    /**
     * Jumlah unit baris: manual menang bila ada; baris klaster memakai
     * [IsiKlaster.hitungJumlah] dari luas; selain itu 1.
     */
    fun jumlahUntuk(state: SetujuDuaState, indeks: Int): Int {
        state.jumlahManual[indeks]?.let { return it }
        val baris = state.daftar.getOrNull(indeks) ?: return 1
        return if (baris.klaster && baris.bbox != null && state.luasSqm > 0f) {
            IsiKlaster.hitungJumlah(baris.bbox, state.luasSqm, baris.plant.spacingCm)
        } else {
            1
        }
    }

    /** Estimasi total baris tersertakan (pending menyumbang 0, tetap dihitung). */
    fun estimasi(state: SetujuDuaState): Long =
        state.daftar.indices
            .filter { it !in state.dikecualikan }
            .sumOf { i -> state.daftar[i].plant.priceIdr * jumlahUntuk(state, i) }

    /** True bila ada baris tersertakan yang harganya menunggu admin. */
    fun hargaPending(state: SetujuDuaState): Boolean =
        state.daftar.indices
            .filter { it !in state.dikecualikan }
            .any { i ->
                val plant = state.daftar[i].plant
                plant.needsAdminQuote || plant.priceIdr <= 0L
            }

    /** Peta id -> jumlah terkunci untuk kanvas/RAB (satu sumber kebenaran). */
    fun petaJumlah(state: SetujuDuaState): Map<String, Int> {
        val jumlah = mutableMapOf<String, Int>()
        state.daftar.forEachIndexed { i, h ->
            if (i !in state.dikecualikan) {
                val n = jumlahUntuk(state, i)
                jumlah[h.plant.id] = (jumlah[h.plant.id] ?: 0) + n
            }
        }
        return jumlah
    }

    /** True setelah Setuju: peta terkunci, kanvas boleh dibuka. */
    fun petaTerkunci(state: SetujuDuaState): Boolean = state.disetujui
}
