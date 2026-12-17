package app.marisolat.solat

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Fixtur `waktu.json` dijana daripada logik web (scripts/fixtur-natif.ts); jawapan Android mesti sama sesaat demi sesaat. */
class WaktuFixturTest {
    private val NAMA = mapOf(
        "subuh" to Waktu.SUBUH, "syuruk" to Waktu.SYURUK, "zohor" to Waktu.ZOHOR,
        "asar" to Waktu.ASAR, "maghrib" to Waktu.MAGHRIB, "isyak" to Waktu.ISYAK,
    )
    private val KATEGORI_NAMA = Kategori.entries.associateBy { it.name.lowercase() }

    private fun saat(e: JsonElement) = e.jsonPrimitive.long
    private fun at(s: Long) = Instant.ofEpochSecond(s)
    /** Saat web: `Math.round(ms / 1000)`. */
    private fun saat(i: Instant) = Math.round(i.toEpochMilli() / 1000.0)

    private fun hari(e: JsonElement): WaktuHari? {
        if (e is JsonNull) return null
        val o = e.jsonObject
        val masa = NAMA.entries.associate { (k, w) -> w to at(saat(o.getValue(k))) } +
            mapOf(Waktu.IMSAK to at(0), Waktu.DHUHA to at(0))
        return WaktuHari(masa.getValue(Waktu.SUBUH).atZone(MYT).toLocalDate(), "", masa)
    }

    @Test
    fun semuaKes() {
        val teks = javaClass.classLoader!!.getResource("fixtur/waktu.json")!!.readText()
        val kes = Json.parseToJsonElement(teks).jsonObject.getValue("kes").jsonArray
        assertTrue(kes.size >= 11)
        for (k in kes) {
            val o = k.jsonObject
            val nama = o.getValue("nama").jsonPrimitive.content
            val kini = at(saat(o.getValue("kini")))
            val semalam = hari(o.getValue("semalam"))
            val ini = hari(o.getValue("hariIni"))!!
            val esok = hari(o.getValue("esok"))
            val j = o.getValue("jangka").jsonObject

            // Semasa
            val semasa = julatSemasa(ini, kini, semalam, esok)
            val jSemasa = j.getValue("semasa")
            if (jSemasa is JsonNull) assertNull("$nama semasa", semasa) else {
                val x = jSemasa.jsonObject
                assertEquals("$nama waktu", x.getValue("nama").jsonPrimitive.content, semasa!!.waktu.name.lowercase())
                assertEquals("$nama mula", saat(x.getValue("mula")), saat(semasa.dari))
                assertEquals("$nama tamat", saat(x.getValue("tamat")), saat(semasa.ke))
            }

            // Kategori dan lima julat
            val kat = kategoriSemasa(ini, kini, semalam, esok)
            val jKat = j.getValue("kategori")
            if (jKat is JsonNull) assertNull("$nama kategori", kat)
            else assertEquals("$nama kategori", KATEGORI_NAMA.getValue(jKat.jsonPrimitive.content), kat!!.first)

            val jJulat = j.getValue("julat")
            if (jJulat is JsonNull) assertNull("$nama julat", semasa) else {
                val lima = julatKategori(semasa!!.dari, semasa.ke)
                val x = jJulat.jsonObject
                assertEquals(5, x.size)
                for ((id, v) in x) {
                    val w = lima.getValue(KATEGORI_NAMA.getValue(id))
                    assertEquals("$nama $id dari", saat(v.jsonObject.getValue("dari")), saat(w.dari))
                    assertEquals("$nama $id ke", saat(v.jsonObject.getValue("ke")), saat(w.ke))
                }
            }

            // Seterusnya
            val sterus = julatSeterusnya(ini, kini, semalam, esok)
            val jSterus = j.getValue("seterusnya")
            if (jSterus is JsonNull) assertNull("$nama seterusnya", sterus) else {
                val x = jSterus.jsonObject
                assertEquals("$nama seterusnya nama", x.getValue("nama").jsonPrimitive.content, sterus!!.first.name.lowercase())
                assertEquals("$nama seterusnya mula", saat(x.getValue("mula")), saat(sterus.second))
            }

            // Satu pertiga malam
            val m = sepertigaMalam(ini, kini, semalam, esok)
            val x: JsonObject = j.getValue("sepertiga").jsonObject
            assertEquals("$nama maghrib", saat(x.getValue("maghrib")), saat(m.maghrib))
            assertEquals("$nama subuh", saat(x.getValue("subuh")), saat(m.subuh))
            assertEquals("$nama dari", saat(x.getValue("dari")), saat(m.dari))
        }
    }
}
