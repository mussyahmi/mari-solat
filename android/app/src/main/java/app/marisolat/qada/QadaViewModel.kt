package app.marisolat.qada

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marisolat.AppContainer
import app.marisolat.R
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val TAG = "QadaVM"

/** Keadaan Qada Solat untuk satu uid (sama dengan medan `StorQada` iOS). */
data class KeadaanQada(
    val rekod: RekodQada = RekodQada.BAHARU,
    val memuat: Boolean = false,
    val menyimpan: Boolean = false,
    /**
     * `qada/counts` uid ini sudah berjaya dibaca. Palsu sebelum muat pertama dan selepas muat yang
     * gagal: UI menunjukkan "Cuba lagi", bukan baki sifar, dan tiada tulisan dibenarkan.
     */
    val rekodDimuat: Boolean = false,
)

/** Mesej tost. Diselesaikan kepada teks di UI supaya bahasa aplikasi semasa digunakan. */
sealed class PesanQada(@StringRes val id: Int) {
    data object GagalMuat : PesanQada(R.string.qada_gagal_muat)
    data object GagalSimpan : PesanQada(R.string.qada_gagal_simpan)
    data object GagalStreak : PesanQada(R.string.qada_gagal_streak)
    data class Dikurang(val n: Int) : PesanQada(R.string.qada_dikurang)

    fun teks(k: Context): String = if (this is Dikurang) k.getString(id, n) else k.getString(id)
}

/** Tulisan hanya bila ada uid, rekod sudah berjaya dimuat, dan tiada muat atau simpanan berjalan. */
internal fun bolehTulis(uid: String?, rekodDimuat: Boolean, memuat: Boolean, menyimpan: Boolean): Boolean =
    uid != null && rekodDimuat && !memuat && !menyimpan

/** Seperti `new Date().toISOString()` web (sentiasa 3 digit milisaat, UTC). */
private val ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT).withZone(ZoneOffset.UTC)

/**
 * Satu-satunya tempat Qada Solat bercakap dengan Firestore. Port I/O `app/qada-solat/page.tsx`
 * (muat `onAuthStateChanged`, `saveQada`, `confirmLog`, `undoToday`) dan cerminan `StorQada.swift` iOS, dengan dokumen dan medan yang sama.
 * Logik tulen ada dalam `Qada.kt` dan `SegerakQada.kt`.
 *
 * Segerak langsung: selagi skrin Qada dipaparkan, pendengar snapshot pada `qada/counts` membawa perubahan dari peranti lain (web, telefon lain) dalam satu dua saat.
 * Snapshot digunakan seperti muat; ia dipegang semasa simpanan atau menaip baki, dan gema tulisan
 * sendiri diabaikan. Tulisan kekal tulisan penuh daripada keadaan terkini yang digunakan.
 *
 * Keadaan dipegang untuk satu uid sahaja: bila uid bertukar atau log keluar, semua dikosongkan,
 * dan hasil permintaan yang masih berjalan untuk uid lama dibuang. Semua keadaan diubah pada
 * benang utama (`viewModelScope`), jadi semakan pengawal dan tulisan tidak berlumba.
 */
class QadaViewModel(private val c: AppContainer) : ViewModel() {
    private val _keadaan = MutableStateFlow(KeadaanQada())
    val keadaan: StateFlow<KeadaanQada> = _keadaan.asStateFlow()

    private val _pesan = MutableSharedFlow<PesanQada>(extraBufferCapacity = 4)
    /** Tost ralat dan berjaya. */
    val pesan: SharedFlow<PesanQada> = _pesan.asSharedFlow()

    private val db get() = FirebaseFirestore.getInstance()
    private var uid: String? = null
    /**
     * Naik pada setiap muat, pasang pendengar, [henti] dan [kosongkan]: hasil muat, snapshot dan
     * pemasa yang lebih lama dibuang. Tulisan tidak menaikkannya.
     */
    private var generasi = 0
    /** Suntingan baki tiba semasa tulisan lain berjalan; disimpan bila tulisan itu selesai. */
    private var bakiTertunda = false

    // Segerak langsung (keputusan tulen dalam `SegerakQada.kt`).
    /** Snapshot dokumen: [mentah] null = tiada dokumen (menurut pelayan). */
    private class SnapRekod(val mentah: RekodQada?, val dariCache: Boolean)
    private var dengarRekod: ListenerRegistration? = null
    private var tugasTamat: Job? = null
    private var tugasHari: Job? = null
    /** Pelayan sudah menjawab (atau masa menunggu tamat) sejak pendengar dipasang. */
    private var rekodSegerak = false
    /** Cache yang tiba sebelum pelayan menjawab, digunakan jika pelayan tidak menjawab. */
    private var sandaranRekod: SnapRekod? = null
    /** Snapshot yang tiba semasa simpanan atau menaip; yang terkini digunakan selepas itu. */
    private var rekodTertunda: SnapRekod? = null
    /** Dokumen mentah yang streaknya sudah ditulis semula sebagai 0 (sekali sahaja setiap perubahan). */
    private var tulisSemulaUntuk: RekodQada? = null
    /**
     * Rekod yang diketahui sama dengan pelayan (snapshot atau tulisan terakhir). Baki ditulis sebagai beza
     * daripadanya di atas dokumen semasa, supaya tambahan qada automatik (peranti ini atau lain) tidak ditimpa.
     */
    private var asasTulis: RekodQada = RekodQada.BAHARU
    /** Tarikh tempatan ketika pendengar dipasang; hari baharu memasangnya semula. */
    private var hariPasang = ""
    /** Baki sedang ditaip (medan berfokus atau belum disimpan): snapshot rekod dipegang. */
    private var menaip = false
    /** `muat` diminta semasa simpanan; dijalankan bila simpanan selesai. */
    private var muatTertunda = false

    init {
        // Log keluar atau akaun lain: buang keadaan uid lama serta-merta (UI memanggil `muat` untuk uid baharu).
        viewModelScope.launch {
            c.akaun.pengguna.map { it?.uid }.distinctUntilChanged().collect { u ->
                if (u != uid && uid != null) kosongkan()
            }
        }
    }

    private val k get() = _keadaan.value

    override fun onCleared() {
        tanggalkan()
    }

    // ---- Muat ----

    /**
     * Mula dengar [u] (bila skrin Qada muncul, bila apl kembali aktif, Cuba lagi, dan bila uid
     * bertukar). Pendengar sedia ada dipasang semula: kawalan dimatikan (`memuat`) sehingga pelayan
     * menjawab, supaya data cache yang lapuk tidak ditulis semula. Data yang sudah dimuat kekal dipaparkan.
     */
    fun muat(u: String) {
        if (uid != u) {
            kosongkan()
            uid = u
        }
        // Simpanan sedang berjalan: dipasang bila ia selesai (lihat [menulis]).
        if (k.menyimpan) {
            muatTertunda = true
            return
        }
        generasi += 1
        val gen = generasi
        _keadaan.update { it.copy(memuat = true) }
        viewModelScope.launch {
            try {
                pasang(u)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!masih(u, gen)) return@launch
                Log.w(TAG, "muat gagal", e)
                gagalMuat()
            }
        }
    }

    /** Pasang pendengar `qada/counts` untuk [u] (yang lama ditanggalkan). */
    private fun pasang(u: String) {
        tanggalkan()
        generasi += 1
        val gen = generasi
        _keadaan.update { it.copy(memuat = true) }
        rekodSegerak = false
        val hari = LocalDate.now()
        hariPasang = tarikhTempatan(hari)
        dengarRekod = rujukRekod(u).addSnapshotListener(MetadataChanges.INCLUDE) { snap, e ->
            terimaRekod(snap, e, u, gen)
        }
        // Pelayan tidak menjawab (luar talian): guna cache, seperti bacaan sekali yang jatuh ke cache.
        tugasTamat = viewModelScope.launch {
            delay(MS_TUNGGU_PELAYAN)
            tamatMenunggu(u, gen)
        }
        // Hari baharu semasa skrin terbuka: pasang semula untuk tarikh baharu.
        tugasHari = viewModelScope.launch {
            while (true) {
                delay(60_000)
                if (!masih(u, gen)) return@launch
                if (patutPasangSemula(hariPasang, tarikhTempatan(LocalDate.now()), k.menyimpan, menaip)) {
                    pasang(u)
                    return@launch
                }
            }
        }
    }

    /** Buang pendengar dan pemasa, serta snapshot yang dipegang (keadaan yang dimuat dikekalkan). */
    private fun tanggalkan() {
        dengarRekod?.remove()
        dengarRekod = null
        tugasTamat?.cancel()
        tugasHari?.cancel()
        tugasTamat = null
        tugasHari = null
        sandaranRekod = null
        rekodTertunda = null
    }

    /** Skrin Qada hilang: berhenti mendengar. Data kekal; [muat] memasang semula bila skrin kembali. */
    fun henti() {
        tanggalkan()
        generasi += 1
        _keadaan.update { it.copy(memuat = false) }
        menaip = false
        muatTertunda = false
    }

    private fun gagalMuat() {
        tanggalkan()
        // Panggilan balik pendengar lain yang sudah beratur dibuang: satu tost sahaja.
        generasi += 1
        // Rekod dalam ingatan mungkin lapuk, jadi tiada tulisan sehingga muat berjaya.
        _keadaan.update { it.copy(rekodDimuat = false, memuat = false) }
        _pesan.tryEmit(PesanQada.GagalMuat)
    }

    private fun terimaRekod(snap: DocumentSnapshot?, e: FirebaseFirestoreException?, u: String, gen: Int) {
        if (!masih(u, gen)) return
        if (snap == null) {
            Log.w(TAG, "dengar rekod gagal", e)
            gagalMuat()
            return
        }
        val data = snap.data
        val s = SnapRekod(if (snap.exists() && data != null) RekodQada.dariPeta(data) else null, snap.metadata.isFromCache)
        when (tindakanSnapshot(snap.exists(), snap.metadata.hasPendingWrites(), s.dariCache, rekodSegerak, k.menyimpan, menaip)) {
            TindakanSnapshot.ABAI -> Unit
            TindakanSnapshot.SANDARAN -> sandaranRekod = s
            TindakanSnapshot.TAHAN -> rekodTertunda = s
            TindakanSnapshot.GUNA -> terapkanRekod(s)
        }
        if (!s.dariCache && !rekodSegerak) {
            rekodSegerak = true
            sandaranRekod = null
            semakSiap()
        }
    }

    private fun tamatMenunggu(u: String, gen: Int) {
        if (!masih(u, gen)) return
        if (!rekodSegerak) {
            val s = sandaranRekod
            when (tamatSegerak(s != null, k.rekodDimuat)) {
                TamatSegerak.GUNA_SANDARAN -> {
                    rekodSegerak = true
                    if (s != null) {
                        if (k.menyimpan || menaip) rekodTertunda = s else terapkanRekod(s)
                    }
                }
                TamatSegerak.GAGAL -> {
                    // Pendengar terus menunggu: bila pelayan menjawab, data dipaparkan tanpa Cuba lagi.
                    Log.w(TAG, "pelayan tidak menjawab")
                    rekodSegerak = true
                    _keadaan.update { it.copy(rekodDimuat = false) }
                    _pesan.tryEmit(PesanQada.GagalMuat)
                }
                // Tiada cache untuk disahkan: kawalan kekal dimatikan (`memuat`) sehingga pelayan menjawab.
                TamatSegerak.TUNGGU -> Unit
            }
            sandaranRekod = null
        }
        semakSiap()
    }

    /** Dokumen sudah dijawab pelayan (atau masa tamat): kawalan dihidupkan semula. */
    private fun semakSiap() {
        if (!rekodSegerak) return
        tugasTamat?.cancel()
        tugasTamat = null
        _keadaan.update { it.copy(memuat = false) }
    }

    /**
     * Gunakan snapshot rekod: sama seperti muat (`muatRekod` dengan tarikh tempatan semasa).
     * Tiada dokumen: rekod baharu, tiada tulisan (seperti web).
     */
    private fun terapkanRekod(s: SnapRekod, bolehTulisSemula: Boolean = true) {
        val hariIni = tarikhTempatan(LocalDate.now())
        val m = s.mentah
        val (baru, tulisSemula) = if (m != null) muatRekod(m, hariIni) else RekodQada.BAHARU to false
        _keadaan.update { it.copy(rekod = baru, rekodDimuat = true) }
        asasTulis = baru
        val u = uid
        if (bolehTulisSemula && m != null && u != null && !k.menyimpan &&
            patutTulisSemula(tulisSemula, s.dariCache, m, tulisSemulaUntuk)
        ) {
            tulisSemulaUntuk = m
            _keadaan.update { it.copy(menyimpan = true) }
            val streakMati = baru.logTerakhir
            menulis(u) { tulisStreakSifar(u, streakMati) }
        }
    }

    /** Baki mula atau berhenti ditaip (RekodQadaTab). Snapshot yang dipegang digunakan bila berhenti. */
    fun aturMenaip(v: Boolean) {
        menaip = v
        if (!v) lepasTertunda()
    }

    /** Gunakan snapshot yang dipegang, jika tiada simpanan atau taipan lagi. */
    private fun lepasTertunda() {
        if (k.menyimpan) return
        val s = rekodTertunda
        if (!menaip && s != null) {
            rekodTertunda = null
            terapkanRekod(s)
        }
    }

    /**
     * Snapshot rekod yang dipegang semasa menaip digunakan dahulu, supaya tulisan tempatan dibina di
     * atas perubahan peranti lain dan tidak menimpanya. Streak tidak ditulis semula di sini: tulisan
     * yang menyusul membawa rekod yang sudah dikira semula.
     */
    private fun gunaTertunda() {
        if (k.menyimpan) return
        val s = rekodTertunda ?: return
        rekodTertunda = null
        terapkanRekod(s, bolehTulisSemula = false)
    }

    /** Log keluar atau pengguna lain: buang semua keadaan milik uid lama. */
    fun kosongkan() {
        tanggalkan()
        uid = null
        generasi += 1
        bakiTertunda = false
        tulisSemulaUntuk = null
        asasTulis = RekodQada.BAHARU
        menaip = false
        muatTertunda = false
        _keadaan.value = KeadaanQada()
    }

    // ---- Tulis ----

    private fun bolehTulis(): Boolean = app.marisolat.qada.bolehTulis(uid, k.rekodDimuat, k.memuat, k.menyimpan)

    /** Satu ketikan +1 / -1 (`qadaSatu` → `confirmLog` web). */
    fun qadaSatu(s: SolatQada, delta: Int) {
        if (!bolehTulis()) return
        val u = uid ?: return
        gunaTertunda()
        val hariIni = tarikhTempatan(LocalDate.now())
        val input = app.marisolat.qada.qadaSatu(k.rekod, s, delta, hariIni) ?: return
        val hasil = logQada(k.rekod, input, hariIni, kiniIso())
        _keadaan.update { it.copy(rekod = hasil.rekod, menyimpan = true) }
        menulis(u) {
            val disimpan = simpan(hasil.rekod, u)
            if (uid != u) return@menulis
            if (hasil.dikurang > 0 && disimpan) _pesan.tryEmit(PesanQada.Dikurang(hasil.dikurang))
        }
    }

    /**
     * Batal log hari ini (`undoToday` web). Tiada apa-apa jika log terakhir bukan hari ini (tarikh
     * diambil ketika ketikan).
     */
    fun batal() {
        if (!bolehTulis()) return
        val u = uid ?: return
        gunaTertunda()
        if (!bolehBatal(k.rekod, tarikhTempatan(LocalDate.now()))) return
        val baru = batalLog(k.rekod)
        _keadaan.update { it.copy(rekod = baru, menyimpan = true) }
        menulis(u) {
            simpan(baru, u)
        }
    }

    /** Suntingan terus baki satu waktu (nombor ditaip, atau -/+ pada baris yang sedang ditaip; negatif menjadi 0). */
    fun ubahKira(s: SolatQada, nilai: Int) {
        suntingBaki { app.marisolat.qada.ubahKira(it, s, nilai, kiniIso()) }
    }

    /**
     * -/+ baki satu waktu, dikira daripada baki terkini dalam ViewModel (termasuk nombor ditaip yang
     * baru disimpan pada ketikan yang sama), bukan daripada nilai yang dilukis.
     */
    fun tambahKira(s: SolatQada, delta: Int) {
        suntingBaki { app.marisolat.qada.ubahKira(it, s, it.kira[s] + delta, kiniIso()) }
    }

    /**
     * Suntingan baki tidak diabaikan semasa simpanan lain berjalan: satu ketikan di luar medan boleh
     * menyimpan nombor ditaip dan menekan butang serentak. Ia digunakan pada rekod tempatan serta-merta
     * dan disimpan oleh [menulis] sebaik tulisan semasa selesai.
     */
    private fun suntingBaki(ubah: (RekodQada) -> RekodQada) {
        val u = uid ?: return
        if (!k.rekodDimuat || k.memuat) return
        gunaTertunda()
        val baru = ubah(k.rekod)
        if (k.menyimpan) {
            _keadaan.update { it.copy(rekod = baru) }
            bakiTertunda = true
            return
        }
        _keadaan.update { it.copy(rekod = baru, menyimpan = true) }
        menulis(u) { simpan(baru, u) }
    }

    /** Kadar harian -/+ (minimum 1). */
    fun ubahKadar(delta: Int) {
        if (!bolehTulis()) return
        gunaTertunda()
        simpanPerubahan(app.marisolat.qada.ubahKadar(k.rekod, delta))
    }

    private fun simpanPerubahan(baru: RekodQada) {
        val u = uid ?: return
        _keadaan.update { it.copy(rekod = baru, menyimpan = true) }
        menulis(u) { simpan(baru, u) }
    }

    /**
     * Satu tulisan di bawah `menyimpan` (pemanggil sudah menetapkannya). Suntingan baki yang tiba
     * semasa itu disimpan sebelum `menyimpan` dilepaskan, supaya muat semula tidak boleh menyelit
     * dan menimpanya. Selepas itu snapshot yang dipegang semasa simpanan digunakan, dan `muat` yang
     * diminta semasa itu dijalankan.
     */
    private fun menulis(u: String, kerja: suspend () -> Unit) {
        viewModelScope.launch {
            var selesai = false
            try {
                kerja()
                while (uid == u && bakiTertunda) {
                    bakiTertunda = false
                    simpan(k.rekod, u)
                }
                selesai = true
            } finally {
                if (uid == u) _keadaan.update { it.copy(menyimpan = false) }
            }
            if (!selesai || uid != u) return@launch
            lepasTertunda()
            if (muatTertunda) {
                muatTertunda = false
                muat(u)
            }
        }
    }

    /**
     * Streak yang mati ditulis semula sebagai 0 dengan `update` (bukan tulis penuh), supaya baki yang
     * ditambah peranti lain tidak ditimpa (seperti `updateDoc` web).
     */
    private suspend fun tulisStreakSifar(u: String, logTerakhir: String) {
        try {
            rujukRekod(u).update("streak", 0, "lastLogDate", logTerakhir).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "tulis semula streak gagal", e)
            if (uid == u) _pesan.tryEmit(PesanQada.GagalStreak)
        }
    }

    /**
     * `saveQada` web: baki (dan jumlah awal) ditulis sebagai beza daripada [asasTulis] di atas dokumen
     * semasa dalam satu transaksi; medan lain daripada [r]. Gagal -> tost dan rekod tersimpan terakhir dipaparkan semula.
     */
    private suspend fun simpan(r: RekodQada, u: String): Boolean = try {
        // Tulisan ini menggantikan snapshot rekod yang dipegang sebelum ini.
        if (uid == u) rekodTertunda = null
        val asas = asasTulis
        val ref = rujukRekod(u)
        val ditulis = db.runTransaction { tx ->
            val snap = tx.get(ref)
            val semasa = snap.data?.let { RekodQada.dariPeta(it) } ?: RekodQada.BAHARU
            val tulis = tulisSebagaiBeza(r, asas, semasa)
            tx.set(ref, tulis.peta())
            tulis
        }.await()
        if (uid == u) {
            // Tambahan peranti lain (di atas apa yang ditulis dari sini) masuk ke rekod tempatan.
            _keadaan.update { it.copy(rekod = gabungSelepasTulis(it.rekod, r, ditulis)) }
            asasTulis = r.copy(kira = ditulis.kira, jumlahAwal = ditulis.jumlahAwal)
            c.bakiQada.muatQada()
        }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "simpan gagal", e)
        if (uid == u) {
            // Nombor yang tidak disimpan tidak dibiarkan di skrin: rekod tersimpan terakhir dipaparkan semula.
            _keadaan.update { it.copy(rekod = asasTulis) }
            _pesan.tryEmit(PesanQada.GagalSimpan)
        }
        false
    }

    // ---- Bantuan ----

    private fun masih(u: String, gen: Int): Boolean =
        uid == u && generasi == gen && c.akaun.pengguna.value?.uid == u

    private fun rujukRekod(u: String): DocumentReference = db.document("users/$u/qada/counts")

    private fun kiniIso(): String = ISO.format(Instant.now())

    class Kilang(private val c: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = QadaViewModel(c) as T
    }
}
