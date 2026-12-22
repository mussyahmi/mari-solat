package app.marisolat.amalan

/**
 * Uzur syar'i (haid / nifas): julat tarikh di mana amalan Solat tidak dinilai.
 * Port `lib/uzur.ts`. Tarikh "yyyy-MM-dd", julat inklusif.
 */
data class Uzur(val id: String, val jenis: String, val mula: String, val tamat: String)

/** Panjang lalai, inklusif: tamat = mula + panjang - 1. */
val PANJANG_LALAI: Map<String, Int> = mapOf("haid" to 7, "nifas" to 40)

/** Had paling panjang; menghalang salah taip tahun. */
const val PANJANG_MAKS = 60

/** Rekod uzur yang meliputi tarikh ini, jika ada. */
fun uzurPada(senarai: List<Uzur>, s: String): Uzur? =
    senarai.firstOrNull { it.mula <= s && s <= it.tamat }

/** Butang Haid / Nifas dipaparkan melainkan disembunyikan; hari dalam rekod tetap menunjukkan pil untuk diurus. */
fun tunjukButangUzur(sembunyi: Boolean, aktif: Uzur?): Boolean = !sembunyi || aktif != null

fun tamatLalai(jenis: String, mula: String): String =
    tambahHari(mula, (PANJANG_LALAI[jenis] ?: 7) - 1)

fun sahUzur(u: Uzur, hariIni: String): Boolean {
    if (u.jenis != "haid" && u.jenis != "nifas") return false
    if (u.mula > hariIni || u.mula > u.tamat) return false
    return u.tamat <= tambahHari(u.mula, PANJANG_MAKS - 1)
}

/** Id rekod lain yang bertindih dengan [baru] (rekod itu sendiri dikecualikan). */
fun bertindih(senarai: List<Uzur>, baru: Uzur): List<String> =
    senarai.filter { it.id != baru.id && it.mula <= baru.tamat && baru.mula <= it.tamat }.map { it.id }

/** "Tamat awal": uzur berakhir semalam. null bermakna rekod dipadam (bermula hari ini atau kemudian). */
fun tamatAwal(u: Uzur, hariIni: String): Uzur? {
    val tamat = minOf(u.tamat, tambahHari(hariIni, -1))
    return if (tamat < u.mula) null else u.copy(tamat = tamat)
}

/** Rekod yang berakhir semalam: hari ini hari pertama bersih. */
fun hariSelepasUzur(senarai: List<Uzur>, s: String): Uzur? {
    val semalam = tambahHari(s, -1)
    return senarai.firstOrNull { it.tamat == semalam }
}
