package app.marisolat.kandungan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ApaBaruTest {
    private val terbungkus = muatApaBaru(File("src/main/assets/changelog.json").readText())

    @Test fun senaraiTerbungkusDimuat() {
        assertTrue(terbungkus.isNotEmpty())
        terbungkus.forEach { assertTrue(it.versi.isNotBlank()); assertTrue(it.tarikh.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) }
    }

    @Test fun entriHanyaPembaikanTanpaPerubahan() {
        val e = muatApaBaru("""{"entri":[{"versi":"2.6.1","tarikh":"2026-12-21",
            "perubahan":{"ms":[],"en":[]},"baiki":{"ms":["a"],"en":["b"]}}]}""").single()
        assertTrue(e.perubahan.untuk("ms").isEmpty())
        assertEquals(listOf("a"), e.baiki.untuk("ms"))
        assertEquals(listOf("b"), e.baiki.untuk("en"))
    }

    @Test fun baikiDanTajukBolehTiada() {
        val e = muatApaBaru("""{"entri":[{"versi":"1.0.0","tarikh":"2026-01-02",
            "perubahan":{"ms":["x"],"en":["y"]}}]}""").single()
        assertTrue(e.baiki.untuk("en").isEmpty())
        assertNull(e.tajuk)
        assertEquals(listOf("y"), e.perubahan.untuk("en"))
    }

    @Test fun tajukDwibahasa() {
        val e = muatApaBaru("""{"entri":[{"versi":"2.0.0","tarikh":"2026-10-31","tajuk":{"ms":"T","en":"U"},
            "perubahan":{"ms":[],"en":[]}}]}""").single()
        assertEquals("U", e.tajuk?.untuk("en"))
    }

    @Test fun entriRosakDilangkauSahaja() {
        val s = muatApaBaru("""{"entri":[{"versi":1,"tarikh":"2026-01-02"},{"versi":"","tarikh":"2026-01-02"},
            {"versi":"2.0.0","tarikh":"2026-01-03","perubahan":{"ms":["a"],"en":["b"]}}]}""")
        assertEquals(listOf("2.0.0"), s.map { it.versi })
    }

    @Test(expected = Exception::class) fun failRosakMelontar() { muatApaBaru("bukan json") }

    @Test fun halamanLima() {
        val s = (1..12).map { Entri(versi = "$it") }
        assertEquals(3, jumlahHalaman(s.size))
        assertEquals((1..5).map { "$it" }, halaman(s, 1).map { it.versi })
        assertEquals((11..12).map { "$it" }, halaman(s, 3).map { it.versi })
        // Di luar julat dikepit, tidak melontar.
        assertEquals(halaman(s, 3), halaman(s, 99))
        assertEquals(halaman(s, 1), halaman(s, -4))
        assertEquals(1, jumlahHalaman(0))
        assertTrue(halaman(emptyList(), 1).isEmpty())
    }

    @Test fun tarikhDenganNamaBulan() {
        val bulan = listOf("Januari", "Februari", "Mac", "April", "Mei", "Jun", "Julai", "Ogos", "September", "Oktober", "November", "Disember")
        assertEquals("21 Disember 2026", formatTarikh("2026-12-21", bulan))
        assertEquals("2 Januari 2026", formatTarikh("2026-01-02", bulan))
        assertEquals("rosak", formatTarikh("rosak", bulan))
    }
}
