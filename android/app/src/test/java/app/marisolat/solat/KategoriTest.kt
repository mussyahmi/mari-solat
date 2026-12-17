package app.marisolat.solat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class KategoriTest {
    private val bulan = binaBulan(
        javaClass.classLoader!!.getResource("fixtur/solat-SGR01-2026-12.json")!!.readText(),
    )
    private fun hari(d: Int) = bulan.first { it.tarikh == LocalDate.of(2026, 12, d) }

    @Test
    fun selepasZohor_fadhilatKemudianIkhtiar() {
        val h = hari(2)
        val zohor = h.pada(Waktu.ZOHOR)
        val (k, tamat) = kategoriSemasa(h, zohor.plusSeconds(60), hari(1), hari(3))!!
        assertEquals(Kategori.FADHILAT, k)
        assertEquals(zohor.plus(Duration.ofMinutes(15)), tamat)
        assertEquals(Kategori.IKHTIAR, kategoriSemasa(h, zohor.plus(Duration.ofMinutes(16)), null, null)!!.first)
    }

    @Test
    fun sebelumAsar_karahahDanTahrim() {
        val h = hari(2)
        val asar = h.pada(Waktu.ASAR)
        assertEquals(Kategori.KARAHAH, kategoriSemasa(h, asar.minus(Duration.ofMinutes(10)), null, null)!!.first)
        assertEquals(Kategori.TAHRIM, kategoriSemasa(h, asar.minus(Duration.ofMinutes(2)), null, null)!!.first)
    }

    @Test
    fun antaraSyurukDanZohor_tiadaKategori() {
        val h = hari(2)
        assertNull(kategoriSemasa(h, h.pada(Waktu.SYURUK).plusSeconds(600), null, null))
    }

    @Test
    fun sepertigaMalam_duaPertigaSelepasMaghrib() {
        val h = hari(2)
        val kini = LocalDateTime.of(2026, 12, 2, 21, 0).atZone(MYT).toInstant()
        val j = sepertigaMalam(h, kini, hari(1), hari(3))
        val jumlah = Duration.between(h.pada(Waktu.MAGHRIB), hari(3).pada(Waktu.SUBUH))
        assertEquals(hari(3).pada(Waktu.SUBUH), j.subuh)
        assertEquals(hari(3).pada(Waktu.SUBUH).minus(jumlah.dividedBy(3)), j.dari)
    }
}
