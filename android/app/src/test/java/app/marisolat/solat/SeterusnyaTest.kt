package app.marisolat.solat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class SeterusnyaTest {
    private val bulan = binaBulan(
        javaClass.classLoader!!.getResource("fixtur/solat-SGR01-2026-12.json")!!.readText(),
    )
    private fun hari(d: Int) = bulan.first { it.tarikh == LocalDate.of(2026, 12, d) }
    private fun pada(j: Int, m: Int = 0): Instant =
        LocalDateTime.of(2026, 12, 2, j, m).atZone(MYT).toInstant()

    @Test
    fun tengahHari_seterusnyaZohor() {
        val s = seterusnya(hari(2), hari(3), pada(12, 0))!!
        assertEquals(Waktu.ZOHOR, s.waktu)
        assertEquals(hari(2).pada(Waktu.ZOHOR), s.masa)
        assertEquals(false, s.esok)
    }

    @Test
    fun selepasIsyak_subuhEsok() {
        val s = seterusnya(hari(2), hari(3), pada(21, 0))!!
        assertEquals(Waktu.SUBUH, s.waktu)
        assertEquals(hari(3).pada(Waktu.SUBUH), s.masa)
        assertEquals(true, s.esok)
    }

    @Test
    fun selepasIsyak_tanpaEsok_null() {
        assertNull(seterusnya(hari(2), null, pada(21, 0)))
    }

    @Test
    fun awalPagi_seterusnyaImsak() {
        assertEquals(Waktu.IMSAK, seterusnya(hari(2), hari(3), pada(3, 0))!!.waktu)
    }

    @Test
    fun formatBaki_ms() {
        assertEquals("1 jam 4 minit 22 saat", formatBaki(Duration.ofSeconds(3862), "ms"))
        assertEquals("5 saat", formatBaki(Duration.ofSeconds(5), "ms"))
        assertEquals("2 jam 0 saat", formatBaki(Duration.ofSeconds(7200), "ms"))
    }

    @Test
    fun formatBaki_en() {
        assertEquals("1 minute 1 second", formatBaki(Duration.ofSeconds(61), "en"))
        assertEquals("1 hour 4 minutes 22 seconds", formatBaki(Duration.ofSeconds(3862), "en"))
        assertEquals("0 seconds", formatBaki(Duration.ofSeconds(-3), "en"))
    }

    @Test
    fun fasa_mengikutWaktuSolat() {
        val h = hari(2)
        assertEquals(Fasa.MALAM, fasaPada(h, pada(3, 0)))
        assertEquals(Fasa.FAJAR, fasaPada(h, h.pada(Waktu.IMSAK).plusSeconds(60)))
        assertEquals(Fasa.SUBUH, fasaPada(h, h.pada(Waktu.SUBUH)))
        assertEquals(Fasa.SYURUK, fasaPada(h, h.pada(Waktu.SYURUK)))
        assertEquals(Fasa.SIANG, fasaPada(h, pada(11, 0)))
        assertEquals(Fasa.PETANG, fasaPada(h, h.pada(Waktu.ASAR)))
        assertEquals(Fasa.MAGHRIB, fasaPada(h, h.pada(Waktu.MAGHRIB)))
        assertEquals(Fasa.MALAM, fasaPada(h, h.pada(Waktu.ISYAK)))
    }
}
