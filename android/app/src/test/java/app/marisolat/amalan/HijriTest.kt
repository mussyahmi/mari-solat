package app.marisolat.amalan

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HijriTest {
    @Test
    fun ofset_dariApi() {
        val h = Hijri.dariApi("1448-06-22", LocalDate.of(2026, 12, 2))
        assertEquals(22, h.pada("2026-12-02")?.third)
    }
}
