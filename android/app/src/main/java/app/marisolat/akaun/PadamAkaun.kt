package app.marisolat.akaun

import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.util.Locale

/**
 * Laluan dokumen yang dipadam (di bawah pengguna), mengikut urutan:
 * tahun, amalan, uzur, qada, moderation, `lain` (alias/peserta/token), kemudian users/{uid}.
 */
fun laluanPadam(
    uid: String,
    amalanIds: List<String>,
    tahunPerAmalan: Map<String, List<String>>,
    uzurIds: List<String>,
    lain: List<String>,
): List<String> = buildList {
    val u = "users/$uid"
    for (id in amalanIds) for (t in tahunPerAmalan[id].orEmpty()) add("$u/amalan/$id/tahun/$t")
    for (id in amalanIds) add("$u/amalan/$id")
    for (id in uzurIds) add("$u/uzur/$id")
    add("$u/qada/counts")
    add("$u/moderation/daily")
    addAll(lain)
    add(u)
}

/**
 * `yyyy-MM` bulan depan, bulan ini dan [belakang] bulan sebelumnya (seperti `monthKey()` web).
 * Bulan depan kerana peranti lain mungkin dalam zon yang sudah masuk bulan baharu.
 */
fun kunciBulan(hariIni: LocalDate, belakang: Int): List<String> =
    (-1..belakang).map { hariIni.minusMonths(it.toLong()).let { d -> String.format(Locale.ROOT, "%04d-%02d", d.year, d.monthValue) } }

private suspend fun FirebaseFirestore.padamLaluan(laluan: List<String>) {
    for (blok in laluan.chunked(500)) {
        val b = batch()
        blok.forEach { b.delete(document(it)) }
        b.commit().await()
    }
}

private suspend fun jalankanPadam(db: FirebaseFirestore, user: FirebaseUser) {
    val uid = user.uid
    val amalan = db.collection("users/$uid/amalan").get().await().documents.map { it.id }
    val tahun = amalan.associateWith { id ->
        db.collection("users/$uid/amalan/$id/tahun").get().await().documents.map { it.id }
    }
    val uzurIds = db.collection("users/$uid/uzur").get().await().documents.map { it.id }
    val lain = buildList {
        db.collection("aliases").whereEqualTo("uid", uid).get().await().documents.forEach { add("aliases/${it.id}") }
        kunciBulan(LocalDate.now(), 24).forEach { add("challenge/$it/participants/$uid") }
        db.collection("fcm_tokens").whereEqualTo("uid", uid).get().await().documents.forEach { add("fcm_tokens/${it.id}") }
    }
    val laluan = laluanPadam(uid, amalan, tahun, uzurIds, lain)
    // users/{uid} terakhir dan berasingan supaya kegagalan awal tidak meninggalkan akaun separuh dipadam.
    db.padamLaluan(laluan.dropLast(1))
    db.padamLaluan(laluan.takeLast(1))
    user.delete().await()
}

/**
 * Padam semua data pengguna kemudian akaun Firebase. Jika log masuk terlalu lama,
 * [sahkanSemula] diminta (Google) dan operasi diulang sekali.
 */
suspend fun padamAkaun(
    db: FirebaseFirestore,
    user: FirebaseUser,
    sahkanSemula: suspend () -> AuthCredential,
) {
    try {
        jalankanPadam(db, user)
    } catch (e: FirebaseAuthRecentLoginRequiredException) {
        user.reauthenticate(sahkanSemula()).await()
        user.delete().await()
    }
}
