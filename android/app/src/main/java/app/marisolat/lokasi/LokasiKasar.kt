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

/** Lokasi kasar semasa, atau null. Had 15 saat; lokasi terakhir sebagai sandaran. */
@SuppressLint("MissingPermission") // SecurityException ditangkap di bawah; pemanggil memeriksa izin
suspend fun lokasiKasar(k: Context): Location? = try {
    val klien = LocationServices.getFusedLocationProviderClient(k)
    withTimeoutOrNull(15_000) {
        klien.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
    } ?: klien.lastLocation.await()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

/** Zon terdekat dengan lokasi kasar, atau null jika tidak dapat dikesan (tiada izin, tamat masa, luar talian). */
suspend fun zonDikesan(k: Context, api: app.marisolat.solat.ApiSolat): app.marisolat.solat.Zon? = try {
    lokasiKasar(k)?.let { api.zonTerdekat(it.latitude, it.longitude) }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}
