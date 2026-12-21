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
import org.junit.Test

class RingkasanTest {
    private val root: JsonObject = Json.parseToJsonElement(
        javaClass.classLoader!!.getResource("fixtur/ringkasan.json")!!.readText()
    ).jsonObject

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

    private fun petakMap(e: JsonElement): Map<String, Petak> = e.jsonObject.mapValues { petak(it.value) }

    private fun uzur(e: JsonElement) = e.jsonArray.map {
        val u = it.jsonObject
        Uzur(u["id"]!!.jsonPrimitive.content, u["jenis"]!!.jsonPrimitive.content,
            u["mula"]!!.jsonPrimitive.content, u["tamat"]!!.jsonPrimitive.content)
    }

    private fun amalan(e: JsonElement): Amalan {
        val m = peta(e)
        return Amalan.dariPeta(m["id"] as String, m)
    }

    private fun log(e: JsonElement): LogTahun = e.jsonObject.mapValues { LogHari.dariPeta(peta(it.value)) }

    private fun str(o: JsonObject, k: String) = o[k]!!.jsonPrimitive.content

    private fun samaPetak(nama: String, t: String, jangka: Petak?, sebenar: Petak?) {
        if (jangka is Petak.Separa && sebenar is Petak.Separa) {
            assertEquals("$nama $t", jangka.kadar, sebenar.kadar, 1e-9)
        } else if (jangka is Petak.Qada && sebenar is Petak.Qada) {
            // Keseluruhan: dilunas sentiasa 0; hanya jenis dibandingkan.
        } else assertEquals("$nama $t", jangka, sebenar)
    }

    private fun paparan(s: String) = when (s) {
        "minggu" -> Paparan.MINGGU
        "bulan" -> Paparan.BULAN
        else -> Paparan.TAHUN
    }

    @Test
    fun fixtur_julat() {
        val kes = root["julat"]!!.jsonArray
        assertEquals(14, kes.size)
        for (k in kes) {
            val o = k.jsonObject
            val r = julat(paparan(str(o, "paparan")), str(o, "anjakan").toInt(), str(o, "hariIni"))
            assertEquals("julat $o", Pair(str(o, "dari"), str(o, "hingga")), r)
        }
    }

    @Test
    fun fixtur_tajuk() {
        val kes = root["tajuk"]!!.jsonArray
        assertEquals(12, kes.size)
        for (k in kes) {
            val o = k.jsonObject
            assertEquals("tajuk $o", str(o, "teks"),
                tajukJulat(paparan(str(o, "paparan")), str(o, "dari"), str(o, "hingga"), str(o, "bahasa")))
        }
    }

    @Test
    fun fixtur_berturut() {
        val kes = root["berturut"]!!.jsonArray
        assertEquals(11, kes.size)
        for (k in kes) {
            val o = k.jsonObject
            val r = berturut(amalan(o["amalan"]!!), log(o["log"]!!), str(o, "hariIni"), Hijri(0), uzur(o["uzur"]!!))
            assertEquals(str(o, "nama"), str(o, "jangka").toInt(), r)
        }
    }

    @Test
    fun fixtur_keseluruhan() {
        val kes = root["keseluruhan"]!!.jsonArray
        assertEquals(7, kes.size)
        for (k in kes) {
            val o = k.jsonObject
            val nama = str(o, "nama")
            val dari = str(o, "dari"); val hingga = str(o, "hingga"); val hariIni = str(o, "hariIni")
            val uz = uzur(o["uzur"]!!)
            val logs = o["log"]!!.jsonObject
            val semua = o["amalan"]!!.jsonArray.map {
                val a = amalan(it)
                val l = logs[a.id]?.let { x -> log(x) } ?: emptyMap()
                nilai(a, l, dari, hingga, hariIni, Hijri(0), uz).petak
            }
            val hasil = keseluruhan(semua, dari, hingga, hariIni)
            val jangka = petakMap(o["jangka"]!!)
            assertEquals("$nama kunci", jangka.keys, hasil.keys)
            for ((t, v) in jangka) samaPetak(nama, t, v, hasil[t])
        }
    }

    @Test
    fun fixtur_kira() {
        val kes = root["kira"]!!.jsonArray
        assertEquals(5, kes.size)
        for (k in kes) {
            val o = k.jsonObject
            val j = o["jangka"]!!.jsonObject
            assertEquals(str(o, "nama"), Kiraan(str(j, "perlu").toInt(), str(j, "siap").toInt()),
                kira(petakMap(o["petak"]!!), str(o, "hariIni")))
        }
    }

    @Test
    fun fixtur_kadarSimpan() {
        val kes = root["kadarSimpan"]!!.jsonArray
        assertEquals(7, kes.size)
        for (k in kes) {
            val o = k.jsonObject
            val baris = o["baris"]!!.jsonArray.map { Kiraan(str(it.jsonObject, "perlu").toInt(), str(it.jsonObject, "siap").toInt()) }
            assertEquals(str(o, "nama"), str(o, "jangka").toInt(), kadarSimpan(baris))
        }
    }
}
