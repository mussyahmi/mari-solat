package app.marisolat.tasbih

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.shape.RoundedCornerShape
import app.marisolat.R
import app.marisolat.ui.CipIkon
import app.marisolat.ui.bayangKad
import app.marisolat.ui.tema.Amiri
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.indeksSeksyen
import app.marisolat.ui.tema.paparan
import kotlin.math.PI
import kotlin.math.cos

/** Bahagian Hari ini: tajuk w6 dan kad (components/KadIstighfar.tsx web). [onBuka] menerima tempoh dalam ms. */
@Composable
fun BahagianIstighfar(onBuka: (Long) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            Modifier.semantics { heading() },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CipIkon(Icons.Outlined.Air, indeksSeksyen("/istighfar"))
            Text(stringResource(R.string.istighfar_seksyen), style = paparan(24.sp, 30.sp))
        }
        KadIstighfar(onBuka)
    }
}

/** Skala bola kad: 0.72 ke 1 selama 4 saat, kembali selama 6 saat, pelonggaran sinus (keyframes `nafas` web). */
private fun skalaKad(ms: Long): Float {
    val dalam = ms % Nafas.SATU
    val k = if (dalam < Nafas.MASUK) dalam.toDouble() / Nafas.MASUK else 1 - (dalam - Nafas.MASUK).toDouble() / Nafas.KELUAR
    return (0.72 + 0.28 * (1 - cos(PI * k)) / 2).toFloat()
}

@Composable
fun KadIstighfar(onBuka: (Long) -> Unit) {
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    // Bola bernafas pada irama sebenar; jam dikira daripada bingkai, bukan pemasa berasingan.
    val kurang = app.marisolat.ui.gerakDikurangkan()
    var ms by remember { mutableLongStateOf(0L) }
    LaunchedEffect(kurang) {
        if (kurang) return@LaunchedEffect
        val mula = android.os.SystemClock.elapsedRealtime()
        while (true) {
            androidx.compose.runtime.withFrameNanos { }
            ms = android.os.SystemClock.elapsedRealtime() - mula
        }
    }
    // Kurangkan Gerak: bola diam pada skala tengah (0.86), seperti iOS.
    val skala = if (kurang) 0.86f else skalaKad(ms)
    val bentuk = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().bayangKad(bentuk).clip(bentuk)
            .background(Brush.linearGradient(listOf(p.w6Lembut, p.w6Lembut, p.w6Lembut)))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            // Bola nafas: halo w6/25 dan bola bergradien.
            Box(Modifier.size(80.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(80.dp * skala).clip(CircleShape).background(p.w6.copy(alpha = 0.25f)))
                BolaNafas(skala = skala * 0.7f, halo = 0f, modifier = Modifier.size(80.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    LAFAZ_ISTIGHFAR, Modifier.fillMaxWidth(), color = p.w6, textAlign = TextAlign.Start,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = Amiri, fontSize = 30.sp, lineHeight = 51.sp, textDirection = TextDirection.Rtl,
                    ),
                )
                Text(stringResource(R.string.istighfar_makna), fontSize = 14.sp, color = skema.onSurface)
                Text(
                    stringResource(R.string.istighfar_irama), Modifier.padding(top = 4.dp),
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.w6,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tekspekat = teksBola()
            ButangMula(stringResource(R.string.istighfar_s30), Modifier.weight(1f), p.w6, skema.surfaceContainer) { onBuka(Nafas.SAAT_30) }
            ButangMula(stringResource(R.string.istighfar_m1), Modifier.weight(1f), tekspekat, p.w6) { onBuka(Nafas.SAAT_60) }
        }
    }
}

@Composable
private fun ButangMula(label: String, modifier: Modifier, teks: androidx.compose.ui.graphics.Color, latar: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 48.dp).clip(CircleShape).background(latar)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Icon(Icons.Outlined.PlayArrow, null, tint = teks, modifier = Modifier.size(14.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = teks)
    }
}
