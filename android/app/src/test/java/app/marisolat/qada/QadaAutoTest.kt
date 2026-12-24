package app.marisolat.qada

import app.marisolat.amalan.SLOT
import app.marisolat.amalan.Uzur
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.OffsetDateTime

/** Fixtur `qada-auto.json` dijana daripada logik web; jawapan Android mesti sama. */
class QadaAutoTest {
    private val fixtur: JsonObject =
        Json.parseToJsonElement(javaClass.classLoader!!.getResource("fixtur/qada-auto.json")!!.readText()).jsonObject

    private fun kes(k: String) = fixtur.getValue(k).jsonArray.map { it.jsonObject }

    private fun peta(e: JsonElement): Map<String, List<String>> =
        e.jsonObject.mapValues { (_, v) -> v.jsonArray.map { it.jsonPrimitive.content } }

    private fun teks(e: JsonElement?): String? = if (e == null || e is JsonNull) null else e.jsonPrimitive.content

    private fun lejar(e: JsonElement) = LejarQadaAuto(
        ditambah = peta(e.jsonObject.getValue("ditambah")),
        baru = peta(e.jsonObject.getValue("baru")),
        diselesaikanHingga = teks(e.jsonObject["diselesaikanHingga"]),
    )

    private fun rancangan(e: JsonElement) = Rancangan(
        tambah = peta(e.jsonObject.getValue("tambah")),
        buang = peta(e.jsonObject.getValue("buang")),
        lejar = lejar(e.jsonObject.getValue("lejar")),
    )

    private fun kiraan(e: JsonElement): Map<String, Int> =
        e.jsonObject.mapValues { it.value.jsonPrimitive.int }

    @Test fun rancang() {
        for (k in kes("rancang")) {
            val nama = k.getValue("nama").jsonPrimitive.content
            val m = k.getValue("masuk").jsonObject
            val tetapan = m["tetapan"]?.takeIf { it !is JsonNull }?.jsonObject?.let {
                TetapanQadaAuto(it.getValue("hidup").jsonPrimitive.content.toBoolean(), it.getValue("mula").jsonPrimitive.content)
            }
            val uzur = m.getValue("uzur").jsonArray.map {
                val o = it.jsonObject
                Uzur(o.getValue("id").jsonPrimitive.content, o.getValue("jenis").jsonPrimitive.content,
                    o.getValue("mula").jsonPrimitive.content, o.getValue("tamat").jsonPrimitive.content)
            }
            val r = rancangQadaAuto(
                tetapan = tetapan,
                lejar = lejar(m.getValue("lejar")),
                logSolat = peta(m.getValue("logSolat")),
                uzur = uzur,
                mulaSolat = teks(m["mulaSolat"]),
                hingga = m.getValue("hingga").jsonPrimitive.content,
            )
            assertEquals(nama, rancangan(k.getValue("keluar")), r)
        }
    }

    @Test fun selesai() {
        for (k in kes("selesai")) {
            val subuh = teks(k["subuh"])?.let { OffsetDateTime.parse(it).toInstant() }
            val kini = OffsetDateTime.parse(teks(k["kini"])!!).toInstant()
            assertEquals(k.toString(), teks(k["jawapan"]), selesaiHingga(teks(k["hariIni"])!!, subuh, kini))
        }
    }

    @Test fun notis() {
        for (k in kes("notis")) {
            val h = teksNotis(peta(k.getValue("baru")), teks(k["hariIni"])!!, teks(k["bahasa"])!!)
            assertEquals(k.toString(), teks(k["jawapan"]), h)
        }
        assertNull(teksNotis(emptyMap(), "2026-12-24", "ms"))
    }

    @Test fun buang() {
        for (k in kes("buang")) {
            assertEquals(k.toString(), teks(k["jawapan"]),
                teksBuang(teks(k["tarikh"])!!, teks(k["slot"])!!, teks(k["bahasa"])!!))
        }
    }

    @Test fun kiraanFixtur() {
        for (k in kes("kiraan")) {
            val j = k.getValue("jawapan").jsonObject
            val h = terapkanKiraan(kiraan(k.getValue("counts")), k.getValue("initialTotal").jsonPrimitive.int, rancangan(k.getValue("r")))
            assertEquals(k.toString(), kiraan(j.getValue("counts")), h.counts)
            assertEquals(k.toString(), j.getValue("initialTotal").jsonPrimitive.int, h.initialTotal)
            assertEquals(SLOT.toSet(), h.counts.keys)
        }
    }
}
