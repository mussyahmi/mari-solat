package app.marisolat.peringatan

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicInteger

class PeringatanTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun senarai_samaDenganWeb() {
        assertEquals(58, SEMUA.size)
        assertEquals(SEMUA.size, SEMUA.map { it.id }.toSet().size)
        assertEquals("q66:6", SEMUA.first().id)
        assertEquals("m6859", SEMUA.last().id)
        val m = SEMUA.first { it.id == "m4223" } as Peringatan.Hadis
        assertEquals("1631", m.rasmi)
        // Setiap topik ada sekurang-kurangnya satu ayat dan satu hadis, supaya pasangan harian lengkap.
        Topik.entries.forEach { t ->
            val dalam = SEMUA.filter { t in it.topik }
            assertTrue(t.id, dalam.any { it is Peringatan.Ayat } && dalam.any { it is Peringatan.Hadis })
        }
    }

    @Test fun topik_susunanDanWarna() {
        assertEquals(listOf("keibubapaan", "sabar", "solat", "zikir", "quran", "rahmat"), Topik.entries.map { it.id })
        assertEquals(listOf(3, 4, 1, 0, 2, 5), Topik.entries.map { it.warna })
        assertEquals(Topik.KEIBUBAPAAN, Topik.dari(null))
        assertEquals(Topik.KEIBUBAPAAN, Topik.dari("entah"))
        assertEquals(Topik.ZIKIR, Topik.dari("zikir"))
    }

    @Test fun pautanDanRujukan() {
        assertEquals("https://quran.com/25/74", pautan(cariPeringatan("q25:74")!!))
        assertEquals("https://sunnah.com/bukhari:6116", pautan(cariPeringatan("b6116")!!))
        assertEquals("https://sunnah.com/muslim:2593", pautan(cariPeringatan("m6601")!!))
        assertEquals("Al-Furqaan 25:74", rujukan(cariPeringatan("q25:74")!!, "Al-Furqaan"))
        assertEquals("25:74", rujukan(cariPeringatan("q25:74")!!, null))
        assertEquals("Sahih Muslim 1631", rujukan(cariPeringatan("m4223")!!, null))
    }

    @Test fun hariKe_samaDenganWebDalamMyt() {
        // new Date(2026, 11, 7) di UTC+8 = 2026-12-06T16:00Z; floor(ms / 86400000) = hari epoch - 1.
        val d = LocalDate.of(2026, 12, 7)
        assertEquals(d.toEpochDay() - 1, hariKe(d))
    }

    @Test fun pasanganHari_satuAyatSatuHadis_tetapSepanjangHari() {
        val n = hariKe(LocalDate.of(2026, 12, 7))
        val a = pasanganHari(Topik.KEIBUBAPAAN, n)
        assertEquals(2, a.size)
        assertTrue(a[0] is Peringatan.Ayat)
        assertTrue(a[1] is Peringatan.Hadis)
        assertEquals(a, pasanganHari(Topik.KEIBUBAPAAN, n))
        // Ayat keibubapaan: 7, hadis: 4 (susunan web).
        val ayat = SEMUA.filter { Topik.KEIBUBAPAAN in it.topik }.filterIsInstance<Peringatan.Ayat>()
        val hadis = SEMUA.filter { Topik.KEIBUBAPAAN in it.topik }.filterIsInstance<Peringatan.Hadis>()
        assertEquals(ayat[(n % ayat.size).toInt()], a[0])
        assertEquals(hadis[(n % hadis.size).toInt()], a[1])
        // "Lain" = hari seterusnya dalam putaran.
        assertEquals(pasanganHari(Topik.KEIBUBAPAAN, n + 1), pasanganHari(Topik.KEIBUBAPAAN, n, anjakan = 1))
    }

    @Test fun tapisan() {
        assertEquals(SEMUA, tapis(Tapis.Semua, emptyList()))
        assertEquals(SEMUA.filter { Topik.QURAN in it.topik }, tapis(Tapis.IkutTopik(Topik.QURAN), emptyList()))
        // Disimpan ikut susunan simpanan; id lama yang tidak wujud lagi diabaikan.
        assertEquals(listOf("b528", "q2:45"), tapis(Tapis.Disimpan, listOf("b528", "hilang", "q2:45")).map { it.id })
    }

    @Test fun togol_terbaruDiHadapan() {
        assertEquals(listOf("a"), togol(emptyList(), "a"))
        assertEquals(listOf("b", "a"), togol(listOf("a"), "b"))
        assertEquals(listOf("a"), togol(listOf("b", "a"), "b"))
    }

    @Test fun halaman() {
        assertEquals(1, jumlahHalaman(0))
        assertEquals(1, jumlahHalaman(6))
        assertEquals(10, jumlahHalaman(58))
        assertEquals(1 to 6, julat(1, 58))
        assertEquals(55 to 58, julat(10, 58))
        assertEquals(listOf("q66:6", "q25:74"), potongHalaman(SEMUA, 1).take(2).map { it.id })
        assertEquals(4, potongHalaman(SEMUA, 10).size)
        assertEquals(listOf(1, 2, 3), nomborHalaman(2, 3))
        assertEquals(listOf(1, 2, null, 10), nomborHalaman(1, 10))
        assertEquals(listOf(1, null, 4, 5, 6, null, 10), nomborHalaman(5, 10))
        assertEquals(listOf(1, null, 9, 10), nomborHalaman(10, 10))
    }

    @Test fun warnaDanAngka() {
        val p = cariPeringatan("q42:37")!!
        assertEquals(Topik.SABAR.warna, warnaKad(p, null))
        assertEquals(listOf(3, 0, 1, 4, 5, 2, 3), (0..6).map { warnaKad(p, it) })
        assertEquals("٧٤", angkaArab(74))
        assertEquals("١٠٣", angkaArab(103))
    }

    @Test fun huraiJawapanApi() {
        val ayat = """{"code":200,"data":[
            {"text":"وَالَّذِينَ","surah":{"englishName":"Al-Furqaan"}},
            {"text":"Dan juga mereka","surah":{"englishName":"Al-Furqaan"}},
            {"text":"And those who say","surah":{"englishName":"Al-Furqaan"}}]}"""
        assertEquals(Teks(arab = "وَالَّذِينَ", bm = "Dan juga mereka", en = "And those who say", surah = "Al-Furqaan"), huraiAyat(ayat))
        assertEquals("Narrated Abu Huraira", huraiHadis("""{"metadata":{},"hadiths":[{"hadithnumber":6116,"text":"  Narrated Abu Huraira \n"}]}"""))
        assertEquals("", huraiHadis("""{"hadiths":[]}"""))
    }

    private fun palsu(kiraan: AtomicInteger, gagal: Boolean = false): suspend (String) -> String = { url ->
        kiraan.incrementAndGet()
        delay(20)
        if (gagal) throw IOException("luar talian")
        when {
            "alquran" in url -> """{"data":[{"text":"ar"},{"text":"bm"},{"text":"en","surah":{"englishName":"S"}}]}"""
            "/eng-" in url -> """{"hadiths":[{"text":"en $url"}]}"""
            else -> """{"hadiths":[{"text":"id $url"}]}"""
        }
    }

    @Test fun sumberTeks_simpanDiCakera_danKongsiPermintaan() = runBlocking {
        val fail = tmp.root.resolve("teks.json")
        val kiraan = AtomicInteger()
        val s = SumberTeks(fail, ambil = palsu(kiraan))
        val p = cariPeringatan("q25:74")!!
        assertNull(s.segera(p.id))
        // Dua kad serentak: satu permintaan sahaja.
        val dua = listOf(async { s.teks(p) }, async { s.teks(p) }).awaitAll()
        assertEquals(dua[0], dua[1])
        assertEquals(1, kiraan.get())
        assertEquals("S", dua[0].surah)
        assertEquals(dua[0], s.segera(p.id))

        // Hadis: Inggeris dan Indonesia.
        val h = s.teks(cariPeringatan("m4223")!!)
        assertTrue(h.en.startsWith("en ") && h.en.endsWith("/eng-muslim/4223.json"))
        assertTrue(h.bm.endsWith("/ind-muslim/4223.json"))
        assertNull(h.arab)
        assertEquals(3, kiraan.get())

        // Sumber baharu (aplikasi dibuka semula, luar talian): dibaca dari cakera tanpa rangkaian.
        val kiraan2 = AtomicInteger()
        val s2 = SumberTeks(fail, ambil = palsu(kiraan2, gagal = true))
        assertEquals(dua[0], s2.teks(p))
        assertEquals(0, kiraan2.get())
    }

    @Test fun sumberTeks_hadisGunaSandaranBilaJsDelivrMenolak() = runBlocking {
        val s = SumberTeks(tmp.root.resolve("teks.json"), ambil = { url ->
            // jsDelivr: 403 "Package size exceeded"; GitHub mentah berjaya.
            if ("cdn.jsdelivr.net" in url) throw IOException("HTTP 403")
            assertTrue(url.startsWith(API_HADIS_SANDARAN))
            if ("/eng-" in url) """{"hadiths":[{"text":"English"}]}""" else """{"hadiths":[{"text":"Indonesia"}]}"""
        })
        val h = s.teks(cariPeringatan("b2554")!!)
        assertEquals("English", h.en)
        assertEquals("Indonesia", h.bm)
    }

    @Test fun sumberTeks_gagal_tidakDisimpan_bolehCubaLagi() = runBlocking {
        val fail = tmp.root.resolve("teks.json")
        val kiraan = AtomicInteger()
        val p = cariPeringatan("b528")!!
        val s = SumberTeks(fail, ambil = palsu(kiraan, gagal = true))
        try {
            s.teks(p); fail("sepatutnya gagal")
        } catch (_: IOException) {
        }
        assertFalse(fail.exists())
        assertNull(s.segera(p.id))
        // Cuba lagi membuat permintaan baharu, bukan memulangkan kegagalan lama.
        try { s.teks(p) } catch (_: IOException) { }
        assertTrue(kiraan.get() >= 3)
    }
}
