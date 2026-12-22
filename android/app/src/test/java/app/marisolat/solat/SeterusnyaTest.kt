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
    fun selepasIsyak_tanpaEsok_subuhHariIniTambahSehari() {
        val s = seterusnya(hari(2), null, pada(21, 0))
        assertEquals(Waktu.SUBUH, s.waktu)
        assertEquals(hari(2).pada(Waktu.SUBUH).plus(Duration.ofDays(1)), s.masa)
        assertEquals(true, s.esok)
    }

    @Test
    fun awalPagi_seterusnyaSubuh_bukanImsak() {
        // Sama dengan web: Imsak dan Dhuha tidak dikira detik.
        assertEquals(Waktu.SUBUH, seterusnya(hari(2), hari(3), pada(3, 0))!!.waktu)
    }

    @Test
    fun selepasSyuruk_seterusnyaZohor_bukanDhuha() {
        val syuruk = hari(2).pada(Waktu.SYURUK).plusSeconds(60)
        assertEquals(Waktu.ZOHOR, seterusnya(hari(2), hari(3), syuruk)!!.waktu)
    }

    @Test
    fun formatBakiRingkas_sepertiWeb() {
        assertEquals("1j 4m 22s", formatBakiRingkas(Duration.ofSeconds(3862), "j", "sebentar lagi"))
        assertEquals("1h 0m 05s", formatBakiRingkas(Duration.ofSeconds(3605), "h", "any moment"))
        assertEquals("4m 02s", formatBakiRingkas(Duration.ofSeconds(242), "j", "sebentar lagi"))
        assertEquals("5s", formatBakiRingkas(Duration.ofSeconds(5), "j", "sebentar lagi"))
        assertEquals("sebentar lagi", formatBakiRingkas(Duration.ofMillis(400), "j", "sebentar lagi"))
        assertEquals("any moment", formatBakiRingkas(Duration.ofSeconds(-3), "h", "any moment"))
    }

    @Test
    fun formatJamMinit_minitDibundarKeAtas() {
        assertEquals("1j 5m", formatJamMinit(Duration.ofSeconds(3601 + 4 * 60), "j"))
        assertEquals("12m", formatJamMinit(Duration.ofSeconds(11 * 60 + 1), "h"))
        assertEquals("2h", formatJamMinit(Duration.ofSeconds(2 * 3600 - 10), "h"))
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
