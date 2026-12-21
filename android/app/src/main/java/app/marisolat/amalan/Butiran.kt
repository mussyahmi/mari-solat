package app.marisolat.amalan

import app.marisolat.solat.Waktu
import java.time.Instant

/** Butiran kad Hari ini, sama dengan `app/amalan/page.tsx` dan `components/SenaraiSolat.tsx`. */

/** Tarikh paling awal yang boleh dilayari: `mula` terawal antara amalan, atau hari ini (web `awalRekod`). */
fun awalNavigasi(senarai: List<Amalan>, hariIni: String): String =
    senarai.fold(hariIni) { m, a -> if (a.mula < m) a.mula else m }

/** Solat yang waktunya belum masuk hari ini ditolak. Hari lepas dan hari tanpa data waktu dibenarkan. */
fun solatBelumMasuk(w: Waktu, masa: Map<Waktu, Instant>?, kini: Instant, dipilih: String, hariIni: String): Boolean {
    if (dipilih != hariIni) return false
    val m = masa?.get(w) ?: return false
    return m.isAfter(kini)
}

/** Waktu fardu yang sedang berjalan (`slotSemasa` web): Subuh hingga Syuruk, kemudian setiap waktu hingga yang berikutnya. */
fun waktuSemasa(masa: Map<Waktu, Instant>?, kini: Instant): Waktu? {
    if (masa == null) return null
    fun sudah(w: Waktu) = masa[w]?.let { !kini.isBefore(it) } ?: false
    val perlu = listOf(Waktu.SUBUH, Waktu.SYURUK, Waktu.ZOHOR, Waktu.ASAR, Waktu.MAGHRIB, Waktu.ISYAK)
    if (perlu.any { masa[it] == null }) return null
    return when {
        sudah(Waktu.ISYAK) -> Waktu.ISYAK
        sudah(Waktu.MAGHRIB) -> Waktu.MAGHRIB
        sudah(Waktu.ASAR) -> Waktu.ASAR
        sudah(Waktu.ZOHOR) -> Waktu.ZOHOR
        sudah(Waktu.SUBUH) && !sudah(Waktu.SYURUK) -> Waktu.SUBUH
        else -> null
    }
}

/** Amalan bukan Solat yang tidak dijadualkan pada hari ini dipaparkan pudar, bukan disembunyikan. */
fun pudarPada(a: Amalan, s: String, hijri: Hijri, uzur: List<Uzur> = emptyList()): Boolean =
    a.jenis != "solat" && !dijadualkan(a, s, hijri, uzur)

data class KemajuanSasaran(
    /** Sasaran + baki. */
    val perlu: Int,
    /** Bar kemajuan 0..1 ke arah [perlu]. */
    val kadar: Double,
    val siap: Boolean,
    /** Melebihi sasaran biasa tetapi baki belum langsai: bar berwarna amaran. */
    val amaran: Boolean,
    /** Baris "Perlu n unit · ..." dipaparkan apabila ada baki dan belum siap. */
    val tunjukPerlu: Boolean,
)

fun kemajuanSasaran(sasaran: Int, baki: Int, dibuat: Int): KemajuanSasaran {
    val perlu = sasaran + baki
    return KemajuanSasaran(
        perlu = perlu,
        kadar = if (perlu > 0) minOf(dibuat.toDouble() / perlu, 1.0) else 0.0,
        siap = dibuat >= perlu,
        amaran = baki > 0 && dibuat > sasaran,
        tunjukPerlu = baki > 0 && dibuat < perlu,
    )
}

/** "n / 6 hari Syawal ini": hanya bagi amalan jadual Syawal; null bagi yang lain. */
fun barisSyawal(a: Amalan, log: LogTahun, s: String, hijri: Hijri): Int? =
    if (a.jenis == "jadual" && a.jadual == Jadual.Syawal) kiraSyawal(log, s, hijri) else null
