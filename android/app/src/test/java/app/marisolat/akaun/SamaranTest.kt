package app.marisolat.akaun

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class SamaranTest {
    @Test fun senaraiLengkap() {
        assertEquals(30, SIFAT_SAMARAN.size)
        assertEquals(30, NAMA_SAMARAN.size)
        assertEquals(30, SIFAT_SAMARAN.toSet().size)
        assertEquals(30, NAMA_SAMARAN.toSet().size)
    }

    @Test fun janaKataNamaDanKataSifat() {
        repeat(200) {
            val s = janaSamaran(Random(it))
            assertTrue(NAMA_SAMARAN.any { n -> s.startsWith(n) && s.removePrefix(n) in SIFAT_SAMARAN })
        }
    }

    @Test fun calonBebasLangkauYangDiambil() = runBlocking {
        var panggilan = 0
        val c = calonBebas(Random(1)) { panggilan++ < 3 }
        assertEquals(4, panggilan)
        assertTrue(c.isNotBlank())
    }

    @Test fun calonBebasHadPercubaan() = runBlocking {
        var panggilan = 0
        val c = calonBebas(Random(2), cuba = 15) { panggilan++; true }
        assertEquals(15, panggilan)
        assertTrue(c.isNotBlank())
    }

    @Test fun kunciBulan() {
        assertEquals("2026-12", kunciBulanIni(LocalDate.of(2026, 12, 6)))
        assertEquals("2026-01", kunciBulanIni(LocalDate.of(2026, 1, 31)))
    }

    @Test fun kunciBulanCabaranSamaDiMalaysia() {
        val kl = java.time.ZoneId.of("Asia/Kuala_Lumpur")
        val t = java.time.ZonedDateTime.of(2026, 12, 6, 12, 0, 0, 0, kl).toInstant()
        assertEquals(listOf("2026-12"), kunciBulanCabaran(t, kl))
    }

    @Test fun kunciBulanCabaranSempadanBulan() {
        // 31 Dis 20:00 di London = 1 Jan 04:00 di Malaysia: kedua-dua bulan diperiksa.
        val london = java.time.ZoneId.of("Europe/London")
        val t = java.time.ZonedDateTime.of(2026, 12, 31, 20, 0, 0, 0, london).toInstant()
        assertEquals(listOf("2026-12", "2027-01"), kunciBulanCabaran(t, london))
    }
}
