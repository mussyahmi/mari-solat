package app.marisolat.hariini

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.amalan.SLOT
import app.marisolat.amalan.unitPapar
import app.marisolat.solat.Fasa
import app.marisolat.solat.MYT
import app.marisolat.solat.Seterusnya
import app.marisolat.solat.Waktu
import app.marisolat.solat.WaktuHari
import app.marisolat.solat.fasaPada
import app.marisolat.solat.formatBaki
import app.marisolat.solat.seterusnya
import app.marisolat.tetapan.PilihZonDialog
import app.marisolat.tetapan.Tetapan
import app.marisolat.ui.tema.BentukKad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.warnaWaktu
import app.marisolat.ui.tema.warnaWaktuLembut
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMAT_JAM: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(MYT)

/** "5:53 AM", dalam MYT. */
fun formatJam(i: Instant): String = FORMAT_JAM.format(i)

/** Langit mengikut fasa hari: ilustrasi, jadi warnanya tetap dan bukan token tema (sama dengan web). */
private fun langit(f: Fasa): List<Color> = when (f) {
    Fasa.MALAM -> listOf(0xFF1E1B4B, 0xFF3B2A7A, 0xFF6D3F9A)
    Fasa.FAJAR -> listOf(0xFF2E2A6E, 0xFF6B4FA0, 0xFFD987A8)
    Fasa.SUBUH -> listOf(0xFF4F5BD5, 0xFFA77FD0, 0xFFF6A8B8)
    Fasa.SYURUK -> listOf(0xFF4B8DE8, 0xFF9FB7E6, 0xFFFFD27A)
    Fasa.SIANG -> listOf(0xFF2F7BE0, 0xFF8FA9B8, 0xFFF2C94C)
    Fasa.PETANG -> listOf(0xFF3A7BD5, 0xFFB0A48A, 0xFFF5B041)
    Fasa.MAGHRIB -> listOf(0xFF5B3FA8, 0xFFE0607E, 0xFFFFAD66)
}.map { Color(it) }

private fun ikonWaktu(w: Waktu): ImageVector = when (w) {
    Waktu.IMSAK -> Icons.Filled.NightsStay
    Waktu.SUBUH -> Icons.Filled.WbTwilight
    Waktu.SYURUK -> Icons.Filled.WbSunny
    Waktu.DHUHA -> Icons.Filled.LightMode
    Waktu.ZOHOR -> Icons.Filled.Brightness7
    Waktu.ASAR -> Icons.Filled.Cloud
    Waktu.MAGHRIB -> Icons.Filled.Brightness4
    Waktu.ISYAK -> Icons.Filled.Bedtime
}

private fun labelWaktu(w: Waktu): Int = when (w) {
    Waktu.IMSAK -> R.string.waktu_imsak
    Waktu.SUBUH -> R.string.waktu_subuh
    Waktu.SYURUK -> R.string.waktu_syuruk
    Waktu.DHUHA -> R.string.waktu_dhuha
    Waktu.ZOHOR -> R.string.waktu_zohor
    Waktu.ASAR -> R.string.waktu_asar
    Waktu.MAGHRIB -> R.string.waktu_maghrib
    Waktu.ISYAK -> R.string.waktu_isyak
}

private fun labelSlot(s: String): Int = labelWaktu(Waktu.valueOf(s.uppercase()))

private val PAUTAN = listOf(
    Triple("qada-solat", R.string.laman_qada, Icons.Filled.History),
    Triple("peringatan", R.string.laman_peringatan, Icons.Filled.Notifications),
    Triple("istighfar", R.string.laman_istighfar, Icons.Filled.Air),
    Triple("tasbih", R.string.laman_tasbih, Icons.Filled.TouchApp),
    Triple("kategori-solat", R.string.laman_kategori, Icons.Filled.Category),
    Triple("satu-pertiga-malam", R.string.laman_sepertiga, Icons.Filled.NightsStay),
    Triple("rukun-solat", R.string.laman_rukun, Icons.AutoMirrored.Filled.MenuBook),
)

private fun bukaLaman(k: Context, laluan: String) {
    CustomTabsIntent.Builder().build().launchUrl(k, Uri.parse("https://marisolat.web.app/$laluan"))
}

@Composable
fun HariIniSkrin(bahasa: String, onBukaJejak: () -> Unit, onBukaTetapan: () -> Unit) {
    val konteks = LocalContext.current
    val bekas = (konteks.applicationContext as MariSolatApp).container
    val vm: HariIniViewModel = viewModel(factory = HariIniViewModel.Kilang(bekas))

    val tetapan by vm.tetapan.collectAsState(initial = null)
    val versi by vm.versi.collectAsState()
    val mengesan by vm.mengesan.collectAsState()
    val ralat by vm.ralatLokasi.collectAsState()
    val pengguna by vm.akaun.pengguna.collectAsState()
    val tunjukPrivasi by vm.tunjukPrivasi.collectAsState(initial = false)

    LifecycleResumeEffect(Unit) {
        vm.disambung(konteks)
        onPauseOrDispose { }
    }

    var offset by remember { mutableIntStateOf(0) } // -1 semalam, 0 hari ini, 1 esok
    var kini by remember { mutableStateOf(Instant.now()) }
    // Seluruh pengiraan "hari ini" dalam MYT, bukan zon peranti.
    LaunchedEffect(offset) {
        while (true) {
            kini = Instant.now()
            delay(1000)
        }
    }
    val hariIni = kini.atZone(MYT).toLocalDate()

    var dialogZon by remember { mutableStateOf(false) }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.kesan(konteks) else vm.izinDitolak()
    }
    val kesanLokasi = {
        val ada = androidx.core.content.ContextCompat.checkSelfPermission(
            konteks, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (ada) vm.kesan(konteks) else minta.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    val t = tetapan ?: return
    val zon = t.zon

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (tunjukPrivasi) {
            NotisPrivasi(
                onBaca = { vm.tandaPrivasiDilihat(); bukaLaman(konteks, "privasi") },
                onTutup = { vm.tandaPrivasiDilihat() },
            )
        }
        if (zon == null) {
            PromptZon(mengesan, ralat, kesanLokasi, { dialogZon = true })
        } else {
            val tarikh = hariIni.plusDays(offset.toLong())
            val muatan by produceState<Muatan?>(null, zon, tarikh, versi) { value = vm.muat(zon, tarikh) }
            val m = muatan
            PilihHari(offset) { offset = it }
            if (m?.hari == null) {
                if (m != null) GagalMuat(onCubaLagi = { vm.disambung(konteks) }) else Memuat()
            } else {
                val hari = m.hari
                val sterus = if (offset == 0) seterusnya(hari, m.esok, kini) else null
                KadLangit(hari, offset, sterus, kini, t, onTukar = onBukaTetapan)
                BarisTarikh(hari, bahasa)
                GridWaktu(hari, if (offset == 0) sterus?.takeIf { !it.esok }?.waktu else null)
                if (offset == 0) {
                    val uid = pengguna?.uid
                    if (uid != null) {
                        val tarikhStr = hariIni.toString()
                        val status by remember(uid, tarikhStr) { vm.status(uid, tarikhStr) }.collectAsState(initial = null)
                        status?.let { StatusHariIni(it, bahasa, onBukaJejak) }
                    }
                }
            }
            LamanWeb()
        }
    }
    if (dialogZon) {
        PilihZonDialog(
            api = vm.api,
            onPilih = { z -> dialogZon = false; vm.pilihZon(z) },
            onTutup = { dialogZon = false },
        )
    }
}

/** Dasar privasi berubah: bukan pintu, hanya memberitahu dan menawarkan bacaan. */
@Composable
private fun NotisPrivasi(onBaca: () -> Unit, onTutup: () -> Unit) {
    val palet = LocalPalet.current
    Kad(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(16.dp)).background(palet.w1Lembut), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Shield, null, tint = palet.w1)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.privasi_tajuk), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.privasi_ringkasan), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = onBaca, shape = CircleShape) { Text(stringResource(R.string.privasi_baca)) }
            }
            IconButton(onClick = onTutup) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.privasi_tutup))
            }
        }
    }
}

@Composable
private fun Memuat() {
    Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun GagalMuat(onCubaLagi: () -> Unit) {
    Kad {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.data_gagal_tajuk), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.data_gagal_isi), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onCubaLagi) { Text(stringResource(R.string.data_cuba_lagi)) }
        }
    }
}

@Composable
private fun Kad(modifier: Modifier = Modifier, border: BorderStroke? = null, content: @Composable () -> Unit) {
    Card(
        modifier = modifier,
        shape = BentukKad,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = { content() },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PromptZon(mengesan: Boolean, ralat: RalatLokasi?, onKesan: () -> Unit, onPilih: () -> Unit) {
    Kad {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.zon_tiada_tajuk), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.zon_tiada_isi), color = MaterialTheme.colorScheme.onSurfaceVariant)
            when (ralat) {
                RalatLokasi.DITOLAK -> Text(stringResource(R.string.zon_ditolak), color = MaterialTheme.colorScheme.error)
                RalatLokasi.GAGAL -> Text(stringResource(R.string.zon_gagal_kesan), color = MaterialTheme.colorScheme.error)
                null -> {}
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onKesan, enabled = !mengesan, shape = CircleShape) {
                    Text(stringResource(if (mengesan) R.string.zon_kesan_sedang else R.string.zon_kesan))
                }
                OutlinedButton(onClick = onPilih, shape = CircleShape) { Text(stringResource(R.string.zon_pilih)) }
            }
        }
    }
}

/** Semalam, Hari ini, Esok sebagai pil di tengah. */
@Composable
private fun PilihHari(offset: Int, onPilih: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Row(
            Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp),
        ) {
            listOf(-1 to R.string.hari_semalam, 0 to R.string.hari_ini, 1 to R.string.hari_esok).forEach { (o, label) ->
                val aktif = o == offset
                Box(
                    Modifier.clip(CircleShape)
                        .background(if (aktif) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent)
                        .clickable { onPilih(o) }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(label),
                        fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (aktif) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun teksTarikh(h: WaktuHari, bahasa: String): Pair<String, String> {
    val bulan = stringArrayResource(R.array.nama_bulan)
    val hijriBulan = stringArrayResource(R.array.nama_bulan_hijri)
    val d = h.tarikh
    val masihi = "${d.dayOfMonth} ${bulan[d.monthValue - 1]} ${d.year}"
    val p = h.hijri.split("-")
    val hijri = if (p.size == 3) {
        "${p[2].toIntOrNull() ?: p[2]} ${hijriBulan.getOrElse((p[1].toIntOrNull() ?: 1) - 1) { "" }} ${p[0]}"
    } else h.hijri
    return masihi to hijri
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KadLangit(hari: WaktuHari, offset: Int, sterus: Seterusnya?, kini: Instant, t: Tetapan, onTukar: () -> Unit) {
    val fasa = when (offset) {
        -1 -> Fasa.MAGHRIB
        1 -> Fasa.SYURUK
        else -> fasaPada(hari, kini)
    }
    val (masihi, hijri) = teksTarikh(hari, t.bahasa)
    val namaHari = stringArrayResource(R.array.nama_hari)[hari.tarikh.dayOfWeek.value % 7]
    Box(
        Modifier.fillMaxWidth().clip(BentukKad).background(Brush.verticalGradient(langit(fasa))).padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (offset != 0) {
                Text(
                    stringResource(if (offset < 0) R.string.hari_semalam else R.string.hari_esok),
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White,
                )
                Text(
                    stringResource(R.string.langit_keterangan, namaHari, masihi, hijri),
                    color = Color.White.copy(alpha = 0.9f),
                )
            } else if (sterus == null) {
                Text(
                    stringResource(R.string.langit_selesai),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White,
                )
            } else {
                val nama = stringResource(labelWaktu(sterus.waktu))
                val baki = formatBaki(Duration.between(kini, sterus.masa), t.bahasa)
                Text(
                    stringResource(R.string.langit_dalam, nama, baki),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White,
                )
                val jam = formatJam(sterus.masa)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val lembut = Color.White.copy(alpha = 0.9f)
                    Text(stringResource(if (sterus.esok) R.string.langit_pada_esok else R.string.langit_pada, jam), color = lembut)
                    t.namaZon?.let { Text("· $it", color = lembut, maxLines = 2) }
                    Text(
                        stringResource(R.string.langit_tukar),
                        color = Color.White,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        modifier = Modifier.clickable(onClick = onTukar),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BarisTarikh(hari: WaktuHari, bahasa: String) {
    val (masihi, hijri) = teksTarikh(hari, bahasa)
    val palet = LocalPalet.current
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CipTarikh(Icons.Filled.CalendarMonth, stringResource(R.string.label_masihi), masihi, palet.w6, palet.w6Lembut)
        CipTarikh(Icons.Filled.NightsStay, stringResource(R.string.label_hijri), hijri, palet.w1, palet.w1Lembut)
    }
}

@Composable
private fun CipTarikh(ikon: ImageVector, label: String, nilai: String, warna: Color, lembut: Color) {
    Row(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(lembut), contentAlignment = Alignment.Center) {
            Icon(ikon, null, tint = warna, modifier = Modifier.size(16.dp))
        }
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(nilai, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GridWaktu(hari: WaktuHari, seterusnya: Waktu?) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Waktu.entries.chunked(2).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                baris.forEach { w ->
                    val warna = warnaWaktu(w)
                    Kad(
                        Modifier.weight(1f),
                        border = if (w == seterusnya) BorderStroke(2.dp, warna) else null,
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(14.dp)).background(warnaWaktuLembut(w)),
                                contentAlignment = Alignment.Center,
                            ) { Icon(ikonWaktu(w), null, tint = warna) }
                            Column {
                                Text(
                                    stringResource(labelWaktu(w)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(formatJam(hari.pada(w)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tajuk(ikon: ImageVector, teks: String) {
    val palet = LocalPalet.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(16.dp)).background(palet.w2Lembut), contentAlignment = Alignment.Center) {
            Icon(ikon, null, tint = palet.w2)
        }
        Text(teks, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

/** Baca sahaja: titik solat, kemajuan zikir dan bacaan Quran. Ketik untuk ke Jejak Ibadah. */
@Composable
private fun StatusHariIni(s: StatusIbadah, bahasa: String, onBuka: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Tajuk(Icons.Filled.ListAlt, stringResource(R.string.status_tajuk))
        Kad(Modifier.fillMaxWidth().clickable(onClick = onBuka)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BarisStatus(stringResource(R.string.status_solat), "${s.solat.size}/${SLOT.size}") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SLOT.forEach { sl ->
                            val w = Waktu.valueOf(sl.uppercase())
                            val siap = sl in s.solat
                            Box(
                                Modifier.weight(1f).clip(CircleShape)
                                    .background(if (siap) warnaWaktuLembut(w) else Color.Transparent)
                                    .then(if (siap) Modifier else Modifier.background(MaterialTheme.colorScheme.surfaceVariant))
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        Modifier.size(8.dp).clip(CircleShape)
                                            .background(if (siap) warnaWaktu(w) else MaterialTheme.colorScheme.outlineVariant),
                                    )
                                    Text(
                                        stringResource(labelSlot(sl)),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        color = if (siap) warnaWaktu(w) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                if (s.zikirAda) {
                    BarisStatus(stringResource(R.string.status_zikir), "${(s.zikirKadar * 100).toInt()}%") {
                        LinearProgressIndicator(
                            progress = { s.zikirKadar.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
                if (s.quranAda) {
                    val unit = unitPapar(s.quranUnit, bahasa, s.quranHalaman)
                    BarisStatus(
                        stringResource(R.string.status_quran),
                        if (s.quranHalaman > 0) stringResource(R.string.status_halaman, s.quranHalaman, s.quranSasaran, unit)
                        else stringResource(R.string.status_belum_dibaca),
                    ) {
                        LinearProgressIndicator(
                            progress = { (s.quranHalaman.toFloat() / s.quranSasaran.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(R.string.status_kemas_kini),
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
                    )
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun BarisStatus(label: String, kanan: String, isi: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Text(kanan, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
        }
        isi()
    }
}

@Composable
private fun LamanWeb() {
    val konteks = LocalContext.current
    val palet = LocalPalet.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Tajuk(Icons.Filled.Cloud, stringResource(R.string.laman_tajuk))
        Kad(Modifier.fillMaxWidth()) {
            Column {
                PAUTAN.forEachIndexed { i, (laluan, label, ikon) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { bukaLaman(konteks, laluan) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(36.dp).clip(RoundedCornerShape(14.dp)).background(palet.lembut[i % 6]),
                            contentAlignment = Alignment.Center,
                        ) { Icon(ikon, null, tint = palet.w[i % 6], modifier = Modifier.size(20.dp)) }
                        Text(stringResource(label), Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
