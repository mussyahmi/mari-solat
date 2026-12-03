package app.marisolat.hariini

import app.marisolat.solat.StorWaktu
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.LocalDate

class MuatanTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun fixtur() =
        javaClass.classLoader!!.getResource("fixtur/solat-SGR01-2026-12.json")!!.readText()

    private val jan = """{"zone":"SGR01","year":2027,"month":"JAN","month_number":1,"prayers":[
        {"day":1,"hijri":"1448-07-22","imsak":1798764000,"fajr":1798764600,"syuruk":1798768800,"dhuha":1798770300,"dhuhr":1798790600,"asr":1798802700,"maghrib":1798812000,"isha":1798816400}]}"""

    private val nov = jan.replace("\"year\":2027", "\"year\":2026").replace("\"month_number\":1,", "\"month_number\":11,")
        .replace("\"day\":1,", "\"day\":30,")

    private fun seedDis() = File(tmp.root, "waktu-SGR01-2026-12.json").writeText(fixtur())

    @Test
    fun hariIni_dariCakera_walaupunBulanDepanTiada_danRangkaianTergantung() = runBlocking {
        seedDis()
        // Rangkaian tidak pernah menjawab: kad Hari ini tetap mesti keluar serta-merta.
        val stor = StorWaktu(tmp.root) { _, _, _ -> awaitCancellation() }
        val m = withTimeout(1000) { aliranMuatan(stor, "SGR01", LocalDate.of(2026, 12, 31)).first() }
        assertEquals(LocalDate.of(2026, 12, 31), m.hari!!.tarikh)
        assertNull(m.esok)
    }

    @Test
    fun esok_tiba_kemudian_dipancarSemula() = runBlocking {
        seedDis()
        val buka = CompletableDeferred<Unit>()
        val stor = StorWaktu(tmp.root) { _, _, b -> buka.await(); if (b == 1) jan else fixtur() }
        val semua = mutableListOf<Muatan>()
        val kerja = launch {
            aliranMuatan(stor, "SGR01", LocalDate.of(2026, 12, 31)).toList(semua)
        }
        yield()
        assertEquals(1, semua.size)
        assertNull(semua[0].esok)
        buka.complete(Unit)
        kerja.join()
        assertEquals(2, semua.size)
        assertEquals(LocalDate.of(2027, 1, 1), semua[1].esok!!.tarikh)
    }

    @Test
    fun esok_gagal_luarTalian_kekalSatuPancaran() = runBlocking {
        seedDis()
        val stor = StorWaktu(tmp.root) { _, _, _ -> throw IOException("luar talian") }
        val semua = aliranMuatan(stor, "SGR01", LocalDate.of(2026, 12, 31)).toList()
        assertEquals(1, semua.size)
        assertNotNull(semua[0].hari)
    }

    @Test
    fun hariDipilihTiada_diambilDahulu() = runBlocking {
        seedDis()
        val panggilan = mutableListOf<Int>()
        val stor = StorWaktu(tmp.root) { _, _, b -> panggilan += b; nov }
        // Semalam pada 1hb: bulan lepas tiada di cakera, jadi ditunggu.
        val m = aliranMuatan(stor, "SGR01", LocalDate.of(2026, 11, 30)).first()
        assertEquals(listOf(11), panggilan)
        assertNotNull(m.esok) // 1 Dis dari cakera
    }

    @Test
    fun hariDipilihTiada_gagal_pancarKosong() = runBlocking {
        val stor = StorWaktu(tmp.root) { _, _, _ -> throw IOException() }
        val semua = aliranMuatan(stor, "SGR01", LocalDate.of(2026, 12, 2)).toList()
        assertEquals(listOf(Muatan(null, null)), semua)
    }
}
