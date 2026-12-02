package app.marisolat.hariini

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marisolat.AppContainer
import app.marisolat.amalan.RepoAmalan
import app.marisolat.amalan.SLOT
import app.marisolat.amalan.adalahQuran
import app.marisolat.amalan.kadarZikir
import app.marisolat.solat.MYT
import app.marisolat.solat.WaktuHari
import app.marisolat.solat.Zon
import app.marisolat.tetapan.pilihManual
import app.marisolat.tetapan.putuskanZon
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.FirebaseFirestore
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

/** Waktu untuk satu hari dipaparkan, ditambah hari berikutnya (untuk "seterusnya" selepas Isyak). */
data class Muatan(val hari: WaktuHari?, val esok: WaktuHari?)

/** Ringkasan ibadah hari ini, baca sahaja. */
data class StatusIbadah(
    val solat: Set<String>,
    val zikirAda: Boolean,
    val zikirKadar: Double,
    val quranAda: Boolean,
    val quranHalaman: Int,
    val quranSasaran: Int,
    val quranUnit: String?,
)

enum class RalatLokasi { DITOLAK, GAGAL }

class HariIniViewModel(private val c: AppContainer) : ViewModel() {
    val tetapan = c.tetapan.aliran

    private val _versi = MutableStateFlow(0)
    /** Bertambah setiap kali data waktu di cakera mungkin berubah. */
    val versi: StateFlow<Int> = _versi.asStateFlow()

    private val _mengesan = MutableStateFlow(false)
    val mengesan: StateFlow<Boolean> = _mengesan.asStateFlow()

    private val _ralatLokasi = MutableStateFlow<RalatLokasi?>(null)
    val ralatLokasi: StateFlow<RalatLokasi?> = _ralatLokasi.asStateFlow()

    private val kunci = Mutex()

    val api get() = c.api
    val akaun get() = c.akaun

    suspend fun muat(zon: String, tarikh: LocalDate): Muatan = withContext(Dispatchers.IO) {
        Muatan(c.storWaktu.hari(zon, tarikh), c.storWaktu.hari(zon, tarikh.plusDays(1)))
    }

    private fun adaIzin(k: Context) =
        ContextCompat.checkSelfPermission(k, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Zon terdekat dengan lokasi kasar, atau null jika tidak dapat dikesan. */
    private suspend fun zonDikesan(k: Context): Zon? = try {
        val klien = LocationServices.getFusedLocationProviderClient(k)
        // Had masa supaya butang tidak tergantung jika tiada pembetulan lokasi; lokasi terakhir sebagai sandaran.
        val lok = withTimeoutOrNull(15_000) {
            klien.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
        } ?: klien.lastLocation.await()
        if (lok == null) null else c.api.zonTerdekat(lok.latitude, lok.longitude)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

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
                    c.tetapan.ubah { it.copy(zonManual = false) }
                    val z = zonDikesan(k)
                    if (z == null) {
                        _ralatLokasi.value = RalatLokasi.GAGAL
                    } else {
                        terapDikesan(z, LocalDate.now(MYT))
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
                    zikirKadar = zikir?.let { kadarZikir(lz[tarikh], it.item?.size ?: 0) } ?: 0.0,
                    quranAda = quran != null,
                    quranHalaman = lq[tarikh]?.jumlah ?: 0,
                    quranSasaran = quran?.sasaran ?: 1,
                    quranUnit = quran?.unit,
                ) as StatusIbadah?
            }
        }.catch { emit(null) }
    }

    class Kilang(private val c: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HariIniViewModel(c) as T
    }
}
