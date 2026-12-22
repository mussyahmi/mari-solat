package app.marisolat.amalan

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.CollectionReference
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

/**
 * Repositori Firestore rekod uzur (haid / nifas): `users/{uid}/uzur/{id}`, format sama dengan web.
 * Peraturan Firestore mewajibkan `dicipta` (Timestamp) pada setiap tulisan, jadi cap masa asal
 * disimpan dari snapshot dan dihantar semula semasa ubah.
 */
class RepoUzur(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val dicipta = ConcurrentHashMap<String, Timestamp>()

    private fun koleksi(uid: String): CollectionReference = db.collection("users").document(uid).collection("uzur")

    private fun dariDokumen(d: DocumentSnapshot): Uzur? {
        val jenis = d.getString("jenis") ?: return null
        val mula = d.getString("mula") ?: return null
        val tamat = d.getString("tamat") ?: return null
        return Uzur(d.id, jenis, mula, tamat)
    }

    fun senarai(uid: String): Flow<List<Uzur>> = callbackFlow {
        val reg = koleksi(uid).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            val docs = snap?.documents ?: emptyList()
            dicipta.clear()
            for (d in docs) {
                d.getTimestamp("dicipta", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.let { dicipta[d.id] = it }
            }
            trySend(docs.mapNotNull(::dariDokumen).sortedBy { it.mula })
        }
        awaitClose { reg.remove() }
    }

    /** `users/{uid}.sembunyiUzur`, dipantau langsung. Tiada medan = dipaparkan (false). */
    fun sembunyi(uid: String): Flow<Boolean> = callbackFlow {
        val reg = db.collection("users").document(uid).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(snap?.getBoolean("sembunyiUzur") == true)
        }
        awaitClose { reg.remove() }
    }

    suspend fun tetapSembunyi(uid: String, sembunyi: Boolean) {
        db.collection("users").document(uid)
            .set(mapOf("sembunyiUzur" to sembunyi), com.google.firebase.firestore.SetOptions.merge()).await()
    }

    /** Satu kumpulan tulis: simpan rekod, padam rekod lain yang bertindih. `id` null = rekod baharu. */
    suspend fun simpan(uid: String, id: String?, jenis: String, mula: String, tamat: String, senarai: List<Uzur>) {
        val lajur = koleksi(uid)
        val ref = if (id != null) lajur.document(id) else lajur.document()
        val rekod = Uzur(ref.id, jenis, mula, tamat)
        val asal = id?.let { dicipta[it] }
        val b = db.batch()
        b.set(ref, mapOf("jenis" to jenis, "mula" to mula, "tamat" to tamat, "dicipta" to (asal ?: FieldValue.serverTimestamp())))
        for (lain in bertindih(senarai, rekod)) b.delete(lajur.document(lain))
        b.commit().await()
    }

    /** "Tamat awal": uzur berakhir semalam; rekod yang bermula hari ini atau kemudian dipadam. */
    suspend fun tamatkan(uid: String, u: Uzur, hariIni: String, senarai: List<Uzur>) {
        val baru = tamatAwal(u, hariIni)
        if (baru == null) { padam(uid, u.id); return }
        if (baru.tamat != u.tamat) simpan(uid, u.id, baru.jenis, baru.mula, baru.tamat, senarai)
    }

    suspend fun padam(uid: String, id: String) {
        koleksi(uid).document(id).delete().await()
    }
}
