package app.marisolat.amalan

/**
 * Logik tulen borang amalan dan senarai "Amalan saya" (web `BorangAmalan.tsx` dan `page.tsx`
 * ~390-455). Tiada Android di sini supaya boleh diuji unit.
 */

/** Draf borang, setara `Draf` web: `Omit<Amalan, 'id' | 'susunan'>` dengan `item` dan `jadual` boleh kosong. */
data class DrafAmalan(
    val nama: String = "",
    val jenis: String = "sasaran",
    val sasaran: Int? = 1,
    val unit: String? = null,
    val item: List<ItemZikir> = emptyList(),
    val jadual: Jadual = JADUAL_HARI_LALAI,
    val mula: String,
    val warna: Int? = null,
)

/** Pilihan awal bila memilih "Hari dalam minggu": Isnin dan Khamis. */
val JADUAL_HARI_LALAI = Jadual.Hari(listOf(1, 4))

/** Pilihan awal bila memilih "Tarikh Hijri": Ayyamul Bidh. */
val JADUAL_HIJRI_LALAI = Jadual.HijriTarikh(listOf(13, 14, 15))

/** Hari dalam minggu dipaparkan Isnin dahulu: 1..6 kemudian 0 (Ahad), seperti web. */
val URUTAN_HARI_BORANG = listOf(1, 2, 3, 4, 5, 6, 0)

/** Draf amalan baru: sasaran 1 dalam unit lalai bahasa semasa, bermula hari ini. */
fun drafBaru(hariIni: String, unitLalai: String) =
    DrafAmalan(unit = unitLalai, mula = hariIni)

/** Draf untuk mengubah amalan sedia ada; warna jatuh ke `susunan` seperti `warnaAmalan` web. */
fun drafDari(a: Amalan) = DrafAmalan(
    nama = a.nama, jenis = a.jenis, sasaran = a.sasaran, unit = a.unit,
    item = a.item.orEmpty(), jadual = a.jadual ?: JADUAL_HARI_LALAI, mula = a.mula,
    warna = a.warna ?: a.susunan,
)

/** Jenis jadual "hari", "hijri", "syawal" atau "harian" dengan nilai awalnya. */
fun jadualUntuk(jenis: String): Jadual = when (jenis) {
    "hari" -> JADUAL_HARI_LALAI
    "hijri" -> JADUAL_HIJRI_LALAI
    "syawal" -> Jadual.Syawal
    else -> Jadual.Harian
}

fun jenisJadual(j: Jadual): String = when (j) {
    Jadual.Harian -> "harian"
    is Jadual.Hari -> "hari"
    is Jadual.HijriTarikh -> "hijri"
    Jadual.Syawal -> "syawal"
}

/** Togol satu hari dalam minggu; susunan dipilih dikekalkan (tambah di hujung), seperti web. */
fun togolHari(j: Jadual.Hari, h: Int) =
    Jadual.Hari(if (h in j.hari) j.hari - h else j.hari + h)

fun togolTarikhHijri(j: Jadual.HijriTarikh, t: Int) =
    Jadual.HijriTarikh(if (t in j.tarikh) j.tarikh - t else j.tarikh + t)

/** Medan "Sehari": digit sahaja; 0 atau kosong menjadi null (web `|| undefined`). */
fun sasaranDariTeks(s: String): Int? = s.filter(Char::isDigit).take(6).toIntOrNull()?.takeIf { it > 0 }

/** Boleh disimpan? Peraturan sama seperti `sah` dalam `BorangAmalan.tsx`. */
fun sahDraf(d: DrafAmalan): Boolean {
    if (d.nama.trim().isEmpty()) return false
    if (d.jenis == "sasaran" && (d.sasaran ?: 0) < 1) return false
    if (d.jenis == "zikir" && d.item.isEmpty()) return false
    if (d.jenis == "jadual") {
        return when (val j = d.jadual) {
            is Jadual.Hari -> j.hari.isNotEmpty()
            is Jadual.HijriTarikh -> j.tarikh.isNotEmpty()
            Jadual.Syawal, Jadual.Harian -> true
        }
    }
    return true
}

/**
 * Draf menjadi dokumen amalan: hanya medan jenis itu disimpan (`bersih` web). [unitGanti] ialah
 * unit bila medan unit kosong. Semasa mengubah, `penanda` dan `quran` amalan asal dikekalkan
 * (web menimpa seluruh dokumen dan kehilangannya; medan ini tidak pernah ada dalam borang).
 */
fun binaAmalan(d: DrafAmalan, id: String, susunan: Int, unitGanti: String, asal: Amalan? = null): Amalan =
    Amalan(
        id = id,
        nama = d.nama.trim(),
        jenis = d.jenis,
        sasaran = if (d.jenis == "sasaran") d.sasaran else null,
        unit = if (d.jenis == "sasaran") (d.unit?.trim()?.takeIf { it.isNotEmpty() } ?: unitGanti) else null,
        item = if (d.jenis == "zikir") d.item else null,
        jadual = if (d.jenis == "jadual") d.jadual else null,
        penanda = asal?.penanda,
        quran = asal?.quran,
        warna = d.warna,
        mula = d.mula,
        susunan = susunan,
    )

/** `susunan` untuk amalan baru: selepas yang terakhir (web `reduce(max(susunan + 1), 0)`). */
fun susunanBaru(senarai: List<Amalan>): Int = senarai.fold(0) { m, a -> maxOf(m, a.susunan + 1) }

/** Hanya amalan bukan lalai boleh dipadam. */
fun bolehPadam(a: Amalan): Boolean = !adalahLalai(a)

/** Anak panah naik dimatikan untuk indeks 0..2 (Solat, Zikir dan baris ketiga disematkan di atas). */
fun bolehNaik(i: Int): Boolean = i > 2

fun bolehTurun(i: Int, jumlah: Int): Boolean = i < jumlah - 1

/**
 * Tukar `susunan` amalan ke-[i] dengan jiran ke [arah] (-1 atas, 1 bawah) dalam senarai yang
 * sudah disusun. Pulangan: id ke `susunan` baharu untuk ditulis dalam satu batch; kosong jika
 * pergerakan tidak dibenarkan. Dua amalan lama berkongsi `susunan` sama: jiran digeser satu
 * ke arah bertentangan supaya pertukaran benar-benar berlaku (web `a.susunan === b.susunan`).
 */
fun tukarSusunan(tersusun: List<Amalan>, i: Int, arah: Int): Map<String, Int> {
    if (arah != -1 && arah != 1) return emptyMap()
    if (i !in tersusun.indices || i + arah !in tersusun.indices) return emptyMap()
    if (arah == -1 && !bolehNaik(i)) return emptyMap()
    val a = tersusun[i]
    val b = tersusun[i + arah]
    return linkedMapOf(
        a.id to b.susunan,
        b.id to if (a.susunan == b.susunan) a.susunan - arah else a.susunan,
    )
}

/* ── Senarai item zikir dalam borang ───────────────────────────────── */

/** Tambah item; nama dipangkas, kosong diabaikan. */
fun tambahItem(senarai: List<ItemZikir>, nama: String, id: String = idBaru()): List<ItemZikir> {
    val n = nama.trim()
    return if (n.isEmpty()) senarai else senarai + ItemZikir(id, n)
}

fun namaItem(senarai: List<ItemZikir>, id: String, nama: String): List<ItemZikir> =
    senarai.map { if (it.id == id) it.copy(nama = nama) else it }

fun alihItem(senarai: List<ItemZikir>, i: Int, arah: Int): List<ItemZikir> {
    val j = i + arah
    if (i !in senarai.indices || j !in senarai.indices) return senarai
    return senarai.toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }
}

fun buangItem(senarai: List<ItemZikir>, id: String): List<ItemZikir> = senarai.filter { it.id != id }
