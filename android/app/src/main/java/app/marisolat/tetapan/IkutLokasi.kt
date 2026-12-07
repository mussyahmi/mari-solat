package app.marisolat.tetapan

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.marisolat.R
import app.marisolat.lokasi.adaIzinLokasi
import app.marisolat.lokasi.adaIzinLokasiLatar
import app.marisolat.ui.LembaranKaca
import app.marisolat.ui.mulaAktiviti
import app.marisolat.ui.niatButiranApl
import app.marisolat.ui.tema.paparan

/**
 * Suis "Ikut lokasi semasa berjalan" dalam kad zon. Menghidupkannya: pendedahan (lembaran bawah,
 * dikehendaki Google Play sebelum izin latar diminta), kemudian izin lokasi biasa jika belum ada,
 * kemudian izin latar secara berasingan (Android 11+ membawa pengguna ke halaman tetapan sistem
 * untuk memilih "Benarkan sepanjang masa"). Jika ditolak, suis kekal mati dengan nota ringkas.
 */
@Composable
internal fun BahagianIkutLokasi(t: Tetapan, vm: TetapanViewModel, modifier: Modifier = Modifier) {
    val konteks = LocalContext.current
    var izinLatar by remember { mutableStateOf(adaIzinLokasiLatar(konteks)) }
    var lembaran by remember { mutableStateOf(false) }
    var ditolak by rememberSaveable { mutableStateOf(false) }
    // Selepas ditolak, pengguna mungkin membenarkan melalui tetapan sistem; suis hidup apabila dia kembali.
    var menunggu by rememberSaveable { mutableStateOf(false) }

    fun berjaya() {
        izinLatar = true
        ditolak = false
        menunggu = false
        vm.setIkutLokasi(konteks, true)
    }

    fun gagal() {
        ditolak = true
        menunggu = true
    }

    val mintaLatar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) berjaya() else gagal()
    }
    val mintaDepan = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        when {
            !ok -> gagal()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> mintaLatar.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            else -> berjaya()
        }
    }

    fun mula() {
        ditolak = false
        when {
            adaIzinLokasiLatar(konteks) -> berjaya()
            !adaIzinLokasi(konteks) -> mintaDepan.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> mintaLatar.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            else -> berjaya()
        }
    }

    // Izin boleh ditarik atau diberi dalam Tetapan sistem; baca semula setiap kali skrin disambung.
    LifecycleResumeEffect(Unit) {
        izinLatar = adaIzinLokasiLatar(konteks)
        if (menunggu && izinLatar) berjaya()
        onPauseOrDispose { }
    }

    val hidup = suisIkutLokasi(t, izinLatar)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.tetapan_ikut_lokasi))
                Text(
                    stringResource(R.string.tetapan_ikut_lokasi_huraian),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = hidup, onCheckedChange = { on ->
                if (on) {
                    lembaran = true
                } else {
                    ditolak = false
                    menunggu = false
                    vm.setIkutLokasi(konteks, false)
                }
            })
        }
        if (hidup && t.zonManual) {
            Text(
                stringResource(R.string.tetapan_ikut_lokasi_manual),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (ditolak && !hidup) {
            Nota(R.string.tetapan_ikut_lokasi_ditolak, R.string.tetapan_ikut_lokasi_buka) {
                mulaAktiviti(konteks, niatButiranApl(konteks))
            }
        }
    }

    if (lembaran) LembaranIkutLokasi(onTeruskan = ::mula, onTutup = { lembaran = false })
}

/** Pendedahan lokasi latar belakang (dasar Google Play): apa, mengapa, dan apa yang tidak dilakukan. */
@Composable
private fun LembaranIkutLokasi(onTeruskan: () -> Unit, onTutup: () -> Unit) {
    LembaranKaca(onTutup = onTutup) { tutup ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.ikut_lokasi_tajuk), style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.ikut_lokasi_isi), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
            Text(
                stringResource(R.string.ikut_lokasi_privasi),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.ikut_lokasi_langkah),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { tutup(onTeruskan) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = CircleShape,
            ) { Text(stringResource(R.string.ikut_lokasi_teruskan)) }
            OutlinedButton(
                onClick = { tutup { } },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) { Text(stringResource(R.string.tetapan_batal)) }
        }
    }
}
