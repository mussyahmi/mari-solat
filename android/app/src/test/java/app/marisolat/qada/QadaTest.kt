package app.marisolat.qada

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.util.Locale
import org.junit.Test

class QadaTest {
    private val hariIni = "2026-12-09"
    private val kini = "2026-12-09T13:00:00.000Z"

    private fun k(a: Int, b: Int = 0, c: Int = 0, d: Int = 0, e: Int = 0) = KiraQada(a, b, c, d, e)

    private fun rekod(
        kira: KiraQada = KiraQada.KOSONG, streak: Int = 0, logTerakhir: String = "",
        logHariIni: KiraQada = KiraQada.KOSONG, sebelumLog: KiraQada? = null,
    ) = RekodQada.BAHARU.copy(
        kira = kira, streak = streak, logTerakhir = logTerakhir,
        logHariIni = logHariIni, sebelumLog = sebelumLog,
    )

    @Test fun hariAntaraTest() {
        assertEquals(999, hariAntara("", "2026-12-09"))
        assertEquals(2, hariAntara("2026-12-07", "2026-12-09"))
        assertEquals(1, hariAntara("2026-11-30", "2026-12-01"))
    }

    @Test fun tarikhTempatanTest() {
        assertEquals("2026-12-09", tarikhTempatan(LocalDate.of(2026, 12, 9)))
        assertEquals("2026-04-05", tarikhTempatan(LocalDate.of(2026, 4, 5)))
    }

    @Test fun muatRekodTest() {
        var r = muatRekod(rekod(streak = 3, logTerakhir = "2026-12-07"), hariIni)
        assertEquals(3, r.first.streak); assertFalse(r.second)
        r = muatRekod(rekod(streak = 3, logTerakhir = "2026-12-06"), hariIni)
        assertEquals(0, r.first.streak); assertTrue(r.second)
        r = muatRekod(rekod(streak = 0, logTerakhir = "2026-12-06"), hariIni)
        assertEquals(0, r.first.streak); assertFalse(r.second)
        r = muatRekod(rekod(streak = 4, logTerakhir = "2026-11-30"), "2026-12-01")
        assertEquals(0, r.first.streak); assertTrue(r.second)
        r = muatRekod(rekod(logTerakhir = "2026-12-08", logHariIni = k(2), sebelumLog = k(5)), hariIni)
        assertEquals(KiraQada.KOSONG, r.first.logHariIni); assertNull(r.first.sebelumLog)
        r = muatRekod(rekod(logTerakhir = "2026-12-09", logHariIni = k(2), sebelumLog = k(5)), hariIni)
        assertEquals(k(2), r.first.logHariIni); assertEquals(k(5), r.first.sebelumLog)
    }

    @Test fun logQadaTest() {
        val a = logQada(rekod(kira = k(10), streak = 3, logTerakhir = "2026-12-08"), k(1), hariIni, kini)
        assertEquals(k(9), a.rekod.kira)
        assertEquals(k(1), a.rekod.logHariIni)
        assertEquals(k(10), a.rekod.sebelumLog)
        assertEquals(4, a.rekod.streak)
        assertEquals(hariIni, a.rekod.logTerakhir)
        assertEquals("subuh", a.rekod.solatDikemaskini)
        assertEquals(kini, a.rekod.masaDikemaskini)
        assertEquals(1, a.dikurang); assertEquals(1, a.deltaCabaran)
        assertTrue(a.patutKemaskiniCabaran); assertTrue(a.logPertamaHariIni)
        val b = logQada(a.rekod, k(2), hariIni, kini)
        assertEquals(k(8), b.rekod.kira)
        assertEquals(k(2), b.rekod.logHariIni)
        assertEquals(k(10), b.rekod.sebelumLog)
        assertEquals(4, b.rekod.streak)
        assertEquals(2, b.dikurang); assertEquals(1, b.deltaCabaran)
        assertTrue(b.patutKemaskiniCabaran); assertFalse(b.logPertamaHariIni)
        val c = logQada(rekod(kira = k(5), streak = 5, logTerakhir = "2026-12-06"), k(1), hariIni, kini)
        assertEquals(1, c.rekod.streak)
        val d = logQada(rekod(kira = k(5), streak = 7, logTerakhir = "2026-11-30"), k(1), "2026-12-01", kini)
        assertEquals(1, d.rekod.streak)
        val e = logQada(rekod(kira = k(1)), k(3), hariIni, kini)
        assertEquals(k(0), e.rekod.kira); assertEquals(1, e.dikurang); assertEquals(1, e.deltaCabaran)
        val asalF = rekod(streak = 2, logTerakhir = "2026-12-08").copy(solatDikemaskini = "asar")
        val f = logQada(asalF, KiraQada.KOSONG, hariIni, kini)
        assertEquals(3, f.rekod.streak); assertEquals(hariIni, f.rekod.logTerakhir)
        assertEquals(0, f.dikurang); assertEquals(0, f.deltaCabaran)
        assertTrue(f.patutKemaskiniCabaran)
        assertEquals("asar", f.rekod.solatDikemaskini)
        val g = logQada(b.rekod, k(1), hariIni, kini)
        assertEquals(k(9), g.rekod.kira); assertEquals(-1, g.deltaCabaran)
        val h = logQada(rekod(kira = k(3, 2)), k(1, 1), hariIni, kini)
        assertEquals("subuh, zohor", h.rekod.solatDikemaskini)
        val n = logQada(a.rekod, k(1), "2026-12-10", kini)
        assertEquals(k(8), n.rekod.kira); assertEquals(k(9), n.rekod.sebelumLog)
        assertEquals(5, n.rekod.streak); assertTrue(n.logPertamaHariIni)
    }

    @Test fun qadaSatuTest() {
        assertNull(qadaSatu(rekod(), SolatQada.SUBUH, 1, hariIni))
        val a = logQada(rekod(kira = k(10), streak = 3, logTerakhir = "2026-12-08"), k(1), hariIni, kini).rekod
        assertEquals(k(2), qadaSatu(a, SolatQada.SUBUH, 1, hariIni))
        assertEquals(k(0), qadaSatu(a, SolatQada.SUBUH, -1, hariIni))
        assertNull(qadaSatu(a, SolatQada.ZOHOR, -1, hariIni))
        val penuh = rekod(kira = KiraQada.KOSONG, logTerakhir = hariIni, logHariIni = k(2))
        assertNull(qadaSatu(penuh, SolatQada.SUBUH, 1, hariIni))
    }

    private fun doc(s: Int, l: Int, a: Int, t: Int, d: String) =
        PesertaCabaran("u1", "Helang Sabar", s, l, a, t, d, false)

    private fun cab(
        ada: PesertaCabaran?, delta: Int, kira: KiraQada = k(9), awal: Int = 0,
        hari: String = "2026-12-09", bulan: String = "2026-12",
    ) = kemaskiniCabaran(ada, "u1", "Helang Sabar", delta, kira, awal, hari, bulan)

    private fun senarai(p: PesertaCabaran) = listOf(p.streak, p.longestStreak, p.activeDays, p.totalQada)

    @Test fun kemaskiniCabaranTest() {
        var p = cab(null, 1)
        assertEquals(listOf(1, 1, 1, 1), senarai(p))
        assertEquals("2026-12-09", p.lastLogDate); assertFalse(p.qadaDone)
        assertEquals("u1", p.uid); assertEquals("Helang Sabar", p.alias)
        p = cab(doc(2, 5, 3, 10, "2026-12-08"), 2)
        assertEquals(listOf(3, 5, 4, 12), senarai(p))
        p = cab(doc(3, 5, 4, 12, "2026-12-09"), -1)
        assertEquals(listOf(3, 5, 4, 11), senarai(p))
        p = cab(doc(9, 9, 20, 50, "2026-11-30"), 2, hari = "2026-12-01")
        assertEquals(listOf(1, 1, 1, 2), senarai(p))
        p = cab(doc(4, 4, 6, 9, "2026-12-05"), 1)
        assertEquals(listOf(1, 4, 7, 10), senarai(p))
        assertTrue(cab(null, 1, KiraQada.KOSONG, 5).qadaDone)
        assertFalse(cab(null, 1, KiraQada.KOSONG, 0).qadaDone)
    }

    @Test fun bolehBatalTest() {
        assertTrue(bolehBatal(rekod(logTerakhir = "2026-12-09"), "2026-12-09"))
        // Selepas tengah malam (dan merentas bulan): log semalam tidak boleh dibatalkan.
        assertFalse(bolehBatal(rekod(logTerakhir = "2026-11-30"), "2026-12-01"))
        assertFalse(bolehBatal(rekod(logTerakhir = ""), "2026-12-09"))
    }

    @Test fun batalLogTest() {
        var r = rekod(kira = k(8), streak = 4, logTerakhir = "2026-12-09", logHariIni = k(2), sebelumLog = k(10))
        var u = batalLog(r)
        assertEquals(k(10), u.kira); assertEquals(3, u.streak)
        assertEquals("", u.logTerakhir); assertNull(u.sebelumLog)
        assertEquals(k(2), u.logHariIni)
        r = r.copy(sebelumLog = null)
        assertEquals(k(8), batalLog(r).kira)
        r = r.copy(streak = 0)
        assertEquals(0, batalLog(r).streak)
        u = batalLog(r); assertEquals("", u.logTerakhir)
    }

    @Test fun ubahKiraKadarTest() {
        val r = ubahKira(rekod(kira = k(2)), SolatQada.SUBUH, -3, kini)
        assertEquals(0, r.kira.subuh)
        assertEquals("subuh", r.solatDikemaskini); assertEquals(kini, r.masaDikemaskini)
        assertEquals(1, ubahKadar(RekodQada.BAHARU, -1).kadarHarian)
        assertEquals(2, ubahKadar(RekodQada.BAHARU, 1).kadarHarian)
    }

    @Test fun anggaranSiapTest() {
        val h = LocalDate.of(2026, 12, 9)
        assertNull(anggaranSiap(0, 1, "ms", h))
        assertNull(anggaranSiap(5, 0, "ms", h))
        var a = anggaranSiap(1, 1, "ms", h)!!
        assertEquals("Esok", a.label); assertEquals(1, a.nilai)
        a = anggaranSiap(10, 1, "ms", h)!!
        assertEquals(10, a.nilai); assertEquals("hari", a.unit); assertEquals("10 hari lagi", a.label)
        assertEquals(h.plusDays(10), a.tarikh)
        a = anggaranSiap(60, 1, "ms", h)!!
        assertEquals(2, a.nilai); assertEquals("2 bulan lagi", a.label); assertEquals("bulan", a.unit)
        a = anggaranSiap(65, 1, "ms", h)!!
        assertEquals("2 bulan 5 hari lagi", a.label)
        a = anggaranSiap(400, 1, "ms", h)!!
        assertEquals("1 tahun 1 bulan lagi", a.label); assertEquals(1, a.nilai); assertEquals("tahun", a.unit)
        a = anggaranSiap(400, 1, "en", h)!!
        assertEquals("1 year 1 month to go", a.label); assertEquals("year", a.unit)
        a = anggaranSiap(3, 2, "ms", h)!!
        assertEquals(2, a.nilai)
    }

    @Test fun pilihanBulanTest() {
        val a = pilihanBulan(LocalDate.of(2026, 12, 9))
        assertEquals(9, a.size)
        assertEquals("2026-12", a.first()); assertEquals("2026-04", a.last())
        assertEquals("2026-11", a[1])
        assertEquals(listOf("2026-04"), pilihanBulan(LocalDate.of(2026, 4, 15)))
        val b = pilihanBulan(LocalDate.of(2029, 1, 1))
        assertEquals(24, b.size); assertEquals("2029-01", b.first())
    }

    @Test fun jumlahBersamaTest() {
        fun p(a: Int, t: Int) = PesertaCabaran("", "", 0, 0, a, t, "", false)
        assertEquals(Triple(2, 14, 5), jumlahBersama(listOf(p(3, 10), p(0, 5), p(2, 4))))
    }

    @Test fun petaRekodTest() {
        val kosong = RekodQada.dariPeta(emptyMap())
        assertEquals(1, kosong.kadarHarian)
        assertEquals(KiraQada.KOSONG, kosong.kira); assertEquals(0, kosong.jumlahAwal)
        assertEquals(0, kosong.streak); assertEquals("", kosong.logTerakhir)
        assertNull(kosong.solatDikemaskini); assertEquals("", kosong.masaDikemaskini)
        assertEquals(KiraQada.KOSONG, kosong.logHariIni); assertNull(kosong.sebelumLog)
        val m = kosong.peta()
        assertEquals(
            setOf("subuh", "zohor", "asar", "maghrib", "isyak", "dailyRate", "initialTotal", "streak",
                "lastLogDate", "lastUpdatedPrayer", "lastUpdatedAt", "todayLog", "preLogCounts"),
            m.keys,
        )
        assertTrue(m.containsKey("lastUpdatedPrayer")); assertNull(m["lastUpdatedPrayer"])
        assertTrue(m.containsKey("preLogCounts")); assertNull(m["preLogCounts"])
        assertEquals(1, m["dailyRate"])
        assertEquals(5, (m["todayLog"] as Map<*, *>).size)
        assertEquals(k(0, 4), RekodQada.dariPeta(mapOf("subuh" to "x", "zohor" to 4L)).kira)
        val r = rekod(kira = k(1, 2, 3, 4, 5), streak = 2, logTerakhir = "2026-12-09", logHariIni = k(1), sebelumLog = k(9))
            .copy(solatDikemaskini = "subuh", masaDikemaskini = kini, jumlahAwal = 20, kadarHarian = 3)
        assertEquals(r, RekodQada.dariPeta(r.peta()))
    }

    @Test fun petaPesertaTest() {
        val p = PesertaCabaran("u", "A", 1, 2, 3, 4, "2026-12-09", true)
        assertEquals(p, PesertaCabaran.dariPeta(p.peta()))
        assertEquals(
            setOf("uid", "alias", "streak", "longestStreak", "activeDays", "totalQada", "lastLogDate", "qadaDone"),
            p.peta().keys,
        )
    }

    @Test fun angkaLongDoubleBoolean() {
        val r = RekodQada.dariPeta(
            mapOf(
                "subuh" to 1L, "zohor" to 0L, "asar" to 5L, "maghrib" to 3.0, "isyak" to true,
                "dailyRate" to 1L, "initialTotal" to 0L, "streak" to 1L,
            ),
        )
        assertEquals(k(1, 0, 5, 3, 0), r.kira)
        assertEquals(1, r.streak); assertEquals(0, r.jumlahAwal); assertEquals(1, r.kadarHarian)
        assertEquals(1, RekodQada.dariPeta(mapOf("dailyRate" to true)).kadarHarian)
        val n = RekodQada.dariPeta(mapOf("streak" to Double.NaN, "subuh" to 1e30, "zohor" to Long.MAX_VALUE))
        assertEquals(0, n.streak); assertEquals(0, n.kira.subuh); assertEquals(0, n.kira.zohor)
        val p = PesertaCabaran.dariPeta(
            mapOf("streak" to 1L, "longestStreak" to 0L, "activeDays" to 5L, "totalQada" to 3.0, "qadaDone" to true),
        )
        assertEquals(listOf(1, 0, 5, 3), senarai(p))
        assertTrue(p.qadaDone)
        assertNotNull(PesertaCabaran.dariPeta(mapOf("streak" to Double.NaN, "totalQada" to true)))
        assertEquals(0, PesertaCabaran.dariPeta(mapOf("streak" to Double.NaN, "totalQada" to true)).totalQada)
    }

    @Test fun lokalNonAsciiTidakRosakkanKunci() {
        val asal = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            assertEquals("2026-12-09", tarikhTempatan(LocalDate.of(2026, 12, 9)))
            assertEquals("2026-12", pilihanBulan(LocalDate.of(2026, 12, 9)).first())
            assertEquals("2026-12", app.marisolat.akaun.kunciBulanIni(LocalDate.of(2026, 12, 9)))
            assertEquals("2027-01", app.marisolat.akaun.kunciBulan(LocalDate.of(2026, 12, 2), 24).first())
        } finally {
            Locale.setDefault(asal)
        }
    }
}
