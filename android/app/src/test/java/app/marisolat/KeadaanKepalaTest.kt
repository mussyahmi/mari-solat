package app.marisolat

import app.marisolat.ui.KeadaanKepala
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeadaanKepalaTest {
    @Test fun diAtasTiadaKaca() {
        val k = KeadaanKepala { "a" }
        assertFalse(k.ditatal("a"))
        assertFalse(k.ditatal(null))
    }

    @Test fun menatalKeBawahMenjadiKaca() {
        val k = KeadaanKepala { "a" }
        k.tatal("a", -10f, 0f)
        assertTrue(k.ditatal("a"))
    }

    @Test fun kembaliKeAtasTanpaKaca() {
        val k = KeadaanKepala { "a" }
        k.tatal("a", -40f, 0f)
        k.tatal("a", 25f, 0f)
        assertTrue(k.ditatal("a"))
        k.tatal("a", 15f, 0f)
        assertFalse(k.ditatal("a"))
    }

    @Test fun tarikanDiAtasMengepitKeSifar() {
        val k = KeadaanKepala { "a" }
        k.tatal("a", -300f, 0f)
        // Kandungan memendek: anggaran masih positif, tetapi baki tarikan bermakna sudah di atas.
        k.tatal("a", 0f, 12f)
        assertFalse(k.ditatal("a"))
    }

    @Test fun setiapTabBerasingan() {
        val k = KeadaanKepala { "a" }
        k.tatal("a", -100f, 0f)
        assertTrue(k.ditatal("a"))
        assertFalse(k.ditatal("b"))
    }
}
