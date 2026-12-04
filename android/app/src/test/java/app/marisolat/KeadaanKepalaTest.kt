package app.marisolat

import app.marisolat.ui.KeadaanKepala
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeadaanKepalaTest {
    @Test fun diAtasTiadaKaca() {
        val k = KeadaanKepala()
        assertFalse(k.ditatal("a"))
        assertFalse(k.ditatal(null))
    }

    @Test fun ditatalMenjadiKaca() {
        val k = KeadaanKepala()
        k.lapor("a", true)
        assertTrue(k.ditatal("a"))
    }

    @Test fun kembaliKeAtasTanpaKaca() {
        val k = KeadaanKepala()
        k.lapor("a", true)
        k.lapor("a", false)
        assertFalse(k.ditatal("a"))
    }

    @Test fun setiapTabBerasingan() {
        val k = KeadaanKepala()
        k.lapor("a", true)
        assertTrue(k.ditatal("a"))
        assertFalse(k.ditatal("b"))
        assertFalse(k.ditatal(null))
    }
}
