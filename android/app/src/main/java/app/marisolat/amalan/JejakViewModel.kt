package app.marisolat.amalan

import android.app.Activity
import android.util.Log
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marisolat.AppContainer
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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

/**
 * Ringkasan satu hari merentas semua amalan yang dijadualkan, untuk titik jalur 30 hari.
 * Warna keadaan sama dengan Ringkasan web: penuh, separa, qada, terlepas, kosong, tiada.
 */
fun ringkasHari(petak: List<Petak>): Petak {
    val ada = petak.filter { it !is Petak.Tiada }
    if (ada.isEmpty()) return Petak.Tiada
    val skor = ada.map {
        when (it) {
            is Petak.Penuh, is Petak.Qada -> 1.0
            is Petak.Separa -> it.kadar
            else -> 0.0
        }
    }
    val purata = skor.sum() / ada.size
    return when {
        purata >= 1.0 -> if (ada.any { it is Petak.Qada }) Petak.Qada(ada.filterIsInstance<Petak.Qada>().sumOf { it.dilunas }) else Petak.Penuh
        purata > 0.0 -> Petak.Separa(purata)
        ada.any { it is Petak.Terlepas } -> Petak.Terlepas
        else -> Petak.Kosong
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class JejakViewModel(private val c: AppContainer) : ViewModel() {
    val akaun get() = c.akaun
    val tetapan = c.tetapan.aliran

    private val _hariIni = MutableStateFlow(tarikhMyt())
    val hariIni: StateFlow<String> = _hariIni.asStateFlow()

    private val _dipilih = MutableStateFlow<String?>(null)
    /** Tarikh dipilih; lalai hari ini. */
    val dipilih: StateFlow<String> = combine(_dipilih, _hariIni) { d, h -> d?.takeIf { it <= h && it >= tambahHari(h, -29) } ?: h }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _hariIni.value)

    fun pilih(tarikh: String) { _dipilih.value = tarikh }

    /** Panggil setiap kali skrin disambung: hari MYT mungkin sudah bertukar. */
    fun segarkanHari() { _hariIni.value = tarikhMyt() }

    private val _hijri = MutableStateFlow(Hijri(0))
    val hijri: StateFlow<Hijri> = _hijri.asStateFlow()

    private val _gagalSimpan = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val gagalSimpan: SharedFlow<Unit> = _gagalSimpan.asSharedFlow()

    private val _ralatMasuk = MutableStateFlow<String?>(null)
    val ralatMasuk: StateFlow<String?> = _ralatMasuk.asStateFlow()
    private val _masuk = MutableStateFlow(false)
    val sedangMasuk: StateFlow<Boolean> = _masuk.asStateFlow()

    /** Tulisan optimis yang belum disahkan: (id, tarikh) -> log. */
    private val lokal = MutableStateFlow<Map<Pair<String, String>, LogHari>>(emptyMap())

    private var repo: RepoAmalan? = null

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
                            r.pastikanLalai(senarai, tetapan.first().bahasa)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "pastikanLalai gagal", e)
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

    /** Data pengguna semasa digabung dengan tulisan optimis. */
    val data: Flow<DataJejak?> = c.akaun.pengguna.map { it?.uid }.distinctUntilChanged().flatMapLatest { uid ->
        lokal.value = emptyMap()
        if (uid == null) { repo = null; flowOf(null) } else kuncian(uid)
    }

    fun logEfektif(d: DataJejak, lokalSemasa: Map<Pair<String, String>, LogHari>, id: String, tarikh: String): LogHari? =
        lokalSemasa[id to tarikh] ?: d.log[id]?.get(tarikh)

    val tulisanLokal: StateFlow<Map<Pair<String, String>, LogHari>> get() = lokal.asStateFlow()

    /** Kemas kini optimis, kemudian tulis; jika gagal, pulihkan dan beritahu. */
    fun ubah(d: DataJejak, id: String, tarikh: String, reducer: (LogHari?) -> LogHari) {
        val r = repo ?: return
        val baru = reducer(logEfektif(d, lokal.value, id, tarikh))
        val kunci = id to tarikh
        lokal.value = lokal.value + (kunci to baru)
        viewModelScope.launch {
            try {
                r.tulis(id, tarikh, baru)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "tulis gagal", e)
                if (lokal.value[kunci] == baru) lokal.value = lokal.value - kunci
                _gagalSimpan.tryEmit(Unit)
            }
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
                _gagalSimpan.tryEmit(Unit)
            }
        }
    }

    fun masukGoogle(activity: Activity) {
        if (_masuk.value) return
        _masuk.value = true
        _ralatMasuk.value = null
        viewModelScope.launch {
            try {
                c.akaun.masukGoogle(activity)
            } catch (e: GetCredentialCancellationException) {
                // Dibatalkan pengguna: tiada mesej.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "masuk gagal", e)
                _ralatMasuk.value = e.message ?: e.javaClass.simpleName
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
