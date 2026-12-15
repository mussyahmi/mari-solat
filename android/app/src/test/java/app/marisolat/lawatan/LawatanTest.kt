package app.marisolat.lawatan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LawatanTest {
    @Test fun perluRekodBilaBelumPernahAtauHariBerbeza() {
        assertTrue(perluRekod(null, "2026-12-15"))
        assertTrue(perluRekod("2026-12-14", "2026-12-15"))
        assertFalse(perluRekod("2026-12-15", "2026-12-15"))
    }

    @Test fun kunciTarikhFormatTetap() {
        assertEquals("2026-01-05", kunciTarikh(LocalDate.of(2026, 1, 5)))
    }

    @Test fun uaBiasa() {
        assertEquals(
            "MariSolat android 2.1.3; Google Pixel 8; Android 15",
            binaUa("2.1.3", "Google", "Pixel 8", "15"),
        )
    }

    @Test fun uaTidakGandakanPengeluar() {
        assertEquals(
            "MariSolat android 1.0; samsung SM-S918B; Android 14",
            binaUa("1.0", "samsung", "samsung SM-S918B", "14"),
        )
    }

    @Test fun uaDihadkan400() {
        assertEquals(400, binaUa("1", "A", "B".repeat(1000), "1").length)
    }

    @Test fun penjagaHanyaBenarkanSatu() {
        val p = PenjagaSekali()
        assertTrue(p.cuba())
        assertFalse(p.cuba())
        p.lepas()
        assertTrue(p.cuba())
    }
}
