package app.marisolat.kandungan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.HorizontalDivider
import app.marisolat.ui.warnaPembahagi
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.BuildConfig
import app.marisolat.R
import app.marisolat.ui.Kad
import app.marisolat.ui.PautanKembali
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.tema.paparan

/**
 * Apa yang baru (app/apa-baru web): garis masa, terbaru di atas, satu kad bagi setiap versi dengan
 * Baharu kemudian Pembaikan, lima versi satu halaman. Senarai yang ada (cache atau bundle) dipaparkan
 * serta-merta tanpa pemutar; senarai segar dari web menggantikannya bila tiba.
 */
@Composable
fun ApaBaruSkrin(
    bahasa: String, onKembali: () -> Unit,
    labelKembali: Int = R.string.tab_lagi, keteranganKembali: Int = R.string.kembali_lagi,
) {
    val konteks = LocalContext.current
    // Cache atau bundle dibaca serta-merta (fail kecil) supaya bingkai pertama sudah ada isi.
    var senarai by remember { mutableStateOf(StoranApaBaru.segera(konteks)) }
    var halamanKini by rememberSaveable { mutableStateOf(1) }
    val skrol = rememberSkrolKepala()
    val skop = rememberCoroutineScope()
    LaunchedEffect(Unit) { StoranApaBaru.ambilTerkini(konteks)?.let { senarai = it } }
    val jumlah = jumlahHalaman(senarai.size)
    val h = halamanKini.coerceIn(1, jumlah)
    // Halaman baharu bermula di atas, bukan di tempat halaman lepas ditatal (hanya bila pengguna menyelak).
    val pergi = { ke: Int -> halamanKini = ke; skop.launch { skrol.scrollTo(0) }; Unit }
    val bulan = stringArrayResource(R.array.nama_bulan).toList()
    val skema = MaterialTheme.colorScheme

    Column(
        Modifier.fillMaxSize().verticalScroll(skrol)
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas(), bottom = ruangBawah()),
    ) {
        PautanKembali(stringResource(labelKembali), stringResource(keteranganKembali), onKembali)
        TajukHalaman(stringResource(R.string.apa_baru_tajuk), stringResource(R.string.apa_baru_lede))

        Column(Modifier.padding(start = 8.dp, top = 8.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(32.dp)) {
            halaman(senarai, h).forEachIndexed { i, e ->
                val pertama = h == 1 && i == 0
                // Garis kiri berterusan; titik di atasnya (web: border-l-2 dan titik -33px).
                Box(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(Modifier.width(2.dp).fillMaxHeight().background(skema.outlineVariant))
                    Box(
                        Modifier.offset(x = (-7).dp, y = 4.dp).size(16.dp).clip(CircleShape)
                            .background(skema.background).padding(3.dp).clip(CircleShape)
                            .background(if (pertama) skema.primary else skema.onSurfaceVariant.copy(alpha = 0.4f)),
                    )
                    Column(Modifier.padding(start = 24.dp)) { KadVersi(e, pertama, bahasa, bulan) }
                }
            }
        }

        if (jumlah > 1) {
            HorizontalDivider(Modifier.padding(top = 32.dp), color = warnaPembahagi())
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                ButangHalaman(stringResource(R.string.apa_baru_lebih_baharu), kiri = true, aktif = h > 1) { pergi(h - 1) }
                Text(
                    stringResource(R.string.apa_baru_halaman, h, jumlah),
                    style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
                )
                ButangHalaman(stringResource(R.string.apa_baru_lebih_lama), kiri = false, aktif = h < jumlah) { pergi(h + 1) }
            }
        }

        // Nombor aplikasi sendiri, supaya mudah dicari untuk sokongan, jauh dari nombor senarai.
        Text(
            stringResource(R.string.apa_baru_versi_apl, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toString()),
            Modifier.fillMaxWidth().padding(top = 24.dp),
            style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KadVersi(e: Entri, pertama: Boolean, bahasa: String, bulan: List<String>) {
    val skema = MaterialTheme.colorScheme
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text("v${e.versi}", Modifier.semantics { heading() }, style = paparan(24.sp, 32.sp))
        e.tajuk?.untuk(bahasa)?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = skema.primary)
        }
        if (pertama) {
            Text(
                stringResource(R.string.apa_baru_terkini),
                Modifier.clip(CircleShape).background(skema.secondaryContainer).padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                color = skema.onSecondaryContainer,
            )
        }
    }
    Text(
        formatTarikh(e.tarikh, bulan), Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
    )
    val kumpulan = listOf(
        Triple(R.string.apa_baru_baharu, e.perubahan.untuk(bahasa), skema.primary),
        Triple(R.string.apa_baru_baiki, e.baiki.untuk(bahasa), skema.onSurfaceVariant.copy(alpha = 0.5f)),
    ).filter { it.second.isNotEmpty() }
    Kad(Modifier.fillMaxWidth().padding(top = 12.dp), padding = 16.dp, jarak = 16.dp) {
        kumpulan.forEachIndexed { gi, (label, item, warna) ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(label).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, letterSpacing = 0.8.sp),
                    fontWeight = FontWeight.SemiBold, color = skema.onSurfaceVariant,
                )
                item.forEach { p ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(warna))
                        Text(p, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ButangHalaman(label: String, kiri: Boolean, aktif: Boolean, onKlik: () -> Unit) {
    val warna = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.heightIn(min = 48.dp).alpha(if (aktif) 1f else 0.3f).clip(CircleShape)
            .clickable(enabled = aktif, role = Role.Button, onClick = onKlik).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (kiri) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, null, Modifier.size(20.dp), tint = warna)
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = warna)
        if (!kiri) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp), tint = warna)
    }
}
