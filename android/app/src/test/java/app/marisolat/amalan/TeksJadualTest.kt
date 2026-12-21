package app.marisolat.amalan

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TeksJadualTest {
    private val root = Json.parseToJsonElement(
        javaClass.classLoader!!.getResource("fixtur/jadual.json")!!.readText(),
    ).jsonObject
    private val kata = root["kata"]!!.jsonObject

    private fun jadual(o: JsonObject?): Jadual? {
        if (o == null) return null
        fun senarai(k: String) = o[k]!!.jsonArray.map { it.jsonPrimitive.int }
        return when (o["jenis"]!!.jsonPrimitive.content) {
            "harian" -> Jadual.Harian
            "hari" -> Jadual.Hari(senarai("hari"))
            "hijri" -> Jadual.HijriTarikh(senarai("tarikh"))
            else -> Jadual.Syawal
        }
    }

    @Test
    fun semuaKesFixturSamaDenganWeb() {
        var disemak = 0
        for (e in root["kes"]!!.jsonArray) {
            val o = e.jsonObject
            val k = kata[o["bahasa"]!!.jsonPrimitive.content]!!.jsonObject
            val hari = k["hari"]!!.jsonArray.map { it.jsonPrimitive.content }
            val hasil = jadualKeTeks(
                jadual(o["jadual"]?.jsonObject),
                k["setiapHari"]!!.jsonPrimitive.content,
                { hari[it] },
                { k["hijri"]!!.jsonPrimitive.content.replace("{}", it) },
                { k["syawal"]!!.jsonPrimitive.content.replace("{}", it.toString()) },
            )
            assertEquals(o["nama"]!!.jsonPrimitive.content, o["jangka"]!!.jsonPrimitive.content, hasil)
            disemak++
        }
        assertTrue("kes: $disemak", disemak >= 22)
    }

    /** Rentetan aplikasi mesti sama dengan kata web dalam fixtur. */
    @Test
    fun rentetanAplikasiSamaDenganKataWeb() {
        for ((b, fail) in listOf("ms" to "src/main/res/values/strings.xml", "en" to "src/main/res/values-en/strings.xml")) {
            val xml = File(fail).readText()
            fun rentetan(n: String) = Regex("""<string\s+name="$n"[^>]*>(.*?)</string>""").find(xml)!!.groupValues[1]
            val k = kata[b]!!.jsonObject
            assertEquals(b, k["setiapHari"]!!.jsonPrimitive.content, rentetan("jejak_jadual_setiap_hari"))
            assertEquals(b, k["hijri"]!!.jsonPrimitive.content, rentetan("jejak_jadual_hijri").replace("%1\$s", "{}"))
            assertEquals(b, k["syawal"]!!.jsonPrimitive.content, rentetan("jejak_jadual_syawal").replace("%1\$d", "{}"))
            val blok = Regex("""<string-array\s+name="nama_hari">(.*?)</string-array>""", RegexOption.DOT_MATCHES_ALL)
                .find(xml)!!.groupValues[1]
            val hari = Regex("""<item>(.*?)</item>""").findAll(blok).map { it.groupValues[1] }.toList()
            assertEquals(b, k["hari"]!!.jsonArray.map { it.jsonPrimitive.content }, hari)
        }
    }
}
