package app.marisolat.kandungan

import app.marisolat.tetapan.PRIVASI_BERKUAT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DasarPrivasiTest {
    private val dasar = muatDasarPrivasi(File("src/main/assets/privasi.json").readText())

    @Test fun berkuatSamaDenganPemalarNotis() = assertEquals(PRIVASI_BERKUAT, dasar.berkuat)

    @Test fun emelAda() = assertTrue(dasar.emel.contains("@"))

    @Test fun enamBahagianDwibahasa() {
        for (b in listOf("ms", "en")) {
            val t = dasar.untuk(b)
            assertEquals(6, t.bahagian.size)
            assertTrue(t.tajuk.isNotBlank() && t.lede.isNotBlank() && t.pengenalan.isNotBlank())
            assertTrue(t.hubungi.isNotBlank() && t.hubungiIsi.isNotBlank())
            t.bahagian.forEach { assertTrue(it.tajuk.isNotBlank() && it.titik.isNotEmpty()) }
        }
    }
}
