package app.marisolat.kandungan

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.Kad
import app.marisolat.ui.CipIkon
import app.marisolat.ui.PautanKembali
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.ketikLuas
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.tema.LocalPalet
import androidx.compose.ui.graphics.vector.ImageVector

private val IKON_BAHAGIAN: List<ImageVector> = listOf(
    Icons.Outlined.Group, Icons.Outlined.Storage, Icons.Outlined.LocationOn,
    Icons.Outlined.Storage, Icons.Outlined.Block, Icons.Outlined.Delete,
)

/** Buka aplikasi mel dengan `mailto:`; senyap jika tiada aplikasi mel. */
private fun bukaMel(k: Context, emel: String) {
    try {
        k.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$emel")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    }
}

/**
 * Dasar privasi (app/privasi web): tajuk, lede, "Dikemas kini {tarikh}", pengenalan, enam kad bahagian
 * (cip ikon dan titik dalam warna palet) dan kad hubungi. Isi dari privasi.json yang dikongsi dengan web.
 */
@Composable
fun PrivasiSkrin(
    bahasa: String, onKembali: () -> Unit,
    labelKembali: Int = R.string.tab_lagi, keteranganKembali: Int = R.string.kembali_lagi,
) {
    val konteks = LocalContext.current
    val dasar = remember { DasarPrivasi.cuba(konteks) }
    val bulan = stringArrayResource(R.array.nama_bulan_pendek).toList()
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala())
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas(), bottom = ruangBawah()),
    ) {
        PautanKembali(stringResource(labelKembali), stringResource(keteranganKembali), onKembali)
        // Gagal memuat privasi.json: kerangka kosong dengan pautan kembali, bukan ranap.
        if (dasar == null) return@Column
        val t = dasar.untuk(bahasa)
        TajukHalaman(t.tajuk, t.lede)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(R.string.privasi_kemaskini, formatTarikh(dasar.berkuat, bulan)),
                style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
            )
            Text(t.pengenalan, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))

            t.bahagian.forEachIndexed { i, b ->
                Kad(Modifier.fillMaxWidth(), padding = 20.dp) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CipIkon(IKON_BAHAGIAN[i % IKON_BAHAGIAN.size], i)
                        Text(b.tajuk, Modifier.weight(1f).semantics { heading() }, fontWeight = FontWeight.SemiBold)
                    }
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        b.titik.forEach { x ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(p.w[i % 6]))
                                Text(x, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp))
                            }
                        }
                    }
                }
            }

            Kad(Modifier.fillMaxWidth(), padding = 20.dp) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CipIkon(Icons.Outlined.Mail, 0)
                    Column(Modifier.weight(1f)) {
                        Text(t.hubungi, Modifier.semantics { heading() }, fontWeight = FontWeight.SemiBold)
                        Text(
                            buildAnnotatedString {
                                append(t.hubungiIsi + " ")
                                withStyle(SpanStyle(color = skema.primary, fontWeight = FontWeight.Medium, textDecoration = TextDecoration.Underline)) {
                                    append(dasar.emel)
                                }
                            },
                            Modifier.ketikLuas(menegak = 12.dp, mendatar = 0.dp) { bukaMel(konteks, dasar.emel) },
                            style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
