package app.marisolat.lokasi

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

fun adaIzinLokasi(k: Context) =
    ContextCompat.checkSelfPermission(k, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/**
 * Izin lokasi di latar belakang. Sebelum Android 10 tiada izin berasingan: izin lokasi biasa
 * sudah meliputi latar belakang.
 */
fun adaIzinLokasiLatar(k: Context): Boolean {
    if (!adaIzinLokasi(k)) return false
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
    return ContextCompat.checkSelfPermission(k, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
}

/**
 * Lokasi semasa, atau null. Had 15 saat; lokasi terakhir sebagai sandaran. [tepat] meminta
 * ketepatan tinggi (Cari masjid, seperti enableHighAccuracy web dan ~100 m iOS); dengan izin
 * kasar sahaja, Android masih memberi lokasi kasar.
 */
@SuppressLint("MissingPermission") // SecurityException ditangkap di bawah; pemanggil memeriksa izin
suspend fun lokasiKasar(k: Context, tepat: Boolean = false): Location? = try {
    val klien = LocationServices.getFusedLocationProviderClient(k)
    withTimeoutOrNull(15_000) {
        val keutamaan = if (tepat) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
        klien.getCurrentLocation(keutamaan, null).await()
    } ?: klien.lastLocation.await()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

/** Hasil pengesanan zon: zon ditemui, lokasi tidak dapat dibaca (atau rangkaian gagal), atau lokasi tiada zon. */
sealed interface HasilZon {
    data class Ada(val zon: app.marisolat.solat.Zon) : HasilZon
    data object Gagal : HasilZon
    data object TiadaZon : HasilZon
}

suspend fun kesanZon(k: Context, api: app.marisolat.solat.ApiSolat): HasilZon = try {
    val lokasi = lokasiKasar(k)
    if (lokasi == null) HasilZon.Gagal else HasilZon.Ada(api.zonTerdekat(lokasi.latitude, lokasi.longitude))
} catch (e: CancellationException) {
    throw e
} catch (e: app.marisolat.solat.TiadaZonException) {
    HasilZon.TiadaZon
} catch (e: Exception) {
    HasilZon.Gagal
}

/** Zon terdekat dengan lokasi kasar, atau null jika tidak dapat dikesan (tiada izin, tamat masa, luar talian). */
suspend fun zonDikesan(k: Context, api: app.marisolat.solat.ApiSolat): app.marisolat.solat.Zon? =
    (kesanZon(k, api) as? HasilZon.Ada)?.zon
