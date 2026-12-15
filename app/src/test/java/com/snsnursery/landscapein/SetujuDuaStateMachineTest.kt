package com.snsnursery.landscapein

import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.approval.SetujuDuaEvent
import com.snsnursery.landscapein.ui.approval.SetujuDuaState
import com.snsnursery.landscapein.ui.approval.SetujuDuaStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane 4 RED — Satu state machine murni untuk SETUJU-2 (dialog + kartu):
 * coret, jumlah, ganti spesies, kunci peta, estimasi, dan harga pending
 * dihitung di satu reducer tanpa Android.
 */
class SetujuDuaStateMachineTest {

    private val repository = SnsNurseryRepository()

    private fun cocok(id: String, conf: Double = 0.9): IdentifikasiCocok.HasilCocok {
        val plant = repository.getPlantById(id)!!
        return IdentifikasiCocok.HasilCocok(plant = plant, confidence = conf)
    }

    private fun awal(): SetujuDuaState = SetujuDuaState(
        daftar = listOf(cocok("sns-sh-001"), cocok("sns-tr-001")),
        luasSqm = 10f
    )

    @Test
    fun `coret alihkan inklusi lalu kunci peta saat setuju`() {
        var s = awal()
        assertFalse(SetujuDuaStateMachine.petaTerkunci(s))
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.Alihkan(1))
        assertEquals(setOf(1), s.dikecualikan)
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.Alihkan(1))
        assertEquals(emptySet<Int>(), s.dikecualikan)
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.Alihkan(0))
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.Setuju)
        assertTrue(s.disetujui)
        assertTrue(SetujuDuaStateMachine.petaTerkunci(s))
    }

    @Test
    fun `ubah jumlah manual mengalahkan bawaan dan masuk estimasi`() {
        var s = awal()
        assertEquals(1, SetujuDuaStateMachine.jumlahUntuk(s, 0))
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.UbahJumlah(0, 5))
        assertEquals(5, SetujuDuaStateMachine.jumlahUntuk(s, 0))
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.UbahJumlah(0, -3))
        assertEquals("jumlah dijepit minimal 1", 1, SetujuDuaStateMachine.jumlahUntuk(s, 0))
    }

    @Test
    fun `klaster memakai IsiKlaster dari luasSqm kecuali dioverride manual`() {
        val box = IdentifikasiCocok.Bbox(0, 0, 1000, 500)
        val klaster = cocok("sns-gc-001").copy(bbox = box, klaster = true)
        val s = SetujuDuaState(daftar = listOf(klaster), luasSqm = 10f)
        val harap = com.snsnursery.landscapein.ui.ai.IsiKlaster
            .hitungJumlah(box, 10f, klaster.plant.spacingCm)
        assertTrue("klaster box setengah bedeng wajib > 1, dapat $harap", harap > 1)
        assertEquals(harap, SetujuDuaStateMachine.jumlahUntuk(s, 0))
        val manual = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.UbahJumlah(0, 2))
        assertEquals(2, SetujuDuaStateMachine.jumlahUntuk(manual, 0))
    }

    @Test
    fun `ganti spesies menukar baris tanpa mengubah coret baris lain`() {
        var s = awal()
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.Alihkan(1))
        val pengganti = repository.getPlantById("sns-gc-001")!!
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.GantiSpesies(0, pengganti))
        assertEquals("sns-gc-001", s.daftar[0].plant.id)
        assertEquals("sns-tr-001", s.daftar[1].plant.id)
        assertEquals(setOf(1), s.dikecualikan)
    }

    @Test
    fun `estimasi hanya baris aktif dan hargaPending ikut baris pending`() {
        val pending = repository.getPlantById("sns-sh-001")!!
            .copy(id = "ext-pending-9", needsAdminQuote = true, priceIdr = 0L)
        var s = SetujuDuaState(
            daftar = listOf(
                cocok("sns-sh-001"),
                IdentifikasiCocok.HasilCocok(plant = pending, confidence = 0.8)
            )
        )
        assertTrue(SetujuDuaStateMachine.hargaPending(s))
        val hargaSemak = repository.getPlantById("sns-sh-001")!!.priceIdr
        assertEquals(hargaSemak, SetujuDuaStateMachine.estimasi(s))
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.Alihkan(1))
        assertFalse(SetujuDuaStateMachine.hargaPending(s))
        assertEquals(hargaSemak, SetujuDuaStateMachine.estimasi(s))
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.Alihkan(0))
        assertEquals(0L, SetujuDuaStateMachine.estimasi(s))
    }

    @Test
    fun `atur luas mengubah jumlah klaster tanpa sentuh manual`() {
        val box = IdentifikasiCocok.Bbox(0, 0, 1000, 1000)
        val klaster = cocok("sns-gc-001").copy(bbox = box, klaster = true)
        var s = SetujuDuaState(daftar = listOf(klaster), luasSqm = 4f)
        val kecil = SetujuDuaStateMachine.jumlahUntuk(s, 0)
        s = SetujuDuaStateMachine.reduce(s, SetujuDuaEvent.AturLuas(20f))
        assertEquals(20f, s.luasSqm, 0.001f)
        val besar = SetujuDuaStateMachine.jumlahUntuk(s, 0)
        assertTrue("luas 20 wajib beri jumlah >= luas 4 ($kecil vs $besar)", besar >= kecil)
    }
}
