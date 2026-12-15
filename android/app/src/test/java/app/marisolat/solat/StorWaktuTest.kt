package app.marisolat.solat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class StorWaktuTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun fixtur() =
        javaClass.classLoader!!.getResource("fixtur/solat-SGR01-2026-12.json")!!.readText()

    private val jan = """{"zone":"SGR01","year":2027,"month":"JAN","month_number":1,"prayers":[
        {"day":1,"hijri":"1448-07-22","imsak":1798764000,"fajr":1798764600,"syuruk":1798768800,"dhuha":1798770300,"dhuhr":1798790600,"asr":1798802700,"maghrib":1798812000,"isha":1798816400}]}"""

    private fun seed(nama: String, isi: String) = File(tmp.root, nama).writeText(isi)

    @Test
    fun hari_dariCakera_tanpaRangkaian() {
        seed("waktu-SGR01-2026-12.json", fixtur())
        val stor = StorWaktu(tmp.root) { _, _, _ -> throw IOException("luar talian") }
        val h = stor.hari("SGR01", LocalDate.of(2026, 12, 2))!!
        assertEquals("05:53", DateTimeFormatter.ofPattern("HH:mm").format(h.pada(Waktu.SUBUH).atZone(MYT)))
        assertNull(stor.hari("SGR01", LocalDate.of(2027, 3, 1)))
    }

    @Test
    fun hari_failRosak_dianggapTiada() {
        seed("waktu-SGR01-2026-12.json", "{rosak")
        val stor = StorWaktu(tmp.root) { _, _, _ -> throw IOException() }
        assertNull(stor.hari("SGR01", LocalDate.of(2026, 12, 2)))
    }

    @Test
    fun segarkan_ambilBulanIniDanDepan() = runBlocking {
        val panggilan = mutableListOf<Triple<String, Int, Int>>()
        val stor = StorWaktu(tmp.root) { z, t, b ->
            panggilan += Triple(z, t, b)
            if (b == 12) fixtur() else jan
        }
        stor.segarkan("SGR01", LocalDate.of(2026, 12, 31))
        assertEquals(listOf(Triple("SGR01", 2026, 12), Triple("SGR01", 2027, 1)), panggilan)
        assertTrue(File(tmp.root, "waktu-SGR01-2027-01.json").exists())
        panggilan.clear()
        stor.segarkan("SGR01", LocalDate.of(2026, 12, 31))
        assertTrue(panggilan.isEmpty())
        stor.segarkan("JHR01", LocalDate.of(2026, 12, 31))
        assertEquals(2, panggilan.size)
    }

    @Test
    fun segarkan_tukarZon_ambilSemulaBulanIni() = runBlocking {
        val panggilan = mutableListOf<String>()
        val stor = StorWaktu(tmp.root) { z, _, b -> panggilan += "$z$b"; if (b == 12) fixtur() else jan }
        stor.segarkan("SGR01", LocalDate.of(2026, 12, 2))
        panggilan.clear()
        stor.segarkan("SGR01", LocalDate.of(2026, 12, 2))
        assertTrue(panggilan.isEmpty())
        // balik ke zon lain kemudian kembali: bulan ini diambil semula
        stor.segarkan("SGR02", LocalDate.of(2026, 12, 2))
        panggilan.clear()
        stor.segarkan("SGR01", LocalDate.of(2026, 12, 2))
        assertEquals(listOf("SGR0112"), panggilan)
    }

    @Test
    fun julat_rentasBulan() {
        seed("waktu-SGR01-2026-12.json", fixtur())
        seed("waktu-SGR01-2027-01.json", jan)
        val stor = StorWaktu(tmp.root) { _, _, _ -> throw IOException() }
        val r = stor.julat("SGR01", LocalDate.of(2026, 12, 31), 2)
        assertEquals(2, r.size)
        assertEquals(LocalDate.of(2027, 1, 1), r[1].tarikh)
    }

    @Test
    fun segarkan_gagalSatu_simpanYangLain() = runBlocking {
        val stor = StorWaktu(tmp.root) { _, _, b -> if (b == 1) throw IOException("gagal") else fixtur() }
        stor.segarkan("SGR01", LocalDate.of(2026, 12, 31))
        assertTrue(File(tmp.root, "waktu-SGR01-2026-12.json").exists())
        assertTrue(!File(tmp.root, "waktu-SGR01-2027-01.json").exists())
    }

    @Test
    fun segarkan_badanTidakSah_tidakDitulis() = runBlocking {
        val stor = StorWaktu(tmp.root) { _, _, b -> if (b == 1) "{bukan json" else fixtur() }
        stor.segarkan("SGR01", LocalDate.of(2026, 12, 31))
        assertTrue(File(tmp.root, "waktu-SGR01-2026-12.json").exists())
        assertTrue(!File(tmp.root, "waktu-SGR01-2027-01.json").exists())
    }

    @Test
    fun segarkan_serentak_tidakBertindih() = runBlocking {
        val aktif = AtomicInteger(0)
        val maks = AtomicInteger(0)
        val stor = StorWaktu(tmp.root) { _, _, b ->
            maks.accumulateAndGet(aktif.incrementAndGet(), ::maxOf)
            delay(20)
            aktif.decrementAndGet()
            if (b == 12) fixtur() else jan
        }
        (1..4).map { async(Dispatchers.Default) { stor.segarkan("SGR01", LocalDate.of(2026, 12, 2)) } }.awaitAll()
        assertEquals(1, maks.get())
        assertTrue(File(tmp.root, "waktu-SGR01-2026-12.json").exists())
        assertTrue(File(tmp.root, "waktu-SGR01-2027-01.json").exists())
        assertTrue(tmp.root.listFiles()!!.none { it.name.endsWith(".tmp") })
    }

    @Test
    fun pastikan_ambilBulanLepasSekaliSahaja() = runBlocking {
        val panggilan = mutableListOf<Int>()
        val stor = StorWaktu(tmp.root) { _, _, b -> panggilan += b; fixtur() }
        assertTrue(stor.pastikan("SGR01", LocalDate.of(2026, 11, 30)))
        assertTrue(File(tmp.root, "waktu-SGR01-2026-11.json").exists())
        assertTrue(stor.pastikan("SGR01", LocalDate.of(2026, 11, 30)))
        assertEquals(listOf(11), panggilan)
    }

    /** Hari ini membaca semula bila waktu zon baharu tiba di latar belakang (selepas Tetapan ditutup). */
    @Test
    fun segarkan_menaikkanDisegarkan() = runBlocking {
        val stor = StorWaktu(tmp.root) { _, _, bulan -> if (bulan == 12) fixtur() else jan }
        assertEquals(0, stor.disegarkan.value)
        stor.segarkan("SGR01", LocalDate.of(2026, 12, 2))
        assertEquals(1, stor.disegarkan.value)
        assertTrue(stor.hari("SGR01", LocalDate.of(2026, 12, 2)) != null)
    }
}
