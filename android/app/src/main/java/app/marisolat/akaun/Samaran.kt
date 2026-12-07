package app.marisolat.akaun

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import kotlin.random.Random

/** Nama samaran tanpa nama; sama dengan senarai web: kata nama + kata sifat, mis. "KucingTenang". */
val SIFAT_SAMARAN = listOf(
    "Berani", "Bijak", "Cekal", "Gigih", "Ikhlas", "Mulia", "Sabar", "Setia", "Tabah", "Warak", "Rajin", "Tekun",
    "Amanah", "Soleh", "Tawadu", "Jujur", "Redha", "Syukur", "Khusyuk", "Tawakkal", "Lembut", "Dermawan", "Adil",
    "Teguh", "Tulus", "Kasih", "Istiqamah", "Sayang", "Murni", "Suci",
)

val NAMA_SAMARAN = listOf(
    "Harimau", "Helang", "Kancil", "Singa", "Badak", "Gajah", "Rusa", "Merpati", "Lebah", "Unta", "Monyet",
    "Zirafah", "Penyu", "Kucing", "Merak", "Musang", "Kumbang", "Kuda", "Jerung", "Sotong", "Kambing", "Ketam",
    "Beruang", "Arnab", "Tupai", "Kijang", "Kerbau", "Itik", "Landak", "Haruan",
)

fun janaSamaran(rawak: Random = Random.Default): String =
    NAMA_SAMARAN[rawak.nextInt(NAMA_SAMARAN.size)] + SIFAT_SAMARAN[rawak.nextInt(SIFAT_SAMARAN.size)]

/** Hingga [cuba] percubaan; calon bebas ialah yang [wujud]nya palsu. Jika semua diambil, jana biasa. */
suspend fun calonBebas(rawak: Random = Random.Default, cuba: Int = 15, wujud: suspend (String) -> Boolean): String {
    repeat(cuba) {
        val c = janaSamaran(rawak)
        if (!wujud(c)) return c
    }
    return janaSamaran(rawak)
}

/** `yyyy-MM` mengikut waktu tempatan (seperti `monthKey()` web). */
fun kunciBulanIni(hariIni: LocalDate): String = "%04d-%02d".format(hariIni.year, hariIni.monthValue)

/**
 * Kunci bulan cabaran yang mungkin: bulan tempatan dan bulan MYT (berbeza hanya di sempadan
 * bulan bila zon telefon bukan MYT). Sama seperti `kunciBulanCabaran()` web.
 */
fun kunciBulanCabaran(
    kini: java.time.Instant = java.time.Instant.now(),
    zon: java.time.ZoneId = java.time.ZoneId.systemDefault(),
): List<String> = listOf(
    kunciBulanIni(kini.atZone(zon).toLocalDate()),
    kunciBulanIni(kini.atZone(java.time.ZoneId.of("Asia/Kuala_Lumpur")).toLocalDate()),
).distinct()

enum class HasilSamaran { BERJAYA, DIAMBIL }

suspend fun FirebaseFirestore.samaranSemasa(uid: String): String? =
    document("users/$uid").get().await().getString("alias")?.takeIf { it.isNotBlank() }

suspend fun FirebaseFirestore.samaranBebas(): String =
    calonBebas { document("aliases/$it").get().await().exists() }

/** Sama dengan `saveAlias` web: satu kelompok tulis. Dilempar jika rangkaian gagal. */
suspend fun FirebaseFirestore.simpanSamaran(uid: String, baru: String, lama: String?): HasilSamaran {
    val ada = document("aliases/$baru").get().await()
    if (ada.exists() && ada.getString("uid") != uid) return HasilSamaran.DIAMBIL
    val b = batch()
    if (!lama.isNullOrBlank() && lama != baru && document("aliases/$lama").get().await().exists()) {
        b.delete(document("aliases/$lama"))
    }
    b.set(document("aliases/$baru"), mapOf("uid" to uid))
    b.set(document("users/$uid"), mapOf("alias" to baru), com.google.firebase.firestore.SetOptions.merge())
    for (bulan in kunciBulanCabaran()) {
        val peserta = document("challenge/$bulan/participants/$uid")
        if (peserta.get().await().exists()) b.update(peserta, "alias", baru)
    }
    collection("chat").whereEqualTo("uid", uid).get().await().documents.forEach { b.update(it.reference, "alias", baru) }
    b.commit().await()
    return HasilSamaran.BERJAYA
}
