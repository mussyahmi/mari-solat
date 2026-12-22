package app.marisolat.lagi

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.marisolat.R
import app.marisolat.lokasi.adaIzinLokasi
import app.marisolat.lokasi.lokasiKasar
import app.marisolat.ui.Kad
import app.marisolat.ui.LocalSnackKaca
import app.marisolat.ui.mulaAktiviti
import kotlinx.coroutines.launch

/** URL carian masjid Google Maps, sama seperti CariMasjid.tsx web. */
fun urlCariMasjid(lat: Double, lng: Double) = "https://www.google.com/maps/search/masjid/@$lat,$lng,15z"

/**
 * Baris Cari masjid berdekatan di tab Kiblat (CariMasjid.tsx web): minta lokasi kasar, kemudian buka
 * Google Maps. Pemutar menggantikan tanda semasa mencari.
 */
@Composable
fun CariMasjid(modifier: Modifier = Modifier, awal: Pair<Double, Double>? = null) {
    val konteks = LocalContext.current
    val snack = LocalSnackKaca.current
    val skop = rememberCoroutineScope()
    val gagalMasjid = stringResource(R.string.lagi_masjid_gagal)
    val label = stringResource(R.string.lagi_cari_masjid)
    val petunjuk = stringResource(R.string.lagi_buka_peta)

    // Kedudukan disimpan supaya ketikan kedua tidak meminta lokasi lagi (seperti web).
    var kedudukan by remember(awal) { mutableStateOf(awal) }
    var mencari by remember { mutableStateOf(false) }
    val bukaPeta = { lat: Double, lng: Double ->
        // Aplikasi Google Maps jika ada, jika tidak pelayar.
        mulaAktiviti(konteks, Intent(Intent.ACTION_VIEW, urlCariMasjid(lat, lng).toUri()))
    }
    val cari = {
        mencari = true
        skop.launch {
            val l = lokasiKasar(konteks, tepat = true)
            mencari = false
            if (l == null) snack.showSnackbar(gagalMasjid)
            else {
                kedudukan = l.latitude to l.longitude
                bukaPeta(l.latitude, l.longitude)
            }
        }
        Unit
    }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) cari() else skop.launch { snack.showSnackbar(gagalMasjid) }
    }
    val ketik = {
        val k = kedudukan
        when {
            k != null -> bukaPeta(k.first, k.second)
            mencari -> {}
            adaIzinLokasi(konteks) -> cari()
            else -> minta.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    Kad(modifier.fillMaxWidth(), padding = 8.dp) {
        BarisLagi(
            Icons.Outlined.PinDrop, 1, label,
            luar = true, petunjuk = petunjuk, sibuk = mencari, onKlik = ketik,
        )
    }
}
