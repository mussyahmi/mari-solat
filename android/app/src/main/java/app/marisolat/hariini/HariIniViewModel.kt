package app.marisolat.hariini

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marisolat.AppContainer
import app.marisolat.amalan.RepoAmalan
import app.marisolat.amalan.SLOT
import app.marisolat.amalan.adalahQuran
import app.marisolat.amalan.Penanda
import app.marisolat.amalan.slotLengkap
import app.marisolat.lokasi.adaIzinLokasi
import app.marisolat.lokasi.lokasiKasar
import app.marisolat.solat.MYT
import app.marisolat.solat.StorWaktu
import app.marisolat.solat.WaktuHari
import app.marisolat.solat.Zon
import app.marisolat.tetapan.KeputusanPrivasi
import app.marisolat.tetapan.PRIVASI_BERKUAT
import app.marisolat.tetapan.keputusanPrivasi
import app.marisolat.tetapan.pilihManual
import app.marisolat.tetapan.kesanSemula
import app.marisolat.tetapan.putuskanZon
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/** Waktu untuk satu hari dipaparkan, ditambah hari berikutnya (untuk "seterusnya" selepas Isyak). */
data class Muatan(val hari: WaktuHari?, val esok: WaktuHari?, val semalam: WaktuHari? = null)

/**
 * Paparkan apa yang ada di cakera dahulu. Hanya hari yang DIPILIH menunggu rangkaian jika
 * bulannya tiada (cth. Semalam pada 1hb); hari berikutnya (bulan depan pada hari terakhir
 * bulan) diambil di belakang dan dipancarkan semula bila tiba, tanpa menahan kad Hari ini.
 */
internal fun aliranMuatan(stor: StorWaktu, zon: String, tarikh: LocalDate): Flow<Muatan> = flow {
    val esokTarikh = tarikh.plusDays(1)
    var hari = stor.hari(zon, tarikh)
    val esok = stor.hari(zon, esokTarikh)
    // Semalam hanya dari cakera: ia memperhalusi sempadan Isyak, tidak perlu ditunggu.
    val semalam = stor.hari(zon, tarikh.minusDays(1))
    if (hari == null && stor.pastikan(zon, tarikh)) hari = stor.hari(zon, tarikh)
    emit(Muatan(hari, esok, semalam))
    if (hari != null && esok == null && stor.pastikan(zon, esokTarikh)) {
        stor.hari(zon, esokTarikh)?.let { emit(Muatan(hari, it, semalam)) }
    }
}

/** Ringkasan ibadah hari ini, baca sahaja. */
data class StatusIbadah(
    val solat: Set<String>,
    val zikirAda: Boolean,
    /** Waktu yang senarai zikirnya lengkap (`slotLengkap`, seperti StatusHariIni web). */
    val zikirSiap: Set<String>,
    val quranAda: Boolean,
    val quranHalaman: Int,
    val quranSasaran: Int,
    val quranUnit: String?,
    val quranPenanda: Penanda?,
)

enum class RalatLokasi { DITOLAK, GAGAL, TIADA_ZON }

class HariIniViewModel(private val c: AppContainer) : ViewModel() {
    val tetapan = c.tetapan.aliran

    private val ditutupUid = MutableStateFlow<String?>(null)

    /**
     * Notis dasar privasi, hanya untuk pengguna log masuk. Nilai "dilihat" disimpan pada akaun
     * (Firestore users/{uid}.privasiDilihat). Selagi nilai akaun belum dimuat, atau gagal dimuat,
     * tidak dipaparkan.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val tunjukPrivasi: Flow<Boolean> = c.akaun.pengguna.flatMapLatest { u ->
        if (u == null) flowOf(false)
        else combine(flow { emit(keputusanAkaun(u)) }, ditutupUid) { tunjuk, tutup -> tunjuk && tutup != u.uid }
    }

    private suspend fun keputusanAkaun(u: com.google.firebase.auth.FirebaseUser): Boolean {
        val doc = FirebaseFirestore.getInstance().collection("users").document(u.uid)
        val akaun = try {
            doc.get().await().getString("privasiDilihat")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return false
        }
        val dicipta = u.metadata?.creationTimestamp?.takeIf { it > 0 }
            ?.let { java.time.Instant.ofEpochMilli(it).atZone(MYT).toLocalDate() }
        val k = keputusanPrivasi(true, akaun, c.tetapan.privasiDilihat.first(), dicipta)
        if (k == KeputusanPrivasi.TANDA_DIAM) tulisPrivasi(u.uid)
        return k == KeputusanPrivasi.TUNJUK
    }

    private suspend fun tulisPrivasi(uid: String) {
        try {
            FirebaseFirestore.getInstance().collection("users").document(uid)
                .set(mapOf("privasiDilihat" to PRIVASI_BERKUAT), SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun tandaPrivasiDilihat() {
        val uid = c.akaun.pengguna.value?.uid ?: return
        ditutupUid.value = uid
        viewModelScope.launch {
            c.tetapan.tandaPrivasiDilihat()
            tulisPrivasi(uid)
        }
    }

    private val _versi = MutableStateFlow(0)
    /** Bertambah setiap kali data waktu di cakera mungkin berubah. */
    val versi: StateFlow<Int> = _versi.asStateFlow()

    private val _mengesan = MutableStateFlow(false)
    val mengesan: StateFlow<Boolean> = _mengesan.asStateFlow()

    private val _ralatLokasi = MutableStateFlow<RalatLokasi?>(null)
    val ralatLokasi: StateFlow<RalatLokasi?> = _ralatLokasi.asStateFlow()

    private val kunci = Mutex()

    /** Waktu di cakera disegarkan oleh sesiapa (cth. Tetapan di latar belakang): baca semula. */
    val disegarkan get() = c.storWaktu.disegarkan

    val api get() = c.api
    val akaun get() = c.akaun

    /** Waktu untuk [tarikh]: dari cakera serta-merta, rangkaian hanya untuk yang tiada. */
    fun muatan(zon: String, tarikh: LocalDate): Flow<Muatan> = aliranMuatan(c.storWaktu, zon, tarikh).flowOn(Dispatchers.IO)

    private fun adaIzin(k: Context) = adaIzinLokasi(k)

    private suspend fun zonDikesan(k: Context): Zon? = app.marisolat.lokasi.zonDikesan(k, c.api)

    private suspend fun bil(zon: String, tarikh: LocalDate) = c.storWaktu.julat(zon, tarikh, 62).size

    /**
     * Setiap kali skrin disambung semula: segarkan waktu, kesan zon jika dibenarkan,
     * kemudian jadualkan semula azan jika zon atau data berubah.
     */
    fun disambung(konteks: Context) {
        val k = konteks.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            kunci.withLock {
                val tarikh = LocalDate.now(MYT)
                var t = c.tetapan.aliran.first()
                var jadual = false
                t.zon?.let { z ->
                    val sebelum = bil(z, tarikh)
                    c.storWaktu.segarkan(z, tarikh)
                    if (bil(z, tarikh) != sebelum) jadual = true
                }
                _versi.value++
                if (!t.zonManual && adaIzin(k)) {
                    _mengesan.value = true
                    try { jadual = terapDikesan(zonDikesan(k), tarikh) || jadual } finally { _mengesan.value = false }
                }
                if (jadual) c.penjadual.jadualSemula()
                _versi.value++
            }
        }
    }

    /** Butang "Kesan lokasi" (izin sudah diberi). */
    fun kesan(konteks: Context) {
        val k = konteks.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            kunci.withLock {
                _ralatLokasi.value = null
                _mengesan.value = true
                try {
                    val hasil = app.marisolat.lokasi.kesanZon(k, c.api)
                    val z = (hasil as? app.marisolat.lokasi.HasilZon.Ada)?.zon
                    val sedia = c.tetapan.aliran.first()
                    if (kesanSemula(sedia, z) == null) {
                        // Gagal: zon dan bendera manual kekal.
                        _ralatLokasi.value = if (hasil is app.marisolat.lokasi.HasilZon.TiadaZon) RalatLokasi.TIADA_ZON else RalatLokasi.GAGAL
                    } else {
                        c.tetapan.ubah { kesanSemula(it, z) ?: it }
                        c.storWaktu.segarkan(z!!.jakimCode, LocalDate.now(MYT))
                        c.penjadual.jadualSemula()
                    }
                    _versi.value++
                } finally {
                    _mengesan.value = false
                }
            }
        }
    }

    fun izinDitolak() { _ralatLokasi.value = RalatLokasi.DITOLAK }

    /** True jika zon bertukar. */
    private suspend fun terapDikesan(z: Zon?, tarikh: LocalDate): Boolean {
        val t = c.tetapan.aliran.first()
        val baru = putuskanZon(t, z) ?: return false
        c.tetapan.ubah { putuskanZon(it, z) ?: it }
        c.storWaktu.segarkan(baru.zon!!, tarikh)
        return true
    }

    fun pilihZon(z: Zon) {
        viewModelScope.launch(Dispatchers.IO) {
            kunci.withLock {
                _ralatLokasi.value = null
                c.tetapan.ubah { pilihManual(it, z) }
                c.storWaktu.segarkan(z.jakimCode, LocalDate.now(MYT))
                c.penjadual.jadualSemula()
                _versi.value++
            }
        }
    }

    /** Status ibadah hari ini untuk pengguna ini; null jika tidak dapat dibaca. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun status(uid: String, tarikh: String): Flow<StatusIbadah?> {
        val repo = RepoAmalan(FirebaseFirestore.getInstance(), uid)
        val tahun = listOf(tarikh.take(4).toInt())
        return repo.amalan().flatMapLatest { senarai ->
            val solat = senarai.firstOrNull { it.jenis == "solat" }
            val zikir = senarai.firstOrNull { it.jenis == "zikir" }
            val quran = senarai.firstOrNull { adalahQuran(it) }
            fun log(id: String?) = if (id == null) flowOf(emptyMap()) else repo.log(id, tahun)
            combine(log(solat?.id), log(zikir?.id), log(quran?.id)) { ls, lz, lq ->
                StatusIbadah(
                    solat = ls[tarikh]?.solat?.filter { it in SLOT }?.toSet() ?: emptySet(),
                    zikirAda = zikir != null,
                    zikirSiap = zikir?.let { z ->
                        val n = z.item?.size ?: 0
                        SLOT.filter { sl -> slotLengkap(lz[tarikh]?.copy(n = n), sl, n) }.toSet()
                    } ?: emptySet(),
                    quranAda = quran != null,
                    quranHalaman = lq[tarikh]?.jumlah ?: 0,
                    quranSasaran = quran?.sasaran ?: 1,
                    quranUnit = quran?.unit,
                    quranPenanda = quran?.penanda,
                ) as StatusIbadah?
            }
        }.catch { emit(null) }
    }

    class Kilang(private val c: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HariIniViewModel(c) as T
    }
}
