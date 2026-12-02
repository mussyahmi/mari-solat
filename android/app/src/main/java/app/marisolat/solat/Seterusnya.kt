package app.marisolat.solat

import java.time.Duration
import java.time.Instant

data class Seterusnya(val waktu: Waktu, val masa: Instant, val esok: Boolean)

/** Waktu pertama selepas [kini] (IMSAK..ISYAK), atau SUBUH esok; null jika esok tiada dalam simpanan. */
fun seterusnya(hariIni: WaktuHari, esok: WaktuHari?, kini: Instant): Seterusnya? {
    for (w in Waktu.entries) {
        val m = hariIni.pada(w)
        if (m.isAfter(kini)) return Seterusnya(w, m, esok = false)
    }
    return esok?.let { Seterusnya(Waktu.SUBUH, it.pada(Waktu.SUBUH), esok = true) }
}

/** "1 jam 4 minit 22 saat" / "1 hour 4 minutes 22 seconds", sama dengan `bakiMasaTeks` di web. */
fun formatBaki(d: Duration, bahasa: String): String {
    val s = maxOf(d.seconds, 0)
    val jam = s / 3600
    val minit = (s % 3600) / 60
    val saat = s % 60
    fun unit(n: Long, ms: String, en: String) =
        if (bahasa == "en") "$n ${if (n == 1L) en else en + "s"}" else "$n $ms"
    return buildList {
        if (jam > 0) add(unit(jam, "jam", "hour"))
        if (minit > 0) add(unit(minit, "minit", "minute"))
        add(unit(saat, "saat", "second"))
    }.joinToString(" ")
}

/** Fasa hari untuk warna langit; sempadannya ialah waktu solat, seperti `fasaPada` di web. */
enum class Fasa { MALAM, FAJAR, SUBUH, SYURUK, SIANG, PETANG, MAGHRIB }

fun fasaPada(hari: WaktuHari, kini: Instant): Fasa = when {
    kini < hari.pada(Waktu.IMSAK) -> Fasa.MALAM
    kini < hari.pada(Waktu.SUBUH) -> Fasa.FAJAR
    kini < hari.pada(Waktu.SYURUK) -> Fasa.SUBUH
    kini < hari.pada(Waktu.DHUHA) -> Fasa.SYURUK
    kini < hari.pada(Waktu.ASAR) -> Fasa.SIANG
    kini < hari.pada(Waktu.MAGHRIB) -> Fasa.PETANG
    kini < hari.pada(Waktu.ISYAK) -> Fasa.MAGHRIB
    else -> Fasa.MALAM
}
