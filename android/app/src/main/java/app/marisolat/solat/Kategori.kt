package app.marisolat.solat

import java.time.Duration
import java.time.Instant

/** Lima kategori dalam setiap waktu fardu, seperti KATEGORI dalam lib/kategori.ts. Nama sama dalam BM dan EN. */
enum class Kategori(val nama: String) {
    FADHILAT("Fadhilat"), IKHTIAR("Ikhtiar"), JAWAZ("Jawaz"), KARAHAH("Karahah"), TAHRIM("Tahrim"),
}

data class Julat(val dari: Instant, val ke: Instant)

/** Sempadan tetap: 15 | 15 | baki | 20 | 5 minit (`julatKategori`). */
fun julatKategori(mula: Instant, tamat: Instant): Map<Kategori, Julat> {
    val f = Duration.ofMinutes(15)
    val k = Duration.ofMinutes(20)
    val t = Duration.ofMinutes(5)
    return linkedMapOf(
        Kategori.FADHILAT to Julat(mula, mula + f),
        Kategori.IKHTIAR to Julat(mula + f, mula + f + f),
        Kategori.JAWAZ to Julat(mula + f + f, tamat - k),
        Kategori.KARAHAH to Julat(tamat - k, tamat - t),
        Kategori.TAHRIM to Julat(tamat - t, tamat),
    )
}

/** Satu julat waktu fardu: [waktu] bermula pada [dari] dan tamat pada [ke] (`JulatSolat` web). */
data class JulatSolat(val waktu: Waktu, val dari: Instant, val ke: Instant)

/**
 * Setiap julat solat fardu di sekitar [kini], mengikut urutan (`senaraiJulat`). Isyak muncul dua
 * kali (berakhir pada Subuh hari ini, dan bermula malam ini), jadi hari jiran diperlukan; jika
 * tiada, waktu hari ini dianjak sehari (ralat beberapa saat, jauh di bawah sempadan 5 minit).
 */
fun senaraiJulat(hari: WaktuHari, semalam: WaktuHari?, esok: WaktuHari?): List<JulatSolat> {
    val sehari = Duration.ofDays(1)
    val isyakSemalam = semalam?.pada(Waktu.ISYAK) ?: (hari.pada(Waktu.ISYAK) - sehari)
    val subuhEsok = esok?.pada(Waktu.SUBUH) ?: (hari.pada(Waktu.SUBUH) + sehari)
    return listOf(
        JulatSolat(Waktu.ISYAK, isyakSemalam, hari.pada(Waktu.SUBUH)),
        JulatSolat(Waktu.SUBUH, hari.pada(Waktu.SUBUH), hari.pada(Waktu.SYURUK)),
        JulatSolat(Waktu.ZOHOR, hari.pada(Waktu.ZOHOR), hari.pada(Waktu.ASAR)),
        JulatSolat(Waktu.ASAR, hari.pada(Waktu.ASAR), hari.pada(Waktu.MAGHRIB)),
        JulatSolat(Waktu.MAGHRIB, hari.pada(Waktu.MAGHRIB), hari.pada(Waktu.ISYAK)),
        JulatSolat(Waktu.ISYAK, hari.pada(Waktu.ISYAK), subuhEsok),
    )
}

/** Julat waktu fardu yang merangkumi [kini] dan solat yang mana satu (`julatSemasa`), atau null di luar waktu. */
fun julatSemasa(hari: WaktuHari, kini: Instant, semalam: WaktuHari?, esok: WaktuHari?): JulatSolat? =
    senaraiJulat(hari, semalam, esok).firstOrNull { kini >= it.dari && kini < it.ke }

/** Julat pertama yang bermula selepas [kini]: solat dan waktu mula. Null jika tiada lagi dalam senarai. */
fun julatSeterusnya(hari: WaktuHari, kini: Instant, semalam: WaktuHari?, esok: WaktuHari?): Pair<Waktu, Instant>? =
    senaraiJulat(hari, semalam, esok).firstOrNull { it.dari > kini }?.let { it.waktu to it.dari }

/** Kategori semasa dan bila ia bertukar, atau null di luar waktu fardu. */
fun kategoriSemasa(hari: WaktuHari, kini: Instant, semalam: WaktuHari?, esok: WaktuHari?): Pair<Kategori, Instant>? {
    val j = julatSemasa(hari, kini, semalam, esok) ?: return null
    return julatKategori(j.dari, j.ke).entries.firstOrNull { kini >= it.value.dari && kini < it.value.ke }
        ?.let { it.key to it.value.ke }
}

/** Malam yang berkait dengan [kini]: Maghrib hingga Subuh, dan permulaan sepertiga terakhirnya. */
data class Malam(val maghrib: Instant, val subuh: Instant, val dari: Instant)

/**
 * Sebelum Subuh hari ini, malam yang berjalan bermula pada Maghrib semalam; selain itu pada Maghrib
 * hari ini hingga Subuh esok (`sepertigaMalam` web). Hari jiran tiada: waktu hari ini dianjak sehari.
 * Dikongsi oleh skrin Satu Pertiga Malam dan cip kad langit supaya keduanya tidak berbeza.
 */
fun sepertigaMalam(hari: WaktuHari, kini: Instant, semalam: WaktuHari?, esok: WaktuHari?): Malam {
    val sehari = Duration.ofDays(1)
    val subuhIni = hari.pada(Waktu.SUBUH)
    val selepasTengahMalam = kini < subuhIni
    val maghrib = if (selepasTengahMalam) (semalam ?: hari).pada(Waktu.MAGHRIB).let { if (semalam == null) it - sehari else it }
    else hari.pada(Waktu.MAGHRIB)
    val subuh = if (selepasTengahMalam) subuhIni
    else (esok ?: hari).pada(Waktu.SUBUH).let { if (esok == null) it + sehari else it }
    // Seperti Date web: milisaat pecahan dipotong, bukan dibundarkan.
    val ms = subuh.toEpochMilli() - (subuh.toEpochMilli() - maghrib.toEpochMilli()) / 3.0
    return Malam(maghrib, subuh, Instant.ofEpochMilli(ms.toLong()))
}
