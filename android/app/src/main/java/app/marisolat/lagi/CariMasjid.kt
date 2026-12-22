package app.marisolat.lagi

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.marisolat.R
import app.marisolat.lokasi.adaIzinLokasi
import app.marisolat.lokasi.lokasiKasar
import app.marisolat.ui.CipIkon
import app.marisolat.ui.LocalSnackKaca
import app.marisolat.ui.bayangKad
import app.marisolat.ui.mulaAktiviti
import kotlinx.coroutines.launch

/** URL carian masjid Google Maps, sama seperti CariMasjid.tsx web. */
fun urlCariMasjid(lat: Double, lng: Double) = "https://www.google.com/maps/search/masjid/@$lat,$lng,15z"

/**
 * Pil Cari masjid berdekatan di Hari ini (CariMasjid.tsx web): minta lokasi kasar, kemudian buka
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

    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Row(
            Modifier.bayangKad(CircleShape).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .heightIn(min = 48.dp)
                .clickable(enabled = !mencari, role = Role.Button, onClickLabel = petunjuk, onClick = ketik)
                .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CipIkon(Icons.Outlined.PinDrop, 1, saiz = 32.dp)
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1)
            if (mencari) {
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
