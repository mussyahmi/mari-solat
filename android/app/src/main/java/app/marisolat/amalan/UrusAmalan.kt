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
        quran = asal?.quran?.takeIf { it },
        // Warna disimpan sentiasa: pilihan draf, atau warna semasa amalan asal (`warna ?? susunan`), atau susunan.
        warna = d.warna ?: (asal?.let { indeksWarna(it) } ?: susunan),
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

/** Terapkan nama yang sedang ditaip (belum disimpan) pada senarai; nama kosong atau tidak berubah diabaikan. */
fun terapkanNama(senarai: List<ItemZikir>, draf: Map<String, String>): List<ItemZikir> =
    senarai.map { z -> draf[z.id]?.trim()?.takeIf { it.isNotEmpty() }?.let { z.copy(nama = it) } ?: z }

fun alihItem(senarai: List<ItemZikir>, i: Int, arah: Int): List<ItemZikir> {
    val j = i + arah
    if (i !in senarai.indices || j !in senarai.indices) return senarai
    return senarai.toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }
}

fun buangItem(senarai: List<ItemZikir>, id: String): List<ItemZikir> = senarai.filter { it.id != id }

/* ── Sunting zikir pada kad Hari ini ───────────────────────────────── */

/** Seperti web: item terakhir tidak boleh dibuang (senarai tidak boleh kosong). */
fun bolehBuangItem(senarai: List<ItemZikir>): Boolean = senarai.size > 1

/** Keadaan sebelum buang: senarai penuh dan tanda hari ini (null jika bukan hari ini atau tiada tanda). */
data class PotretBuang(val senarai: List<ItemZikir>, val slot: Map<String, List<String>>?)

data class HasilBuang(val baru: List<ItemZikir>, val potret: PotretBuang)

/** Web `buang`: potret senarai dan tanda hari ini, kemudian buang item. */
fun buangDenganPotret(senarai: List<ItemZikir>, id: String, logHariIni: LogHari?, hariIni: Boolean): HasilBuang =
    HasilBuang(buangItem(senarai, id), PotretBuang(senarai, if (hariIni) logHariIni?.slot else null))

/** Senarai item yang sebenar: tulisan tempatan yang belum disahkan menindih snapshot pelayan. */
fun itemEfektif(pelayan: List<ItemZikir>?, lokal: List<ItemZikir>?): List<ItemZikir>? = lokal ?: pelayan

/** Letakkan senarai item tempatan pada amalan yang ada tindihan. */
fun gunaItemLokal(amalan: List<Amalan>, lokal: Map<String, List<ItemZikir>>): List<Amalan> =
    if (lokal.isEmpty()) amalan else amalan.map { a -> lokal[a.id]?.let { a.copy(item = it) } ?: a }

/** Buang tindihan yang sudah sama dengan snapshot pelayan. */
fun bersihItemLokal(amalan: List<Amalan>, lokal: Map<String, List<ItemZikir>>): Map<String, List<ItemZikir>> =
    if (lokal.isEmpty()) lokal else lokal.filter { (id, senarai) -> amalan.firstOrNull { it.id == id }?.item != senarai }

/**
 * Potret untuk Buat asal: jika toast untuk amalan yang sama masih ada ([lama]), kekalkan potret asal
 * supaya Buat asal memulihkan semua yang dibuang sejak itu; selain itu potret baharu.
 */
fun potretKekal(lama: Pair<String, PotretBuang>?, idAmalan: String, baru: PotretBuang): PotretBuang =
    if (lama != null && lama.first == idAmalan) lama.second else baru

/**
 * Web `simpanSenarai`: rekod hari ini mengikut senarai baharu (id yang tinggal sahaja, `n` baharu).
 * Null jika hari ini belum ada tanda `slot` (tiada apa untuk ditulis).
 */
fun logSelepasSenarai(log: LogHari?, senarai: List<ItemZikir>): LogHari? {
    val asal = log?.slot ?: return null
    val slot = SLOT.associateWith { k -> asal[k].orEmpty().filter { id -> senarai.any { it.id == id } } }
    return log.copy(slot = slot, n = senarai.size)
}

/** Log untuk Buat asal: tanda hari ini seperti sebelum buang; null jika tiada potret tanda. */
fun logPulih(p: PotretBuang, hariIni: LogHari?): LogHari? {
    val slot = p.slot ?: return null
    return (hariIni ?: LogHari()).copy(slot = slot, n = p.senarai.size)
}

/** Web `tulisSlot`: semua lima slot ditulis; hanya id yang masih ada dalam [idItem] disimpan. */
fun tulisSlotZikir(log: LogHari?, slot: String, ids: List<String>, idItem: List<String>): LogHari {
    val asal = log ?: LogHari()
    val s = SLOT.associateWith { asal.slot?.get(it).orEmpty() }.toMutableMap()
    s[slot] = ids.filter { it in idItem }
    return asal.copy(slot = s, n = idItem.size)
}

/** Hari ini dinilai dengan senarai semasa; hari lepas kekal dengan `n` yang direkod. */
fun logPapar(log: LogHari?, n: Int, hariIni: Boolean): LogHari? =
    if (hariIni && log != null) log.copy(n = n) else log

fun bilWaktuSiap(log: LogHari?, n: Int, hariIni: Boolean): Int {
    val l = logPapar(log, n, hariIni)
    return SLOT.count { slotLengkap(l, it, n) }
}

enum class Segmen { KOSONG, SEPARA, PENUH }

/** Lima segmen, satu bagi setiap waktu; [log] sudah dinilai dengan `n` yang betul. */
fun segmenWaktu(log: LogHari?, n: Int): List<Segmen> = SLOT.map { s ->
    when {
        slotLengkap(log, s, n) -> Segmen.PENUH
        (log?.slot?.get(s)?.size ?: 0) > 0 -> Segmen.SEPARA
        else -> Segmen.KOSONG
    }
}

/** Solat fardu terakhir yang sudah masuk waktu (web `slotSekarang`); null jika tiada data atau belum Subuh. */
fun slotSemasa(masa: Map<app.marisolat.solat.Waktu, java.time.Instant>?, kini: java.time.Instant): String? {
    if (masa == null) return null
    return SLOT.lastOrNull { s ->
        val t = masa[app.marisolat.solat.Waktu.valueOf(s.uppercase())] ?: return@lastOrNull false
        !t.isAfter(kini)
    }
}
