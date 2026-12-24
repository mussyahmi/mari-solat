package app.marisolat.ilmu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.Kad
import app.marisolat.ui.PautanKembali
import app.marisolat.ui.PilSegmen
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.bukaPautan
import app.marisolat.ui.ketikLuas
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.tema.indeksSeksyen
import app.marisolat.ui.tema.warnaAmaran
import app.marisolat.ui.tema.warnaAmaranLembut
import app.marisolat.ui.warnaPembahagi

private const val URL_VIDEO = "https://www.youtube.com/watch?v=UJqkAkh37pE"

/** Rangka bersama empat halaman ilmu: pautan kembali ke Lagi, tajuk, lede, kemudian isi. */
@Composable
private fun RangkaIlmu(tajuk: String, lede: String, onKembali: () -> Unit, isi: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala())
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas(), bottom = ruangBawah()),
    ) {
        PautanKembali(stringResource(R.string.tab_lagi), stringResource(R.string.kembali_lagi), onKembali)
        TajukHalaman(tajuk, lede)
        isi()
    }
}

/** Cip nombor berwarna (`angka-paparan size-10`), warna bahagian ([w] = indeks palet, WARNA_SEKSYEN). */
@Composable
private fun CipNombor(n: Int, w: Int) {
    val p = LocalPalet.current
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(16.dp)).background(p.lembut[w]), contentAlignment = Alignment.Center) {
        Text("$n", style = angkaPaparan(18.sp), color = p.w[w])
    }
}

@Composable
private fun CipTanda() {
    val p = LocalPalet.current
    val w = indeksSeksyen("/pembatal-solat")
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(16.dp)).background(p.lembut[w]), contentAlignment = Alignment.Center) {
        Icon(Icons.Outlined.Close, null, tint = p.w[w], modifier = Modifier.size(20.dp))
    }
}

/** Satu baris senarai dalam kad: cip di kiri, isi di kanan, garis pembahagi antara baris. */
@Composable
private fun BarisSenarai(ada: Boolean, cip: @Composable () -> Unit, isi: @Composable ColumnScope.() -> Unit) {
    if (ada) HorizontalDivider(color = warnaPembahagi())
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        cip()
        Column(Modifier.weight(1f).padding(top = 6.dp), content = isi)
    }
}

private val GAYA_NAMA @Composable get() = MaterialTheme.typography.bodyLarge.copy(
    fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium,
)

private fun warnaJenis(jenis: String) = when (jenis) {
    "fi'li" -> 5
    "qauli" -> 4
    else -> 3
}

@Composable
private fun namaJenis(jenis: String) = stringResource(
    when (jenis) {
        "fi'li" -> R.string.ilmu_fili
        "qauli" -> R.string.ilmu_qauli
        else -> R.string.ilmu_qalbi
    },
)

@Composable
private fun huraianJenis(jenis: String) = stringResource(
    when (jenis) {
        "fi'li" -> R.string.ilmu_fili_huraian
        "qauli" -> R.string.ilmu_qauli_huraian
        else -> R.string.ilmu_qalbi_huraian
    },
)

/** Rukun Solat (app/rukun-solat web): pil tapis, tiga belas rukun bernombor, lencana jenis dan nota. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RukunSkrin(bahasa: String, onKembali: () -> Unit) {
    val ilmu = Ilmu.cuba(LocalContext.current)
    var tapis by rememberSaveable { mutableStateOf("semua") }
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    // Gagal memuat ilmu.json: skrin kosong dengan pautan kembali, bukan ranap.
    if (ilmu == null) { RangkaIlmu("", "", onKembali) {}; return }
    val t = ilmu.rukun.untuk(bahasa)
    val kelihatan = if (tapis == "semua") t.senarai else t.senarai.filter { it.type == tapis }

    RangkaIlmu(t.tajuk, t.lede, onKembali) {
        Box {
            PilSegmen(
                listOf(
                    "semua" to t.semua,
                    "fi'li" to stringResource(R.string.ilmu_fili),
                    "qauli" to stringResource(R.string.ilmu_qauli),
                    "qalbi" to stringResource(R.string.ilmu_qalbi),
                ),
                tapis, padatMenegak = 8.dp,
            ) { tapis = it }
        }
        Kad(Modifier.padding(top = 24.dp).fillMaxWidth(), padding = 0.dp) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                kelihatan.forEachIndexed { urutan, item ->
                    // Nombor mengikut kedudukan asal supaya kekal sama walau ditapis; warna ialah warna bahagian.
                    val no = t.senarai.indexOf(item)
                    BarisSenarai(urutan > 0, { CipNombor(no + 1, indeksSeksyen("/rukun-solat")) }) {
                        Text(
                            buildAnnotatedString {
                                append(item.name)
                                if (item.note != null) {
                                    withStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 12.sp, color = skema.onSurfaceVariant)) { append("*") }
                                }
                            },
                            style = GAYA_NAMA,
                        )
                        val w = warnaJenis(item.type)
                        FlowRow(
                            Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                namaJenis(item.type),
                                Modifier.clip(CircleShape).background(p.lembut[w]).padding(horizontal = 10.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = p.w[w],
                            )
                            Text(huraianJenis(item.type), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Text(
            t.notaTamaninah, Modifier.padding(start = 4.dp, top = 16.dp),
            style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
        )
    }
}

/** Syarat Wajib Solat: senarai bernombor dengan nota, kemudian video sebagai kad yang dibuka di luar. */
@Composable
fun SyaratWajibSkrin(bahasa: String, onKembali: () -> Unit) {
    val konteks = LocalContext.current
    val ilmu = Ilmu.cuba(konteks)
    val skema = MaterialTheme.colorScheme
    if (ilmu == null) { RangkaIlmu("", "", onKembali) {}; return }
    val t = ilmu.syaratWajib.untuk(bahasa)
    RangkaIlmu(t.tajuk, t.lede, onKembali) {
        Kad(Modifier.fillMaxWidth(), padding = 0.dp) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                t.senarai.forEachIndexed { i, item ->
                    BarisSenarai(i > 0, { CipNombor(i + 1, indeksSeksyen("/syarat-wajib-solat")) }) {
                        Text(item.name, style = GAYA_NAMA)
                        if (item.note != null) {
                            Text(
                                item.note, Modifier.padding(top = 4.dp),
                                style = MaterialTheme.typography.bodyLarge, color = skema.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Text(
            t.tonton, Modifier.padding(top = 40.dp).semantics { heading() },
            style = paparan(24.sp, 30.sp),
        )
        val p = LocalPalet.current
        val bukaVideo = stringResource(R.string.ilmu_buka_video)
        Kad(
            Modifier.padding(top = 16.dp).fillMaxWidth(),
            onClick = { bukaPautan(konteks, URL_VIDEO) },
        ) {
            Row(
                Modifier.semantics(mergeDescendants = true) { role = Role.Button },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(16.dp)).background(p.lembut[indeksSeksyen("/syarat-wajib-solat")]), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, null, tint = p.w[indeksSeksyen("/syarat-wajib-solat")], modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(t.tajukVideo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(bukaVideo, style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = skema.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Syarat Sah Solat: satu kad bagi setiap syarat, dalil dalam blok berwarna lembut, dan kotak amaran. */
@Composable
fun SyaratSahSkrin(bahasa: String, onKembali: () -> Unit) {
    val ilmu = Ilmu.cuba(LocalContext.current)
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    if (ilmu == null) { RangkaIlmu("", "", onKembali) {}; return }
    val t = ilmu.syaratSah.untuk(bahasa)
    RangkaIlmu(t.tajuk, t.lede, onKembali) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            t.senarai.forEachIndexed { i, item ->
                val w = indeksSeksyen("/syarat-sah-solat")
                Kad(Modifier.fillMaxWidth(), padding = 16.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        CipNombor(i + 1, w)
                        Column(Modifier.weight(1f).padding(top = 6.dp)) {
                            Text(item.name, style = GAYA_NAMA)
                            Text(
                                item.desc, Modifier.padding(top = 6.dp),
                                style = MaterialTheme.typography.bodyLarge, color = skema.onSurfaceVariant,
                            )
                            if (item.quote != null) {
                                Column(
                                    Modifier.padding(top = 16.dp).fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp)).background(p.lembut[w])
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    // Teks dalil dalam foreground pada tint lembut, sumber dalam warna itu (DESIGN.md §3).
                                    Text(
                                        item.quote.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                        color = skema.onSurface.copy(alpha = 0.8f),
                                    )
                                    Text(
                                        item.quote.source, Modifier.padding(top = 6.dp),
                                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = p.w[w],
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Column(
            Modifier.padding(top = 40.dp).fillMaxWidth()
                .clip(RoundedCornerShape(24.dp)).background(warnaAmaranLembut()).padding(20.dp),
        ) {
            Text(t.selepasTajuk, Modifier.semantics { heading() }, style = paparan(24.sp, 30.sp), color = warnaAmaran())
            Text(
                t.selepasIsi, Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyLarge, color = skema.onSurface.copy(alpha = 0.8f),
            )
        }
    }
}

/** Pembatal Solat: senarai perkara (bukan urutan), jadi cip bertanda silang dan bukan nombor. */
@Composable
fun PembatalSkrin(bahasa: String, onKembali: () -> Unit) {
    val ilmu = Ilmu.cuba(LocalContext.current)
    if (ilmu == null) { RangkaIlmu("", "", onKembali) {}; return }
    val t = ilmu.pembatal.untuk(bahasa)
    RangkaIlmu(t.tajuk, t.lede, onKembali) {
        Kad(Modifier.fillMaxWidth(), padding = 0.dp) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                t.senarai.forEachIndexed { i, item ->
                    BarisSenarai(i > 0, { CipTanda() }) {
                        Text(item, style = GAYA_NAMA.copy(fontWeight = FontWeight.Normal))
                    }
                }
            }
        }
    }
}
