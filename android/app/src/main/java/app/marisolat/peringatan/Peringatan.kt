package app.marisolat.peringatan

import app.marisolat.solat.MYT
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.ZoneId

/**
 * Peringatan harian (lib/peringatan.ts web): ayat Al-Quran dan hadis mengikut topik.
 *
 * Fail ini hanya menyimpan RUJUKAN, tidak sekali-kali teks. Teks diambil daripada sumber terbuka
 * yang sama dengan web (lihat [SumberTeks]): api.alquran.cloud bagi Al-Quran (Uthmani, Basmeih,
 * Sahih International) dan fawazahmed0/hadith-api bagi hadis (Inggeris dan Indonesia; tiada
 * terjemahan Melayu rasmi, jadi BM memaparkan terjemahan Indonesia yang dilabel dengan jelas).
 * Penomboran Muslim dalam API itu berbeza daripada penomboran Abdul Baqi, jadi kedua-duanya
 * disimpan: `no` untuk mengambil, `rasmi` untuk dipaparkan dan dipautkan.
 */

/** Topik, dalam susunan web; [warna] ialah indeks palet (0 = w1 ... 5 = w6). Nama dalam strings.xml. */
enum class Topik(val id: String, val warna: Int) {
    KEIBUBAPAAN("keibubapaan", 3),
    SABAR("sabar", 4),
    SOLAT("solat", 1),
    ZIKIR("zikir", 0),
    QURAN("quran", 2),
    RAHMAT("rahmat", 5),
    ;

    companion object {
        /** `topikSemasa()` web: id tersimpan jika sah, jika tidak Keibubapaan. */
        fun dari(id: String?): Topik = entries.firstOrNull { it.id == id } ?: KEIBUBAPAAN
    }
}

enum class Kitab(val id: String, val nama: String) {
    BUKHARI("bukhari", "Sahih al-Bukhari"),
    MUSLIM("muslim", "Sahih Muslim"),
}

sealed class Peringatan {
    abstract val id: String
    abstract val topik: List<Topik>

    data class Ayat(val surah: Int, val ayat: Int, override val topik: List<Topik>) : Peringatan() {
        override val id get() = "q$surah:$ayat"
    }

    data class Hadis(val kitab: Kitab, val no: Int, val rasmi: String, override val topik: List<Topik>) : Peringatan() {
        override val id get() = (if (kitab == Kitab.BUKHARI) "b" else "m") + no
    }
}

private fun q(surah: Int, ayat: Int, vararg t: Topik) = Peringatan.Ayat(surah, ayat, t.toList())
private fun b(no: Int, vararg t: Topik) = Peringatan.Hadis(Kitab.BUKHARI, no, no.toString(), t.toList())
private fun m(no: Int, rasmi: String, vararg t: Topik) = Peringatan.Hadis(Kitab.MUSLIM, no, rasmi, t.toList())

private val KEIBUBAPAAN = Topik.KEIBUBAPAAN
private val SABAR = Topik.SABAR
private val SOLAT = Topik.SOLAT
private val ZIKIR = Topik.ZIKIR
private val QURAN = Topik.QURAN
private val RAHMAT = Topik.RAHMAT

/** Senarai penuh, sama id dan susunan dengan `SEMUA` web. */
val SEMUA: List<Peringatan> = listOf(
    // Keibubapaan
    q(66, 6, KEIBUBAPAAN),
    q(25, 74, KEIBUBAPAAN),
    q(3, 38, KEIBUBAPAAN),
    q(31, 13, KEIBUBAPAAN),
    q(14, 40, KEIBUBAPAAN, SOLAT),
    q(20, 132, KEIBUBAPAAN, SOLAT),
    q(17, 24, KEIBUBAPAAN),
    b(2554, KEIBUBAPAAN),
    b(5997, KEIBUBAPAAN, RAHMAT),
    b(5971, KEIBUBAPAAN),
    m(4223, "1631", KEIBUBAPAAN),

    // Sabar & marah
    q(2, 153, SABAR, SOLAT),
    q(3, 134, SABAR),
    q(94, 5, SABAR, RAHMAT),
    q(39, 10, SABAR),
    q(42, 37, SABAR),
    q(2, 155, SABAR),
    b(6116, SABAR),
    b(6114, SABAR),
    b(1302, SABAR),
    b(6927, SABAR),
    m(6601, "2593", SABAR, RAHMAT),

    // Solat
    q(2, 45, SOLAT, SABAR),
    q(29, 45, SOLAT, QURAN),
    q(20, 14, SOLAT),
    q(4, 103, SOLAT),
    q(2, 238, SOLAT),
    q(23, 2, SOLAT),
    b(528, SOLAT),
    b(527, SOLAT, KEIBUBAPAAN),
    m(550, "233", SOLAT),

    // Zikir & syukur
    q(13, 28, ZIKIR),
    q(2, 152, ZIKIR),
    q(14, 7, ZIKIR),
    q(33, 41, ZIKIR),
    q(16, 18, ZIKIR, RAHMAT),
    q(3, 191, ZIKIR),
    b(6406, ZIKIR),
    b(6407, ZIKIR),
    b(6490, ZIKIR),
    m(7500, "2999", ZIKIR, SABAR),

    // Al-Quran
    q(17, 9, QURAN),
    q(54, 17, QURAN),
    q(73, 4, QURAN),
    q(38, 29, QURAN),
    q(10, 57, QURAN, RAHMAT),
    b(5027, QURAN),
    m(1874, "804", QURAN),

    // Harapan & rahmat
    q(39, 53, RAHMAT),
    q(7, 156, RAHMAT),
    q(12, 87, RAHMAT),
    q(2, 186, RAHMAT),
    q(65, 3, RAHMAT),
    q(6, 54, RAHMAT),
    b(6307, RAHMAT, ZIKIR),
    b(7405, RAHMAT, ZIKIR),
    b(6469, RAHMAT),
    m(6859, "2702", RAHMAT, ZIKIR),
)

private val IKUT_ID = SEMUA.associateBy { it.id }

fun cariPeringatan(id: String): Peringatan? = IKUT_ID[id]

/** Sumber asal untuk dibaca penuh: quran.com atau sunnah.com. */
fun pautan(p: Peringatan): String = when (p) {
    is Peringatan.Ayat -> "https://quran.com/${p.surah}/${p.ayat}"
    is Peringatan.Hadis -> "https://sunnah.com/${p.kitab.id}:${p.rasmi}"
}

/** Baris rujukan kad: "Al-Furqaan 25:74" (nama surah dari API) atau "Sahih Muslim 1631". */
fun rujukan(p: Peringatan, surah: String?): String = when (p) {
    is Peringatan.Ayat -> "${surah ?: ""} ${p.surah}:${p.ayat}".trim()
    is Peringatan.Hadis -> "${p.kitab.nama} ${p.rasmi}"
}

/* ── Teks ───────────────────────────────────────────────────────────────── */

@Serializable
data class Teks(
    /** Teks Arab: Al-Quran sahaja; hadis dalam API membawa sanad penuh. */
    val arab: String? = null,
    val en: String,
    /** Melayu (Basmeih) bagi Al-Quran, Indonesia bagi hadis. */
    val bm: String,
    /** Nama surah, cth. "Al-Furqaan". */
    val surah: String? = null,
)

private val json = Json { ignoreUnknownKeys = true }

/** Jawapan `/v1/ayah/{s}:{a}/editions/quran-uthmani,ms.basmeih,en.sahih` (susunan edisi itu). */
fun huraiAyat(badan: String): Teks {
    val data = json.parseToJsonElement(badan).jsonObject.getValue("data").jsonArray
    fun teks(i: Int) = data[i].jsonObject.getValue("text").jsonPrimitive.content
    val surah = (data[2].jsonObject["surah"] as? JsonObject)?.get("englishName")?.jsonPrimitive?.contentOrNull
    return Teks(arab = teks(0), bm = teks(1), en = teks(2), surah = surah)
}

/** Jawapan hadith-api `{edisi}/{no}.json`: teks hadis pertama, dipangkas. */
fun huraiHadis(badan: String): String {
    val h = json.parseToJsonElement(badan).jsonObject["hadiths"]?.jsonArray?.firstOrNull()?.jsonObject
    return h?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty().trim()
}

/* ── Pilihan harian ─────────────────────────────────────────────────────── */

/**
 * `hariKe()` web: `floor(tengah malam tempatan dalam ms / 86 400 000)`. Dalam MYT (UTC+8) ini
 * ialah hari epoch tarikh itu tolak satu, jadi pasangan hari sama seperti di web.
 */
fun hariKe(tarikh: LocalDate, zon: ZoneId = MYT): Long =
    Math.floorDiv(tarikh.atStartOfDay(zon).toInstant().toEpochMilli(), 86_400_000L)

/**
 * Sepasang peringatan, satu ayat dan satu hadis, bagi topik itu. Pasangan yang sama sepanjang
 * hari; [anjakan] ialah butang "Lain".
 */
fun pasanganHari(topik: Topik, hari: Long, anjakan: Int = 0): List<Peringatan> {
    val dalam = SEMUA.filter { topik in it.topik }
    val ayat = dalam.filterIsInstance<Peringatan.Ayat>()
    val hadis = dalam.filterIsInstance<Peringatan.Hadis>()
    val n = hari + anjakan
    return listOfNotNull(
        ayat.takeIf { it.isNotEmpty() }?.get(Math.floorMod(n, ayat.size.toLong()).toInt()),
        hadis.takeIf { it.isNotEmpty() }?.get(Math.floorMod(n, hadis.size.toLong()).toInt()),
    )
}

/* ── Tapisan dan halaman ────────────────────────────────────────────────── */

/** Cip tapisan halaman Peringatan: Semua, satu topik, atau Disimpan. */
sealed interface Tapis {
    data object Semua : Tapis
    data object Disimpan : Tapis
    data class IkutTopik(val topik: Topik) : Tapis
}

fun tapis(t: Tapis, simpanan: List<String>): List<Peringatan> = when (t) {
    Tapis.Semua -> SEMUA
    Tapis.Disimpan -> simpanan.mapNotNull(::cariPeringatan)
    is Tapis.IkutTopik -> SEMUA.filter { t.topik in it.topik }
}

/** Enam sehalaman: cukup untuk dibaca sekali duduk, dan hanya enam kad mengambil teks serentak. */
const val SEHALAMAN = 6

fun jumlahHalaman(bilangan: Int): Int = maxOf(1, (bilangan + SEHALAMAN - 1) / SEHALAMAN)

/** Item halaman [semasa] (bermula 1). */
fun <T> potongHalaman(senarai: List<T>, semasa: Int): List<T> =
    senarai.drop((semasa - 1) * SEHALAMAN).take(SEHALAMAN)

/** Julat "a–b daripada n" bagi halaman [semasa]. */
fun julat(semasa: Int, bilangan: Int): Pair<Int, Int> =
    ((semasa - 1) * SEHALAMAN + 1) to minOf(semasa * SEHALAMAN, bilangan)

/** Halaman pertama, terakhir dan jiran halaman semasa; selebihnya null ("…") supaya muat pada telefon. */
fun nomborHalaman(semasa: Int, jumlah: Int): List<Int?> {
    if (jumlah <= 5) return (1..jumlah).toList()
    val susun = setOf(1, jumlah, semasa - 1, semasa, semasa + 1).filter { it in 1..jumlah }.sorted()
    val hasil = mutableListOf<Int?>()
    susun.forEachIndexed { i, n ->
        if (i > 0 && n - susun[i - 1] > 1) hasil += null
        hasil += n
    }
    return hasil
}

/** `togolSimpan` web: yang baru disimpan di hadapan; yang sedia ada dibuang. */
fun togol(simpanan: List<String>, id: String): List<String> =
    if (id in simpanan) simpanan - id else listOf(id) + simpanan

/* ── Rupa ───────────────────────────────────────────────────────────────── */

/** Urutan warna pastel untuk kad berturutan: kad bersebelahan sentiasa berbeza warna. */
val PUTARAN = listOf(3, 0, 1, 4, 5, 2)

/**
 * Indeks palet kad: berputar mengikut kedudukan dalam senarai supaya halaman berwarna-warni
 * walaupun semua kad satu topik; tanpa kedudukan, warna topik pertamanya.
 */
fun warnaKad(p: Peringatan, kedudukan: Int?): Int =
    if (kedudukan != null) PUTARAN[Math.floorMod(kedudukan, PUTARAN.size)] else p.topik.first().warna

private const val ANGKA_ARAB = "٠١٢٣٤٥٦٧٨٩"

/** 74 → "٧٤", untuk penanda nombor ayat. */
fun angkaArab(n: Int): String = n.toString().map { ANGKA_ARAB[it - '0'] }.joinToString("")
