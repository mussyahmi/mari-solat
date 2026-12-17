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
class StorUzur(private val akaun: Akaun, skop: CoroutineScope, private val repo: RepoUzur = RepoUzur()) {
    private val _senarai = MutableStateFlow<List<Uzur>>(emptyList())
    val senarai: StateFlow<List<Uzur>> = _senarai.asStateFlow()

    /** Dipakai butang untuk menyekat ketikan berganda semasa tulisan berjalan. */
    private val _sibuk = MutableStateFlow(false)
    val sibuk: StateFlow<Boolean> = _sibuk.asStateFlow()

    init {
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

    /** Jalankan tulisan; true jika berjaya. Panggilan semasa [sibuk] diabaikan. */
    private suspend fun jalan(kerja: suspend (String) -> Unit): Boolean {
        val uid = akaun.pengguna.value?.uid ?: return false
        if (!_sibuk.compareAndSet(false, true)) return false
        return try {
            kerja(uid)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "tulis gagal", e)
            false
        } finally {
            _sibuk.value = false
        }
    }

    suspend fun simpan(id: String?, jenis: String, mula: String, tamat: String): Boolean {
        val s = _senarai.value
        return jalan { repo.simpan(it, id, jenis, mula, tamat, s) }
    }

    suspend fun tamatkan(u: Uzur, hariIni: String): Boolean {
        val s = _senarai.value
        return jalan { repo.tamatkan(it, u, hariIni, s) }
    }

    suspend fun padam(id: String): Boolean = jalan { repo.padam(it, id) }

    private companion object { const val TAG = "StorUzur" }
}
