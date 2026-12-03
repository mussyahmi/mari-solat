package app.marisolat.widget

import app.marisolat.solat.MYT
import app.marisolat.solat.Waktu
import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.binaBulan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class IsiWidgetTest {
    private val bulan = binaBulan(
        javaClass.classLoader!!.getResource("fixtur/solat-SGR01-2026-12.json")!!.readText(),
    )
    private fun hari(d: Int) = bulan.first { it.tarikh == LocalDate.of(2026, 12, d) }
    private fun pada(j: Int, m: Int = 0): Instant =
        LocalDateTime.of(2026, 12, 2, j, m).atZone(MYT).toInstant()

    @Test fun pukul21_subuhEsok() {
        val i = isiWidget(hari(2), hari(3), pada(21, 0))!!
        assertEquals("SUBUH", i.waktu.name)
        assertEquals(hari(3).pada(Waktu.SUBUH), i.masa)
        assertEquals(WAKTU_FARDU, i.hariIni.map { it.first })
        // Selepas Isyak, senarai lima waktu ialah esok: Subuh yang disorot ialah Subuh esok.
        assertEquals(hari(3).pada(Waktu.SUBUH), i.hariIni.first { it.first == Waktu.SUBUH }.second)
        assertEquals(hari(3).pada(Waktu.ISYAK), i.hariIni.last().second)
    }

    @Test fun tengahHari_senaraiHariIni() {
        val i = isiWidget(hari(2), hari(3), pada(12, 0))!!
        assertEquals(hari(2).pada(Waktu.SUBUH), i.hariIni.first().second)
    }

    @Test fun tengahHari_zohor() {
        val i = isiWidget(hari(2), hari(3), pada(12, 0))!!
        assertEquals(Waktu.ZOHOR, i.waktu)
        assertEquals(hari(2).pada(Waktu.ZOHOR), i.masa)
    }

    @Test fun tanpaEsokSelepasIsyak_null() = assertNull(isiWidget(hari(2), null, pada(21, 0)))

    @Test fun sempadanKemas_terdekatDaripadaSempadanDan15Minit() {
        val kini = pada(12, 0)
        val masa = hari(2).pada(Waktu.ZOHOR)
        val jauh = masa.plusSeconds(3600 * 5)
        assertEquals(kini.plusSeconds(15 * 60), masaKemasSeterusnya(kini, jauh))
        val dekat = kini.plusSeconds(60)
        assertEquals(dekat, masaKemasSeterusnya(kini, dekat))
    }

    @Test
    fun teksBaki_unitRingkasSepertiWeb() {
        org.junit.Assert.assertEquals("dalam 1j 5m", teksBaki(java.time.Duration.ofSeconds(3600 + 4 * 60 + 1), "j") { "dalam $it" })
        org.junit.Assert.assertEquals("in 2h", teksBaki(java.time.Duration.ofHours(2), "h") { "in $it" })
        org.junit.Assert.assertEquals("dalam 1m", teksBaki(java.time.Duration.ofSeconds(5), "j") { "dalam $it" })
    }
}
