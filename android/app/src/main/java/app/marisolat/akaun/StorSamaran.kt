package app.marisolat.akaun

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class SamaranMesej { SIAP, DIAMBIL, GAGAL }

/**
 * Satu sumber nama samaran untuk seluruh aplikasi: lembaran akaun (ikon profil) dan Tetapan
 * berkongsi keadaan ini, jadi nama yang dipilih di satu tempat terus kelihatan di tempat lain.
 */
class StorSamaran(private val akaun: Akaun, skop: CoroutineScope) {
    private val _samaran = MutableStateFlow<String?>(null)
    val samaran: StateFlow<String?> = _samaran.asStateFlow()
    private val _calon = MutableStateFlow<String?>(null)
    val calon: StateFlow<String?> = _calon.asStateFlow()
    private val _sibuk = MutableStateFlow(false)
    val sibuk: StateFlow<Boolean> = _sibuk.asStateFlow()
    /** Hasil terakhir simpan; null jika belum ada. */
    private val _hasil = MutableStateFlow<SamaranMesej?>(null)
    val hasil: StateFlow<SamaranMesej?> = _hasil.asStateFlow()
    /** Baki qada (jumlah lima solat); null jika belum bermula atau belum dibaca. */
    private val _bakiQada = MutableStateFlow<Int?>(null)
    val bakiQada: StateFlow<Int?> = _bakiQada.asStateFlow()

    private val skopKerja = skop

    init {
        skop.launch {
            akaun.pengguna.collectLatest { u ->
                // Muat nama samaran semasa log masuk; kosongkan semasa log keluar.
                _samaran.value = null
                _calon.value = null
                _bakiQada.value = null
                if (u != null) {
                    try {
                        _samaran.value = FirebaseFirestore.getInstance().samaranSemasa(u.uid)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Baca gagal: baris kekal sebagai jemputan.
                    }
                }
            }
        }
    }

    /**
     * Samaran yang dibaca atau dicipta oleh Qada Solat (seperti `tukarAlias` web), supaya lembaran
     * akaun dan Tetapan menunjukkannya tanpa baca semula. Diabaikan jika [uid] bukan pengguna semasa.
     */
    fun samaranDiketahui(s: String, uid: String) {
        if (akaun.pengguna.value?.uid != uid) return
        _samaran.value = s
    }

    /** Baca semula baki qada (dipanggil bila lembaran akaun dibuka). */
    fun muatQada() {
        val u = akaun.pengguna.value ?: return
        skopKerja.launch {
            try {
                val d = FirebaseFirestore.getInstance().document("users/${u.uid}/qada/counts").get().await()
                _bakiQada.value = if (!d.exists()) null else
                    listOf("subuh", "zohor", "asar", "maghrib", "isyak").sumOf { (d.getLong(it) ?: 0L).toInt() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Biarkan nilai lama.
            }
        }
    }

    /** Buka pemilih: tiada nama samaran, terus sediakan calon bebas. */
    fun buka() {
        _hasil.value = null
        _calon.value = _samaran.value
        if (_samaran.value == null) jana()
    }

    fun jana() {
        if (_sibuk.value) return
        _hasil.value = null
        _sibuk.value = true
        skopKerja.launch {
            try {
                _calon.value = try {
                    FirebaseFirestore.getInstance().samaranBebas()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    janaSamaran()
                }
            } finally {
                _sibuk.value = false
            }
        }
    }

    /** Simpan calon; [selesai] dipanggil jika berjaya. */
    fun guna(selesai: () -> Unit) {
        val u = akaun.pengguna.value ?: return
        val baru = _calon.value ?: return
        if (_sibuk.value) return
        _hasil.value = null
        _sibuk.value = true
        skopKerja.launch {
            try {
                when (FirebaseFirestore.getInstance().simpanSamaran(u.uid, baru, _samaran.value)) {
                    HasilSamaran.BERJAYA -> {
                        _samaran.value = baru
                        _hasil.value = SamaranMesej.SIAP
                        selesai()
                    }
                    HasilSamaran.DIAMBIL -> _hasil.value = SamaranMesej.DIAMBIL
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _hasil.value = SamaranMesej.GAGAL
            } finally {
                _sibuk.value = false
            }
        }
    }
}
