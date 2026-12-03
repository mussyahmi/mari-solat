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

/**
 * Julat waktu fardu yang merangkumi [kini] (`julatSemasa`). Isyak melintasi tengah malam, jadi
 * hari jiran digunakan; jika tiada, waktu hari ini dianjak sehari (ralat beberapa saat).
 */
fun julatSemasa(hari: WaktuHari, kini: Instant, semalam: WaktuHari?, esok: WaktuHari?): Julat? {
    val sehari = Duration.ofDays(1)
    val isyakSemalam = semalam?.pada(Waktu.ISYAK) ?: (hari.pada(Waktu.ISYAK) - sehari)
    val subuhEsok = esok?.pada(Waktu.SUBUH) ?: (hari.pada(Waktu.SUBUH) + sehari)
    return listOf(
        Julat(isyakSemalam, hari.pada(Waktu.SUBUH)),
        Julat(hari.pada(Waktu.SUBUH), hari.pada(Waktu.SYURUK)),
        Julat(hari.pada(Waktu.ZOHOR), hari.pada(Waktu.ASAR)),
        Julat(hari.pada(Waktu.ASAR), hari.pada(Waktu.MAGHRIB)),
        Julat(hari.pada(Waktu.MAGHRIB), hari.pada(Waktu.ISYAK)),
        Julat(hari.pada(Waktu.ISYAK), subuhEsok),
    ).firstOrNull { kini >= it.dari && kini < it.ke }
}

/** Kategori semasa dan bila ia bertukar, atau null di luar waktu fardu. */
fun kategoriSemasa(hari: WaktuHari, kini: Instant, semalam: WaktuHari?, esok: WaktuHari?): Pair<Kategori, Instant>? {
    val j = julatSemasa(hari, kini, semalam, esok) ?: return null
    return julatKategori(j.dari, j.ke).entries.firstOrNull { kini >= it.value.dari && kini < it.value.ke }
        ?.let { it.key to it.value.ke }
}

/**
 * Satu pertiga malam yang akan datang atau sedang berjalan (halaman utama web): dari Maghrib
 * hingga Subuh berikutnya; selepas tengah malam, malam yang bermula semalam.
 */
fun sepertigaMalam(hari: WaktuHari, kini: Instant, esok: WaktuHari?): Julat? {
    val subuhIni = hari.pada(Waktu.SUBUH)
    val selepasTengahMalam = kini < subuhIni
    val tamat = if (selepasTengahMalam) subuhIni else (esok?.pada(Waktu.SUBUH) ?: return null)
    val mula = if (selepasTengahMalam) hari.pada(Waktu.MAGHRIB) - Duration.ofDays(1) else hari.pada(Waktu.MAGHRIB)
    val jumlah = Duration.between(mula, tamat)
    if (jumlah.isNegative || jumlah.isZero) return null
    return Julat(tamat - jumlah.dividedBy(3), tamat)
}
