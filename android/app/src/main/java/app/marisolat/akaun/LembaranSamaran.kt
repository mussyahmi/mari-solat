package app.marisolat.akaun

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.LembaranKaca
import app.marisolat.ui.LocalSnackKaca
import app.marisolat.ui.tema.paparan
import kotlinx.coroutines.launch

/** Pemilih nama samaran (lembaran bawah), dikongsi Tetapan dan lembaran akaun. */
@Composable
fun LembaranSamaran(st: StorSamaran, onTutup: () -> Unit) {
    val samaran by st.samaran.collectAsState()
    val calon by st.calon.collectAsState()
    val sibuk by st.sibuk.collectAsState()
    val hasil by st.hasil.collectAsState()
    val snack = LocalSnackKaca.current
    val bidang = rememberCoroutineScope()
    val mesejSiap = stringResource(R.string.samaran_siap)
    LembaranKaca(onTutup = onTutup) { tutup ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.samaran_label), style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    calon ?: "",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (sibuk) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                IconButton(onClick = st::jana, enabled = !sibuk) {
                    Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.samaran_jana))
                }
            }
            Text(stringResource(R.string.samaran_huraian), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            when (hasil) {
                SamaranMesej.DIAMBIL -> Text(stringResource(R.string.samaran_diambil), color = MaterialTheme.colorScheme.error)
                SamaranMesej.GAGAL -> Text(stringResource(R.string.samaran_gagal), color = MaterialTheme.colorScheme.error)
                else -> {}
            }
            Button(
                onClick = {
                    st.guna {
                        tutup { }
                        bidang.launch { snack.showSnackbar(mesejSiap) }
                    }
                },
                enabled = !sibuk && calon != null && calon != samaran,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
            ) { Text(stringResource(R.string.samaran_guna)) }
            OutlinedButton(
                onClick = { tutup { } },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) { Text(stringResource(R.string.samaran_batal)) }
        }
    }
}
