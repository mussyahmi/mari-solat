package app.marisolat.qada

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.amalan.SLOT
import app.marisolat.amalan.tarikhMyt
import app.marisolat.ui.Kad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.indeksSeksyen
import kotlinx.coroutines.launch

/** Warna bahagian Qada Solat (merah jambu): baris notis. */
private val W_QADA_AUTO get() = indeksSeksyen("/qada-solat")

/**
 * Gabung entri baharu dari lejar ke apa yang sudah dipaparkan (susunan waktu), tanpa menggantikan
 * teks yang sudah ada apabila peranti lain menambah entri.
 */
internal fun gabungDipaparkan(
    tunjuk: Map<String, List<String>>, baru: Map<String, List<String>>,
): Map<String, List<String>> {
    val hasil = tunjuk.toMutableMap()
    for ((tarikh, slot) in baru) {
        val gabung = hasil[tarikh].orEmpty().toSet() + slot
        hasil[tarikh] = SLOT.filter { it in gabung }
    }
    return hasil
}

/** Sembunyikan waktu yang sudah tiada dalam `ditambah` (cth. ditanda kemudian). */
internal fun tapisDitambah(
    tunjuk: Map<String, List<String>>, ditambah: Map<String, List<String>>,
): Map<String, List<String>> {
    val kekal = mutableMapOf<String, List<String>>()
    for ((tarikh, slot) in tunjuk) {
        val s = slot.filter { it in ditambah[tarikh].orEmpty() }
        if (s.isNotEmpty()) kekal[tarikh] = s
    }
    return kekal
}

/**
 * Baris senyap (tint merah jambu seksyen Qada) apabila solat yang tidak ditanda baru ditambah ke qada.
 * Memaparkannya mengosongkan `baru` dalam lejar; teks ditahan di sini supaya ia tidak hilang sebaik lejar
 * dikemas kini, dan entri baharu dari peranti lain digabung, bukan menggantikan. Seperti `NotisQadaAuto` web.
 */
@Composable
fun NotisQadaAuto(bahasa: String, modifier: Modifier = Modifier) {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val stor = bekas.qadaAuto
    val pengguna by bekas.akaun.pengguna.collectAsState()
    val lejar by stor.lejar.collectAsState()
    var tunjuk by remember(pengguna?.uid) { mutableStateOf<Map<String, List<String>>>(emptyMap()) }

    LaunchedEffect(lejar.baru) {
        val b = lejar.baru
        if (!adaIsi(b)) return@LaunchedEffect
        tunjuk = gabungDipaparkan(tunjuk, b)
        stor.lihat(b)
    }

    val teks = teksNotis(tapisDitambah(tunjuk, lejar.ditambah), tarikhMyt(), bahasa) ?: return
    val p = LocalPalet.current
    val i = W_QADA_AUTO
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.lembut[i])
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Info, null, Modifier.padding(top = 2.dp).size(16.dp), tint = p.w[i])
        Text(teks, style = MaterialTheme.typography.bodyMedium, color = p.w[i])
    }
}

/** Kad suis di bawah baki: mati secara lalai; hanya untuk pengguna log masuk (skrin memanggilnya selepas semakan uid). */
@Composable
fun KadSuisQadaAuto(onGagal: () -> Unit) {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val stor = bekas.qadaAuto
    val tetapan by stor.tetapan.collectAsState()
    val dimuat by stor.dimuat.collectAsState()
    val skop = rememberCoroutineScope()
    val skema = MaterialTheme.colorScheme
    val tajuk = stringResource(R.string.qada_auto_tajuk)
    Kad(Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(Modifier.semantics(mergeDescendants = true) { }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tajuk, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = skema.onSurface)
                Text(stringResource(R.string.qada_auto_huraian), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
            }
            Switch(
                checked = tetapan?.hidup == true,
                enabled = dimuat,
                onCheckedChange = { v -> skop.launch { if (!stor.tukar(v)) onGagal() } },
            )
        }
    }
}
