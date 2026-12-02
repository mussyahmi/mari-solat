package app.marisolat.azan

import app.marisolat.solat.MYT
import app.marisolat.solat.Waktu
import app.marisolat.solat.binaBulan
import app.marisolat.tetapan.Tetapan
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.TimeZone

class PelanAzanTest {
    private val asalTz = TimeZone.getDefault()
    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    @After
    fun pulih() = TimeZone.setDefault(asalTz)

    private val hari by lazy {
        binaBulan(javaClass.classLoader!!.getResource("fixtur/solat-SGR01-2026-12.json")!!.readText())
    }
    private val kini = LocalDateTime.of(2026, 12, 2, 12, 0).atZone(MYT).toInstant()
    private val aktif = Tetapan(zon = "SGR01", azanAktif = true)

    private fun myt(p: Penggera) = fmt.format(p.masa.atZone(MYT))

    @Test
    fun pelan_hanyaSelepasKini() {
        val pelan = pelanAzan(hari, aktif, kini)
        assertEquals(Waktu.ZOHOR, pelan.first().waktu)
        assertEquals("2026-12-02 13:05", myt(pelan.first()))
        assertFalse(pelan.any {
            it.waktu == Waktu.SUBUH && it.masa.atZone(MYT).toLocalDate() == LocalDate.of(2026, 12, 2)
        })
        assertTrue(pelan.all { it.masa.isAfter(kini) })
    }

    @Test
    fun pelan_7hari() {
        val pelan = pelanAzan(hari, aktif, kini, bilHari = 7)
        val tamat = LocalDateTime.of(2026, 12, 9, 12, 0).atZone(MYT).toInstant()
        val azan = pelan.filter { !it.peringatanAkhir }
        assertEquals(35, azan.size)
        assertEquals(1, pelan.count { it.peringatanAkhir })
        assertTrue(azan.all { it.masa.isBefore(tamat) })
        assertEquals(36, pelan.map { it.id }.toSet().size)
    }

    @Test
    fun pelan_hormatPilihan() {
        val pelan = pelanAzan(hari, aktif.copy(azanWaktu = setOf(Waktu.SUBUH)), kini)
        val azan = pelan.filter { !it.peringatanAkhir }
        assertEquals(7, azan.size)
        assertTrue(azan.all { it.waktu == Waktu.SUBUH })
    }

    @Test
    fun pelan_tutup() {
        assertTrue(pelanAzan(hari, aktif.copy(azanAktif = false), kini).isEmpty())
    }

    @Test
    fun pelan_peringatanAkhir() {
        val pelan = pelanAzan(hari, aktif, kini)
        val akhir = pelan.single { it.peringatanAkhir }
        val azanTerakhir = pelan.filter { !it.peringatanAkhir }.maxBy { it.masa }
        assertEquals(Duration.ofMinutes(30), Duration.between(azanTerakhir.masa, akhir.masa))
        assertEquals(999_999, akhir.id)
        assertEquals(null, akhir.waktu)
        assertEquals(akhir, pelan.last())
    }

    @Test
    fun pelan_idStabil() {
        val p = pelanAzan(hari, aktif, kini).first()
        assertEquals(LocalDate.of(2026, 12, 2).toEpochDay().toInt() * 10 + Waktu.ZOHOR.ordinal, p.id)
    }

    @Test
    fun pelan_zonMasaPeranti() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        val pelan = pelanAzan(hari, aktif, kini)
        assertEquals(Waktu.ZOHOR, pelan.first().waktu)
        assertEquals("2026-12-02 13:05", myt(pelan.first()))
        assertEquals(35, pelan.count { !it.peringatanAkhir })
    }

    @Test
    fun batal_yangHilang() {
        val t = java.time.Instant.EPOCH
        val baru = listOf(2, 3, 4).map { Penggera(it, t, Waktu.ZOHOR, false) }
        assertEquals(setOf(1), idDibatal(setOf(1, 2, 3), baru))
    }

    @Test
    fun pelan_hinggaIalahFarduSeterusnya() {
        // Walaupun hanya Subuh dipilih, had basi ialah waktu fardu seterusnya (Zohor), bukan Subuh esok.
        val pelan = pelanAzan(hari, aktif.copy(azanWaktu = setOf(Waktu.SUBUH)), kini)
        val p = pelan.first()
        assertEquals("2026-12-03 05:53", myt(p))
        assertEquals("2026-12-03 13:06", fmt.format(p.hingga!!.atZone(MYT)))
        // Item terakhir tanpa fardu seterusnya dalam data: masa + 6 jam.
        val akhirAzan = pelanAzan(hari.filter { it.tarikh.dayOfMonth <= 3 }, aktif, kini)
            .filter { !it.peringatanAkhir }.last()
        assertEquals(Duration.ofHours(6), Duration.between(akhirAzan.masa, akhirAzan.hingga))
    }

    private val m = LocalDateTime.of(2026, 12, 2, 13, 5).atZone(MYT).toInstant()
    private val h = LocalDateTime.of(2026, 12, 2, 16, 28).atZone(MYT).toInstant()

    @Test
    fun keputusan_tepatPadaMasa_bunyi() {
        assertEquals(KeputusanAzan.BUNYI, keputusanAzan(m, h, m))
        assertEquals(KeputusanAzan.BUNYI, keputusanAzan(m, h, m.plus(Duration.ofMinutes(10))))
    }

    @Test
    fun keputusan_lewat_senyapTapiTetapBeritahu() {
        assertEquals(KeputusanAzan.SENYAP, keputusanAzan(m, h, m.plus(Duration.ofMinutes(11))))
        assertEquals(KeputusanAzan.SENYAP, keputusanAzan(m, h, m.plus(Duration.ofMinutes(60))))
    }

    @Test
    fun keputusan_basi_abai() {
        assertEquals(KeputusanAzan.ABAI, keputusanAzan(m, h, h))
        assertEquals(KeputusanAzan.ABAI, keputusanAzan(m, h, h.plus(Duration.ofHours(5))))
    }
}
