package app.marisolat.azan

import app.marisolat.solat.Waktu
import app.marisolat.tetapan.Tetapan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class PelanDPTest {
    private val t = Tetapan(zon = "SGR01", azanAktif = true, azanWaktu = setOf(Waktu.SUBUH, Waktu.ISYAK), bahasa = "en")
    private val pelan = listOf(
        Penggera(1, Instant.parse("2026-12-03T21:53:00Z"), Waktu.SUBUH, false, Instant.parse("2026-12-04T05:10:00Z")),
        Penggera(2, Instant.parse("2026-12-04T12:20:00Z"), Waktu.ISYAK, false, Instant.parse("2026-12-04T21:54:00Z")),
        Penggera(ID_PERINGATAN_AKHIR, Instant.parse("2026-12-04T12:50:00Z"), null, true),
    )

    @Test fun pusingan_kodNyahkod_sama() {
        val p = nyahkodPelan(kodPelan(pelanDP(t, pelan)))!!
        assertEquals(pelan, p.senaraiPenggera())
        val t2 = p.tetapan()
        assertEquals("en", t2.bahasa)
        assertEquals(true, t2.azanAktif)
        assertEquals(setOf(Waktu.SUBUH, Waktu.ISYAK), t2.azanWaktu)
    }

    @Test fun pelanKosong_azanMati() {
        val p = nyahkodPelan(kodPelan(pelanDP(t.copy(azanAktif = false), emptyList())))!!
        assertFalse(p.tetapan().azanAktif)
        assertEquals(emptyList<Penggera>(), p.senaraiPenggera())
    }

    @Test fun rosak_null() = assertNull(nyahkodPelan("{bukan json"))

    @Test fun waktuTidakDikenali_dibuang() {
        val p = PelanDP(penggera = listOf(PenggeraDP(5, 0L, "BUKAN"), PenggeraDP(6, 0L, "ASAR")))
        assertEquals(listOf(6), p.senaraiPenggera().map { it.id })
    }
}
