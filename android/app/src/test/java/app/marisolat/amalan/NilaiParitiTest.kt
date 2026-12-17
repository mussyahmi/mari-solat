package app.marisolat.amalan

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class NilaiParitiTest {
    private fun kePlain(e: JsonElement): Any? = when (e) {
        is JsonNull -> null
        is JsonObject -> e.mapValues { kePlain(it.value) }
        is JsonArray -> e.map { kePlain(it) }
        is JsonPrimitive -> when {
            e.isString -> e.content
            e.content == "true" -> true
            e.content == "false" -> false
            else -> e.content.toLongOrNull() ?: e.content.toDouble()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun peta(e: JsonElement) = kePlain(e) as Map<String, Any?>

    private fun petak(e: JsonElement): Petak {
        val o = e.jsonObject
        return when (val k = o["k"]!!.jsonPrimitive.content) {
            "tiada" -> Petak.Tiada
            "kosong" -> Petak.Kosong
            "terlepas" -> Petak.Terlepas
            "penuh" -> Petak.Penuh
            "separa" -> Petak.Separa(o["kadar"]!!.jsonPrimitive.content.toDouble())
            "qada" -> Petak.Qada(o["dilunas"]!!.jsonPrimitive.content.toInt())
            else -> error("petak $k")
        }
    }

    private fun samaPetak(nama: String, tarikh: String, jangka: Petak?, sebenar: Petak?) {
        if (jangka is Petak.Separa && sebenar is Petak.Separa) {
            assertEquals("$nama $tarikh", jangka.kadar, sebenar.kadar, 1e-9)
        } else {
            assertEquals("$nama $tarikh", jangka, sebenar)
        }
    }

    @Test
    fun fixtur_amalan() {
        val text = javaClass.classLoader!!.getResource("fixtur/amalan.json")!!.readText()
        val root = Json.parseToJsonElement(text).jsonObject
        val hariIni = root["hariIni"]!!.jsonPrimitive.content
        val kes = root["kes"]!!.jsonArray
        assertEquals(11, kes.size)
        val hijri = Hijri(0)
        for (k in kes) {
            val o = k.jsonObject
            val nama = o["nama"]!!.jsonPrimitive.content
            val am = peta(o["amalan"]!!)
            val a = Amalan.dariPeta(am["id"] as String, am)
            val log: LogTahun = o["log"]!!.jsonObject.mapValues { LogHari.dariPeta(peta(it.value)) }
            val dari = o["dari"]!!.jsonPrimitive.content
            val hingga = o["hingga"]!!.jsonPrimitive.content
            val jangka = o["jangka"]!!.jsonObject
            val uzur = o["uzur"]!!.jsonArray.map {
                val u = it.jsonObject
                Uzur(u["id"]!!.jsonPrimitive.content, u["jenis"]!!.jsonPrimitive.content,
                    u["mula"]!!.jsonPrimitive.content, u["tamat"]!!.jsonPrimitive.content)
            }
            val hasil = nilai(a, log, dari, hingga, hariIni, hijri, uzur)

            val jp = jangka["petak"]!!.jsonObject
            assertEquals("$nama kunci petak", jp.keys, hasil.petak.keys)
            for ((t, v) in jp) samaPetak(nama, t, petak(v), hasil.petak[t])

            val jb = jangka["bakiMasuk"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content.toInt() }
            assertEquals("$nama bakiMasuk", jb, hasil.bakiMasuk)

            val bs = jangka["bakiSebelumHariIni"]!!.jsonPrimitive.content.toInt()
            assertEquals("$nama bakiSebelum", bs, bakiSebelum(a, log, hariIni, hariIni, hijri))
            println("PASS $nama")
        }
    }

    @Test
    fun kePeta_tanpaNull() {
        assertEquals(emptyMap<String, Any>(), LogHari().kePeta())
        assertEquals(mapOf<String, Any>("jumlah" to 3), LogHari(jumlah = 3).kePeta())
    }

    @Test
    fun cadangan_betul() {
        val c = cadangan("2026-12-02", "ms")
        assertEquals(listOf("Solat 5 waktu", "Zikir selepas solat", "Membaca Al-Quran"), c.map { it.nama })
        assertEquals(listOf(2, 1, 0), c.map { it.warna })
        assertEquals(listOf("Subhanallah 33x", "Alhamdulillah 33x", "Allahu Akbar 33x", "Ayatul Kursi"), c[1].item!!.map { it.nama })
        assertEquals("Reading the Quran", cadangan("2026-12-02", "en")[2].nama)
        assertTrue(c.all { it.id == "" })
        assertEquals("pages", unitPapar("muka surat", "en"))
        assertEquals("page", unitPapar("muka surat", "en", 1))
    }
}
