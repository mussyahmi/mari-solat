package app.marisolat.amalan

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.ui.tema.BentukKad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.oklch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private fun Context.aktiviti(): Activity? {
    var c = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun bukaPautan(k: Context, url: String) {
    CustomTabsIntent.Builder().build().launchUrl(k, Uri.parse(url))
}

/** Warna keadaan seragam untuk semua amalan, seperti `gayaPetak`/`kelasPetak` web. */
@Composable
private fun warnaPetak(p: Petak): Triple<Color, Color, Boolean> {
    val gelap = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primer = MaterialTheme.colorScheme.primary
    return when (p) {
        is Petak.Penuh -> Triple(primer, MaterialTheme.colorScheme.onPrimary, false)
        is Petak.Separa -> {
            val alfa = if (p.kadar < 0.34) 0.3f else if (p.kadar < 0.67) 0.52f else 0.75f
            Triple(primer.copy(alpha = alfa), MaterialTheme.colorScheme.onSurface, false)
        }
        is Petak.Qada -> Triple(if (gelap) oklch(0.84, 0.12, 80.0) else oklch(0.62, 0.15, 70.0), if (gelap) Color.Black else Color.White, false)
        is Petak.Terlepas -> Triple(if (gelap) oklch(0.505, 0.019, 157.0) else oklch(0.878, 0.013, 153.0), MaterialTheme.colorScheme.onSurface, false)
        is Petak.Kosong -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, false)
        is Petak.Tiada -> Triple(Color.Transparent, MaterialTheme.colorScheme.onSurfaceVariant, true)
    }
}

@Composable
fun JejakSkrin(bahasa: String) {
    val konteks = LocalContext.current
    val bekas = (konteks.applicationContext as MariSolatApp).container
    val vm: JejakViewModel = viewModel(factory = JejakViewModel.Kilang(bekas))

    LifecycleResumeEffect(Unit) {
        vm.segarkanHari()
        onPauseOrDispose { }
    }

    val pengguna by vm.akaun.pengguna.collectAsState()
    val data by vm.data.collectAsState(initial = null)
    val lokal by vm.tulisanLokal.collectAsState()
    val hariIni by vm.hariIni.collectAsState()
    val dipilih by vm.dipilih.collectAsState()
    val hijri by vm.hijri.collectAsState()
    val ralatMasuk by vm.ralatMasuk.collectAsState()
    val sedangMasuk by vm.sedangMasuk.collectAsState()

    val snack = remember { SnackbarHostState() }
    val mesejGagal = stringResource(R.string.jejak_gagal_simpan)
    LaunchedEffect(Unit) { vm.gagalSimpan.collect { snack.showSnackbar(mesejGagal) } }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.jejak_tajuk), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (pengguna != null) {
                    TextButton(onClick = { bukaPautan(konteks, "https://marisolat.web.app/amalan") }) {
                        Text(stringResource(R.string.jejak_urus))
                    }
                }
            }
            val d = data
            if (pengguna == null) {
                KadMasuk(sedangMasuk, ralatMasuk) { konteks.aktiviti()?.let(vm::masukGoogle) }
            } else if (d == null || d.memuat) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (d.gagal) {
                Text(stringResource(R.string.jejak_gagal_muat), color = MaterialTheme.colorScheme.error)
            } else {
                Kandungan(vm, d, lokal, hariIni, dipilih, hijri, bahasa, konteks)
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun KadMasuk(sedang: Boolean, ralat: String?, onMasuk: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = BentukKad,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.jejak_intro), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.jejak_peribadi), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (ralat != null) {
                Text(stringResource(R.string.jejak_masuk_gagal, ralat), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onMasuk, enabled = !sedang, shape = CircleShape, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (sedang) R.string.jejak_masuk_sedang else R.string.jejak_masuk))
            }
        }
    }
}

@Composable
private fun Kandungan(
    vm: JejakViewModel, d: DataJejak, lokal: Map<Pair<String, String>, LogHari>,
    hariIni: String, dipilih: String, hijri: Hijri, bahasa: String, konteks: Context,
) {
    val susun = remember(d.amalan) { susunAmalan(d.amalan) }
    val dari = remember(hariIni) { tambahHari(hariIni, -29) }

    // Log efektif: data Firestore ditindih tulisan optimis.
    val log = remember(d, lokal) {
        d.log.mapValues { (id, l) ->
            val tambah = lokal.filterKeys { it.first == id }
            if (tambah.isEmpty()) l else l + tambah.mapKeys { it.key.second }
        } + lokal.keys.map { it.first }.distinct().filter { it !in d.log }.associateWith { id ->
            lokal.filterKeys { it.first == id }.mapKeys { it.key.second }
        }
    }
    val nilaian = remember(susun, log, hijri, hariIni) {
        susun.associate { a -> a.id to nilai(a, log[a.id] ?: emptyMap(), dari, hariIni, hariIni, hijri) }
    }
    val ringkas = remember(nilaian, dari, hariIni) {
        val hari = generateSequence(dari) { if (it < hariIni) tambahHari(it, 1) else null }.toList()
        hari.associateWith { s -> ringkasHari(nilaian.values.mapNotNull { it.petak[s] }) }
    }

    if (susun.isEmpty()) {
        Text(stringResource(R.string.jejak_kosong), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    JalurHari(ringkas, dari, hariIni, dipilih, bahasa, vm::pilih)

    var seret = 0f
    Column(
        Modifier.fillMaxWidth().pointerInput(dipilih, hariIni) {
            detectHorizontalDragGestures(
                onDragStart = { seret = 0f },
                onHorizontalDrag = { _, dx -> seret += dx },
                onDragEnd = {
                    // Seret ke kanan = hari sebelum; ke kiri = hari selepas.
                    if (seret > 120f && dipilih > dari) vm.pilih(tambahHari(dipilih, -1))
                    else if (seret < -120f && dipilih < hariIni) vm.pilih(tambahHari(dipilih, 1))
                },
            )
        },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TajukHari(dipilih, hariIni, bahasa)
        val nampak = susun.filter { dijadualkan(it, dipilih, hijri) }
        if (nampak.isEmpty()) {
            Text(stringResource(R.string.jejak_tiada_jadual), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        nampak.forEach { a ->
            val l = log[a.id]?.get(dipilih)
            val ubah = { r: (LogHari?) -> LogHari -> vm.ubah(d, a.id, dipilih, r) }
            when {
                a.jenis == "solat" -> KadSolat(a, l) { w -> ubah { togolSolat(it, w) } }
                a.jenis == "zikir" -> KadZikir(a, l) { w, id -> ubah { togolZikir(it, w, id, a.item?.size ?: 0) } }
                adalahQuran(a) -> {
                    val baki = if (dipilih <= hariIni) bakiSebelum(a, log[a.id] ?: emptyMap(), dipilih, hariIni, hijri) else 0
                    val dilunas = (nilaian[a.id]?.petak?.get(dipilih) as? Petak.Qada)?.dilunas ?: 0
                    KadQuran(
                        a, l, bahasa, baki, dilunas,
                        onUbah = { dlt -> ubah { ubahJumlah(it, dlt) } },
                        onBuka = { p -> bukaPautan(konteks, "https://quran.com/${p.surah}?startingVerse=${p.ayat}") },
                        onSimpanPenanda = { s, y -> vm.simpanPenanda(a.id, s, y) },
                    )
                }
                a.jenis == "jadual" -> KadJadual(a, l) { ubah { togolSelesai(it) } }
                else -> KadSasaran(a, l, bahasa) { dlt -> ubah { ubahJumlah(it, dlt) } }
            }
        }
    }
}

@Composable
private fun TajukHari(dipilih: String, hariIni: String, bahasa: String) {
    val bulan = stringArrayResource(R.array.nama_bulan)
    val d = LocalDate.parse(dipilih)
    val teks = "${d.dayOfMonth} ${bulan[d.monthValue - 1]} ${d.year}"
    val label = when (dipilih) {
        hariIni -> stringResource(R.string.hari_ini)
        tambahHari(hariIni, -1) -> stringResource(R.string.hari_semalam)
        else -> null
    }
    Text(
        if (label != null) "$label · $teks" else teks,
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
    )
}

/** 30 hari terakhir, hari ini paling kanan; satu titik status setiap hari. */
@Composable
private fun JalurHari(ringkas: Map<String, Petak>, dari: String, hariIni: String, dipilih: String, bahasa: String, onPilih: (String) -> Unit) {
    val hari = remember(dari, hariIni) { generateSequence(dari) { if (it < hariIni) tambahHari(it, 1) else null }.toList() }
    val keadaan = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(hari.size - 1, 0))
    val indeksDipilih by remember(hari, dipilih) { derivedStateOf { hari.indexOf(dipilih) } }
    LaunchedEffect(indeksDipilih) { if (indeksDipilih >= 0) keadaan.animateScrollToItem(indeksDipilih) }
    val locale = Locale.forLanguageTag(bahasa)
    LazyRow(state = keadaan, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(hari, key = { it }) { s ->
            val d = LocalDate.parse(s)
            val petak = ringkas[s] ?: Petak.Tiada
            val (latar, teks, putus) = warnaPetak(petak)
            val terpilih = s == dipilih
            val garis = MaterialTheme.colorScheme.onSurface
            val garisRing = MaterialTheme.colorScheme.outlineVariant
            val label = stringResource(R.string.jejak_hari, "${d.dayOfMonth}/${d.monthValue}")
            Column(
                Modifier.clickable { onPilih(s) }.padding(horizontal = 2.dp).semantics { contentDescription = label },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    d.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    Modifier.size(40.dp).let { if (terpilih) it.border(2.dp, garis, CircleShape) else it }.padding(3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.fillMaxSize().background(latar, CircleShape).let { m ->
                            when {
                                putus -> m.drawBehind {
                                    drawCircle(garisRing, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
                                }
                                petak is Petak.Kosong -> m.border(1.dp, garisRing, CircleShape)
                                else -> m
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            d.dayOfMonth.toString(), color = teks, textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (s == hariIni) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
