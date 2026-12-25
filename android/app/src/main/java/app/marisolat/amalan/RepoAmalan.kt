package app.marisolat.amalan

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import app.marisolat.solat.MYT
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/** Null jika dokumen tiada `jenis` atau `mula` kosong (jangan ranap). */
fun Amalan.Companion.dariDokumen(id: String, m: Map<String, Any?>): Amalan? {
    if (m["jenis"] !is String) return null
    if ((m["mula"] as? String).isNullOrBlank()) return null
    return dariPeta(id, m)
}

/** Amalan lalai yang belum ada, dengan `susunan` seperti `lib/amalan-lalai.ts`. */
fun lalaiYangPerlu(sedia: List<Amalan>, hariIni: String, bahasa: String): List<Amalan> {
    val perlu = cadangan(hariIni, bahasa).filter { c ->
        when (c.jenis) {
            "solat" -> sedia.none { it.jenis == "solat" }
            "zikir" -> sedia.none { it.jenis == "zikir" }
            else -> sedia.none { adalahQuran(it) }
        }
    }
    val atas = minOf(0, sedia.minOfOrNull { it.susunan } ?: 0) - perlu.size
    return perlu.mapIndexed { i, c -> c.copy(susunan = atas + i) }
}

class RepoAmalan(private val db: FirebaseFirestore, private val uid: String) {
    private val amalanKoleksi get() = db.collection("users").document(uid).collection("amalan")

    fun amalan(): Flow<List<Amalan>> = callbackFlow {
        val reg = amalanKoleksi.addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(snap?.documents?.mapNotNull { d -> d.data?.let { Amalan.dariDokumen(d.id, it) } } ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    private fun logTahun(id: String, tahun: Int): Flow<LogTahun> = callbackFlow {
        val reg = amalanKoleksi.document(id).collection("tahun").document(tahun.toString())
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                val hasil = HashMap<String, LogHari>()
                snap?.data?.forEach { (k, v) ->
                    @Suppress("UNCHECKED_CAST")
                    (v as? Map<String, Any?>)?.let { hasil[k] = LogHari.dariPeta(it) }
                }
                trySend(hasil)
            }
        awaitClose { reg.remove() }
    }

    /** Menggabungkan dokumen setiap tahun menjadi satu peta tarikh. */
    fun log(id: String, tahun: List<Int>): Flow<LogTahun> {
        if (tahun.isEmpty()) return flowOf(emptyMap())
        return combine(tahun.map { logTahun(id, it) }) { bahagian ->
            bahagian.fold(HashMap<String, LogHari>()) { a, b -> a.apply { putAll(b) } }
        }
    }

    suspend fun tulis(id: String, tarikh: String, isi: LogHari) {
        amalanKoleksi.document(id).collection("tahun").document(tarikh.take(4))
            .set(mapOf(tarikh to isi.kePeta()), SetOptions.merge()).await()
    }

    /** Nyahtanda satu waktu sahaja (arrayRemove), supaya tanda lain dari peranti lain tidak ditimpa. */
    suspend fun buangSolat(id: String, tarikh: String, slot: String) {
        amalanKoleksi.document(id).collection("tahun").document(tarikh.take(4))
            .set(mapOf(tarikh to mapOf("solat" to FieldValue.arrayRemove(slot))), SetOptions.merge()).await()
    }

    /** Id dokumen baharu, dijana tempatan seperti `doc(collection(...)).id` web. */
    fun idBaruDokumen(): String = amalanKoleksi.document().id

    /** Cipta atau ubah: tulis seluruh dokumen (web `setDoc`), sama untuk cipta dan kemas. */
    suspend fun simpan(a: Amalan) {
        amalanKoleksi.document(a.id).set(a.kePeta()).await()
    }

    /** Padam semua dokumen `tahun` amalan, kemudian amalan itu (urutan web `padamAmalan`). */
    suspend fun padam(id: String) {
        val doc = amalanKoleksi.document(id)
        val tahun = doc.collection("tahun").get().await()
        coroutineScope { tahun.documents.map { d -> async { d.reference.delete().await() } }.awaitAll() }
        doc.delete().await()
    }

    /**
     * Tulis `susunan` baharu dalam satu batch. [kekalWarna] ialah id ke warna untuk amalan lama
     * tanpa `warna`: ditulis sekali supaya menyusun tidak menukar warnanya (DESIGN.md, warna bahagian).
     */
    suspend fun tukarSusunan(baru: Map<String, Int>, kekalWarna: Map<String, Int> = emptyMap()) {
        if (baru.isEmpty()) return
        val b = db.batch()
        baru.forEach { (id, n) ->
            val w = kekalWarna[id]
            if (w != null) b.update(amalanKoleksi.document(id), "susunan", n, "warna", w)
            else b.update(amalanKoleksi.document(id), "susunan", n)
        }
        b.commit().await()
    }

    /** Web `onUbah({ item })`: hanya medan `item` dikemas, medan lain tidak disentuh. */
    suspend fun kemasItem(id: String, item: List<ItemZikir>) {
        amalanKoleksi.document(id).update("item", item.map { mapOf("id" to it.id, "nama" to it.nama) }).await()
    }

    suspend fun kemasPenanda(id: String, surah: Int, ayat: Int) {
        amalanKoleksi.document(id).update("penanda", mapOf("surah" to surah, "ayat" to ayat)).await()
    }

    /**
     * Sekali setiap uid setiap proses; dilepaskan jika gagal. Dibaca terus dari pelayan: snapshot
     * cache kosong semasa luar talian akan menambah lalai berganda apabila talian pulih. Luar
     * talian = ralat, kunci dilepaskan dan pemanggil cuba lagi pada snapshot seterusnya.
     */
    suspend fun pastikanLalai(bahasa: String) {
        val saya = CompletableDeferred<Unit>()
        val ada = sedang.putIfAbsent(uid, saya)
        if (ada != null) { ada.await(); return }
        try {
            val sedia = amalanKoleksi.get(Source.SERVER).await().documents
                .mapNotNull { d -> d.data?.let { Amalan.dariDokumen(d.id, it) } }
            val perlu = lalaiYangPerlu(sedia, LocalDate.now(MYT).toString(), bahasa)
            if (perlu.isNotEmpty()) {
                val b = db.batch()
                perlu.forEach { b.set(amalanKoleksi.document(), it.kePeta()) }
                b.commit().await()
            }
            saya.complete(Unit)
        } catch (e: Exception) {
            sedang.remove(uid)
            saya.complete(Unit)
            throw e
        }
    }

    private companion object {
        val sedang = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    }
}
