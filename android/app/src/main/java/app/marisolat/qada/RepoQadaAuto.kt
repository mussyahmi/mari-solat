package app.marisolat.qada

import android.util.Log
import app.marisolat.akaun.Akaun
import app.marisolat.amalan.Amalan
import app.marisolat.amalan.SLOT
import app.marisolat.amalan.Uzur
import app.marisolat.amalan.dariDokumen
import app.marisolat.amalan.tarikhMyt
import app.marisolat.solat.StorWaktu
import app.marisolat.solat.Waktu
import app.marisolat.tetapan.StorTetapan
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

/*
 * Qada automatik: I/O Firestore dan pemerhati tetapan. Port `components/useQadaAuto.ts` web dan
 * `StorQadaAuto.swift` iOS. Logik tulen (rancangan, kiraan, teks) ada dalam `QadaAuto.kt`.
 *
 * Data: `users/{uid}.qadaAuto = {hidup, mula}`, `users/{uid}/qada/auto = {ditambah, baru, diselesaikanHingga}`.
 * Semua tulisan ke `qada/auto` dan `qada/counts` oleh penyelarasan berlaku dalam satu transaksi.
 */

private const val TAG = "QadaAuto"

/** Amalan Solat yang sama dipilih web: `susunan` terkecil (seri ikut urutan senarai). Satu-satunya pemilih. */
fun amalanSolat(senarai: List<Amalan>): Amalan? = senarai.filter { it.jenis == "solat" }.minByOrNull { it.susunan }

/** Tahun mula gelung log: tahun `mula` amalan; jika tidak boleh dibaca, tahun `hingga` (tidak pernah 0). */
fun tahunMula(mula: String, hingga: String): Int =
    mula.take(4).toIntOrNull() ?: hingga.take(4).toIntOrNull() ?: 0

/** Entri `buang` yang dipaparkan: tarikh yang baru ditulis dahulu, jika tiada yang terawal. Null jika tiada. */
fun pilihBuang(buang: Map<String, List<String>>, tarikhDitulis: String): Pair<String, String>? {
    val tarikh = (if (buang[tarikhDitulis].orEmpty().isNotEmpty()) tarikhDitulis else null)
        ?: buang.filterValues { it.isNotEmpty() }.keys.minOrNull() ?: return null
    return tarikh to buang.getValue(tarikh).first()
}

fun tetapanDari(data: Map<String, Any?>?): TetapanQadaAuto? {
    val m = data?.get("qadaAuto") as? Map<*, *> ?: return null
    val mula = m["mula"] as? String ?: return null
    return TetapanQadaAuto(hidup = m["hidup"] as? Boolean ?: false, mula = mula)
}

private fun petaSlot(v: Any?): Map<String, List<String>> {
    val m = v as? Map<*, *> ?: return emptyMap()
    val hasil = mutableMapOf<String, List<String>>()
    for ((k, s) in m) {
        if (k is String && s is List<*>) hasil[k] = s.filterIsInstance<String>()
    }
    return hasil
}

fun lejarDari(data: Map<String, Any?>?): LejarQadaAuto {
    if (data == null) return LEJAR_KOSONG
    return LejarQadaAuto(
        ditambah = petaSlot(data["ditambah"]),
        baru = petaSlot(data["baru"]),
        diselesaikanHingga = data["diselesaikanHingga"] as? String,
    )
}

fun lejarPeta(l: LejarQadaAuto): Map<String, Any?> =
    mapOf("ditambah" to l.ditambah, "baru" to l.baru, "diselesaikanHingga" to l.diselesaikanHingga)

fun adaIsi(m: Map<String, List<String>>): Boolean = m.values.any { it.isNotEmpty() }

/** `baru` selepas memadam hanya waktu yang sudah dipaparkan; yang tiba kemudian kekal. */
fun bakiBaru(baru: Map<String, List<String>>, dilihat: Map<String, List<String>>): Map<String, List<String>> {
    val sisa = mutableMapOf<String, List<String>>()
    for ((tarikh, slot) in baru) {
        val kekal = slot.filter { it !in dilihat[tarikh].orEmpty() }
        if (kekal.isNotEmpty()) sisa[tarikh] = kekal
    }
    return sisa
}

/**
 * Hanya waktu yang benar-benar menurunkan kiraan (belum 0) dilaporkan sebagai dikeluarkan.
 * [asal] ialah kiraan sebelum rancangan; tambahan rancangan dikira dahulu.
 */
fun buangDilaporkan(asal: Map<String, Int>, r: Rancangan): Map<String, List<String>> {
    val baki = SLOT.associateWith { s -> (asal[s] ?: 0) + r.tambah.values.count { s in it } }.toMutableMap()
    val buang = mutableMapOf<String, List<String>>()
    for (tarikh in r.buang.keys.sorted()) {
        for (s in r.buang[tarikh].orEmpty()) {
            if ((baki[s] ?: 0) > 0) {
                baki[s] = baki.getValue(s) - 1
                buang[tarikh] = buang[tarikh].orEmpty() + s
            }
        }
    }
    return buang
}

class RepoQadaAuto(
    private val storWaktu: StorWaktu,
    private val tetapan: StorTetapan,
    private val db: () -> FirebaseFirestore = { FirebaseFirestore.getInstance() },
) {
    private fun rujuk(laluan: String): DocumentReference = db().document(laluan)

    /**
     * Selaraskan qada automatik untuk [uid]: satu transaksi membaca tetapan, lejar, kiraan dan log Solat,
     * lalu menulis lejar dan kiraan bersama. Null jika suis mati atau tiada amalan Solat.
     */
    suspend fun selaraskan(uid: String): Rancangan? {
        val refP = rujuk("users/$uid")
        if (tetapanDari(refP.get().await().data)?.hidup != true) return null

        // Transaksi tidak boleh membuat pertanyaan: senarai amalan dan uzur dibaca di luar.
        val sA = db().collection("users/$uid/amalan").get().await()
        val sU = db().collection("users/$uid/uzur").get().await()
        val solat = amalanSolat(sA.documents.mapNotNull { d -> d.data?.let { Amalan.dariDokumen(d.id, it) } }) ?: return null
        val uzur = sU.documents.mapNotNull { d ->
            val j = d.getString("jenis") ?: return@mapNotNull null
            val m = d.getString("mula") ?: return@mapNotNull null
            val t = d.getString("tamat") ?: return@mapNotNull null
            Uzur(d.id, j, m, t)
        }

        val kini = Instant.now()
        val hariIni = tarikhMyt(kini)
        val subuh = tetapan.aliran.first().zon?.let { zon ->
            withContext(Dispatchers.IO) {
                runCatching { storWaktu.hari(zon, LocalDate.parse(hariIni)) }.getOrNull()?.masa?.get(Waktu.SUBUH)
            }
        }
        val hingga = selesaiHingga(hariIni, subuh, kini)

        val hinggaTahun = hingga.take(4).toIntOrNull() ?: 0
        val mulaTahun = tahunMula(solat.mula, hingga)
        val refLejar = rujuk("users/$uid/qada/auto")
        val refKiraan = rujuk("users/$uid/qada/counts")
        val refTahun = (mulaTahun..hinggaTahun).map { rujuk("users/$uid/amalan/${solat.id}/tahun/$it") }
        val mulaSolat = solat.mula

        return db().runTransaction<Rancangan?> { tx ->
            // Semua bacaan dahulu, kemudian tulisan.
            val sp = tx.get(refP)
            val sl = tx.get(refLejar)
            val sk = tx.get(refKiraan)
            val st = refTahun.map { tx.get(it) }
            val tetapanKini = tetapanDari(sp.data)?.takeIf { it.hidup } ?: return@runTransaction null

            val logSolat = mutableMapOf<String, List<String>>()
            for (s in st) {
                for ((tarikh, v) in s.data.orEmpty()) {
                    logSolat[tarikh] = ((v as? Map<*, *>)?.get("solat") as? List<*>)?.filterIsInstance<String>().orEmpty()
                }
            }
            val r = rancangQadaAuto(tetapanKini, lejarDari(sl.data), logSolat, uzur, mulaSolat, hingga)
            if (!adaIsi(r.tambah) && !adaIsi(r.buang)) return@runTransaction r

            val data = sk.data
            val rekod = data?.let { RekodQada.dariPeta(it) } ?: RekodQada.BAHARU
            val asal = SLOT.associateWith { s -> SolatQada.entries.first { it.kunci == s }.let { rekod.kira[it] } }
            val baharu = terapkanKiraan(asal, rekod.jumlahAwal, r)

            tx.set(refLejar, lejarPeta(r.lejar))
            val lima = SLOT.associateWith { baharu.counts[it] ?: 0 }
            if (sk.exists()) {
                tx.update(refKiraan, lima + ("initialTotal" to baharu.initialTotal))
            } else {
                var kira = KiraQada.KOSONG
                for (s in SolatQada.entries) kira = kira.dengan(s, baharu.counts[s.kunci] ?: 0)
                tx.set(refKiraan, RekodQada.BAHARU.copy(kira = kira, jumlahAwal = baharu.initialTotal).peta())
            }
            r.copy(buang = buangDilaporkan(asal, r))
        }.await()
    }

    /**
     * Suis. Hidup: `qadaAuto = {hidup: true, mula: hari ini}` dan lejar dikosongkan (waktu yang sudah
     * ditambah kekal sebagai qada biasa). Mati: `hidup: false` sahaja.
     */
    suspend fun tukar(uid: String, hidup: Boolean) {
        val pengguna = rujuk("users/$uid")
        if (hidup) {
            // Satu kelompok: lejar kosong dan suis hidup berlaku bersama, atau tidak langsung.
            db().batch()
                .set(rujuk("users/$uid/qada/auto"), lejarPeta(LEJAR_KOSONG))
                .set(pengguna, mapOf("qadaAuto" to mapOf("hidup" to true, "mula" to tarikhMyt())), SetOptions.merge())
                .commit().await()
        } else {
            pengguna.set(mapOf("qadaAuto" to mapOf("hidup" to false)), SetOptions.merge()).await()
        }
    }

    /** Buang daripada `baru` hanya waktu yang sudah dipaparkan; yang tiba kemudian kekal. */
    suspend fun lihat(uid: String, dilihat: Map<String, List<String>>) {
        val ref = rujuk("users/$uid/qada/auto")
        db().runTransaction<Any?> { tx ->
            val s = tx.get(ref)
            if (!s.exists()) return@runTransaction null
            tx.update(ref, "baru", bakiBaru(lejarDari(s.data).baru, dilihat))
            null
        }.await()
    }

    fun tetapanPantau(uid: String): Flow<TetapanQadaAuto?> = callbackFlow {
        val reg = rujuk("users/$uid").addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(tetapanDari(snap?.data))
        }
        awaitClose { reg.remove() }
    }

    fun lejarPantau(uid: String): Flow<LejarQadaAuto> = callbackFlow {
        val reg = rujuk("users/$uid/qada/auto").addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(lejarDari(snap?.data))
        }
        awaitClose { reg.remove() }
    }
}

/**
 * Tetapan dan lejar langsung (pendengar snapshot), dikongsi Qada, Jejak dan Hari ini; dikosongkan serta-merta
 * apabila uid bertukar. Seperti `StorUzur`.
 */
class StorQadaAuto(private val akaun: Akaun, skop: CoroutineScope, val repo: RepoQadaAuto) {
    private val _tetapan = MutableStateFlow<TetapanQadaAuto?>(null)
    val tetapan: StateFlow<TetapanQadaAuto?> = _tetapan.asStateFlow()

    /** Tetapan sudah dibaca untuk uid semasa (suis dimatikan sebelum itu). */
    private val _dimuat = MutableStateFlow(false)
    val dimuat: StateFlow<Boolean> = _dimuat.asStateFlow()

    private val _lejar = MutableStateFlow(LEJAR_KOSONG)
    val lejar: StateFlow<LejarQadaAuto> = _lejar.asStateFlow()

    init {
        skop.launch {
            akaun.pengguna.collectLatest { u ->
                _tetapan.value = null
                _dimuat.value = false
                val uid = u?.uid ?: return@collectLatest
                repo.tetapanPantau(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "pantau tetapan gagal", e)
                        // Seperti web: ralat menandakan tetapan dimuat dengan nilai null, supaya suis boleh digunakan.
                        _tetapan.value = null
                        _dimuat.value = true
                    }
                    .collect { _tetapan.value = it; _dimuat.value = true }
            }
        }
        skop.launch {
            akaun.pengguna.collectLatest { u ->
                _lejar.value = LEJAR_KOSONG
                val uid = u?.uid ?: return@collectLatest
                repo.lejarPantau(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "pantau lejar gagal", e)
                        _lejar.value = LEJAR_KOSONG
                    }
                    .collect { _lejar.value = it }
            }
        }
    }

    /** Selaraskan untuk uid semasa; ralat dilog dan tidak dilempar. Null jika tiada apa-apa dibuat. */
    suspend fun selaraskan(): Rancangan? {
        val uid = akaun.pengguna.value?.uid ?: return null
        return selaraskanUntuk(uid)
    }

    /** Terus ke peringkat uid (transaksi menyemak suis semula), tidak bergantung pada keadaan skrin. */
    suspend fun selaraskanUntuk(uid: String): Rancangan? = try {
        repo.selaraskan(uid)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "qada automatik gagal", e)
        null
    }

    /** Benar jika berjaya. */
    suspend fun tukar(hidup: Boolean): Boolean {
        val uid = akaun.pengguna.value?.uid ?: return false
        return try {
            repo.tukar(uid, hidup)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "tukar gagal", e)
            false
        }
    }

    suspend fun lihat(dilihat: Map<String, List<String>>) {
        val uid = akaun.pengguna.value?.uid ?: return
        try {
            repo.lihat(uid, dilihat)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "lihat gagal", e)
        }
    }
}
