package app.marisolat.tetapan

import android.app.Activity
import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marisolat.AppContainer
import app.marisolat.akaun.padamAkaun
import app.marisolat.lokasi.KerjaLokasi
import app.marisolat.lokasi.zonDikesan
import app.marisolat.solat.MYT
import app.marisolat.solat.Waktu
import app.marisolat.solat.Zon
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.plus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Keadaan pemadaman akaun. */
enum class PadamKeadaan {
    SEDIA, MEMADAM,
    /** Rekod sudah dipadam tetapi akaun Auth belum (pengesahan semula dibatalkan atau gagal). */
    AKAUN_KEKAL,
    /** Gagal sebelum sebarang rekod dipadam, atau tidak diketahui. */
    GAGAL,
    SIAP,
}

/**
 * Keadaan padam yang dibawa kepada pengguna semasa. Keadaan milik pengguna lain (uid berbeza)
 * dibuang supaya mesej dan cuba semula tanpa dialog tidak bocor kepada akaun lain.
 * Semasa belum log masuk (uid null), keadaan kekal supaya mesej "siap" masih kelihatan.
 */
fun keadaanUntuk(keadaan: PadamKeadaan, uidPadam: String?, uidSemasa: String?): PadamKeadaan =
    if (uidSemasa != null && uidSemasa != uidPadam) PadamKeadaan.SEDIA else keadaan

class TetapanViewModel(private val c: AppContainer) : ViewModel() {
    val api get() = c.api
    val akaun get() = c.akaun
    val tetapan = c.tetapan.aliran

    private val _mengesan = MutableStateFlow(false)
    val mengesan: StateFlow<Boolean> = _mengesan.asStateFlow()
    private val _kesanGagal = MutableStateFlow(false)
    val kesanGagal: StateFlow<Boolean> = _kesanGagal.asStateFlow()
    private val _padam = MutableStateFlow(PadamKeadaan.SEDIA)
    val padam: StateFlow<PadamKeadaan> = _padam.asStateFlow()
    private var uidPadam: String? = null
    /** Zon baharu disimpan dari skrin ini: (dipilih sendiri?, daerah). Skrin kembali ke Hari ini. */
    private val _zonBaru = MutableSharedFlow<Pair<Boolean, String>>(extraBufferCapacity = 1)
    val zonBaru: SharedFlow<Pair<Boolean, String>> = _zonBaru.asSharedFlow()
    private val _logMasukGagal = MutableStateFlow(false)
    val logMasukGagal: StateFlow<Boolean> = _logMasukGagal.asStateFlow()

    private val st get() = c.samaran
    val samaran get() = st.samaran
    val calon get() = st.calon
    val samaranSibuk get() = st.sibuk
    val samaranHasil get() = st.hasil
    fun bukaSamaran() = st.buka()
    fun janaCalon() = st.jana()
    fun gunaSamaran(selesai: () -> Unit) = st.guna(selesai)

    init {
        viewModelScope.launch {
            c.akaun.pengguna.collect { u ->
                if (_padam.value != PadamKeadaan.MEMADAM) {
                    _padam.value = keadaanUntuk(_padam.value, uidPadam, u?.uid)
                }
            }
        }
    }

    private fun ubah(f: (Tetapan) -> Tetapan) {
        viewModelScope.launch(Dispatchers.IO) {
            c.tetapan.ubah(f)
            c.penjadual.jadualSemula()
        }
    }

    fun setAzan(hidup: Boolean) = ubah { it.copy(azanAktif = hidup) }

    fun setWaktu(w: Waktu, hidup: Boolean) =
        ubah { it.copy(azanWaktu = if (hidup) it.azanWaktu + w else it.azanWaktu - w) }

    fun setBahasa(kod: String) = ubah { it.copy(bahasa = kod) }

    fun setAksen(id: String) { viewModelScope.launch { c.tetapan.ubah { it.copy(aksen = id) } } }

    fun setSaizTeks(id: String) { viewModelScope.launch { c.tetapan.ubah { it.copy(saizTeks = SaizTeks.sah(id)) } } }

    fun setGelap(g: Boolean?) { viewModelScope.launch { c.tetapan.ubah { it.copy(gelap = g) } } }

    /** Suis "Ikut lokasi". Dihidupkan hanya selepas izin latar diberi; terus kesan sekali. */
    fun setIkutLokasi(konteks: Context, hidup: Boolean) {
        val k = konteks.applicationContext
        viewModelScope.launch {
            c.tetapan.ubah { it.copy(ikutLokasi = hidup) }
            KerjaLokasi.selaras(k, hidup)
            if (hidup) KerjaLokasi.sekali(k)
        }
    }

    fun jadualSemula() { viewModelScope.launch(Dispatchers.IO) { c.penjadual.jadualSemula() } }

    /**
     * Simpan [z], segarkan waktunya dan jadual semula azan dalam skop aplikasi, kemudian maklumkan
     * skrin. Skrin menutup Tetapan bila dimaklumkan, yang membatalkan viewModelScope; kerja ini
     * mesti sudah selesai sebelum itu (lihat [selesaikanZon]).
     */
    private fun simpanZon(z: Zon, manual: Boolean, simpan: (Tetapan) -> Tetapan): Job =
        selesaikanZon(
            c.skop + Dispatchers.IO,
            simpan = { c.tetapan.ubah(simpan) },
            segarkan = { c.storWaktu.segarkan(z.jakimCode, LocalDate.now(MYT)) },
            jadualSemula = { c.penjadual.jadualSemula() },
            maklum = { _zonBaru.tryEmit(manual to z.daerah) },
        )

    fun pilihZon(z: Zon) {
        _kesanGagal.value = false
        simpanZon(z, manual = true) { pilihManual(it, z) }
    }

    /** "Kesan semula": bendera manual dibuang hanya jika zon berjaya dikesan dan disimpan. */
    fun kesan(konteks: Context) {
        val k = konteks.applicationContext
        _kesanGagal.value = false
        _mengesan.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val z = zonDikesan(k, c.api)
                if (kesanSemula(c.tetapan.aliran.first(), z) == null) {
                    _kesanGagal.value = true
                } else {
                    // "Mengesan…" kekal sehingga waktu dan azan zon baharu siap.
                    simpanZon(z!!, manual = false) { kesanSemula(it, z) ?: it }.join()
                }
            } finally {
                _mengesan.value = false
            }
        }
    }

    fun izinLokasiDitolak() { _kesanGagal.value = true }

    fun logMasuk(activity: Activity) {
        _logMasukGagal.value = false
        viewModelScope.launch {
            try {
                c.akaun.masukGoogle(activity)
            } catch (e: GetCredentialCancellationException) {
                // Dibatalkan pengguna: tiada mesej, sama seperti Jejak.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _logMasukGagal.value = true
            }
        }
    }

    fun logKeluar() {
        if (_padam.value != PadamKeadaan.MEMADAM) _padam.value = PadamKeadaan.SEDIA
        c.akaun.keluar()
    }

    /**
     * Padam akaun. [sahkanSemula] hanya dipanggil selepas rekod dipadam, jadi jika ia gagal
     * kita tahu rekod sudah hilang tetapi akaun kekal. Boleh dijalankan semula.
     */
    fun padamAkaun(activity: Activity) {
        val user = c.akaun.pengguna.value ?: return
        if (_padam.value == PadamKeadaan.MEMADAM) return
        // Cuba semula tanpa dialog hanya sah untuk pengguna yang rekodnya sudah dipadam.
        if (_padam.value == PadamKeadaan.AKAUN_KEKAL && uidPadam != user.uid) {
            _padam.value = PadamKeadaan.SEDIA
            return
        }
        uidPadam = user.uid
        _padam.value = PadamKeadaan.MEMADAM
        viewModelScope.launch {
            var rekodDipadam = false
            try {
                padamAkaun(FirebaseFirestore.getInstance(), user) {
                    rekodDipadam = true
                    c.akaun.kelayakanGoogle(activity)
                }
                c.akaun.keluar()
                _padam.value = PadamKeadaan.SIAP
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _padam.value = if (rekodDipadam) PadamKeadaan.AKAUN_KEKAL else PadamKeadaan.GAGAL
            }
        }
    }

    fun tutupPadam() { _padam.value = PadamKeadaan.SEDIA }

    class Kilang(private val c: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TetapanViewModel(c) as T
    }
}
