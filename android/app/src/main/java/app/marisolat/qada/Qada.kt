package app.marisolat.qada

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Logik tulen Qada Solat: port `app/qada-solat/page.tsx` dan `lib/qada.ts` (web) dan Qada.swift (iOS).
// Tiada Firebase atau Android di sini; stor Firestore dibina di atasnya.

enum class SolatQada(val kunci: String) {
    SUBUH("subuh"), ZOHOR("zohor"), ASAR("asar"), MAGHRIB("maghrib"), ISYAK("isyak"),
}

/** Baki (atau bilangan) qada bagi lima waktu. */
data class KiraQada(
    val subuh: Int = 0, val zohor: Int = 0, val asar: Int = 0, val maghrib: Int = 0, val isyak: Int = 0,
) {
    operator fun get(s: SolatQada): Int = when (s) {
        SolatQada.SUBUH -> subuh
        SolatQada.ZOHOR -> zohor
        SolatQada.ASAR -> asar
        SolatQada.MAGHRIB -> maghrib
        SolatQada.ISYAK -> isyak
    }

    fun dengan(s: SolatQada, nilai: Int): KiraQada = when (s) {
        SolatQada.SUBUH -> copy(subuh = nilai)
        SolatQada.ZOHOR -> copy(zohor = nilai)
        SolatQada.ASAR -> copy(asar = nilai)
        SolatQada.MAGHRIB -> copy(maghrib = nilai)
        SolatQada.ISYAK -> copy(isyak = nilai)
    }

    val jumlah: Int get() = subuh + zohor + asar + maghrib + isyak

    /** Peta Firestore `{subuh: n, ...}`. */
    fun peta(): Map<String, Any?> = SolatQada.entries.associate { it.kunci to this[it] }

    companion object {
        val KOSONG = KiraQada()

        /** Nilai bukan nombor menjadi 0 (seperti `{...DEFAULT, ...data}` web). */
        fun dariPeta(m: Map<String, Any?>): KiraQada =
            SolatQada.entries.fold(KOSONG) { k, s -> k.dengan(s, angka(m[s.kunci]) ?: 0) }
    }
}

/**
 * Nombor Firestore (Long, Int atau Double) kepada Int; selain itu null. Boolean ditolak;
 * Double bukan terhingga atau di luar julat Int ditolak tanpa melempar.
 */
internal fun angka(v: Any?): Int? = when (v) {
    is Int -> v
    is Long -> if (v in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) v.toInt() else null
    is Number -> {
        val d = v.toDouble()
        if (d.isFinite() && d > Int.MIN_VALUE.toDouble() - 1 && d < Int.MAX_VALUE.toDouble() + 1) d.toInt() else null
    }
    else -> null
}

private fun peta0(v: Any?): Map<String, Any?>? {
    if (v !is Map<*, *>) return null
    return v.entries.associate { (it.key as? String ?: "") to it.value }
}

/** Dokumen `users/{uid}/qada/counts`. */
data class RekodQada(
    val kira: KiraQada,
    val kadarHarian: Int,
    val jumlahAwal: Int,
    val streak: Int,
    val logTerakhir: String,
    val solatDikemaskini: String?,
    val masaDikemaskini: String,
    val logHariIni: KiraQada,
    val sebelumLog: KiraQada?,
) {
    /** Semua 13 medan, ditulis penuh (tanpa gabung). `null` kekal sebagai null. */
    fun peta(): Map<String, Any?> = kira.peta() + mapOf(
        "dailyRate" to kadarHarian,
        "initialTotal" to jumlahAwal,
        "streak" to streak,
        "lastLogDate" to logTerakhir,
        "lastUpdatedPrayer" to solatDikemaskini,
        "lastUpdatedAt" to masaDikemaskini,
        "todayLog" to logHariIni.peta(),
        "preLogCounts" to sebelumLog?.peta(),
    )

    companion object {
        val BAHARU = RekodQada(
            kira = KiraQada.KOSONG, kadarHarian = 1, jumlahAwal = 0, streak = 0, logTerakhir = "",
            solatDikemaskini = null, masaDikemaskini = "", logHariIni = KiraQada.KOSONG, sebelumLog = null,
        )

        fun dariPeta(m: Map<String, Any?>): RekodQada = RekodQada(
            kira = KiraQada.dariPeta(m),
            kadarHarian = angka(m["dailyRate"]) ?: 1,
            jumlahAwal = angka(m["initialTotal"]) ?: 0,
            streak = angka(m["streak"]) ?: 0,
            logTerakhir = m["lastLogDate"] as? String ?: "",
            solatDikemaskini = m["lastUpdatedPrayer"] as? String,
            masaDikemaskini = m["lastUpdatedAt"] as? String ?: "",
            logHariIni = peta0(m["todayLog"])?.let { KiraQada.dariPeta(it) } ?: KiraQada.KOSONG,
            sebelumLog = peta0(m["preLogCounts"])?.let { KiraQada.dariPeta(it) },
        )
    }
}

data class HasilLog(
    val rekod: RekodQada,
    val dikurang: Int,
)

data class Anggaran(
    /** Ayat penuh, cth. "11 tahun 3 bulan lagi". */
    val label: String,
    val nilai: Int,
    val unit: String,
    val tarikh: LocalDate,
)

/** Tarikh `YYYY-MM-DD` (seperti `localDateStr` web). */
fun tarikhTempatan(d: LocalDate): String = String.format(Locale.ROOT, "%04d-%02d-%02d", d.year, d.monthValue, d.dayOfMonth)

/** Bilangan hari dari [a] ke [b] (`YYYY-MM-DD`); 999 jika salah satu kosong atau tidak sah. */
fun hariAntara(a: String, b: String): Int {
    if (a.isEmpty() || b.isEmpty()) return 999
    return try {
        ChronoUnit.DAYS.between(LocalDate.parse(a), LocalDate.parse(b)).toInt()
    } catch (_: Exception) {
        999
    }
}

private fun bulanSama(tarikh: String, hariIni: String): Boolean = tarikh.startsWith(hariIni.take(7))

/**
 * Blok muat selepas log masuk: streak mati jika terputus (bulan lain atau jarak > 2 hari);
 * log hari ini dibuang jika bukan hari ini. `second` ialah tulisSemula: streak perlu ditulis semula sebagai 0.
 */
fun muatRekod(r: RekodQada, hariIni: String): Pair<RekodQada, Boolean> {
    val hidup = bulanSama(r.logTerakhir, hariIni) && hariAntara(r.logTerakhir, hariIni) <= 2
    var h = r
    if (!hidup) h = h.copy(streak = 0)
    if (r.logTerakhir != hariIni) h = h.copy(logHariIni = KiraQada.KOSONG, sebelumLog = null)
    return h to (!hidup && r.streak > 0)
}

/** `confirmLog` web: kurangkan baki mengikut [input] (dihadkan pada baki), kemas streak dan log hari ini. */
fun logQada(r: RekodQada, input: KiraQada, hariIni: String, kini: String): HasilLog {
    val sudahLog = r.logTerakhir == hariIni
    val mula = if (sudahLog) {
        KiraQada(
            r.kira.subuh + r.logHariIni.subuh, r.kira.zohor + r.logHariIni.zohor,
            r.kira.asar + r.logHariIni.asar, r.kira.maghrib + r.logHariIni.maghrib,
            r.kira.isyak + r.logHariIni.isyak,
        )
    } else {
        r.kira
    }
    var baru = mula
    var dikurang = 0
    for (s in SolatQada.entries) {
        val kurang = min(input[s], mula[s])
        baru = baru.dengan(s, mula[s] - kurang)
        dikurang += kurang
    }
    val patutLog = !sudahLog && (dikurang > 0 || r.kira.jumlah == 0)
    var h = r.copy(kira = baru, logHariIni = input)
    if (!sudahLog) h = h.copy(sebelumLog = r.kira)
    if (patutLog) {
        val baik = bulanSama(r.logTerakhir, hariIni) && hariAntara(r.logTerakhir, hariIni) <= 2
        h = h.copy(streak = if (baik) r.streak + 1 else 1, logTerakhir = hariIni)
    }
    val dilog = SolatQada.entries.filter { input[it] > 0 }
    if (dilog.isNotEmpty()) {
        h = h.copy(solatDikemaskini = dilog.joinToString(", ") { it.kunci }, masaDikemaskini = kini)
    }
    return HasilLog(h, dikurang)
}

/** Satu ketikan: input baharu untuk [logQada], atau null jika tiada perubahan. */
fun qadaSatu(r: RekodQada, solat: SolatQada, delta: Int, hariIni: String): KiraQada? {
    val sudah = r.logTerakhir == hariIni
    val asas = if (sudah) r.logHariIni else KiraQada.KOSONG
    val maks = r.kira[solat] + (if (sudah) r.logHariIni[solat] else 0)
    val nilai = min(maks, max(0, asas[solat] + delta))
    if (nilai == asas[solat]) return null
    return asas.dengan(solat, nilai)
}

/**
 * Batal hanya untuk log hari ini ([hariIni] diambil ketika ketikan). Selepas tengah malam log
 * semalam tidak boleh dibatalkan: log itu mungkin dari bulan lain.
 */
fun bolehBatal(r: RekodQada, hariIni: String): Boolean = r.logTerakhir.isNotEmpty() && r.logTerakhir == hariIni

/**
 * `undoToday` web: baki + log hari ini (bukan gambar sebelum log, supaya qada automatik yang masuk kemudian
 * tidak terpadam), streak -1, kosongkan tarikh log.
 */
fun batalLog(r: RekodQada): RekodQada {
    val kira = if (r.sebelumLog != null) {
        KiraQada(
            max(0, r.kira.subuh + r.logHariIni.subuh), max(0, r.kira.zohor + r.logHariIni.zohor),
            max(0, r.kira.asar + r.logHariIni.asar), max(0, r.kira.maghrib + r.logHariIni.maghrib),
            max(0, r.kira.isyak + r.logHariIni.isyak),
        )
    } else {
        r.kira
    }
    return r.copy(kira = kira, streak = max(0, r.streak - 1), logTerakhir = "", sebelumLog = null)
}

/**
 * Tulisan baki sebagai beza: baki (dan jumlah awal) ialah [semasa] di pelayan ditambah perubahan tempatan
 * [r] terhadap [asas] (rekod yang diketahui sama dengan pelayan). Tambahan qada automatik dari peranti
 * lain tidak ditimpa; tidak jatuh bawah 0. Medan lain daripada [r].
 */
fun tulisSebagaiBeza(r: RekodQada, asas: RekodQada, semasa: RekodQada): RekodQada {
    var k = r.kira
    for (s in SolatQada.entries) k = k.dengan(s, max(0, semasa.kira[s] + (r.kira[s] - asas.kira[s])))
    return r.copy(kira = k, jumlahAwal = max(0, semasa.jumlahAwal + (r.jumlahAwal - asas.jumlahAwal)))
}

/**
 * Selepas tulisan beza: tambahan peranti lain (yang ditulis [t] melebihi [r]) masuk ke rekod [tempatan],
 * yang mungkin sudah menyimpan suntingan baharu.
 */
fun gabungSelepasTulis(tempatan: RekodQada, r: RekodQada, t: RekodQada): RekodQada {
    var k = tempatan.kira
    for (s in SolatQada.entries) k = k.dengan(s, max(0, tempatan.kira[s] + (t.kira[s] - r.kira[s])))
    return tempatan.copy(kira = k, jumlahAwal = max(0, tempatan.jumlahAwal + (t.jumlahAwal - r.jumlahAwal)))
}

/** Suntingan terus baki satu waktu (`commitPrayerEdit` web). */
fun ubahKira(r: RekodQada, solat: SolatQada, nilai: Int, kini: String): RekodQada =
    r.copy(kira = r.kira.dengan(solat, max(0, nilai)), solatDikemaskini = solat.kunci, masaDikemaskini = kini)

fun ubahKadar(r: RekodQada, delta: Int): RekodQada = r.copy(kadarHarian = max(1, r.kadarHarian + delta))

/** `estimateCompletion` web. [bahasa] ialah "ms" atau "en". */
fun anggaranSiap(jumlah: Int, kadar: Int, bahasa: String, hariIni: LocalDate): Anggaran? {
    if (jumlah <= 0 || kadar <= 0) return null
    val ms = bahasa == "ms"
    fun s(n: Int, satu: String, banyak: String) = if (n == 1) satu else banyak
    val hari = ceil(jumlah.toDouble() / kadar).toInt()
    val tarikh = hariIni.plusDays(hari.toLong())
    val label: String
    val nilai: Int
    val unit: String
    if (hari < 30) {
        label = if (hari == 1) (if (ms) "Esok" else "Tomorrow")
        else if (ms) "$hari hari lagi" else "$hari ${s(hari, "day", "days")} to go"
        nilai = hari; unit = if (ms) "hari" else s(hari, "day", "days")
    } else if (hari < 365) {
        val bln = hari / 30
        val baki = hari % 30
        label = if (baki > 0) {
            if (ms) "$bln bulan $baki hari lagi"
            else "$bln ${s(bln, "month", "months")} $baki ${s(baki, "day", "days")} to go"
        } else {
            if (ms) "$bln bulan lagi" else "$bln ${s(bln, "month", "months")} to go"
        }
        nilai = bln; unit = if (ms) "bulan" else s(bln, "month", "months")
    } else {
        // Dikira daripada jumlah bulan supaya baki tidak pernah "12 bulan" (seperti web).
        val bulan = (hari / 30.44).roundToInt()
        val thn = bulan / 12
        val bln = bulan % 12
        label = if (bln > 0) {
            if (ms) "$thn tahun $bln bulan lagi"
            else "$thn ${s(thn, "year", "years")} $bln ${s(bln, "month", "months")} to go"
        } else {
            if (ms) "$thn tahun lagi" else "$thn ${s(thn, "year", "years")} to go"
        }
        nilai = thn; unit = if (ms) "tahun" else s(thn, "year", "years")
    }
    return Anggaran(label, nilai, unit, tarikh)
}
