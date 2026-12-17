package app.marisolat.amalan

import java.time.LocalDate

/** Port of web `lib/amalan.ts` rules. Dates are "YYYY-MM-DD" strings. */

fun tambahHari(s: String, n: Int): String = LocalDate.parse(s).plusDays(n.toLong()).toString()

/** Date.getDay(): 0 = Sunday ... 6 = Saturday. */
private fun hariMinggu(s: String): Int = LocalDate.parse(s).dayOfWeek.value % 7

/** Adakah amalan ini perlu dibuat pada tarikh ini? */
fun dijadualkan(a: Amalan, s: String, hijri: Hijri, uzur: List<Uzur> = emptyList()): Boolean {
    if (s < a.mula) return false
    if (a.jenis == "solat" && uzurPada(uzur, s) != null) return false
    val j = a.jadual
    if (a.jenis != "jadual" || j == null) return true
    return when (j) {
        Jadual.Harian -> true
        is Jadual.Hari -> j.hari.contains(hariMinggu(s))
        is Jadual.HijriTarikh -> hijri.pada(s)?.let { j.tarikh.contains(it.third) } ?: false
        Jadual.Syawal -> hijri.pada(s)?.let { it.second == SYAWAL } ?: false
    }
}

fun kadarZikir(log: LogHari?, n: Int): Double {
    if (log?.slot == null || n == 0) return 0.0
    val bil = log.n ?: n
    var ditanda = 0
    for (s in SLOT) ditanda += minOf(log.slot[s]?.size ?: 0, bil)
    return ditanda.toDouble() / (bil * SLOT.size)
}

fun slotLengkap(log: LogHari?, slot: String, n: Int): Boolean {
    val bil = log?.n ?: n
    return bil > 0 && (log?.slot?.get(slot)?.size ?: 0) >= bil
}

fun adalahQuran(a: Amalan): Boolean =
    a.jenis == "sasaran" && (a.quran == true || Regex("qur", RegexOption.IGNORE_CASE).containsMatchIn(a.nama))

fun adalahLalai(a: Amalan): Boolean = a.jenis == "solat" || a.jenis == "zikir" || adalahQuran(a)

fun nilai(a: Amalan, log: LogTahun, dari: String, hingga: String, hariIni: String, hijri: Hijri,
    uzur: List<Uzur> = emptyList()): Nilaian {
    val petak = LinkedHashMap<String, Petak>()
    val bakiMasuk = LinkedHashMap<String, Int>()
    val mula = if (a.jenis == "sasaran" && a.mula < dari) a.mula else dari
    val sasaran = maxOf(a.sasaran ?: 1, 1)
    val n = a.item?.size ?: 0
    var baki = 0

    var s = mula
    while (s <= hingga) {
        val cur = s
        s = tambahHari(s, 1)
        val papar = cur >= dari
        val lepas = cur < hariIni
        val hari = log[cur]

        if (!dijadualkan(a, cur, hijri, uzur)) {
            if (papar) petak[cur] = Petak.Tiada
            continue
        }

        if (a.jenis == "sasaran") {
            bakiMasuk[cur] = baki
            if (cur > hariIni) { if (papar) petak[cur] = Petak.Kosong; continue }
            val dibuat = hari?.jumlah ?: 0
            val lebihan = maxOf(dibuat - sasaran, 0)
            val dilunas = minOf(lebihan, baki)
            baki -= dilunas
            if (lepas && dibuat < sasaran && adalahQuran(a)) baki += sasaran - dibuat

            if (!papar) continue
            petak[cur] = when {
                dilunas > 0 -> Petak.Qada(dilunas)
                dibuat >= sasaran -> Petak.Penuh
                dibuat > 0 -> Petak.Separa(dibuat.toDouble() / sasaran)
                else -> if (lepas) Petak.Terlepas else Petak.Kosong
            }
            continue
        }

        if (!papar) continue

        if (a.jenis == "zikir") {
            val k = kadarZikir(hari, n)
            petak[cur] = when {
                k >= 1 -> Petak.Penuh
                k > 0 -> Petak.Separa(k)
                else -> if (lepas) Petak.Terlepas else Petak.Kosong
            }
            continue
        }

        if (a.jenis == "solat") {
            val k = (hari?.solat?.size ?: 0).toDouble() / SLOT.size
            petak[cur] = when {
                k >= 1 -> Petak.Penuh
                k > 0 -> Petak.Separa(k)
                else -> if (lepas) Petak.Terlepas else Petak.Kosong
            }
            continue
        }

        // jadual
        petak[cur] = when {
            hari?.selesai == true -> Petak.Penuh
            a.jadual == Jadual.Syawal -> Petak.Kosong
            else -> if (lepas) Petak.Terlepas else Petak.Kosong
        }
    }
    return Nilaian(petak, bakiMasuk)
}

/** Baki terkumpul sehingga (tidak termasuk) tarikh ini. */
fun bakiSebelum(a: Amalan, log: LogTahun, s: String, hariIni: String, hijri: Hijri): Int {
    if (!adalahQuran(a) || s < a.mula) return 0
    return nilai(a, log, s, s, hariIni, hijri).bakiMasuk[s] ?: 0
}

/** Hari Syawal yang sudah berpuasa dalam tahun Hijri tarikh ini. */
fun kiraSyawal(log: LogTahun, s: String, hijri: Hijri): Int {
    val h = hijri.pada(s) ?: return 0
    return log.entries.count { (t, l) ->
        if (l.selesai != true) return@count false
        val x = hijri.pada(t)
        x?.first == h.first && x.second == SYAWAL
    }
}

private val ABJAD = "0123456789abcdefghijklmnopqrstuvwxyz"
fun idBaru(): String = buildString { repeat(8) { append(ABJAD[kotlin.random.Random.nextInt(ABJAD.length)]) } }

private class TeksCadangan(val quran: String, val unit: String, val zikir: String, val solat: String)

private val CADANGAN_MS = TeksCadangan("Membaca Al-Quran", "muka surat", "Zikir selepas solat", "Solat 5 waktu")
private val CADANGAN_EN = TeksCadangan("Reading the Quran", "pages", "Zikir after prayer", "Five daily prayers")
private val ITEM_CADANGAN = listOf("Subhanallah 33x", "Alhamdulillah 33x", "Allahu Akbar 33x", "Ayatul Kursi")

/** Cadangan untuk permulaan; id is empty (Firestore assigns it). */
fun cadangan(hariIni: String, bahasa: String): List<Amalan> {
    val t = if (bahasa == "en") CADANGAN_EN else CADANGAN_MS
    return listOf(
        Amalan(id = "", nama = t.solat, jenis = "solat", mula = hariIni, susunan = 0, warna = 2),
        Amalan(id = "", nama = t.zikir, jenis = "zikir", mula = hariIni, susunan = 1, warna = 1,
            item = ITEM_CADANGAN.map { ItemZikir(idBaru(), it) }),
        Amalan(id = "", nama = t.quran, jenis = "sasaran", sasaran = 1, unit = t.unit, mula = hariIni,
            susunan = 2, warna = 0, quran = true),
    )
}

private class UnitDikenali(val ms: String, val en: List<String>)

private val UNIT_DIKENALI = listOf(
    UnitDikenali("muka surat", listOf("page", "pages")),
    UnitDikenali("kali", listOf("time", "times")),
    UnitDikenali("juzuk", listOf("juz", "juz")),
    UnitDikenali("ayat", listOf("verse", "verses")),
)

fun unitPapar(unit: String?, bahasa: String, n: Int = 2): String {
    val u = (unit ?: "").trim()
    val low = u.lowercase()
    val kenal = UNIT_DIKENALI.firstOrNull { it.ms == low || it.en.contains(low) } ?: return u
    return if (bahasa == "ms") kenal.ms else kenal.en[if (n == 1) 0 else 1]
}

fun susunAmalan(senarai: List<Amalan>): List<Amalan> {
    fun pangkat(a: Amalan) = when (a.jenis) { "solat" -> 0; "zikir" -> 1; else -> 2 }
    return senarai.sortedWith(compareBy<Amalan> { pangkat(it) }.thenBy { it.susunan })
}
