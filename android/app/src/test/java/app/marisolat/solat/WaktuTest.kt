package app.marisolat.solat

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.TimeZone

class WaktuTest {
    private val asalTz = TimeZone.getDefault()
    private val fmt = DateTimeFormatter.ofPattern("HH:mm")

    @After
    fun pulih() = TimeZone.setDefault(asalTz)

    private fun fixtur() =
        javaClass.classLoader!!.getResource("fixtur/solat-SGR01-2026-12.json")!!.readText()

    private fun jam(h: WaktuHari, w: Waktu) = fmt.format(h.pada(w).atZone(MYT))

    @Test
    fun binaBulan_SGR01_2Dis2026_samaDenganWeb() {
        val hari = binaBulan(fixtur())
        assertEquals(31, hari.size)
        val d = hari.first { it.tarikh == LocalDate.of(2026, 12, 2) }
        assertEquals("05:43", jam(d, Waktu.IMSAK))
        assertEquals("05:53", jam(d, Waktu.SUBUH))
        assertEquals("07:02", jam(d, Waktu.SYURUK))
        assertEquals("07:25", jam(d, Waktu.DHUHA))
        assertEquals("13:05", jam(d, Waktu.ZOHOR))
        assertEquals("16:28", jam(d, Waktu.ASAR))
        assertEquals("19:03", jam(d, Waktu.MAGHRIB))
        assertEquals("20:17", jam(d, Waktu.ISYAK))
        assertEquals("1448-06-22", d.hijri)
    }

    @Test
    fun binaBulan_takBergantungZonMasaPeranti() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"))
        val d = binaBulan(fixtur())[1]
        assertEquals("05:53", jam(d, Waktu.SUBUH))
        assertEquals(LocalDate.of(2026, 12, 2), d.tarikh)
    }
}
