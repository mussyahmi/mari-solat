package app.marisolat.solat

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class Waktu { IMSAK, SUBUH, SYURUK, DHUHA, ZOHOR, ASAR, MAGHRIB, ISYAK }

val WAKTU_FARDU = listOf(Waktu.SUBUH, Waktu.ZOHOR, Waktu.ASAR, Waktu.MAGHRIB, Waktu.ISYAK)

val MYT: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

data class WaktuHari(val tarikh: LocalDate, val hijri: String, val masa: Map<Waktu, Instant>) {
    fun pada(w: Waktu): Instant = masa.getValue(w)
}

/** Parse respons bulan v2. Imsak dan dhuha dikira (sama dengan web), bukan diambil dari API. */
fun binaBulan(json: String): List<WaktuHari> {
    val akar = Json.parseToJsonElement(json).jsonObject
    val tahun = akar["year"]?.jsonPrimitive?.int ?: throw IOException("Respons tiada tahun")
    val bulan = akar["month_number"]?.jsonPrimitive?.int ?: throw IOException("Respons tiada bulan")
    val solat: JsonArray = akar["prayers"]?.jsonArray ?: throw IOException("Respons tiada waktu solat")
    if (solat.isEmpty()) throw IOException("Respons kosong")
    return solat.map { e ->
        val o = e.jsonObject
        fun saat(k: String) = o.getValue(k).jsonPrimitive.long
        // Saat diabaikan: potong ke minit penuh.
        val subuh = saat("fajr") / 60
        val syuruk = saat("syuruk") / 60
        val offsetDhuha = Math.floorDiv(2 * (syuruk - subuh) + 3, 6L) // Math.round: separuh naik
        fun at(minit: Long) = Instant.ofEpochSecond(minit * 60)
        WaktuHari(
            tarikh = LocalDate.of(tahun, bulan, o.getValue("day").jsonPrimitive.int),
            hijri = o.getValue("hijri").jsonPrimitive.content,
            masa = mapOf(
                Waktu.IMSAK to at(subuh - 10),
                Waktu.SUBUH to at(subuh),
                Waktu.SYURUK to at(syuruk),
                Waktu.DHUHA to at(syuruk + offsetDhuha),
                Waktu.ZOHOR to Instant.ofEpochSecond(saat("dhuhr")),
                Waktu.ASAR to Instant.ofEpochSecond(saat("asr")),
                Waktu.MAGHRIB to Instant.ofEpochSecond(saat("maghrib")),
                Waktu.ISYAK to Instant.ofEpochSecond(saat("isha")),
            ),
        )
    }
}
