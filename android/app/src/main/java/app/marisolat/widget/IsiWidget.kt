package app.marisolat.widget

import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import app.marisolat.solat.WaktuHari
import app.marisolat.solat.seterusnya
import java.time.Duration
import java.time.Instant

data class IsiWidget(val waktu: Waktu, val masa: Instant, val hariIni: List<Pair<Waktu, Instant>>) {
    val nama get() = waktu.name
}

/**
 * Waktu seterusnya dan lima waktu fardu harinya: selepas Isyak senarai itu ialah hari esok,
 * supaya Subuh yang disorot ialah Subuh esok. Null jika tiada waktu seterusnya dalam simpanan.
 */
fun isiWidget(hari: WaktuHari, esok: WaktuHari?, kini: Instant): IsiWidget? {
    val s = seterusnya(hari, esok, kini) ?: return null
    val senarai = if (s.esok && esok != null) esok else hari
    return IsiWidget(s.waktu, s.masa, WAKTU_FARDU.map { it to senarai.pada(it) })
}

private val SELANG_SEGAR: Duration = Duration.ofMinutes(15)

/** Bila widget perlu dikemas semula: sempadan waktu atau 15 minit lagi, mana yang dahulu. */
fun masaKemasSeterusnya(kini: Instant, sempadan: Instant): Instant =
    minOf(sempadan, kini.plus(SELANG_SEGAR))

/** "dalam 5 min" / "dalam 1 jam 5 min" (dibundar ke atas ke minit). */
fun teksBaki(d: Duration, bahasa: String): String {
    val minit = maxOf((d.seconds + 59) / 60, 1)
    val j = minit / 60
    val m = minit % 60
    return if (bahasa == "en") {
        "in " + if (j > 0) (if (m > 0) "$j h $m min" else "$j h") else "$m min"
    } else {
        "dalam " + if (j > 0) (if (m > 0) "$j jam $m min" else "$j jam") else "$m min"
    }
}
