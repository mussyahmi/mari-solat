package app.marisolat.solat

import java.time.Duration
import java.time.Instant

data class Seterusnya(val waktu: Waktu, val masa: Instant, val esok: Boolean)

/** Waktu yang dikira detik, sama dengan `urutan` di halaman utama web (tiada Imsak dan Dhuha). */
val URUTAN_SETERUSNYA = listOf(Waktu.SUBUH, Waktu.SYURUK, Waktu.ZOHOR, Waktu.ASAR, Waktu.MAGHRIB, Waktu.ISYAK)

/**
 * Waktu pertama selepas [kini] dalam [URUTAN_SETERUSNYA], atau SUBUH esok. Jika esok tiada dalam simpanan,
 * jatuh balik ke SUBUH hari ini tambah sehari, seperti `app/page.tsx` web, supaya kad penuh kekal.
 */
fun seterusnya(hariIni: WaktuHari, esok: WaktuHari?, kini: Instant): Seterusnya {
    for (w in URUTAN_SETERUSNYA) {
        val m = hariIni.pada(w)
        if (m.isAfter(kini)) return Seterusnya(w, m, esok = false)
    }
    val subuhEsok = esok?.pada(Waktu.SUBUH) ?: hariIni.pada(Waktu.SUBUH).plus(Duration.ofDays(1))
    return Seterusnya(Waktu.SUBUH, subuhEsok, esok = true)
}

/**
 * [jam] ialah unit jam (R.string.unit_jam: "j" / "h"), [sekejap] untuk baki di bawah sesaat.
 * Baki untuk tajuk kad langit, sama dengan `jamMinitSaat` di HeroLangit web:
 * "1j 42m 05s" / "1h 42m 05s", "42m 05s", "5s"; di bawah sesaat "sebentar lagi".
 */
fun formatBakiRingkas(d: Duration, jam: String, sekejap: String): String {
    val ms = d.toMillis()
    if (ms < 1000) return sekejap
    val j = ms / 3_600_000
    val m = (ms % 3_600_000) / 60_000
    val sa = (ms % 60_000) / 1000
    return buildString {
        if (j > 0) append("$j$jam ")
        if (j > 0 || m > 0) append("${m}m ")
        append(if (j > 0 || m > 0) sa.toString().padStart(2, '0') else sa.toString())
        append("s")
    }
}

/** Jam dan minit sahaja (minit dibundarkan ke atas) untuk cip kategori: "1j 5m", "12m", "2j". */
fun formatJamMinit(d: Duration, jam: String): String {
    val ms = maxOf(d.toMillis(), 0)
    val j = ms / 3_600_000
    val m = (ms % 3_600_000 + 59_999) / 60_000
    return if (m == 60L) "${j + 1}$jam" else (if (j > 0) "$j$jam " else "") + "${m}m"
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
