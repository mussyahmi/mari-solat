package app.marisolat.amalan

import android.app.Activity
import android.util.Log
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marisolat.AppContainer
import app.marisolat.qada.amalanSolat
import app.marisolat.qada.pilihBuang
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val TAG = "JejakVM"

/** Data yang dimuatkan untuk satu pengguna. [memuat] sehingga snapshot pertama tiba. */
data class DataJejak(
    val amalan: List<Amalan> = emptyList(),
    val log: Map<String, LogTahun> = emptyMap(),
    val memuat: Boolean = true,
    val gagal: Boolean = false,
)

/** Satu waktu yang dikeluarkan dari qada kerana ditanda dalam Jejak: untuk toast dengan Buat asal. */
data class BuangQada(val habitId: String, val tarikh: String, val slot: String)

/**
 * Jalur 30 hari seperti `JaluranHari` web: nisbah amalan dijadualkan yang lengkap penuh
 * (penuh atau qada); null jika tiada yang dijadualkan.
 */
fun ringkasHari(petak: List<Petak>): Double? {
    val perlu = petak.filter { it !is Petak.Tiada }
    if (perlu.isEmpty()) return null
    return perlu.count { it is Petak.Penuh || it is Petak.Qada }.toDouble() / perlu.size
}

@OptIn(ExperimentalCoroutinesApi::class)
class JejakViewModel(private val c: AppContainer) : ViewModel() {
    val akaun get() = c.akaun
    val tetapan = c.tetapan.aliran

    private val _hariIni = MutableStateFlow(tarikhMyt())
    val hariIni: StateFlow<String> = _hariIni.asStateFlow()

    private val _dipilih = MutableStateFlow<String?>(null)
    /** `mula` terawal antara amalan (web `awalRekod`); null sehingga data tiba. */
    private val _awal = MutableStateFlow<String?>(null)

    /** Tarikh dipilih, sehingga `mula` terawal (bukan 30 hari sahaja); lalai hari ini. */
    val dipilih: StateFlow<String> = combine(_dipilih, _hariIni, _awal) { d, h, a -> d?.takeIf { it <= h && it >= (a ?: tambahHari(h, -29)) } ?: h }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _hariIni.value)

    fun pilih(tarikh: String) { _dipilih.value = tarikh }

    /** Panggil setiap kali skrin disambung: hari MYT mungkin sudah bertukar. */
    fun segarkanHari() { _hariIni.value = tarikhMyt() }

    private val _hijri = MutableStateFlow(Hijri(0))
    val hijri: StateFlow<Hijri> = _hijri.asStateFlow()

    /** Gagal menyimpan: `true` bagi penanda bacaan (tiada ubah optimis), `false` bagi tanda yang dibatalkan. */
    private val _gagalSimpan = MutableSharedFlow<Boolean>(extraBufferCapacity = 4)
    val gagalSimpan: SharedFlow<Boolean> = _gagalSimpan.asSharedFlow()

    /** Waktu yang baru dikeluarkan dari qada automatik selepas tanda Solat (toast Buat asal). */
    private val _buangQada = MutableSharedFlow<BuangQada>(extraBufferCapacity = 4)
    val buangQada: SharedFlow<BuangQada> = _buangQada.asSharedFlow()

    /** Senarai zikir tidak disimpan (web `gagalUbah`). */
    private val _gagalUbahSenarai = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val gagalUbahSenarai: SharedFlow<Unit> = _gagalUbahSenarai.asSharedFlow()

    private val _ralatMasuk = MutableStateFlow(false)
    val ralatMasuk: StateFlow<Boolean> = _ralatMasuk.asStateFlow()
    private val _masuk = MutableStateFlow(false)
    val sedangMasuk: StateFlow<Boolean> = _masuk.asStateFlow()

    /** Tulisan optimis yang belum disahkan: (id, tarikh) -> log. */
    private val lokal = MutableStateFlow<Map<Pair<String, String>, LogHari>>(emptyMap())

    /** Senarai item optimis per amalan, sehingga snapshot pelayan sama dengannya. */
    private val itemLokal = MutableStateFlow<Map<String, List<ItemZikir>>>(emptyMap())
    /** Potret sebelum buang pertama sementara toast Buat asal masih dipaparkan. */
    private var potretTertunda: Pair<String, PotretBuang>? = null

    private var repo: RepoAmalan? = null
    @Volatile private var terkini: DataJejak? = null

    init {
        // Hijri hari ini dari data waktu zon semasa; tiada data = ofset 0.
        viewModelScope.launch {
            combine(tetapan.map { it.zon }.distinctUntilChanged(), _hariIni) { z, h -> z to h }.collect { (zon, h) ->
                val tarikh = LocalDate.parse(h)
                _hijri.value = withContext(Dispatchers.IO) {
                    val api = zon?.let { runCatching { c.storWaktu.hari(it, tarikh) }.getOrNull() }?.hijri
                    if (api == null) Hijri(0) else Hijri.dariApi(api, tarikh)
                }
            }
        }
    }

    private fun kuncian(uid: String): Flow<DataJejak> {
        val r = RepoAmalan(FirebaseFirestore.getInstance(), uid).also { repo = it }
        var lalaiDicuba = false
        return _hariIni.map { it.take(4) }.distinctUntilChanged().flatMapLatest { tahunSemasa ->
            r.amalan().flatMapLatest { senarai ->
                if (!lalaiDicuba) {
                    lalaiDicuba = true
                    viewModelScope.launch {
                        try {
                            r.pastikanLalai(tetapan.first().bahasa)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // Biasanya luar talian: cuba lagi pada snapshot seterusnya, tanpa mesej.
                            Log.w(TAG, "pastikanLalai ditangguh", e)
                            lalaiDicuba = false
                        }
                    }
                }
                val hari = "$tahunSemasa-01-01"
                val aliranLog: Flow<List<LogTahun>> =
                    if (senarai.isEmpty()) flowOf(emptyList())
                    else combine(senarai.map { r.log(it.id, tahunDimuat(it.mula, hari)) }) { it.toList() }
                aliranLog.map { logs ->
                    DataJejak(senarai, senarai.indices.associate { senarai[it].id to logs[it] }, memuat = false)
                }
            }
        }.catch { Log.w(TAG, "muat gagal", it); emit(DataJejak(memuat = false, gagal = true)) }
    }

    /** Bertambah setiap kali pengguna menekan "Cuba lagi" selepas muatan gagal. */
    private val cubaan = MutableStateFlow(0)

    /** Dengar semula data pengguna (iOS `cubaLagi`): memuat semula dari awal. */
    fun cubaLagi() { cubaan.value++ }

    /** Data pengguna semasa digabung dengan tulisan optimis. */
    val data: Flow<DataJejak?> = combine(c.akaun.pengguna.map { it?.uid }.distinctUntilChanged(), cubaan) { uid, _ -> uid }
        .flatMapLatest { uid ->
            lokal.value = emptyMap()
            itemLokal.value = emptyMap()
            potretTertunda = null
            if (uid == null) { repo = null; terkini = null; flowOf(null) }
            // Memuat dahulu supaya percubaan semula menunjukkan penunjuk, bukan ralat lama.
            else kuncian(uid).onStart { emit(DataJejak()) }.onEach {
                terkini = it
                itemLokal.value = bersihItemLokal(it.amalan, itemLokal.value)
                if (!it.memuat && !it.gagal) _awal.value = awalNavigasi(it.amalan, _hariIni.value)
            }
        }
        .combine(itemLokal) { d, il -> d?.copy(amalan = gunaItemLokal(d.amalan, il)) }

    val tulisanLokal: StateFlow<Map<Pair<String, String>, LogHari>> get() = lokal.asStateFlow()

    /** Kemas kini optimis, kemudian tulis; jika gagal, pulihkan dan beritahu. */
    /** [tulisKhas]: tulis selain seluruh log hari (cth. arrayRemove untuk Buat asal); paparan setempat tetap ikut [reducer]. */
    fun ubah(id: String, tarikh: String, reducer: (LogHari?) -> LogHari) = ubah(id, tarikh, null, reducer)

    private fun ubah(id: String, tarikh: String, tulisKhas: (suspend (RepoAmalan) -> Unit)?, reducer: (LogHari?) -> LogHari) {
        val r = repo ?: return
        val d = terkini ?: return
        val baru = reducer(logEfektif(d.log[id]?.get(tarikh), lokal.value[id to tarikh]))
        val kunci = id to tarikh
        val adalahSolat = amalanSolat(d.amalan)?.id == id
        val uid = c.akaun.pengguna.value?.uid
        lokal.value = lokal.value + (kunci to baru)
        viewModelScope.launch {
            try {
                if (tulisKhas != null) tulisKhas(r) else r.tulis(id, tarikh, baru)
                lokal.value = bersihkanTertunda(lokal.value, kunci, baru)
                if (adalahSolat && uid != null) selepasTulisSolat(uid, id, tarikh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "tulis gagal", e)
                if (lokal.value[kunci] == baru) lokal.value = lokal.value - kunci
                _gagalSimpan.tryEmit(false)
            }
        }
    }

    /**
     * Selepas tulis log Solat: selaraskan qada automatik, dan beritahu (dengan Buat asal) jika ada yang
     * dikeluarkan. Terus ke peringkat uid (ia menyemak suis semula), tidak bergantung pada keadaan skrin.
     * Ralat dilog di dalam; tidak menggagalkan tanda yang sudah disimpan.
     */
    private suspend fun selepasTulisSolat(uid: String, habitId: String, tarikhDitulis: String) {
        val r = c.qadaAuto.selaraskanUntuk(uid) ?: return
        if (c.akaun.pengguna.value?.uid != uid) return
        val (tarikh, slot) = pilihBuang(r.buang, tarikhDitulis) ?: return
        potretTertunda = null
        _buangQada.tryEmit(BuangQada(habitId, tarikh, slot))
    }

    /** Buat asal toast qada: nyahtanda waktu itu pada tarikh itu; menulisnya menyelaraskan semula dan menambahnya kembali. */
    fun buatAsalQada(b: BuangQada) {
        ubah(b.habitId, b.tarikh, { it.buangSolat(b.habitId, b.tarikh, b.slot) }) { l -> (l ?: LogHari()).copy(solat = l?.solat.orEmpty().filter { it != b.slot }) }
    }

    /**
     * Cipta (asal null) atau ubah amalan; `susunan` kekal bagi amalan sedia ada, selepas yang
     * terakhir bagi yang baru. Benar jika berjaya.
     */
    suspend fun simpanAmalan(asal: Amalan?, draf: DrafAmalan, unitGanti: String): Boolean {
        val r = repo ?: return false
        val d = terkini ?: return false
        return cuba("simpan amalan") {
            val id = asal?.id ?: r.idBaruDokumen()
            r.simpan(binaAmalan(draf, id, asal?.susunan ?: susunanBaru(d.amalan), unitGanti, asal))
        }
    }

    private val _gagalPadam = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Padam gagal selepas UI yang memintanya ditutup. */
    val gagalPadam: SharedFlow<Unit> = _gagalPadam.asSharedFlow()

    /** Padam amalan beserta semua log tahunnya. Benar jika berjaya. */
    suspend fun padamAmalan(a: Amalan): Boolean {
        val r = repo ?: return false
        if (!bolehPadam(a)) return false
        // Berjalan dalam skop ViewModel supaya menutup lembaran atau skrin tidak membatalkannya separuh jalan.
        val kerja = viewModelScope.async { cuba("padam amalan") { r.padam(a.id) } }
        return try {
            kerja.await()
        } catch (e: CancellationException) {
            // Pemanggil sudah pergi: kegagalan tetap dilaporkan melalui [gagalPadam].
            viewModelScope.launch { if (!kerja.await()) _gagalPadam.emit(Unit) }
            throw e
        }
    }

    /** Naik/turun satu langkah dalam senarai yang dipaparkan (sudah disusun). Benar jika berjaya atau tiada apa dibuat. */
    suspend fun alihAmalan(i: Int, arah: Int): Boolean {
        val r = repo ?: return false
        val d = terkini ?: return false
        val baru = tukarSusunan(susunAmalan(d.amalan), i, arah)
        // Amalan lama tanpa `warna` mengambil warna daripada susunan: simpan warna itu sekarang.
        val kekalWarna = d.amalan.filter { it.id in baru && it.warna == null }.associate { it.id to indeksWarna(it) }
        return cuba("susun amalan") { r.tukarSusunan(baru, kekalWarna) }
    }

    private suspend fun cuba(apa: String, kerja: suspend () -> Unit): Boolean = try {
        kerja(); true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "$apa gagal", e)
        false
    }

    /** Log sebenar [id] pada [tarikh]: tulisan tempatan menindih snapshot pelayan. */
    private fun logSemasa(id: String, tarikh: String): LogHari? =
        logEfektif(terkini?.log?.get(id)?.get(tarikh), lokal.value[id to tarikh])

    /**
     * Web `simpanSenarai`: tulis senarai item pada dokumen amalan; jika [tarikh] ialah hari ini,
     * rekod hari ini mengikut senarai baharu juga (id yang tinggal, `n` baharu).
     */
    fun simpanSenarai(a: Amalan, senarai: List<ItemZikir>, tarikh: String) {
        val r = repo ?: return
        itemLokal.value = itemLokal.value + (a.id to senarai)
        viewModelScope.launch {
            try {
                r.kemasItem(a.id, senarai)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "senarai zikir gagal", e)
                if (itemLokal.value[a.id] == senarai) itemLokal.value = itemLokal.value - a.id
                _gagalUbahSenarai.tryEmit(Unit)
                return@launch
            }
        }
        if (tarikh == _hariIni.value) logSelepasSenarai(logSemasa(a.id, tarikh), senarai)?.let { baru -> ubah(a.id, tarikh) { baru } }
    }

    /** Buang item; pulangkan potret untuk Buat asal. Item terakhir tidak boleh dibuang. */
    fun buangZikir(a: Amalan, id: String, tarikh: String): PotretBuang? {
        val senarai = itemEfektif(a.item, itemLokal.value[a.id]).orEmpty()
        if (!bolehBuangItem(senarai)) return null
        val hariIni = tarikh == _hariIni.value
        val h = buangDenganPotret(senarai, id, logSemasa(a.id, tarikh), hariIni)
        simpanSenarai(a, h.baru, tarikh)
        val potret = potretKekal(potretTertunda, a.id, h.potret)
        potretTertunda = a.id to potret
        return potret
    }

    /** Toast Buat asal sudah tamat, ditutup atau digunakan: lupakan potret. */
    fun lepasPotret() { potretTertunda = null }

    /** Buat asal: pulihkan senarai dan tanda hari ini tepat seperti sebelum dibuang. */
    fun buatAsalBuang(a: Amalan, p: PotretBuang, tarikh: String) {
        val r = repo ?: return
        potretTertunda = null
        itemLokal.value = itemLokal.value + (a.id to p.senarai)
        viewModelScope.launch {
            try {
                r.kemasItem(a.id, p.senarai)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "buat asal gagal", e)
                if (itemLokal.value[a.id] == p.senarai) itemLokal.value = itemLokal.value - a.id
                _gagalUbahSenarai.tryEmit(Unit)
            }
        }
        logPulih(p, logSemasa(a.id, tarikh))?.let { baru -> ubah(a.id, tarikh) { baru } }
    }

    /** Waktu tersimpan bagi [tarikh] untuk zon semasa; null jika tiada data (kad dipaparkan tanpa waktu). */
    suspend fun masaHari(tarikh: String): Map<app.marisolat.solat.Waktu, java.time.Instant>? {
        val zon = tetapan.first().zon ?: return null
        return withContext(Dispatchers.IO) {
            runCatching { c.storWaktu.hari(zon, LocalDate.parse(tarikh)) }.getOrNull()?.masa
        }
    }

    fun simpanPenanda(id: String, surah: Int, ayat: Int) {
        val r = repo ?: return
        viewModelScope.launch {
            try {
                r.kemasPenanda(id, surah, ayat)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "penanda gagal", e)
                _gagalSimpan.tryEmit(true)
            }
        }
    }

    fun masukGoogle(activity: Activity) {
        if (_masuk.value) return
        _masuk.value = true
        _ralatMasuk.value = false
        viewModelScope.launch {
            try {
                c.akaun.masukGoogle(activity)
            } catch (e: GetCredentialCancellationException) {
                // Dibatalkan pengguna: tiada mesej.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "masuk gagal", e)
                // Teks pengecualian mentah tidak ditunjukkan; mesej umum sahaja.
                _ralatMasuk.value = true
            } finally {
                _masuk.value = false
            }
        }
    }

    class Kilang(private val c: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = JejakViewModel(c) as T
    }
}
