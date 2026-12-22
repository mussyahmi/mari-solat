package app.marisolat.lagi

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.marisolat.R
import app.marisolat.ui.AlertKaca
import app.marisolat.ui.bukaPautan

/** Popup Beri maklum balas seperti KiraPoket: penerangan dahulu, kemudian papan maklum balas di pelayar. */
@Composable
fun DialogMaklumBalas(onTutup: () -> Unit) {
    val konteks = LocalContext.current
    AlertKaca(
        onTutup = onTutup,
        tajuk = { Text(stringResource(R.string.maklum_tajuk)) },
        isi = { Text(stringResource(R.string.maklum_isi)) },
        sahkan = {
            Button(
                onClick = { onTutup(); bukaPautan(konteks, URL_MAKLUM_BALAS) },
                shape = CircleShape,
            ) {
                Text(stringResource(R.string.maklum_buka))
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.padding(start = 8.dp).size(16.dp))
            }
        },
        batal = {
            OutlinedButton(
                onClick = onTutup,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) { Text(stringResource(R.string.tetapan_batal)) }
        },
    )
}
