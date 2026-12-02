package app.marisolat.lokasi

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

fun adaIzinLokasi(k: Context) =
    ContextCompat.checkSelfPermission(k, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Lokasi kasar semasa, atau null. Had 15 saat; lokasi terakhir sebagai sandaran. */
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
