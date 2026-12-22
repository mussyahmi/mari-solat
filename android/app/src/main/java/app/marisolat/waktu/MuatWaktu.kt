package app.marisolat.waktu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.hariini.aliranMuatan
import app.marisolat.solat.MYT
import app.marisolat.solat.Waktu
import app.marisolat.solat.WaktuHari
import app.marisolat.ui.ButangPil
import app.marisolat.ui.Kad
import app.marisolat.ui.PautanKembali
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.tema.paparan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOn
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Apa yang dua halaman waktu boleh paparkan: memuat, tiada zon, tiada data langsung, atau waktu hari ini dan jiran. */
sealed interface DataWaktu {
    data object Memuat : DataWaktu
    data object TiadaZon : DataWaktu
    data object Ralat : DataWaktu
    data class Ada(val hari: WaktuHari, val semalam: WaktuHari?, val esok: WaktuHari?) : DataWaktu
}

/** Masa semasa, dikemas kini pada sempadan setiap saat supaya kiraan detik tidak melangkau. */
@Composable
fun rememberKini(): Instant {
    var kini by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            kini = Instant.now()
            delay(1000 - kini.toEpochMilli() % 1000)
        }
    }
    return kini
}

/**
 * Waktu yang sudah disimpan di telefon (seperti skrin Hari ini): hari ini, semalam dan esok.
 * Hari jiran yang tiada tidak menjadi ralat; logik waktu menggunakan waktu hari ini sebagai ganti.
 */
@Composable
fun rememberDataWaktu(kini: Instant, percubaan: Int = 0): DataWaktu {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val tetapan by bekas.tetapan.aliran.collectAsState(initial = null)
    val disegarkan by bekas.storWaktu.disegarkan.collectAsState()
    val tarikh = kini.atZone(MYT).toLocalDate()
    val zon = tetapan?.zon
    val data by produceState<DataWaktu>(DataWaktu.Memuat, zon, tarikh, disegarkan, percubaan) {
        if (zon == null) return@produceState
        aliranMuatan(bekas.storWaktu, zon, tarikh).flowOn(Dispatchers.IO).collect {
            value = if (it.hari == null) DataWaktu.Ralat else DataWaktu.Ada(it.hari, it.semalam, it.esok)
        }
    }
    if (tetapan == null) return DataWaktu.Memuat
    if (zon == null) return DataWaktu.TiadaZon
    // Hari lama selepas tengah malam: tunggu data hari baharu, jangan kira dengannya.
    val ada = data as? DataWaktu.Ada
    return if (ada != null && ada.hari.tarikh != tarikh) DataWaktu.Memuat else data
}

/** Rangka bersama: pautan kembali (Lagi atau Hari ini), tajuk dan lede, kemudian isi dengan jarak 20dp (gap-5 web). */
@Composable
fun RangkaWaktu(
    tajuk: String, lede: String, onKembali: () -> Unit,
    labelKembali: Int = R.string.tab_lagi, keteranganKembali: Int = R.string.kembali_lagi,
    isi: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala())
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas(), bottom = ruangBawah()),
    ) {
        PautanKembali(stringResource(labelKembali), stringResource(keteranganKembali), onKembali)
        TajukHalaman(tajuk, lede)
        Column(Modifier.fillMaxWidth(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp), content = isi)
    }
}

/** Kad tajuk dan teks (Panduan web): tiada zon, atau data tidak dapat dimuatkan. [butang] hanya bila ada tindakan. */
@Composable
fun KadPanduan(tajuk: String, teks: String, butang: String? = null, onButang: () -> Unit = {}) {
    Kad(Modifier.widthIn(max = 448.dp).fillMaxWidth(), padding = 24.dp) {
        Text(tajuk, style = paparan(24.sp, 30.sp))
        Text(
            teks, Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (butang != null) ButangPil(butang, Modifier.padding(top = 16.dp), onClick = onButang)
    }
}

/**
 * Rangka semasa memuat (rangka web): blok kad hero dan, bila [jubin], empat jubin dan kad jalur.
 * Hanya bentuk dan warna; bacaan skrin diberi "Memuatkan waktu solat…".
 */
@Composable
fun RangkaMuatWaktu(tinggiHero: androidx.compose.ui.unit.Dp, jubin: Boolean, hero: androidx.compose.ui.graphics.Color) {
    val rangka = MaterialTheme.colorScheme.surfaceVariant
    val label = stringResource(R.string.hari_memuat)
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = label },
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(tinggiHero).clip(RoundedCornerShape(24.dp)).background(hero))
        if (jubin) {
            repeat(2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    repeat(2) {
                        Kad(Modifier.weight(1f)) {
                            Box(Modifier.size(56.dp, 12.dp).clip(CircleShape).background(rangka))
                            Box(Modifier.padding(top = 8.dp).size(96.dp, 20.dp).clip(CircleShape).background(rangka))
                        }
                    }
                }
            }
            Kad(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(16.dp).clip(CircleShape).background(rangka))
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                    Box(Modifier.size(56.dp, 12.dp).clip(CircleShape).background(rangka))
                    Box(Modifier.size(56.dp, 12.dp).clip(CircleShape).background(rangka))
                }
            }
        }
    }
}

/** Nama waktu fardu (sama dalam BM dan EN). */
@Composable
fun namaWaktu(w: Waktu): String = stringResource(
    when (w) {
        Waktu.SUBUH -> R.string.waktu_subuh
        Waktu.ZOHOR -> R.string.waktu_zohor
        Waktu.ASAR -> R.string.waktu_asar
        Waktu.MAGHRIB -> R.string.waktu_maghrib
        Waktu.ISYAK -> R.string.waktu_isyak
        Waktu.SYURUK -> R.string.waktu_syuruk
        Waktu.IMSAK -> R.string.waktu_imsak
        Waktu.DHUHA -> R.string.waktu_dhuha
    },
)

/** "1 jam 4 minit 22 saat", melangkau unit yang kosong (`bakiMasaTeks` web). */
@Composable
fun bakiMasaTeks(ms: Long): String {
    val baki = maxOf(ms, 0)
    val j = (baki / 3_600_000).toInt()
    val m = (baki % 3_600_000 / 60_000).toInt()
    val s = (baki % 60_000 / 1000).toInt()
    return listOfNotNull(
        if (j > 0) pluralStringResource(R.plurals.baki_jam, j, j) else null,
        if (m > 0) pluralStringResource(R.plurals.baki_minit, m, m) else null,
        pluralStringResource(R.plurals.baki_saat, s, s),
    ).joinToString(" ")
}

private val FORMAT_PENDEK: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH).withZone(MYT)

/** "5:52" tanpa AM/PM (`fmt12` halaman Satu Pertiga Malam web). */
fun jamPendek(i: Instant): String = FORMAT_PENDEK.format(i)
