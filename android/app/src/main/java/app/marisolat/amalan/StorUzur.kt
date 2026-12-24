package app.marisolat.amalan

import android.util.Log
import app.marisolat.akaun.Akaun
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Rekod uzur pengguna semasa, dikongsi Jejak Ibadah dan Hari ini. Dikosongkan serta-merta apabila
 * log keluar atau bertukar akaun, supaya tiada keadaan kelabu untuk pelawat yang belum log masuk.
 */
class StorUzur(
    private val akaun: Akaun,
    skop: CoroutineScope,
    private val repo: RepoUzur = RepoUzur(),
    /** Selepas simpan, tamat awal dan padam yang berjaya (qada automatik: hari haid / nifas tidak dikira). Kegagalannya tidak menggagalkan tulisan. */
    private val selaras: suspend () -> Unit = {},
) {
    private val _senarai = MutableStateFlow<List<Uzur>>(emptyList())
    val senarai: StateFlow<List<Uzur>> = _senarai.asStateFlow()

    /** Dipakai butang untuk menyekat ketikan berganda semasa tulisan berjalan. */
    private val _sibuk = MutableStateFlow(false)
    val sibuk: StateFlow<Boolean> = _sibuk.asStateFlow()

    /** Pilihan "sembunyikan butang Haid / Nifas" pada akaun. Selagi belum dimuat: dipaparkan. */
    private val _sembunyi = MutableStateFlow(false)
    val sembunyi: StateFlow<Boolean> = _sembunyi.asStateFlow()

    init {
        skop.launch {
            akaun.pengguna.collectLatest { u ->
                _sembunyi.value = false
                val uid = u?.uid ?: return@collectLatest
                repo.sembunyi(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "pantau sembunyi gagal", e)
                        _sembunyi.value = false
                    }
                    .collect { _sembunyi.value = it }
            }
        }
        skop.launch {
            akaun.pengguna.collectLatest { u ->
                _senarai.value = emptyList()
                val uid = u?.uid ?: return@collectLatest
                repo.senarai(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "pantau gagal", e)
                        _senarai.value = emptyList()
                    }
                    .collect { _senarai.value = it }
            }
        }
    }

    /** Jalankan tulisan; true jika berjaya. Panggilan semasa [sibuk] diabaikan. [selaraskan]: lepas berjaya, selaraskan qada automatik. */
    private suspend fun jalan(selaraskan: Boolean = false, kerja: suspend (String) -> Unit): Boolean {
        val uid = akaun.pengguna.value?.uid ?: return false
        if (!_sibuk.compareAndSet(false, true)) return false
        try {
            kerja(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "tulis gagal", e)
            return false
        } finally {
            // Butang dibuka sebaik tulisan selesai; penyelarasan qada tidak perlu menunggu pengguna.
            _sibuk.value = false
        }
        if (selaraskan) {
            try {
                selaras()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Kegagalan penyelarasan tidak menggagalkan tulisan (sama seperti iOS).
                Log.w(TAG, "qada automatik gagal", e)
            }
        }
        return true
    }

    suspend fun simpan(id: String?, jenis: String, mula: String, tamat: String): Boolean {
        val s = _senarai.value
        return jalan(true) { repo.simpan(it, id, jenis, mula, tamat, s) }
    }

    suspend fun tamatkan(u: Uzur, hariIni: String): Boolean {
        val s = _senarai.value
        return jalan(true) { repo.tamatkan(it, u, hariIni, s) }
    }

    /** Sembunyi / papar butang Haid / Nifas; true jika berjaya. Nilai tempatan dikemas kini serta-merta. */
    suspend fun tetapSembunyi(nilai: Boolean): Boolean {
        val uid = akaun.pengguna.value?.uid ?: return false
        val lama = _sembunyi.value
        _sembunyi.value = nilai
        return try {
            repo.tetapSembunyi(uid, nilai)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "tulis sembunyi gagal", e)
            _sembunyi.value = lama
            false
        }
    }

    suspend fun padam(id: String): Boolean = jalan(true) { repo.padam(it, id) }

    private companion object { const val TAG = "StorUzur" }
}
