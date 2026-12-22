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
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.marisolat.BuildConfig
import app.marisolat.R
import app.marisolat.lagi.BarisLagi
import app.marisolat.lagi.DialogMaklumBalas
import app.marisolat.ui.CipIkon
import app.marisolat.ui.LembaranKaca

/**
 * Lembaran akaun (ikon profil di kepala), sama seperti `ButangAkaun` web: baki qada dan log keluar.
 */
@Composable
fun LembaranAkaun(
    st: StorBakiQada,
    masuk: Boolean,
    onMasuk: () -> Unit,
    onTutup: () -> Unit,
    onQada: () -> Unit,
    onLogKeluar: () -> Unit,
    gelap: Boolean,
    onTukarTema: (Boolean) -> Unit,
    onTetapan: () -> Unit,
    onApaBaru: () -> Unit,
) {
    var dialogMaklum by remember { mutableStateOf(false) }
    if (dialogMaklum) DialogMaklumBalas { dialogMaklum = false }
    val baki by st.bakiQada.collectAsState()
    LaunchedEffect(masuk) { if (masuk) st.muatQada() }
    LembaranKaca(onTutup = onTutup, penuh = true) { tutup ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (masuk) {
                BarisAkaun(
                    ikon = Icons.Outlined.History, warna = 2,
                    label = stringResource(R.string.laman_qada),
                    nilai = baki?.let { stringResource(R.string.akaun_baki, it) } ?: stringResource(R.string.akaun_belum_bermula),
                    onKetik = { tutup { onQada() } },
                )
            } else {
                BarisAkaun(
                    ikon = Icons.Outlined.Person, warna = 2, utama = true,
                    label = stringResource(R.string.akaun_masuk_google),
                    nilai = stringResource(R.string.akaun_masuk_huraian),
                    onKetik = { tutup { onMasuk() } },
                )
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)).padding(4.dp),
            ) {
                BarisLagi(
                    if (gelap) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, 2,
                    stringResource(if (gelap) R.string.akaun_mod_cerah else R.string.akaun_mod_gelap),
                    luar = false, petunjuk = null, tanda = false,
                ) { onTukarTema(!gelap) }
                BarisLagi(
                    Icons.Outlined.Settings, 5, stringResource(R.string.lagi_tetapan),
                    luar = false, petunjuk = null,
                ) { tutup { onTetapan() } }
                BarisLagi(
                    Icons.Outlined.CardGiftcard, 3, stringResource(R.string.lagi_apa_baru),
                    luar = false, petunjuk = null,
                ) { tutup { onApaBaru() } }
                BarisLagi(
                    Icons.AutoMirrored.Outlined.Chat, 5, stringResource(R.string.lagi_maklum_balas),
                    luar = false, petunjuk = null,
                ) { dialogMaklum = true }
            }
            if (masuk) {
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
            Text(
                "v${BuildConfig.VERSION_NAME}",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BarisAkaun(ikon: ImageVector, warna: Int, label: String, nilai: String, onKetik: () -> Unit, utama: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(onClick = onKetik).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (utama) CipIkon(ikon, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
        else CipIkon(ikon, warna)
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Text(
                nilai,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
