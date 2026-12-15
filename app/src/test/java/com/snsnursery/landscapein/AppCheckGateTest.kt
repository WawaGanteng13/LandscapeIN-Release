package com.snsnursery.landscapein

import com.snsnursery.landscapein.auth.AppCheckGate
import com.snsnursery.landscapein.auth.HasilGateAppCheck
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane 5 RED — App Check enforce: tolak tanpa token valid SEBELUM counter
 * atau AI disentuh.
 *
 * Kontrak: token kosong/null = DITOLAK tanpa memanggil verifier (tanpa
 * bakar jaringan); token palsu = 401; verifier melempar = fail-closed
 * (DITOLAK, bukan lolos).
 */
class AppCheckGateTest {

    @Test
    fun `tanpa token ditolak tanpa panggil verifier`() = runTest {
        var dipanggil = 0
        val hasil = AppCheckGate.periksa(null) { dipanggil++; true }
        assertTrue(hasil is HasilGateAppCheck.Ditolak)
        assertEquals(0, dipanggil)
        assertEquals(401, (hasil as HasilGateAppCheck.Ditolak).kode)
    }

    @Test
    fun `token kosong atau spasi ditolak tanpa panggil verifier`() = runTest {
        for (token in listOf("", "   ")) {
            var dipanggil = 0
            val hasil = AppCheckGate.periksa(token) { dipanggil++; true }
            assertTrue("token '$token' harus ditolak", hasil is HasilGateAppCheck.Ditolak)
            assertEquals(0, dipanggil)
        }
    }

    @Test
    fun `token valid lolos`() = runTest {
        val hasil = AppCheckGate.periksa("token-asli") { it == "token-asli" }
        assertTrue(hasil is HasilGateAppCheck.Lolos)
    }

    @Test
    fun `token palsu ditolak 401`() = runTest {
        val hasil = AppCheckGate.periksa("token-palsu") { false }
        assertTrue(hasil is HasilGateAppCheck.Ditolak)
        assertEquals(401, (hasil as HasilGateAppCheck.Ditolak).kode)
    }

    @Test
    fun `verifier melempar fail-closed ditolak bukan lolos`() = runTest {
        val hasil = AppCheckGate.periksa("token-apa-pun") { throw RuntimeException("jaringan putus") }
        assertTrue(hasil is HasilGateAppCheck.Ditolak)
    }
}
