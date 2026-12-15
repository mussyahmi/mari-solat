package app.marisolat.qada

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marisolat.AppContainer
import app.marisolat.R
import app.marisolat.akaun.calonBebas
import app.marisolat.akaun.kunciBulanIni
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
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
    /** Dokumen peserta bulan ini; null jika belum menyertai (atau belum dimuat). */
    val cabaranSaya: PesertaCabaran? = null,
    /** (peserta, qada, hari) bagi [bulanBersama]; null jika belum dimuat. */
    val bersama: Triple<Int, Int, Int>? = null,
    val bulanBersama: String = "",
    val samaran: String = "",
    val memuat: Boolean = false,
    val memuatBersama: Boolean = false,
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
    data object GagalMuatBersama : PesanQada(R.string.qada_gagal_muat_bersama)
    data class Dikurang(val n: Int) : PesanQada(R.string.qada_dikurang)

    fun teks(k: Context): String = if (this is Dikurang) k.getString(id, n) else k.getString(id)
}

/** Keadaan peserta sebelum log pertama hari ini, untuk Batal (`preChallenge` web). */
sealed interface SebelumCabaran {
    /** Tidak diketahui: Batal tidak menyentuh dokumen peserta. */
    data object TidakDiketahui : SebelumCabaran
    /** Diketahui; null = dokumen tiada (Batal memadamnya). */
    data class Diketahui(val peserta: PesertaCabaran?) : SebelumCabaran
}

/** Tulisan hanya bila ada uid, rekod sudah berjaya dimuat, dan tiada muat atau simpanan berjalan. */
internal fun bolehTulis(uid: String?, rekodDimuat: Boolean, memuat: Boolean, menyimpan: Boolean): Boolean =
    uid != null && rekodDimuat && !memuat && !menyimpan

/**
 * Keadaan pra-log yang diingat pada log pertama hari ini: diketahui hanya jika dokumen peserta
 * bulan ini ([bulanKini]) sudah dibaca ([bulanCabaran]); jika tidak, Batal tidak menyentuhnya.
 */
internal fun sebelumCabaranUntukLog(bulanCabaran: String?, bulanKini: String, cabaranSaya: PesertaCabaran?): SebelumCabaran =
    if (bulanCabaran == bulanKini) SebelumCabaran.Diketahui(cabaranSaya) else SebelumCabaran.TidakDiketahui

/** Seperti `new Date().toISOString()` web (sentiasa 3 digit milisaat, UTC). */
private val ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT).withZone(ZoneOffset.UTC)

/**
 * Satu-satunya tempat Qada Solat bercakap dengan Firestore. Port I/O `app/qada-solat/page.tsx`
 * (muat `onAuthStateChanged`, `saveQada`, `updateChallengeOnLog`, `confirmLog`, `undoToday`,
 * `loadLeaderboard`) dan cerminan `StorQada.swift` iOS, dengan dokumen dan medan yang sama.
 * Logik tulen ada dalam `Qada.kt` dan `SegerakQada.kt`.
 *
 * Segerak langsung: selagi skrin Qada dipaparkan, pendengar snapshot pada `qada/counts` dan dokumen
 * peserta bulan ini membawa perubahan dari peranti lain (web, telefon lain) dalam satu dua saat.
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
    private var sebelumCabaran: SebelumCabaran = SebelumCabaran.TidakDiketahui
    /** Bulan yang dokumen pesertanya berjaya dibaca ke `cabaranSaya` (null = belum diketahui). */
    private var bulanCabaran: String? = null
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
    private class SnapPeserta(val peserta: PesertaCabaran?, val bulan: String)
    private var dengarRekod: ListenerRegistration? = null
    private var dengarPeserta: ListenerRegistration? = null
    private var tugasTamat: Job? = null
    private var tugasHari: Job? = null
    /** Pelayan sudah menjawab (atau masa menunggu tamat) sejak pendengar dipasang. */
    private var rekodSegerak = false
    private var pesertaSegerak = false
    /** Cache yang tiba sebelum pelayan menjawab, digunakan jika pelayan tidak menjawab. */
    private var sandaranRekod: SnapRekod? = null
    private var sandaranPeserta: SnapPeserta? = null
    /** Snapshot yang tiba semasa simpanan atau menaip; yang terkini digunakan selepas itu. */
    private var rekodTertunda: SnapRekod? = null
    private var pesertaTertunda: SnapPeserta? = null
    /** Dokumen mentah yang streaknya sudah ditulis semula sebagai 0 (sekali sahaja setiap perubahan). */
    private var tulisSemulaUntuk: RekodQada? = null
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
                val alias = pastikanSamaran(u)
                if (!masih(u, gen)) return@launch
                _keadaan.update { it.copy(samaran = alias) }
                c.samaran.samaranDiketahui(alias, u)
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

    /** Pasang pendengar `qada/counts` dan peserta bulan ini untuk [u] (yang lama ditanggalkan). */
    private fun pasang(u: String) {
        tanggalkan()
        generasi += 1
        val gen = generasi
        _keadaan.update { it.copy(memuat = true) }
        rekodSegerak = false
        pesertaSegerak = false
        val hari = LocalDate.now()
        hariPasang = tarikhTempatan(hari)
        val bulan = kunciBulanIni(hari)
        dengarRekod = rujukRekod(u).addSnapshotListener(MetadataChanges.INCLUDE) { snap, e ->
            terimaRekod(snap, e, u, gen)
        }
        dengarPeserta = rujukPeserta(u, bulan).addSnapshotListener(MetadataChanges.INCLUDE) { snap, e ->
            terimaPeserta(snap, e, bulan, u, gen)
        }
        // Pelayan tidak menjawab (luar talian): guna cache, seperti bacaan sekali yang jatuh ke cache.
        tugasTamat = viewModelScope.launch {
            delay(MS_TUNGGU_PELAYAN)
            tamatMenunggu(u, gen)
        }
        // Hari baharu semasa skrin terbuka: pasang semula untuk tarikh (dan bulan) baharu.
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
        dengarPeserta?.remove()
        dengarRekod = null
        dengarPeserta = null
        tugasTamat?.cancel()
        tugasHari?.cancel()
        tugasTamat = null
        tugasHari = null
        sandaranRekod = null
        sandaranPeserta = null
        rekodTertunda = null
        pesertaTertunda = null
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

    private fun terimaPeserta(snap: DocumentSnapshot?, e: FirebaseFirestoreException?, bulan: String, u: String, gen: Int) {
        if (!masih(u, gen)) return
        if (snap == null) {
            Log.w(TAG, "dengar peserta gagal", e)
            gagalMuat()
            return
        }
        val data = snap.data
        val s = SnapPeserta(if (snap.exists() && data != null) PesertaCabaran.dariPeta(data) else null, bulan)
        val dariCache = snap.metadata.isFromCache
        when (tindakanSnapshot(snap.exists(), snap.metadata.hasPendingWrites(), dariCache, pesertaSegerak, k.menyimpan, false)) {
            TindakanSnapshot.ABAI -> Unit
            TindakanSnapshot.SANDARAN -> sandaranPeserta = s
            TindakanSnapshot.TAHAN -> pesertaTertunda = s
            TindakanSnapshot.GUNA -> terapkanPeserta(s)
        }
        if (!dariCache && !pesertaSegerak) {
            pesertaSegerak = true
            sandaranPeserta = null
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
        if (!pesertaSegerak) {
            pesertaSegerak = true
            sandaranPeserta?.let { p -> if (k.menyimpan) pesertaTertunda = p else terapkanPeserta(p) }
            sandaranPeserta = null
        }
        semakSiap()
    }

    /** Kedua-dua dokumen sudah dijawab pelayan (atau masa tamat): kawalan dihidupkan semula. */
    private fun semakSiap() {
        if (!rekodSegerak || !pesertaSegerak) return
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
        // Log hari ini sudah tiada, atau diubah di peranti lain: keadaan pra-log lapuk.
        if (lupakanSebelumCabaran(k.rekod, baru, hariIni)) sebelumCabaran = SebelumCabaran.TidakDiketahui
        _keadaan.update { it.copy(rekod = baru, rekodDimuat = true) }
        val u = uid
        if (bolehTulisSemula && m != null && u != null && !k.menyimpan &&
            patutTulisSemula(tulisSemula, s.dariCache, m, tulisSemulaUntuk)
        ) {
            tulisSemulaUntuk = m
            _keadaan.update { it.copy(menyimpan = true) }
            menulis(u) { simpan(k.rekod, u) }
        }
    }

    private fun terapkanPeserta(s: SnapPeserta) {
        _keadaan.update { it.copy(cabaranSaya = s.peserta) }
        bulanCabaran = s.bulan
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
        pesertaTertunda?.let {
            pesertaTertunda = null
            terapkanPeserta(it)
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
        bulanCabaran = null
        sebelumCabaran = SebelumCabaran.TidakDiketahui
        bakiTertunda = false
        tulisSemulaUntuk = null
        menaip = false
        muatTertunda = false
        _keadaan.value = KeadaanQada()
    }

    /**
     * Samaran `users/{uid}.alias`; jika tiada, cipta seperti web (20 percubaan untuk calon bebas,
     * tulis `users/{uid}` dengan gabung dan `aliases/{alias}`). Ralat baca dilempar (web: muat gagal),
     * supaya kegagalan rangkaian tidak pernah menulis samaran baharu di atas yang sedia ada.
     */
    private suspend fun pastikanSamaran(u: String): String {
        val pengguna = db.document("users/$u")
        pengguna.get().await().getString("alias")?.takeIf { it.isNotEmpty() }?.let { return it }
        val calon = calonBebas(cuba = 20) { db.document("aliases/$it").get().await().exists() }
        if (uid != u) return calon
        pengguna.set(mapOf("alias" to calon), SetOptions.merge()).await()
        db.document("aliases/$calon").set(mapOf("uid" to u)).await()
        return calon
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
        if (hasil.logPertamaHariIni) {
            sebelumCabaran = sebelumCabaranUntukLog(bulanCabaran, kunciBulanIni(LocalDate.now()), k.cabaranSaya)
        }
        _keadaan.update { it.copy(rekod = hasil.rekod, menyimpan = true) }
        menulis(u) {
            val disimpan = simpan(hasil.rekod, u)
            if (uid != u) return@menulis
            // Web tetap mengemas kini cabaran walaupun simpanan baki gagal.
            if (hasil.patutKemaskiniCabaran) {
                kemaskiniCabaranSelepasLog(u, hasil.deltaCabaran, hasil.rekod, hariIni)
                if (uid != u) return@menulis
                if (hasil.dikurang > 0 && disimpan) _pesan.tryEmit(PesanQada.Dikurang(hasil.dikurang))
            }
        }
    }

    /** `updateChallengeOnLog` web: baca dokumen peserta, tulis penuh. Ralat hanya dilog (seperti web). */
    private suspend fun kemaskiniCabaranSelepasLog(u: String, delta: Int, r: RekodQada, hariIni: String) {
        val alias = c.samaran.samaran.value ?: k.samaran
        if (alias.isEmpty()) return
        val bulan = kunciBulanIni(LocalDate.now())
        val rujuk = rujukPeserta(u, bulan)
        try {
            val snap = rujuk.get().await()
            if (uid != u) return
            val d = snap.data
            val ada = if (snap.exists() && d != null) PesertaCabaran.dariPeta(d) else null
            val baru = kemaskiniCabaran(ada, u, alias, delta, r.kira, r.jumlahAwal, hariIni, bulan)
            // Tulisan ini menggantikan snapshot peserta yang dipegang sebelum ini.
            pesertaTertunda = null
            rujuk.set(baru.peta()).await()
            if (uid != u) return
            _keadaan.update { it.copy(cabaranSaya = baru) }
            bulanCabaran = bulan
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "kemas kini cabaran gagal", e)
        }
    }

    /**
     * Batal log hari ini (`undoToday` web). Tiada apa-apa jika log terakhir bukan hari ini (tarikh
     * diambil ketika ketikan): selepas tengah malam, dokumen peserta bulan ini mungkin bukan bulan log.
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
            if (uid != u) return@menulis
            val lama = (sebelumCabaran as? SebelumCabaran.Diketahui ?: return@menulis).peserta
            val bulan = kunciBulanIni(LocalDate.now())
            val rujuk = rujukPeserta(u, bulan)
            pesertaTertunda = null
            try {
                if (lama != null) rujuk.set(lama.peta()).await() else rujuk.delete().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "pulih cabaran gagal", e)
                if (uid == u) _pesan.tryEmit(PesanQada.GagalSimpan)
                return@menulis
            }
            if (uid != u) return@menulis
            _keadaan.update { it.copy(cabaranSaya = lama) }
            bulanCabaran = bulan
            sebelumCabaran = SebelumCabaran.TidakDiketahui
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

    /** `saveQada` web: tulis penuh tanpa gabung. Gagal → tost; keadaan tempatan dikekalkan (seperti web). */
    private suspend fun simpan(r: RekodQada, u: String): Boolean = try {
        // Tulisan penuh ini menggantikan snapshot rekod yang dipegang sebelum ini.
        if (uid == u) rekodTertunda = null
        rujukRekod(u).set(r.peta()).await()
        if (uid == u) c.samaran.muatQada()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "simpan gagal", e)
        if (uid == u) _pesan.tryEmit(PesanQada.GagalSimpan)
        false
    }

    // ---- Bersama ----

    /** Jumlah bersama bagi [bulan] (`loadLeaderboard` web): peserta dengan hari aktif sahaja. */
    fun muatBersama(bulan: String) {
        val u = uid ?: return
        // Jumlah bulan sebelumnya dibuang, supaya kegagalan tidak memaparkannya di bawah bulan baharu.
        _keadaan.update { it.copy(bulanBersama = bulan, bersama = null, memuatBersama = true) }
        viewModelScope.launch {
            try {
                val snap = db.collection("challenge/$bulan/participants").get().await()
                if (uid != u || k.bulanBersama != bulan) return@launch
                val jumlah = jumlahBersama(snap.documents.map { PesertaCabaran.dariPeta(it.data ?: emptyMap()) })
                _keadaan.update { it.copy(bersama = jumlah, memuatBersama = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (uid != u || k.bulanBersama != bulan) return@launch
                Log.w(TAG, "muat jumlah bersama gagal", e)
                _keadaan.update { it.copy(memuatBersama = false) }
                _pesan.tryEmit(PesanQada.GagalMuatBersama)
            }
        }
    }

    // ---- Bantuan ----

    private fun masih(u: String, gen: Int): Boolean =
        uid == u && generasi == gen && c.akaun.pengguna.value?.uid == u

    private fun rujukRekod(u: String): DocumentReference = db.document("users/$u/qada/counts")

    private fun rujukPeserta(u: String, bulan: String): DocumentReference =
        db.document("challenge/$bulan/participants/$u")

    private fun kiniIso(): String = ISO.format(Instant.now())

    class Kilang(private val c: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = QadaViewModel(c) as T
    }
}
