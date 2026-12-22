package app.marisolat.lagi

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import app.marisolat.ui.tema.paparan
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
import app.marisolat.ui.DialogKaca
import app.marisolat.ui.bukaPautan

/** Popup Beri maklum balas seperti KiraPoket: penerangan dahulu, kemudian papan maklum balas di pelayar. */
@Composable
fun DialogMaklumBalas(onTutup: () -> Unit) {
    val konteks = LocalContext.current
    DialogKaca(onTutup, Modifier.fillMaxWidth()) {
        // Fon paparan 24, seperti iOS dan web (dan lembaran Haid / Nifas).
        Text(stringResource(R.string.maklum_tajuk), style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.maklum_isi),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onTutup(); bukaPautan(konteks, URL_MAKLUM_BALAS) },
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
        ) {
            Text(stringResource(R.string.maklum_buka))
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.padding(start = 8.dp).size(16.dp))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onTutup,
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) { Text(stringResource(R.string.tetapan_batal)) }
    }
}
