package app.marisolat.amalan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrusAmalanTest {
    private val hariIni = "2026-12-21"

    private fun a(id: String, jenis: String, susunan: Int, nama: String = id, quran: Boolean? = null) =
        Amalan(id = id, nama = nama, jenis = jenis, mula = "2026-01-01", susunan = susunan, quran = quran)

    /* ── draf ke dokumen ── */

    @Test fun drafBaruLalai() {
        val d = drafBaru(hariIni, "muka surat")
        assertEquals("sasaran", d.jenis)
        assertEquals(1, d.sasaran)
        assertEquals("muka surat", d.unit)
        assertEquals(hariIni, d.mula)
        assertNull(d.warna)
        assertEquals(JADUAL_HARI_LALAI, d.jadual)
    }

    @Test fun sasaranSimpanSasaranDanUnit() {
        val d = drafBaru(hariIni, "").copy(nama = "  Baca  ", sasaran = 3, unit = " juzuk ")
        val m = binaAmalan(d, "x", 5, "kali").kePeta()
        assertEquals("Baca", m["nama"])
        assertEquals("sasaran", m["jenis"])
        assertEquals(3, m["sasaran"])
        assertEquals("juzuk", m["unit"])
        assertEquals(5, m["susunan"])
        assertEquals(hariIni, m["mula"])
        assertFalse(m.containsKey("item"))
        assertFalse(m.containsKey("jadual"))
        // Warna sentiasa disimpan: tanpa pilihan, ia ialah susunan.
        assertEquals(5, m["warna"])
    }

    @Test fun unitKosongGantiDenganUnitGanti() {
        val d = drafBaru(hariIni, "").copy(nama = "Baca", unit = "   ")
        assertEquals("kali", binaAmalan(d, "x", 0, "kali").unit)
        assertEquals("kali", binaAmalan(d.copy(unit = null), "x", 0, "kali").unit)
    }

    @Test fun warnaDisimpanBilaDipilih() {
        val d = drafBaru(hariIni, "u").copy(nama = "Baca", warna = 4)
        assertEquals(4, binaAmalan(d, "x", 0, "kali").kePeta()["warna"])
    }

    @Test fun warnaAmalanLamaDikekalkanBilaDiubah() {
        val asal = Amalan(id = "x", nama = "A", jenis = "sasaran", mula = hariIni, susunan = 8)
        val d = drafBaru(hariIni, "u").copy(nama = "A")
        assertEquals(2, binaAmalan(d, "x", 8, "kali", asal).kePeta()["warna"])
    }

    @Test fun zikirSimpanItemSahajaTanpaSasaran() {
        val it = listOf(ItemZikir("a", "Selawat 10x"))
        val d = drafBaru(hariIni, "muka surat").copy(nama = "Zikir", jenis = "zikir", item = it)
        val m = binaAmalan(d, "x", 1, "kali").kePeta()
        assertEquals(listOf(mapOf("id" to "a", "nama" to "Selawat 10x")), m["item"])
        assertFalse(m.containsKey("sasaran"))
        assertFalse(m.containsKey("unit"))
        assertFalse(m.containsKey("jadual"))
    }

    @Test fun jadualSimpanJadualSahaja() {
        val d = drafBaru(hariIni, "u").copy(nama = "Puasa", jenis = "jadual")
        val m = binaAmalan(d, "x", 1, "kali").kePeta()
        assertEquals(mapOf("jenis" to "hari", "hari" to listOf(1, 4)), m["jadual"])
        assertFalse(m.containsKey("sasaran"))
        val h = binaAmalan(d.copy(jadual = jadualUntuk("hijri")), "x", 1, "kali").kePeta()
        assertEquals(mapOf("jenis" to "hijri", "tarikh" to listOf(13, 14, 15)), h["jadual"])
        assertEquals(mapOf("jenis" to "syawal"), binaAmalan(d.copy(jadual = Jadual.Syawal), "x", 1, "k").kePeta()["jadual"])
        assertEquals(mapOf("jenis" to "harian"), binaAmalan(d.copy(jadual = Jadual.Harian), "x", 1, "k").kePeta()["jadual"])
    }

    @Test fun solatSimpanNamaJenisMulaSahaja() {
        val d = drafBaru(hariIni, "u").copy(nama = "Solat", jenis = "solat", warna = 2)
        val m = binaAmalan(d, "x", 0, "kali").kePeta()
        assertEquals(setOf("nama", "jenis", "mula", "susunan", "warna"), m.keys)
    }

    @Test fun mengubahMengekalkanPenandaDanQuran() {
        val asal = a("q", "sasaran", 2, "Quran", quran = true).copy(penanda = Penanda(2, 255), sasaran = 1, unit = "muka surat")
        val b = binaAmalan(drafDari(asal).copy(nama = "Tilawah"), asal.id, asal.susunan, "kali", asal)
        assertEquals(Penanda(2, 255), b.penanda)
        assertEquals(true, b.quran)
        assertEquals("Tilawah", b.nama)
    }

    @Test fun drafDariAmbilWarnaDariSusunanJikaTiadaWarna() {
        assertEquals(7, drafDari(a("x", "sasaran", 7)).warna)
        assertEquals(3, drafDari(a("x", "sasaran", 7).copy(warna = 3)).warna)
    }

    /* ── pengesahan ── */

    @Test fun namaKosongTidakSah() {
        val d = drafBaru(hariIni, "u")
        assertFalse(sahDraf(d))
        assertFalse(sahDraf(d.copy(nama = "   ")))
        assertTrue(sahDraf(d.copy(nama = "Baca")))
    }

    @Test fun sasaranMestiSekurangnyaSatu() {
        val d = drafBaru(hariIni, "u").copy(nama = "Baca")
        assertFalse(sahDraf(d.copy(sasaran = 0)))
        assertFalse(sahDraf(d.copy(sasaran = null)))
        assertTrue(sahDraf(d.copy(sasaran = 1)))
    }

    @Test fun zikirMestiAdaItem() {
        val d = drafBaru(hariIni, "u").copy(nama = "Z", jenis = "zikir")
        assertFalse(sahDraf(d))
        assertTrue(sahDraf(d.copy(item = listOf(ItemZikir("a", "x")))))
    }

    @Test fun jadualHariDanHijriMestiAdaPilihan() {
        val d = drafBaru(hariIni, "u").copy(nama = "P", jenis = "jadual")
        assertTrue(sahDraf(d))
        assertFalse(sahDraf(d.copy(jadual = Jadual.Hari(emptyList()))))
        assertFalse(sahDraf(d.copy(jadual = Jadual.HijriTarikh(emptyList()))))
        assertTrue(sahDraf(d.copy(jadual = Jadual.Syawal)))
        assertTrue(sahDraf(d.copy(jadual = Jadual.Harian)))
    }

    @Test fun solatSahDenganNamaSahaja() {
        assertTrue(sahDraf(drafBaru(hariIni, "u").copy(nama = "Solat", jenis = "solat")))
    }

    @Test fun sasaranDariTeks() {
        assertEquals(12, sasaranDariTeks("12"))
        assertEquals(5, sasaranDariTeks("5a"))
        assertNull(sasaranDariTeks("0"))
        assertNull(sasaranDariTeks(""))
    }

    @Test fun togolJadual() {
        assertEquals(listOf(1, 4, 2), togolHari(JADUAL_HARI_LALAI, 2).hari)
        assertEquals(listOf(4), togolHari(JADUAL_HARI_LALAI, 1).hari)
        assertEquals(listOf(13, 14), togolTarikhHijri(JADUAL_HIJRI_LALAI, 15).tarikh)
        assertEquals(listOf(13, 14, 15, 1), togolTarikhHijri(JADUAL_HIJRI_LALAI, 1).tarikh)
    }

    @Test fun susunanBaruSelepasYangTerakhir() {
        assertEquals(0, susunanBaru(emptyList()))
        assertEquals(6, susunanBaru(listOf(a("a", "solat", 0), a("b", "sasaran", 5))))
        assertEquals(0, susunanBaru(listOf(a("a", "solat", -3))))
    }

    /* ── padam ── */

    @Test fun hanyaBukanLalaiBolehDipadam() {
        assertFalse(bolehPadam(a("s", "solat", 0)))
        assertFalse(bolehPadam(a("z", "zikir", 1)))
        assertFalse(bolehPadam(a("q", "sasaran", 2, "Membaca Al-Quran")))
        assertFalse(bolehPadam(a("q2", "sasaran", 2, "Bacaan", quran = true)))
        assertTrue(bolehPadam(a("s2", "sasaran", 3, "Sedekah")))
        assertTrue(bolehPadam(a("j", "jadual", 4, "Puasa")))
    }

    /* ── susun semula ── */

    private val senarai = listOf(
        a("solat", "solat", 0), a("zikir", "zikir", 1), a("quran", "sasaran", 2, "Quran", quran = true),
        a("p", "jadual", 3), a("q", "sasaran", 4),
    )

    @Test fun naikDimatikanUntukIndeksDuaKeBawah() {
        assertFalse(bolehNaik(0)); assertFalse(bolehNaik(1)); assertFalse(bolehNaik(2))
        assertTrue(bolehNaik(3))
        assertEquals(emptyMap<String, Int>(), tukarSusunan(senarai, 2, -1))
        assertEquals(emptyMap<String, Int>(), tukarSusunan(senarai, 0, -1))
    }

    @Test fun turunDimatikanDiHujung() {
        assertTrue(bolehTurun(3, 5)); assertFalse(bolehTurun(4, 5))
        assertEquals(emptyMap<String, Int>(), tukarSusunan(senarai, 4, 1))
    }

    @Test fun tukarDuaJiranMenukarSusunan() {
        assertEquals(mapOf("p" to 4, "q" to 3), tukarSusunan(senarai, 3, 1))
        assertEquals(mapOf("q" to 3, "p" to 4), tukarSusunan(senarai, 4, -1))
    }

    @Test fun pertukaranBolehMasukBarisSemataDariBawahKeIndeksTiga() {
        // Turun dari indeks 2 ke 3 dibenarkan (web hanya mematikan naik).
        assertEquals(mapOf("quran" to 3, "p" to 2), tukarSusunan(senarai, 2, 1))
    }

    @Test fun susunanSamaDibetulkan() {
        val s = listOf(a("a", "solat", 0), a("b", "zikir", 1), a("c", "sasaran", 2), a("x", "sasaran", 5), a("y", "sasaran", 5))
        // y naik: y -> 5, x -> 5 - (-1) = 6; hasil akhir y mendahului x.
        assertEquals(mapOf("y" to 5, "x" to 6), tukarSusunan(s, 4, -1))
        // x turun: x -> 5, y -> 5 - 1 = 4.
        assertEquals(mapOf("x" to 5, "y" to 4), tukarSusunan(s, 3, 1))
    }

    @Test fun indeksTakSahTiadaTulisan() {
        assertEquals(emptyMap<String, Int>(), tukarSusunan(senarai, -1, 1))
        assertEquals(emptyMap<String, Int>(), tukarSusunan(senarai, 9, -1))
        assertEquals(emptyMap<String, Int>(), tukarSusunan(senarai, 3, 0))
    }

    /* ── senarai item zikir ── */

    private val z = listOf(ItemZikir("1", "A"), ItemZikir("2", "B"), ItemZikir("3", "C"))

    @Test fun tambahItemPangkasDanAbaikanKosong() {
        assertEquals(z + ItemZikir("n", "D"), tambahItem(z, "  D ", "n"))
        assertEquals(z, tambahItem(z, "   ", "n"))
    }

    @Test fun ubahNamaItem() {
        assertEquals("X", namaItem(z, "2", "X")[1].nama)
        assertEquals("A", namaItem(z, "2", "X")[0].nama)
    }

    @Test fun alihItemTukarJiranDanHadkanTepi() {
        assertEquals(listOf("2", "1", "3"), alihItem(z, 0, 1).map { it.id })
        assertEquals(listOf("1", "3", "2"), alihItem(z, 2, -1).map { it.id })
        assertEquals(z, alihItem(z, 0, -1))
        assertEquals(z, alihItem(z, 2, 1))
    }

    @Test fun buangItem() {
        assertEquals(listOf("1", "3"), buangItem(z, "2").map { it.id })
    }

    @Test fun quranHanyaDitulisBilaBenar() {
        val d = drafBaru(hariIni, "muka surat").copy(nama = "Baca")
        assertNull(binaAmalan(d, "x", 0, "kali", a("x", "sasaran", 0, quran = false)).quran)
        assertNull(binaAmalan(d, "x", 0, "kali", a("x", "sasaran", 0)).quran)
        assertEquals(true, binaAmalan(d, "x", 0, "kali", a("x", "sasaran", 0, quran = true)).quran)
        assertFalse(binaAmalan(d, "x", 0, "kali", a("x", "sasaran", 0, quran = false)).kePeta().containsKey("quran"))
    }

    @Test fun terapkanNamaMenerapkanDrafBerpangkas() {
        val s = listOf(ItemZikir("1", "A"), ItemZikir("2", "B"))
        assertEquals(listOf("A2", "B"), terapkanNama(s, mapOf("1" to " A2 ")).map { it.nama })
        assertEquals(listOf("A", "B"), terapkanNama(s, mapOf("1" to "  ")).map { it.nama })
        assertEquals(s, terapkanNama(s, emptyMap()))
    }
}
