package app.marisolat.amalan

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.SnackbarDuration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import app.marisolat.ui.ButangPil
import app.marisolat.ui.PilSegmen
import app.marisolat.ui.AlertKaca
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.LocalSnackKaca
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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

/** Dua paparan Jejak Ibadah, seperti web: tanda harian, atau ringkasan dan urus amalan. */
enum class TabJejak { HariIni, Ringkasan }

/** Lembaran borang terbuka; [asal] null = amalan baru. */
private class BorangBuka(val asal: Amalan?)

private fun Context.aktiviti(): Activity? {
    var c = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun JejakSkrin(bahasa: String, onBukaQada: () -> Unit = {}) {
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
    val uzur by bekas.uzur.senarai.collectAsState()
    val ralatMasuk by vm.ralatMasuk.collectAsState()
    val sedangMasuk by vm.sedangMasuk.collectAsState()

    val snack = LocalSnackKaca.current
    val skop = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(TabJejak.HariIni) }
    // Tempoh Ringkasan kekal apabila bertukar tab (seperti web dan iOS).
    var paparanKod by rememberSaveable { mutableIntStateOf(Paparan.BULAN.ordinal) }
    var anjakan by rememberSaveable { mutableIntStateOf(0) }
    var borang by remember { mutableStateOf<BorangBuka?>(null) }
    var sahPadam by remember { mutableStateOf<Amalan?>(null) }
    // Toast kaca 3 saat; mesej baharu memulakan semula pemasa.
    val toast: (String) -> Unit = { m -> skop.launch { tunjukToast(snack, m) } }
    val mesejGagalSimpanAmalan = stringResource(R.string.jejak_gagal_simpan_amalan)
    val mesejGagalSusun = stringResource(R.string.jejak_gagal_susun)
    val mesejGagalPadam = stringResource(R.string.jejak_gagal_padam)
    val mesejGagal = stringResource(R.string.jejak_gagal_simpan)
    val mesejGagalUbah = stringResource(R.string.jejak_gagal_ubah_senarai)
    val labelBuatAsal = stringResource(R.string.jejak_buat_asal)
    val mesejGagalPenanda = stringResource(R.string.jejak_gagal_penanda)
    // Toast kaca 3 saat seperti iOS; kegagalan baharu memulakan semula pemasa.
    LaunchedEffect(Unit) {
        vm.gagalSimpan.collectLatest { penanda ->
            val mesej = if (penanda) mesejGagalPenanda else mesejGagal
            tunjukToast(snack, mesej)
        }
    }
    LaunchedEffect(Unit) {
        vm.gagalPadam.collect { tunjukToast(snack, mesejGagalPadam) }
    }

    LaunchedEffect(Unit) {
        vm.gagalUbahSenarai.collectLatest {
            tunjukToast(snack, mesejGagalUbah)
        }
    }
    // Qada automatik: sekali setiap kali Jejak dibuka (log masuk; jika suis mati ia tidak berbuat apa-apa).
    LaunchedEffect(pengguna?.uid) {
        if (pengguna != null) bekas.qadaAuto.selaraskan()
    }
    // Ditanda selepas hari itu ditambah ke qada: toast "dikeluarkan dari qada" dengan Buat asal (5 saat).
    LaunchedEffect(Unit) {
        vm.buangQada.collect { b ->
            snack.currentSnackbarData?.dismiss()
            val hasil = tunjukToast(snack, app.marisolat.qada.teksBuang(b.tarikh, b.slot, bahasa), 5000, labelBuatAsal)
            if (hasil == SnackbarResult.ActionPerformed) vm.buatAsalQada(b)
        }
    }
    // Buang zikir terus, dengan Buat asal dalam toast 5 saat (web `buang`). Apabila toast tamat atau
    // skrin ditutup, pembuangan kekal.
    // Pembuangan kedua semasa toast masih ada mengekalkan potret asal, jadi Buat asal memulihkan semuanya.
    val genToast = remember { IntArray(1) }
    val buangZikir: (Amalan, ItemZikir) -> Unit = { a, z ->
        val tarikh = dipilih
        vm.buangZikir(a, z.id, tarikh)?.let { potret ->
            val mesej = konteks.getString(R.string.jejak_zikir_dibuang, z.nama)
            val gen = ++genToast[0]
            snack.currentSnackbarData?.dismiss()
            skop.launch {
                val hasil = tunjukToast(snack, mesej, 5000, labelBuatAsal)
                if (hasil == SnackbarResult.ActionPerformed) vm.buatAsalBuang(a, potret, tarikh)
                else if (gen == genToast[0]) vm.lepasPotret()
            }
        }
    }

    // Sembunyikan butang Haid / Nifas, dengan Buat asal dalam toast 5 saat.
    val mesejSembunyi = stringResource(R.string.uzur_disembunyikan)
    val sembunyiUzur: () -> Unit = {
        skop.launch {
            if (bekas.uzur.tetapSembunyi(true)) {
                snack.currentSnackbarData?.dismiss()
                val hasil = tunjukToast(snack, mesejSembunyi, 5000, labelBuatAsal)
                if (hasil == SnackbarResult.ActionPerformed) bekas.uzur.tetapSembunyi(false)
            } else tunjukToast(snack, mesejGagalUbah)
        }
    }
    val skrol = rememberSkrolKepala()
    // Menekan hari dalam Ringkasan membuka Hari ini pada tarikh itu, tatal ke atas (web `pilih`).
    // Jalur 30 hari menatal hari dipilih ke tengah sendiri bila ia dalam julatnya.
    val bukaHari: (String) -> Unit = { s ->
        vm.pilih(s)
        tab = TabJejak.HariIni
        skop.launch { skrol.scrollTo(0) }
    }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(skrol).padding(start = 16.dp, end = 16.dp, top = ruangAtas() + 16.dp, bottom = ruangBawah()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (pengguna != null) {
                TajukHalaman(stringResource(R.string.jejak_tajuk), stringResource(R.string.jejak_subtajuk)) {
                    // Butang "+ Amalan" seperti web: pil primary, teks 14/600, ikon 16, tinggi minimum 48 (sasaran sentuh Android).
                    Row(
                        Modifier.heightIn(min = 48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                            .clickable(role = Role.Button) { borang = BorangBuka(null) }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val warna = MaterialTheme.colorScheme.onPrimary
                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp), tint = warna)
                        Text(stringResource(R.string.jejak_amalan), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = warna)
                    }
                }
            }
            val d = data
            if (pengguna == null) {
                KadMasuk(sedangMasuk, ralatMasuk) { konteks.aktiviti()?.let(vm::masukGoogle) }
            } else if (d == null || d.memuat) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (d.gagal) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.jejak_gagal_muat), color = MaterialTheme.colorScheme.error)
                    ButangPil(stringResource(R.string.data_cuba_lagi), onClick = vm::cubaLagi)
                }
            } else {
                androidx.compose.runtime.CompositionLocalProvider(LocalUbahAmalan provides { a -> borang = BorangBuka(a) }) {
                Kandungan(
                    vm, d, lokal, hariIni, dipilih, hijri, bahasa, konteks, uzur, bekas.uzur, onBukaQada,
                    tab, { tab = it }, bukaHari, paparanKod, { paparanKod = it }, anjakan, { anjakan = it },
                    onAlih = { i, arah -> skop.launch { if (!vm.alihAmalan(i, arah)) toast(mesejGagalSusun) } },
                    onUbah = { borang = BorangBuka(it) },
                    onPadam = { sahPadam = it },
                    onBuangZikir = buangZikir,
                    onToast = toast,
                    onSembunyi = sembunyiUzur,
                )
                }
            }
        }
        borang?.let { b ->
            LembaranBorang(
                asal = b.asal,
                hariIni = hariIni,
                onTutup = { borang = null },
                onSimpan = { draf, unitGanti -> vm.simpanAmalan(b.asal, draf, unitGanti) },
                onPadam = b.asal?.takeIf { bolehPadam(it) }?.let { a ->
                    { vm.padamAmalan(a).also { ok -> if (ok) toast(konteks.getString(R.string.jejak_dipadam, namaPapar(a.nama, konteks.bahasaSemasa()))) } }
                },
            )
        }
        sahPadam?.let { a ->
            AlertKaca(
                onTutup = { sahPadam = null },
                tajuk = { Text(stringResource(R.string.jejak_pasti_padam_tajuk, namaPapar(a.nama, konteks.bahasaSemasa()))) },
                isi = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.jejak_pasti_padam_teks), color = MaterialTheme.colorScheme.onSurface)
                        Text(stringResource(R.string.jejak_pasti_padam_kekal), style = MaterialTheme.typography.bodySmall)
                    }
                },
                sahkan = {
                    Button(
                        onClick = {
                            sahPadam = null
                            skop.launch {
                                if (vm.padamAmalan(a)) toast(konteks.getString(R.string.jejak_dipadam, namaPapar(a.nama, konteks.bahasaSemasa()))) else toast(mesejGagalPadam)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                    ) { Text(stringResource(R.string.jejak_padam)) }
                },
                batal = {
                    OutlinedButton(
                        onClick = { sahPadam = null },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    ) { Text(stringResource(R.string.jejak_batal)) }
                },
            )
        }
    }
}

/**
 * Toast kaca: pemasa bermula apabila ia benar-benar kelihatan, jadi mesej yang beratur di belakang
 * toast Buat asal tidak luput sebelum dipaparkan.
 */
internal suspend fun tunjukToast(snack: SnackbarHostState, mesej: String, ms: Long = 3000, aksi: String? = null): SnackbarResult =
    coroutineScope {
        // Objek visual sendiri bagi setiap panggilan: dua mesej sama teks tetap dibezakan.
        val visual = VisualToast(mesej, aksi)
        val tamat = launch {
            snapshotFlow { snack.currentSnackbarData?.visuals }.first { it === visual }
            delay(ms)
            snack.currentSnackbarData?.takeIf { it.visuals === visual }?.dismiss()
        }
        try {
            snack.showSnackbar(visual)
        } finally {
            tamat.cancel()
        }
    }

/** Visual snackbar dengan identiti sendiri (bukan data class), supaya [tunjukToast] memadankan contoh, bukan teks. */
private class VisualToast(override val message: String, override val actionLabel: String?) : SnackbarVisuals {
    override val withDismissAction = false
    override val duration = SnackbarDuration.Indefinite
}

/** Belum log masuk: sama dengan halaman /amalan web (tajuk, pengenalan, butang Google, nota peribadi). */
@Composable
private fun KadMasuk(sedang: Boolean, ralat: Boolean, onMasuk: () -> Unit) {
    // iOS: jarak 16 antara setiap bahagian, ralat dan nota pada saiz kecil (14).
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TajukHalaman(stringResource(R.string.jejak_tajuk), stringResource(R.string.jejak_intro))
        if (ralat) {
            Text(stringResource(R.string.tetapan_log_masuk_gagal), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        ButangPil(stringResource(if (sedang) R.string.jejak_masuk_sedang else R.string.jejak_masuk), enabled = !sedang, onClick = onMasuk)
        Text(
            stringResource(R.string.jejak_peribadi),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Kandungan(
    vm: JejakViewModel, d: DataJejak, lokal: Map<Pair<String, String>, LogHari>,
    hariIni: String, dipilih: String, hijri: Hijri, bahasa: String, konteks: Context,
    uzur: List<Uzur>, storUzur: StorUzur, onBukaQada: () -> Unit,
    tab: TabJejak, onTab: (TabJejak) -> Unit, onBukaHari: (String) -> Unit,
    paparanKod: Int, onPaparanKod: (Int) -> Unit, anjakan: Int, onAnjakan: (Int) -> Unit,
    onAlih: (Int, Int) -> Unit, onUbah: (Amalan) -> Unit, onPadam: (Amalan) -> Unit,
    onBuangZikir: (Amalan, ItemZikir) -> Unit,
    onToast: (String) -> Unit,
    onSembunyi: () -> Unit,
) {
    // Waktu semasa untuk tag "sekarang" pada kad Zikir; hanya hari ini.
    val susun = remember(d.amalan) { susunAmalan(d.amalan) }
    val dari = remember(hariIni) { tambahHari(hariIni, -29) }
    // Anak panah dan leret sampai `mula` terawal (web `awalRekod`); jalur 30 hari kekal.
    val awal = remember(susun, hariIni) { awalNavigasi(susun, hariIni) }
    // Waktu tersimpan bagi hari dipilih; tanpa data, kad Solat dipaparkan tanpa masa.
    // Dipadankan dengan tarikhnya supaya bertukar hari terus mengosongkan waktu hari lama (tanpa menunggu cakera).
    val masaDimuat by produceState<Pair<String, Map<app.marisolat.solat.Waktu, java.time.Instant>?>?>(null, dipilih) { value = dipilih to vm.masaHari(dipilih) }
    val masa = masaDimuat?.takeIf { it.first == dipilih }?.second
    // Waktu hari ini untuk tag "sekarang" pada kad Zikir.
    val masaIni by produceState<Pair<String, Map<app.marisolat.solat.Waktu, java.time.Instant>?>?>(null, hariIni) { value = hariIni to vm.masaHari(hariIni) }
    // Tag "sekarang" dikemas kini setiap 30 saat.
    val kini by produceState(java.time.Instant.now()) {
        while (true) { value = java.time.Instant.now(); kotlinx.coroutines.delay(30_000) }
    }
    val slotKini = remember(masaIni, kini, hariIni) { slotSemasa(masaIni?.takeIf { it.first == hariIni }?.second, kini) }

    // Log efektif: data Firestore ditindih tulisan optimis.
    val log = remember(d, lokal) {
        (d.log.keys + lokal.keys.map { it.first }).associateWith { id ->
            val tambah = lokal.filterKeys { it.first == id }.mapKeys { it.key.second }
            (d.log[id] ?: emptyMap()) + tambah
        }
    }
    val nilaian = remember(susun, log, hijri, hariIni, uzur) {
        susun.associate { a -> a.id to nilai(a, log[a.id] ?: emptyMap(), dari, hariIni, hariIni, hijri, uzur) }
    }
    val ringkas: Map<String, Double?> = remember(nilaian, dari, hariIni) {
        val hari = generateSequence(dari) { if (it < hariIni) tambahHari(it, 1) else null }.toList()
        hari.associateWith { s -> ringkasHari(nilaian.values.mapNotNull { it.petak[s] }) }
    }

    // Hari uzur tetap memaparkan bahagian Solat (kelabu) walaupun belum ada amalan Solat.
    if (susun.isEmpty() && uzurPada(uzur, dipilih) == null) {
        Text(stringResource(R.string.jejak_kosong), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    PilSegmen(
        listOf(
            TabJejak.HariIni to stringResource(R.string.hari_ini),
            TabJejak.Ringkasan to stringResource(R.string.jejak_tab_ringkasan),
        ),
        terpilih = tab, teksAksenGelap = true, onPilih = onTab,
    )
    // Tab Ringkasan: Pencapaian, kemudian senarai "Amalan saya" (jarak 56 antara bahagian, seperti web).
    if (tab == TabJejak.Ringkasan) {
        Pencapaian(
            susun, log, hariIni, dipilih, awal, hijri, uzur, bahasa, paparanKod, onPaparanKod, anjakan, onAnjakan,
            onBukaHari, onUbah, onPadam,
        )
        Spacer(Modifier.height(24.dp))
        AmalanSaya(susun, bahasa, onAlih, onUbah, onPadam)
        return
    }

    app.marisolat.qada.NotisQadaAuto(bahasa)
    TajukHari(dipilih, hariIni, awal, vm::pilih)
    JalurHari(ringkas, dari, hariIni, dipilih, bahasa, vm::pilih)
    if (dipilih != hariIni) {
        Box(
            Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.Button) { vm.pilih(hariIni) },
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(stringResource(R.string.jejak_kembali), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
    }

    Column(
        Modifier.fillMaxWidth().pointerInput(dipilih, hariIni, awal) {
            // Seperti iOS: sekurang-kurangnya 50dp mendatar, dan mendatar >= 1.5 x menegak.
            val ambang = 50.dp.toPx()
            var mula = Offset.Zero
            var akhir = Offset.Zero
            detectHorizontalDragGestures(
                onDragStart = { mula = it; akhir = it },
                onHorizontalDrag = { c, _ -> akhir = c.position },
                onDragEnd = {
                    val dx = akhir.x - mula.x
                    val dy = akhir.y - mula.y
                    if (abs(dx) > ambang && abs(dx) >= abs(dy) * 1.5f) {
                        // Seret ke kanan = hari sebelum; ke kiri = hari selepas.
                        if (dx > 0 && dipilih > awal) vm.pilih(tambahHari(dipilih, -1))
                        else if (dx < 0 && dipilih < hariIni) vm.pilih(tambahHari(dipilih, 1))
                    }
                },
            )
        },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val nampak = susun.filter { dijadualkan(it, dipilih, hijri, uzur) }
        val uzurHari = uzurPada(uzur, dipilih)
        // Pada hari uzur Solat tidak dijadualkan, tetapi kadnya tetap dipaparkan (kelabu). Tanpa amalan
        // Solat (akaun baharu), kad sementara dipaparkan; tiada jalan mencipta Solat pada hari uzur.
        val solatAda = susun.firstOrNull { it.jenis == "solat" }
        val solatSementara = Amalan(id = "solat-uzur", nama = stringResource(R.string.status_solat), jenis = "solat", mula = hariIni, susunan = -1)
        // Semua amalan dipaparkan mengikut susunan; yang tidak dijadualkan hari ini dipudarkan, bukan disembunyikan.
        val papar = listOfNotNull(solatSementara.takeIf { uzurHari != null && solatAda == null }) + susun
        if (nampak.isNotEmpty()) {
            val siapHari = nampak.count { a ->
                val p = nilai(a, log[a.id] ?: emptyMap(), dipilih, dipilih, hariIni, hijri, uzur).petak[dipilih]
                p is Petak.Penuh || p is Petak.Qada
            }
            KadRingkasHari(siapHari, nampak.size)
        }
        // Solat yang dikelabukan bukan sebab mesej "tiada jadual" dipaparkan.
        if (nampak.isEmpty() && uzurHari == null) {
            Text(stringResource(R.string.jejak_tiada_jadual), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (papar.none { it.jenis == "solat" }) {
            ButangUzur(storUzur, hariIni, dipilih, onSembunyi = onSembunyi)
            // Nota tetap dipaparkan walaupun tiada kad Solat (seperti web).
            if (hariSelepasUzur(uzur, dipilih) != null) NotaUzur(onBukaQada)
        }
        papar.forEach { a ->
            val l = log[a.id]?.get(dipilih)
            val ubah = { r: (LogHari?) -> LogHari -> vm.ubah(a.id, dipilih, r) }
            when {
                pudarPada(a, dipilih, hijri, uzur) -> KadPudar(a)
                a.jenis == "solat" -> {
                    KadSolat(
                        a, l, uzurHari?.jenis, masa, kini.takeIf { dipilih == hariIni }, boleh = dipilih >= a.mula || uzurHari != null,
                        kepala = { ButangUzur(storUzur, hariIni, dipilih, kanan = true, onSembunyi = onSembunyi) },
                    ) { w ->
                        // Web `togolSolat`: waktu yang belum masuk hari ini ditolak dengan mesej; hari lepas dibenarkan.
                        if (solatBelumMasuk(w, masa, java.time.Instant.now(), dipilih, hariIni)) {
                            onToast(konteks.getString(R.string.jejak_belum_masuk, konteks.getString(labelWaktuFardu(w))))
                        } else ubah { togolSolat(it, w) }
                    }
                    if (hariSelepasUzur(uzur, dipilih) != null) NotaUzur(onBukaQada)
                }
                a.jenis == "zikir" -> {
                    val idItem = a.item.orEmpty().map { z -> z.id }
                    KadZikir(
                        a, l, hariIni = dipilih == hariIni, sekarang = slotKini.takeIf { dipilih == hariIni },
                        onTogol = { w, id -> ubah { togolZikir(it, w, id, idItem) } },
                        onTulisSlot = { w, ids -> ubah { tulisSlotZikir(it, w.name.lowercase(), ids, idItem) } },
                        onSimpanSenarai = { vm.simpanSenarai(a, it, dipilih) },
                        onBuang = { z -> onBuangZikir(a, z) },
                    )
                }
                adalahQuran(a) -> {
                    val baki = if (dipilih <= hariIni) bakiSebelum(a, log[a.id] ?: emptyMap(), dipilih, hariIni, hijri) else 0
                    val dilunas = (
                        nilai(a, log[a.id] ?: emptyMap(), dipilih, dipilih, hariIni, hijri, uzur).petak[dipilih] as? Petak.Qada
                    )?.dilunas ?: 0
                    KadQuran(
                        a, l, bahasa, baki, dilunas, hariIni = dipilih == hariIni,
                        onUbah = { dlt -> ubah { ubahJumlah(it, dlt) } },
                        onBuka = { p -> bukaPautan(konteks, "https://quran.com/${p.surah}?startingVerse=${p.ayat}") },
                        onSimpanPenanda = { s, y -> vm.simpanPenanda(a.id, s, y) },
                    )
                }
                a.jenis == "jadual" -> KadJadual(a, l, syawal = barisSyawal(a, log[a.id] ?: emptyMap(), dipilih, hijri)) { ubah { togolSelesai(it) } }
                else -> KadSasaran(a, l, bahasa) { dlt -> ubah { ubahJumlah(it, dlt) } }
            }
        }
    }
}

/** Nota pada hari pertama bersih selepas uzur: solat yang waktunya baru bermula masih wajib, dengan pautan ke Qada. */
@Composable
private fun NotaUzur(onBukaQada: () -> Unit) {
    val skema = MaterialTheme.colorScheme
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = skema.onSurfaceVariant)) { append(stringResource(R.string.uzur_nota) + " ") }
            withStyle(SpanStyle(color = skema.primary, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline)) {
                append(stringResource(R.string.uzur_qada_solat))
            }
        },
        style = MaterialTheme.typography.bodySmall,
        // Sasaran sentuh sekurang-kurangnya 48dp; teks di tengah secara menegak.
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onBukaQada)
            .wrapContentHeight(Alignment.CenterVertically),
    )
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
                label.uppercase(Locale.ROOT), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium,
                letterSpacing = 1.2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
            Text("${d.dayOfMonth} ${bulan[d.monthValue - 1]} ${d.year}", style = paparan(24.sp, 30.sp))
        }
        AnakPanah(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.jejak_hari_sebelum), aktif = dipilih > awal) {
            onPilih(tambahHari(dipilih, -1))
        }
        AnakPanah(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.jejak_hari_selepas), aktif = dipilih < hariIni) {
            onPilih(tambahHari(dipilih, 1))
        }
    }
}

/** Anak panah hari (iOS): sasaran 48 (Android), chevron 15, 30% bila tidak boleh ditekan. */
@Composable
internal fun AnakPanah(ikon: androidx.compose.ui.graphics.vector.ImageVector, label: String, aktif: Boolean, onKlik: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(enabled = aktif, role = Role.Button, onClick = onKlik)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(ikon, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (aktif) 1f else 0.3f))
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
            color = MaterialTheme.colorScheme.onSurface,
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
    // Seperti iOS: hari dipilih ditatal ke tengah jalur (hari ini kekal di hujung kanan).
    LaunchedEffect(indeksDipilih) {
        if (indeksDipilih < 0) return@LaunchedEffect
        if (keadaan.layoutInfo.visibleItemsInfo.none { it.index == indeksDipilih }) keadaan.animateScrollToItem(indeksDipilih)
        val item = keadaan.layoutInfo.visibleItemsInfo.firstOrNull { it.index == indeksDipilih } ?: return@LaunchedEffect
        val info = keadaan.layoutInfo
        val tengah = (info.viewportStartOffset + info.viewportEndOffset) / 2
        keadaan.animateScrollBy((item.offset + item.size / 2 - tengah).toFloat())
    }
    val locale = Locale.forLanguageTag(bahasa)
    LazyRow(state = keadaan, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(hari, key = { it }) { s ->
            val d = LocalDate.parse(s)
            val k = ringkas[s]
            val pilih = s == dipilih
            val teks = if (pilih) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            // Bentuk membawa status, bukan warna sahaja: tanda semak (penuh), cincin (separuh), titik (tiada).
            val penuh = k != null && k >= 1.0
            val separuh = k != null && k > 0 && k < 1.0
            val titik = when {
                pilih -> teks
                penuh || separuh -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            }
            val keadaanHari = when {
                k == null -> null
                penuh -> stringResource(R.string.jejak_hari_penuh)
                separuh -> stringResource(R.string.jejak_hari_separuh)
                else -> stringResource(R.string.jejak_hari_tiada)
            }
            val label = stringResource(R.string.jejak_hari, "${d.dayOfMonth}/${d.monthValue}") +
                (keadaanHari?.let { ", $it" } ?: "")
            Column(
                // Lebar minimum sama supaya "1" dan "26" sama besar.
                Modifier.width(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (pilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onPilih(s) }
                    .padding(vertical = 8.dp)
                    .semantics { contentDescription = label; selected = pilih },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    d.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pilih) teks else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    d.dayOfMonth.toString(), color = teks, style = MaterialTheme.typography.titleSmall.merge(TABULAR),
                    fontWeight = if (s == hariIni) FontWeight.Bold else FontWeight.Medium,
                )
                Box(Modifier.size(10.dp), contentAlignment = Alignment.Center) {
                    when {
                        k == null -> {}
                        penuh -> Icon(Icons.Filled.Check, null, Modifier.size(10.dp), tint = titik)
                        separuh -> Box(Modifier.size(7.dp).border(1.5.dp, titik, CircleShape))
                        else -> Box(Modifier.size(4.dp).background(titik, CircleShape))
                    }
                }
            }
        }
    }
}
