package app.marisolat.qada

import app.marisolat.amalan.Amalan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepoQadaAutoTest {
    private fun a(id: String, jenis: String, susunan: Int) = Amalan(id = id, nama = id, jenis = jenis, mula = "2026-12-01", susunan = susunan)

    @Test fun amalanSolatPilihSusunanTerkecil() {
        val senarai = listOf(a("z", "zikir", -5), a("s2", "solat", 3), a("s1", "solat", 1), a("s3", "solat", 1))
        assertEquals("s1", amalanSolat(senarai)?.id)
        assertNull(amalanSolat(listOf(a("z", "zikir", 0))))
        assertNull(amalanSolat(emptyList()))
    }

    @Test fun tetapanDariTest() {
        assertNull(tetapanDari(null))
        assertNull(tetapanDari(mapOf("lain" to 1)))
        assertNull(tetapanDari(mapOf("qadaAuto" to mapOf("hidup" to true))))
        assertEquals(TetapanQadaAuto(true, "2026-12-24"), tetapanDari(mapOf("qadaAuto" to mapOf("hidup" to true, "mula" to "2026-12-24"))))
        assertFalse(tetapanDari(mapOf("qadaAuto" to mapOf("mula" to "2026-12-24")))!!.hidup)
    }

    @Test fun lejarDariTest() {
        assertEquals(LEJAR_KOSONG, lejarDari(null))
        val l = lejarDari(
            mapOf(
                "ditambah" to mapOf("2026-12-23" to listOf("subuh", "asar")),
                "baru" to mapOf("2026-12-23" to listOf("subuh")),
                "diselesaikanHingga" to "2026-12-23",
            ),
        )
        assertEquals(listOf("subuh", "asar"), l.ditambah["2026-12-23"])
        assertEquals(listOf("subuh"), l.baru["2026-12-23"])
        assertEquals("2026-12-23", l.diselesaikanHingga)
        assertNull(lejarDari(mapOf("diselesaikanHingga" to null)).diselesaikanHingga)
        assertEquals(l, lejarDari(lejarPeta(l)))
    }

    @Test fun bakiBaruBuangHanyaYangDilihat() {
        val baru = mapOf("2026-12-23" to listOf("subuh", "asar"), "2026-12-22" to listOf("isyak"))
        val dilihat = mapOf("2026-12-23" to listOf("subuh"), "2026-12-22" to listOf("isyak"))
        assertEquals(mapOf("2026-12-23" to listOf("asar")), bakiBaru(baru, dilihat))
        assertEquals(baru, bakiBaru(baru, emptyMap()))
    }

    @Test fun buangDilaporkanHanyaYangMenurunkanKiraan() {
        val r = Rancangan(
            tambah = mapOf("2026-12-23" to listOf("zohor")),
            buang = mapOf("2026-12-22" to listOf("subuh", "asar"), "2026-12-21" to listOf("subuh")),
            lejar = LEJAR_KOSONG,
        )
        // Subuh baki 1 sahaja (tarikh terawal dahulu: 21 dapat, 22 tidak); asar 0 (tidak turun); zohor tidak dibuang.
        val asal = mapOf("subuh" to 1, "zohor" to 0, "asar" to 0, "maghrib" to 0, "isyak" to 0)
        assertEquals(mapOf("2026-12-21" to listOf("subuh")), buangDilaporkan(asal, r))
        // Tambahan rancangan dikira dahulu.
        val r2 = Rancangan(mapOf("2026-12-23" to listOf("asar")), mapOf("2026-12-22" to listOf("asar")), LEJAR_KOSONG)
        assertEquals(mapOf("2026-12-22" to listOf("asar")), buangDilaporkan(asal, r2))
        assertTrue(buangDilaporkan(asal, Rancangan(emptyMap(), emptyMap(), LEJAR_KOSONG)).isEmpty())
    }

    @Test fun gabungNotisTanpaMenggantikan() {
        val a = gabungDipaparkan(emptyMap(), mapOf("2026-12-23" to listOf("asar")))
        val b = gabungDipaparkan(a, mapOf("2026-12-23" to listOf("subuh"), "2026-12-22" to listOf("isyak")))
        assertEquals(listOf("subuh", "asar"), b["2026-12-23"])
        assertEquals(listOf("isyak"), b["2026-12-22"])
        // Ditanda kemudian: hilang dari `ditambah`, hilang dari notis.
        assertEquals(mapOf("2026-12-22" to listOf("isyak")), tapisDitambah(b, mapOf("2026-12-22" to listOf("isyak"))))
        assertTrue(tapisDitambah(b, emptyMap()).isEmpty())
    }

    @Test fun pilihBuangUtamakanTarikhDitulis() {
        val b = mapOf("2026-12-20" to listOf("subuh"), "2026-12-22" to listOf("asar", "isyak"))
        assertEquals("2026-12-22" to "asar", pilihBuang(b, "2026-12-22"))
        assertEquals("2026-12-20" to "subuh", pilihBuang(b, "2026-12-21"))
        assertNull(pilihBuang(emptyMap(), "2026-12-22"))
        assertNull(pilihBuang(mapOf("2026-12-22" to emptyList()), "2026-12-22"))
    }

    @Test fun tahunMulaJatuhKeTahunHingga() {
        assertEquals(2025, tahunMula("2025-03-01", "2026-12-23"))
        assertEquals(2026, tahunMula("", "2026-12-23"))
        assertEquals(2026, tahunMula("abcd", "2026-12-23"))
    }
}
