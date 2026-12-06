package app.marisolat.azan

import app.marisolat.solat.Waktu
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZonedDateTime
import java.time.ZoneId

class TeksAzanTest {
    private val masa = ZonedDateTime.of(2026, 12, 6, 13, 7, 0, 0, ZoneId.of("Asia/Kuala_Lumpur")).toInstant()

    @Test fun tajukDenganMasa() {
        assertEquals("Waktu Zohor · 1:07 PM", tajukAzan(Waktu.ZOHOR, masa, "ms"))
        assertEquals("Zohor time · 1:07 PM", tajukAzan(Waktu.ZOHOR, masa, "en"))
        assertEquals("Waktu Zohor", tajukAzan(Waktu.ZOHOR, null, "ms"))
    }

    @Test fun isiDenganZon() {
        assertEquals("Sudah masuk waktu Zohor bagi Sepang.", isiAzan(Waktu.ZOHOR, "Sepang", "ms"))
        assertEquals("It is now time for Zohor in Sepang.", isiAzan(Waktu.ZOHOR, "Sepang", "en"))
        assertEquals("Sudah masuk waktu Zohor.", isiAzan(Waktu.ZOHOR, null, "ms"))
        assertEquals("It is now time for Zohor.", isiAzan(Waktu.ZOHOR, "  ", "en"))
    }
}
