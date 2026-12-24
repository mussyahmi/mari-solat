package app.marisolat.waktu

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.solat.Julat
import app.marisolat.solat.Kategori
import app.marisolat.solat.JulatSolat
import app.marisolat.solat.Waktu
import app.marisolat.solat.julatKategori
import app.marisolat.solat.julatSemasa
import app.marisolat.solat.julatSeterusnya
import app.marisolat.solat.kategoriSemasa
import app.marisolat.hariini.formatJam
import app.marisolat.ui.Kad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.indeksSeksyen
import app.marisolat.ui.tema.indeksWaktu
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.warnaPembahagi
import java.time.Duration
import java.time.Instant

/** Warna tetap setiap kategori, dari hijau (paling afdal) ke merah jambu (hampir terlepas): indeks ke palet. */
private fun warnaKategori(k: Kategori) = when (k) {
    Kategori.FADHILAT -> 2; Kategori.IKHTIAR -> 1; Kategori.JAWAZ -> 5; Kategori.KARAHAH -> 4; Kategori.TAHRIM -> 3
}

private fun ikonKategori(k: Kategori): ImageVector = when (k) {
    Kategori.FADHILAT -> Icons.Outlined.AutoAwesome
    Kategori.IKHTIAR -> Icons.Outlined.Star
    Kategori.JAWAZ -> Icons.Outlined.CheckCircle
    Kategori.KARAHAH -> Icons.Outlined.HourglassBottom
    Kategori.TAHRIM -> Icons.Outlined.Block
}

@StringRes
private fun huraianKategori(k: Kategori) = when (k) {
    Kategori.FADHILAT -> R.string.kat_huraian_fadhilat
    Kategori.IKHTIAR -> R.string.kat_huraian_ikhtiar
    Kategori.JAWAZ -> R.string.kat_huraian_jawaz
    Kategori.KARAHAH -> R.string.kat_huraian_karahah
    Kategori.TAHRIM -> R.string.kat_huraian_tahrim
}

private fun julatTeks(j: Julat) = "${formatJam(j.dari)} – ${formatJam(j.ke)}"

/** Kategori Waktu (app/kategori-solat web): jawapannya ialah nama kategori; kiraan detik memberitahu bila ia bertukar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KategoriSkrin(
    onKembali: () -> Unit, onTetapan: () -> Unit,
    labelKembali: Int = R.string.tab_lagi, keteranganKembali: Int = R.string.kembali_lagi,
) {
    val kini = rememberKini()
    var percubaan by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val data = rememberDataWaktu(kini, percubaan)
    RangkaWaktu(stringResource(R.string.kat_tajuk), stringResource(R.string.kat_lede), onKembali, labelKembali, keteranganKembali) {
        when (data) {
            DataWaktu.Memuat -> {
                RangkaMuatWaktu(170.dp, true, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                SenaraiKategori(null, null)
            }
            DataWaktu.TiadaZon -> KadPanduan(
                stringResource(R.string.kat_tiada_zon_tajuk), stringResource(R.string.kat_tiada_zon_teks),
                stringResource(R.string.kat_ke_tetapan), onTetapan,
            )
            DataWaktu.Ralat -> KadPanduan(
                stringResource(R.string.data_gagal_tajuk), stringResource(R.string.data_gagal_isi),
                stringResource(R.string.data_cuba_lagi), { percubaan++ },
            )
            is DataWaktu.Ada -> {
                val semasa = julatSemasa(data.hari, kini, data.semalam, data.esok)
                if (semasa == null) {
                    DiLuarWaktu(julatSeterusnya(data.hari, kini, data.semalam, data.esok))
                    SenaraiKategori(null, null)
                } else {
                    val julat = julatKategori(semasa.dari, semasa.ke)
                    val kategori = kategoriSemasa(data.hari, kini, data.semalam, data.esok)?.first
                    if (kategori != null) {
                        KadSemasa(semasa, kategori, julat.getValue(kategori), kini)
                        Jubin(semasa, kategori, julat.getValue(kategori))
                        Jalur(semasa, kategori, julat, kini)
                    }
                    SenaraiKategori(kategori, julat)
                }
            }
        }
    }
}

/** Kad "Sekarang / Di luar waktu solat" dan bila waktu seterusnya bermula. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiLuarWaktu(seterusnya: Pair<Waktu, Instant>?) {
    val p = LocalPalet.current
    val senyap = MaterialTheme.colorScheme.onSurfaceVariant
    Kad(Modifier.fillMaxWidth(), jarak = 8.dp) {
        Text(stringResource(R.string.kat_sekarang), style = MaterialTheme.typography.bodyMedium, color = senyap)
        Text(stringResource(R.string.kat_di_luar), style = paparan(36.sp, 40.sp), color = senyap)
        if (seterusnya != null) {
            val w = indeksWaktu(seterusnya.first)
            FlowRow(
                Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(R.string.kat_bermula_pada, namaWaktu(seterusnya.first)), color = senyap, modifier = Modifier.align(Alignment.CenterVertically))
                Text(
                    formatJam(seterusnya.second),
                    Modifier.clip(CircleShape).background(p.lembut[w]).padding(horizontal = 12.dp, vertical = 2.dp),
                    color = p.w[w], fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

/** Kad kategori semasa: titik waktu, cip ikon, nama besar dan kiraan detik. */
@Composable
private fun KadSemasa(semasa: JulatSolat, kategori: Kategori, julat: Julat, kini: Instant) {
    val p = LocalPalet.current
    val wk = warnaKategori(kategori)
    val skema = MaterialTheme.colorScheme
    val lembut = skema.onSurface.copy(alpha = 0.7f)
    val seterusnya = Kategori.entries.getOrNull(kategori.ordinal + 1)
    val baki = Duration.between(kini, julat.ke).toMillis()
    // text-[14vw]: nama besar mengikut lebar skrin, tidak mengikut saiz fon sistem.
    val besar = with(LocalDensity.current) { (LocalConfiguration.current.screenWidthDp * 0.14f).dp.toSp() }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.lembut[wk]).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(p.w[indeksWaktu(semasa.waktu)]))
            Text(stringResource(R.string.kat_sekarang_dalam, namaWaktu(semasa.waktu)), style = MaterialTheme.typography.bodyMedium, color = lembut)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(p.w[wk]), contentAlignment = Alignment.Center) {
                Icon(ikonKategori(kategori), null, tint = skema.onPrimary, modifier = Modifier.size(28.dp))
            }
            Text(
                kategori.nama, style = paparan(besar, besar), color = p.w[wk],
                modifier = Modifier.semantics { heading() }, maxLines = 1,
            )
        }
        val ayat = if (seterusnya != null) stringResource(R.string.kat_bertukar_kepada, seterusnya.nama)
        else stringResource(R.string.kat_tamat_dalam, namaWaktu(semasa.waktu))
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                append("$ayat ")
                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold, color = skema.onSurface))
                append(bakiMasaTeks(baki))
                pop()
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"), color = lembut,
        )
    }
}

/** Empat jubin: Waktu, Bermula, Berakhir, Kategori ini. */
@Composable
private fun Jubin(semasa: JulatSolat, kategori: Kategori, julat: Julat) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Satu(R.string.kat_waktu, namaWaktu(semasa.waktu), indeksWaktu(semasa.waktu), true, Modifier.weight(1f).fillMaxHeight())
            Satu(R.string.kat_bermula, formatJam(semasa.dari), indeksSeksyen("/kategori-solat"), false, Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Satu(R.string.kat_berakhir, formatJam(semasa.ke), indeksSeksyen("/kategori-solat"), false, Modifier.weight(1f).fillMaxHeight())
            Satu(R.string.kat_kategori_ini, julatTeks(julat), warnaKategori(kategori), false, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun Satu(@StringRes label: Int, nilai: String, w: Int, huruf: Boolean, modifier: Modifier) {
    val p = LocalPalet.current
    Kad(modifier, padding = 16.dp, jarak = 6.dp) {
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            nilai, color = p.w[w],
            style = if (huruf) paparan(20.sp, 25.sp) else angkaPaparan(20.sp).copy(lineHeight = 25.sp),
        )
    }
}

/** Jalur lima segmen: lebar mengikut tempoh sebenar, kategori semasa penuh warna, penanda "sekarang". */
@Composable
private fun Jalur(semasa: JulatSolat, kategori: Kategori, julat: Map<Kategori, Julat>, kini: Instant) {
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    val jumlah = Duration.between(semasa.dari, semasa.ke).toMillis().toDouble()
    val kadar = ((Duration.between(semasa.dari, kini).toMillis() / jumlah)).coerceIn(0.0, 1.0).toFloat()
    Kad(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp)) {
            Row(Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Kategori.entries.forEach { k ->
                    val w = julat.getValue(k)
                    val tempoh = Duration.between(w.dari, w.ke).toMillis().toFloat()
                    val warna = p.w[warnaKategori(k)]
                    Box(
                        Modifier.weight(tempoh).widthIn(min = 6.dp).fillMaxHeight().clip(CircleShape)
                            .background(if (k == kategori) warna else warna.copy(alpha = 0.35f)),
                    )
                }
            }
            Box(
                Modifier.offset(x = maxWidth * kadar - 8.dp).size(16.dp).clip(CircleShape)
                    .background(skema.surfaceContainer).border(3.dp, skema.onSurface, CircleShape),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            val gaya = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
            Text(formatJam(semasa.dari), style = gaya, color = skema.onSurfaceVariant)
            Text(formatJam(semasa.ke), style = gaya, color = skema.onSurfaceVariant)
        }
    }
}

/** Lima kategori: cip ikon, nama, "Sekarang" pada yang aktif, julat masa (jika dalam waktu) dan huraian. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SenaraiKategori(semasa: Kategori?, julat: Map<Kategori, Julat>?) {
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    Kad(Modifier.fillMaxWidth(), padding = 0.dp) {
        Kategori.entries.forEachIndexed { i, k ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = warnaPembahagi())
            val aktif = k == semasa
            val w = warnaKategori(k)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(p.lembut[w]), contentAlignment = Alignment.Center) {
                    Icon(ikonKategori(k), null, tint = p.w[w], modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(k.nama, Modifier.align(Alignment.CenterVertically), style = paparan(18.sp, 28.sp), color = if (aktif) p.w[w] else Color.Unspecified)
                        if (aktif) {
                            Text(
                                stringResource(R.string.kat_sekarang),
                                Modifier.align(Alignment.CenterVertically).clip(CircleShape).background(p.w[w]).padding(horizontal = 10.dp, vertical = 2.dp),
                                color = skema.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        julat?.get(k)?.let {
                            Text(
                                julatTeks(it), Modifier.align(Alignment.CenterVertically),
                                style = angkaPaparan(14.sp).copy(lineHeight = 20.sp), color = skema.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        stringResource(huraianKategori(k)), Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp), color = skema.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
