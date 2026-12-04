package app.marisolat.amalan

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.bayangKad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.TABULAR
import app.marisolat.ui.tema.paparan
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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
import app.marisolat.ui.bukaPautan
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
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = ruangAtas() + 16.dp, bottom = ruangBawah()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (pengguna != null) {
                TajukHalaman(stringResource(R.string.jejak_tajuk), stringResource(R.string.jejak_subtajuk)) {
                    Button(
                        onClick = { bukaPautan(konteks, "https://marisolat.web.app/amalan") },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(stringResource(R.string.jejak_urus), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(14.dp))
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
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = ruangBawah()))
    }
}

/** Belum log masuk: sama dengan halaman /amalan web (tajuk, pengenalan, butang Google, nota peribadi). */
@Composable
private fun KadMasuk(sedang: Boolean, ralat: Boolean, onMasuk: () -> Unit) {
    Column {
        TajukHalaman(stringResource(R.string.jejak_tajuk), stringResource(R.string.jejak_intro))
        if (ralat) {
            Text(stringResource(R.string.tetapan_log_masuk_gagal), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = onMasuk, enabled = !sedang, shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text(stringResource(if (sedang) R.string.jejak_masuk_sedang else R.string.jejak_masuk))
        }
        Text(
            stringResource(R.string.jejak_peribadi), Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        (d.log.keys + lokal.keys.map { it.first }).associateWith { id ->
            val tambah = lokal.filterKeys { it.first == id }.mapKeys { it.key.second }
            (d.log[id] ?: emptyMap()) + tambah
        }
    }
    val nilaian = remember(susun, log, hijri, hariIni) {
        susun.associate { a -> a.id to nilai(a, log[a.id] ?: emptyMap(), dari, hariIni, hariIni, hijri) }
    }
    val ringkas: Map<String, Double?> = remember(nilaian, dari, hariIni) {
        val hari = generateSequence(dari) { if (it < hariIni) tambahHari(it, 1) else null }.toList()
        hari.associateWith { s -> ringkasHari(nilaian.values.mapNotNull { it.petak[s] }) }
    }

    if (susun.isEmpty()) {
        Text(stringResource(R.string.jejak_kosong), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    TajukHari(dipilih, hariIni, dari, vm::pilih)
    JalurHari(ringkas, dari, hariIni, dipilih, bahasa, vm::pilih)
    if (dipilih != hariIni) {
        Text(
            stringResource(R.string.jejak_kembali),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clip(CircleShape).clickable { vm.pilih(hariIni) },
        )
    }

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
        val nampak = susun.filter { dijadualkan(it, dipilih, hijri) }
        if (nampak.isNotEmpty()) {
            val siapHari = nampak.count { a ->
                val p = nilai(a, log[a.id] ?: emptyMap(), dipilih, dipilih, hariIni, hijri).petak[dipilih]
                p is Petak.Penuh || p is Petak.Qada
            }
            KadRingkasHari(siapHari, nampak.size)
        }
        if (nampak.isEmpty()) {
            Text(stringResource(R.string.jejak_tiada_jadual), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        nampak.forEach { a ->
            val l = log[a.id]?.get(dipilih)
            val ubah = { r: (LogHari?) -> LogHari -> vm.ubah(a.id, dipilih, r) }
            when {
                a.jenis == "solat" -> KadSolat(a, l) { w -> ubah { togolSolat(it, w) } }
                a.jenis == "zikir" -> KadZikir(a, l) { w, id -> ubah { togolZikir(it, w, id, a.item.orEmpty().map { z -> z.id }) } }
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

/** Label kecil (Hari ini / Semalam) dan tarikh paparan, dengan anak panah hari sebelum dan selepas. */
@Composable
private fun TajukHari(dipilih: String, hariIni: String, awal: String, onPilih: (String) -> Unit) {
    val bulan = stringArrayResource(R.array.nama_bulan)
    val namaHari = stringArrayResource(R.array.nama_hari)
    val d = LocalDate.parse(dipilih)
    val label = when (dipilih) {
        hariIni -> stringResource(R.string.hari_ini)
        tambahHari(hariIni, -1) -> stringResource(R.string.hari_semalam)
        else -> namaHari[d.dayOfWeek.value % 7]
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                label.uppercase(Locale.ROOT), style = MaterialTheme.typography.bodySmall,
                letterSpacing = 0.1.em, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
            Text("${d.dayOfMonth} ${bulan[d.monthValue - 1]} ${d.year}", style = paparan(24.sp, 30.sp))
        }
        IconButton(onClick = { onPilih(tambahHari(dipilih, -1)) }, enabled = dipilih > awal) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.jejak_hari_sebelum), Modifier.size(18.dp))
        }
        IconButton(onClick = { onPilih(tambahHari(dipilih, 1)) }, enabled = dipilih < hariIni) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.jejak_hari_selepas), Modifier.size(18.dp))
        }
    }
}

/** Jalur ringkasan hari: kecerunan pelangi pastel (GRADIEN_PELANGI web) dan bar kemajuan. */
@Composable
private fun KadRingkasHari(siap: Int, jumlah: Int) {
    val p = LocalPalet.current
    val semua = siap == jumlah
    val bentuk = RoundedCornerShape(28.dp)
    Column(
        Modifier.fillMaxWidth().bayangKad(bentuk).clip(bentuk)
            .background(Brush.linearGradient(listOf(p.w4Lembut, p.w1Lembut, p.w6Lembut)))
            .padding(20.dp),
    ) {
        Text(
            stringResource(if (semua) R.string.jejak_semua_selesai else R.string.jejak_teruskan),
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        Text(
            stringResource(R.string.jejak_selesai_daripada, siap, jumlah),
            Modifier.padding(top = 4.dp), fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold,
            style = TABULAR,
        )
        Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.6f))) {
            Box(
                Modifier.fillMaxWidth(siap.toFloat() / jumlah).height(10.dp).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(p.w4, p.w1, p.w6))),
            )
        }
    }
}

/** 30 hari terakhir, hari ini paling kanan; titik kecil seperti `JaluranHari` web. */
@Composable
private fun JalurHari(ringkas: Map<String, Double?>, dari: String, hariIni: String, dipilih: String, bahasa: String, onPilih: (String) -> Unit) {
    val hari = remember(dari, hariIni) { generateSequence(dari) { if (it < hariIni) tambahHari(it, 1) else null }.toList() }
    val keadaan = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(hari.size - 1, 0))
    val indeksDipilih by remember(hari, dipilih) { derivedStateOf { hari.indexOf(dipilih) } }
    LaunchedEffect(indeksDipilih) { if (indeksDipilih >= 0) keadaan.animateScrollToItem(indeksDipilih) }
    val locale = Locale.forLanguageTag(bahasa)
    LazyRow(state = keadaan, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(hari, key = { it }) { s ->
            val d = LocalDate.parse(s)
            val k = ringkas[s]
            val pilih = s == dipilih
            val teks = if (pilih) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            val titik = when {
                pilih -> teks
                k == 1.0 -> MaterialTheme.colorScheme.primary
                k != null && k > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            }
            val label = stringResource(R.string.jejak_hari, "${d.dayOfMonth}/${d.monthValue}")
            Column(
                // Lebar minimum sama supaya "1" dan "26" sama besar.
                Modifier.widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (pilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onPilih(s) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .semantics { contentDescription = label },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    d.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pilih) teks else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    d.dayOfMonth.toString(), color = teks, style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (s == hariIni) FontWeight.Bold else FontWeight.Medium,
                )
                Box(Modifier.size(6.dp).background(if (k == null) Color.Transparent else titik, CircleShape))
            }
        }
    }
}
