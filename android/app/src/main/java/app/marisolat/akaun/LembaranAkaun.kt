package app.marisolat.akaun

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.marisolat.R
import app.marisolat.ui.CipIkon
import app.marisolat.ui.LembaranKaca

/**
 * Lembaran akaun (ikon profil di kepala), sama seperti `ButangAkaun` web: nama samaran,
 * baki qada dan log keluar. Ketik nama samaran menutup lembaran ini dan membuka pemilih.
 */
@Composable
fun LembaranAkaun(
    st: StorSamaran,
    onTutup: () -> Unit,
    onSamaran: () -> Unit,
    onQada: () -> Unit,
    onLogKeluar: () -> Unit,
) {
    val samaran by st.samaran.collectAsState()
    val baki by st.bakiQada.collectAsState()
    LaunchedEffect(Unit) { st.muatQada() }
    LembaranKaca(onTutup = onTutup) { tutup ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BarisAkaun(
                ikon = Icons.Outlined.Person, warna = 0,
                label = stringResource(R.string.samaran_label),
                nilai = samaran ?: stringResource(R.string.samaran_pilih),
                utama = samaran == null,
                onKetik = { tutup { onSamaran() } },
            )
            BarisAkaun(
                ikon = Icons.Outlined.History, warna = 2,
                label = stringResource(R.string.laman_qada),
                nilai = baki?.let { stringResource(R.string.akaun_baki, it) } ?: stringResource(R.string.akaun_belum_bermula),
                utama = false,
                onKetik = { tutup { onQada() } },
            )
            OutlinedButton(
                onClick = { tutup { onLogKeluar() } },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(18.dp))
                Text(stringResource(R.string.tetapan_log_keluar), Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun BarisAkaun(ikon: ImageVector, warna: Int, label: String, nilai: String, utama: Boolean, onKetik: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(onClick = onKetik).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CipIkon(ikon, warna)
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Text(
                nilai,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (utama) FontWeight.SemiBold else FontWeight.Normal,
                color = if (utama) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
