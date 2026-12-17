package app.marisolat.ilmu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IlmuTest {
    private val ilmu = Ilmu.huraikan(File("src/main/assets/ilmu.json").readText())

    private fun bukanKosong(vararg s: String) = s.forEach { assertTrue("kosong", it.isNotBlank()) }

    @Test fun rukun() {
        val (ms, en) = ilmu.rukun.ms to ilmu.rukun.en
        bukanKosong(ms.tajuk, ms.lede, ms.semua, ms.notaTamaninah, en.tajuk, en.lede, en.semua, en.notaTamaninah)
        assertTrue(ms.senarai.isNotEmpty())
        assertEquals(ms.senarai.size, en.senarai.size)
        (ms.senarai + en.senarai).forEach { bukanKosong(it.name); assertTrue(it.type in setOf("fi'li", "qauli", "qalbi")) }
        assertEquals(ms.senarai.map { it.type }, en.senarai.map { it.type })
    }

    @Test fun syaratWajib() {
        val (ms, en) = ilmu.syaratWajib.ms to ilmu.syaratWajib.en
        bukanKosong(ms.tajuk, ms.lede, ms.tonton, ms.tajukVideo, en.tajuk, en.lede, en.tonton, en.tajukVideo)
        assertTrue(ms.senarai.isNotEmpty())
        assertEquals(ms.senarai.size, en.senarai.size)
        (ms.senarai + en.senarai).forEach { bukanKosong(it.name) }
    }

    @Test fun syaratSah() {
        val (ms, en) = ilmu.syaratSah.ms to ilmu.syaratSah.en
        bukanKosong(ms.tajuk, ms.lede, ms.selepasTajuk, ms.selepasIsi, en.tajuk, en.lede, en.selepasTajuk, en.selepasIsi)
        assertTrue(ms.senarai.isNotEmpty())
        assertEquals(ms.senarai.size, en.senarai.size)
        (ms.senarai + en.senarai).forEach { bukanKosong(it.name, it.desc) }
    }

    @Test fun pembatal() {
        val (ms, en) = ilmu.pembatal.ms to ilmu.pembatal.en
        bukanKosong(ms.tajuk, ms.lede, en.tajuk, en.lede)
        assertTrue(ms.senarai.isNotEmpty())
        assertEquals(ms.senarai.size, en.senarai.size)
        (ms.senarai + en.senarai).forEach { bukanKosong(it) }
    }

    @Test fun strukturSamaDwiBahasa() {
        assertEquals(ilmu.rukun.ms.senarai.map { it.note != null }, ilmu.rukun.en.senarai.map { it.note != null })
        assertEquals(ilmu.syaratWajib.ms.senarai.map { it.note != null }, ilmu.syaratWajib.en.senarai.map { it.note != null })
        assertEquals(ilmu.syaratSah.ms.senarai.map { it.quote != null }, ilmu.syaratSah.en.senarai.map { it.quote != null })
    }

    @Test fun tiadaSengkangPanjang() {
        assertTrue(!File("src/main/assets/ilmu.json").readText().contains('\u2014'))
    }
}
