package app.marisolat.hariini

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.VerifiedUser
import app.marisolat.ui.ButangPil
import app.marisolat.ui.ketikLuas
import app.marisolat.ui.LembaranKaca
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.amalan.SLOT
import app.marisolat.amalan.unitPapar
import app.marisolat.amalan.Uzur
import app.marisolat.amalan.uzurPada
import app.marisolat.solat.Fasa
import app.marisolat.solat.MYT
import app.marisolat.solat.Seterusnya
import app.marisolat.solat.Waktu
import app.marisolat.solat.WaktuHari
import app.marisolat.solat.fasaPada
import app.marisolat.solat.formatBakiRingkas
import app.marisolat.solat.formatJamMinit
import app.marisolat.solat.kategoriSemasa
import app.marisolat.solat.sepertigaMalam
import app.marisolat.solat.seterusnya
import app.marisolat.tetapan.PilihZonDialog
import app.marisolat.tetapan.Tetapan
import app.marisolat.ui.CipIkon
import app.marisolat.ui.Kad
import app.marisolat.ui.PilSegmen
import app.marisolat.ui.TajukBahagian
import app.marisolat.ui.bayangKad
import app.marisolat.ui.bukaPautan
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.TABULAR
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.tema.warnaWaktu
import app.marisolat.ui.tema.warnaWaktuLembut
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val FORMAT_JAM: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(MYT)

/** "5:53 AM", dalam MYT. */
fun formatJam(i: Instant): String = FORMAT_JAM.format(i)

/** Langit mengikut fasa hari (HeroLangit web): ilustrasi, jadi warnanya tetap dan bukan token tema. */
private fun langit(f: Fasa): Array<Pair<Float, Color>> {
    val (a, b, c, tengah) = when (f) {
        Fasa.MALAM -> listOf(0xFF1E1B4B, 0xFF3B2A7A, 0xFF6D3F9A, 55L)
        Fasa.FAJAR -> listOf(0xFF2E2A6E, 0xFF6B4FA0, 0xFFD987A8, 55L)
        Fasa.SUBUH -> listOf(0xFF4F5BD5, 0xFFA77FD0, 0xFFF6A8B8, 50L)
        Fasa.SYURUK -> listOf(0xFF4B8DE8, 0xFF9FB7E6, 0xFFFFD27A, 50L)
        Fasa.SIANG -> listOf(0xFF2F7BE0, 0xFF8FA9B8, 0xFFF2C94C, 55L)
        Fasa.PETANG -> listOf(0xFF3A7BD5, 0xFFB0A48A, 0xFFF5B041, 55L)
        Fasa.MAGHRIB -> listOf(0xFF5B3FA8, 0xFFE0607E, 0xFFFFAD66, 55L)
    }
    return arrayOf(0f to Color(a), tengah / 100f to Color(b), 1f to Color(c))
}

/** `linear-gradient(160deg, ...)` CSS, dilukis pada saiz sebenar. */
private fun Modifier.kecerunan160(henti: Array<Pair<Float, Color>>) = drawBehind {
    val t = Math.toRadians(160.0)
    val arah = Offset(sin(t).toFloat(), -cos(t).toFloat())
    val panjang = abs(size.width * sin(t)).toFloat() + abs(size.height * cos(t)).toFloat()
    val c = center
    drawRect(Brush.linearGradient(*henti, start = c - arah * (panjang / 2), end = c + arah * (panjang / 2)))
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

private fun waktuSlot(s: String) = Waktu.valueOf(s.uppercase())

/** Lokasi diminta secara automatik sekali sahaja bagi setiap proses (buka pertama tanpa zon). */
private var mintaLokasiPertama = false

@Composable
fun HariIniSkrin(
    bahasa: String, onBukaJejak: () -> Unit, onBukaTetapan: () -> Unit, onBukaPeringatan: () -> Unit,
    onBukaKategori: () -> Unit, onBukaSepertiga: () -> Unit, onBukaIstighfar: (Long) -> Unit,
    onBukaPrivasi: () -> Unit,
) {
    val konteks = LocalContext.current
    val bekas = (konteks.applicationContext as MariSolatApp).container
    val vm: HariIniViewModel = viewModel(factory = HariIniViewModel.Kilang(bekas))

    val tetapan by vm.tetapan.collectAsState(initial = null)
    val versi by vm.versi.collectAsState()
    val disegarkan by vm.disegarkan.collectAsState()
    val mengesan by vm.mengesan.collectAsState()
    val ralat by vm.ralatLokasi.collectAsState()
    val pengguna by vm.akaun.pengguna.collectAsState()
    val senaraiUzur by bekas.uzur.senarai.collectAsState()
    val tunjukPrivasi by vm.tunjukPrivasi.collectAsState(initial = false)

    LifecycleResumeEffect(Unit) {
        vm.disambung(konteks)
        onPauseOrDispose { }
    }

    var offset by remember { mutableIntStateOf(0) } // -1 semalam, 0 hari ini, 1 esok
    var kini by remember { mutableStateOf(Instant.now()) }
    // Seluruh pengiraan "hari ini" dalam MYT, bukan zon peranti.
    LaunchedEffect(offset) {
        // Detik pada sempadan saat supaya kiraan detik tidak melangkau.
        while (true) {
            kini = Instant.now()
            delay(1000 - kini.toEpochMilli() % 1000)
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
    // Buka pertama tanpa zon: minta lokasi sekali dan kesan zon, seperti web (app/page.tsx). Jika
    // izin sudah ada, disambung() sudah mengesan zon; hanya izin yang perlu diminta di sini.
    LaunchedEffect(zon == null) {
        if (zon == null && !mintaLokasiPertama) {
            mintaLokasiPertama = true
            if (!app.marisolat.lokasi.adaIzinLokasi(konteks)) minta.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
    // Paling banyak satu kad yang meminta sesuatu (DESIGN.md §11): prompt zon, kemudian notis
    // privasi, kemudian log masuk. Yang pertama berkenaan sahaja dipaparkan.
    val privasi = zon != null && tunjukPrivasi

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala()).padding(start = 16.dp, end = 16.dp, top = ruangAtas(), bottom = ruangBawah()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (privasi) {
            NotisPrivasi(
                onBaca = { vm.tandaPrivasiDilihat(); onBukaPrivasi() },
                onTutup = { vm.tandaPrivasiDilihat() },
            )
        }
        if (zon == null) {
            PromptZon(mengesan, ralat, kesanLokasi, { dialogZon = true })
        } else {
            val tarikh = hariIni.plusDays(offset.toLong())
            // Muatan disimpan bersama kuncinya: selepas hari ditukar, rangka dipaparkan sehingga
            // data hari baharu tiba, bukan data hari lama di bawah pil baharu.
            val kunci = "$zon|$tarikh"
            val muatan by produceState<Pair<String, Muatan>?>(null, zon, tarikh, versi, disegarkan) {
                vm.muatan(zon, tarikh).collect { value = kunci to it }
            }
            val m = muatan?.takeIf { it.first == kunci }?.second
            // Status hari ini didengar sebaik zon diketahui, bukan selepas muatan tiba.
            val uid = pengguna?.uid
            val tarikhStr = hariIni.toString()
            // Hari uzur: tiada cincin dan tiada solat ditanda siap di langit; lencana kelabu di bawah.
            val uzurHariIni = if (uid == null) null else uzurPada(senaraiUzur, tarikhStr)
            val status by remember(uid, tarikhStr) {
                if (uid == null) kotlinx.coroutines.flow.flowOf(null) else vm.status(uid, tarikhStr)
            }.collectAsState(initial = null)
            PilSegmen(
                listOf(-1 to stringResource(R.string.hari_semalam), 0 to stringResource(R.string.hari_ini), 1 to stringResource(R.string.hari_esok)),
                terpilih = offset,
                padatMenegak = 6.dp,
            ) { offset = it }
            if (m?.hari == null) {
                if (m != null) GagalMuat(onCubaLagi = { vm.disambung(konteks) })
                else RangkaMuat(status = if (offset != 0) null else if (uid != null) true else if (!privasi) false else null)
            } else {
                val hari = m.hari
                val sterus = if (offset == 0) seterusnya(hari, m.esok, kini) else null
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KadLangit(
                        hari, offset, sterus, kini, t, bahasa,
                        semalam = m.semalam, esok = m.esok,
                        ditunai = if (offset == 0 && uzurHariIni == null) status?.solat.orEmpty() else emptySet(),
                        // Cincin kemajuan: hanya bila log masuk dan hari ini; kiraan sama seperti "Solat x/5".
                        cincin = if (offset == 0 && uid != null && uzurHariIni == null) status?.solat?.size else null,
                        onCincin = onBukaJejak,
                        onTukar = onBukaTetapan,
                        onBukaKategori = onBukaKategori,
                        onBukaSepertiga = onBukaSepertiga,
                    )
                    BarisTarikh(hari)
                }
                // Waktu seterusnya disorot pada hari ia berlaku: hari ini, atau Subuh pada tab Esok
                // selepas Isyak (seperti web).
                val subuhEsok = offset == 1 && m.semalam?.let { seterusnya(it, hari, kini).esok } == true
                val sorot = if (offset == 0) sterus?.takeIf { !it.esok }?.waktu else if (subuhEsok) Waktu.SUBUH else null
                RelWaktu(hari, sorot, if (offset == 0) kini else null)
                if (offset == 0) {
                    val s = status
                    when {
                        uid == null -> if (!privasi) StatusMasuk(onBukaJejak)
                        s != null -> StatusHariIni(s, hari, kini, bahasa, uzurHariIni, onBukaJejak)
                    }
                }
            }
            // Nafas Istighfar dan peringatan hari ini (web: hari ini sahaja): tidak bergantung
            // pada waktu solat, jadi ia dipapar semasa memuat juga, tetapi tidak di atas ralat.
            if (offset == 0 && !(m != null && m.hari == null)) {
                // Nafas Istighfar (web: sebelum peringatan, hari ini sahaja).
                app.marisolat.tasbih.BahagianIstighfar(onBuka = onBukaIstighfar, modifier = Modifier.padding(top = 24.dp))
                app.marisolat.peringatan.PeringatanHariIni(
                    hariIni, bahasa, onLihatSemua = onBukaPeringatan, modifier = Modifier.padding(top = 24.dp),
                )
            }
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

/**
 * Dasar privasi berubah (NotisPrivasi web): bukan pintu, hanya memberitahu dan menawarkan bacaan.
 * Kad dalam halaman, bukan timbul: Kad biasa tanpa kaca (DESIGN.md §7), butang Baca bergaris.
 */
@Composable
private fun NotisPrivasi(onBaca: () -> Unit, onTutup: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Kad(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(end = 32.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CipIkon(Icons.Outlined.VerifiedUser, 0)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.privasi_tajuk), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.privasi_ringkasan),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ButangPil(stringResource(R.string.privasi_baca), utama = false, onClick = onBaca)
                }
            }
        }
        val label = stringResource(R.string.privasi_tutup)
        Box(
            Modifier.align(Alignment.TopEnd).padding(4.dp).size(48.dp).clip(CircleShape)
                .clickable(role = Role.Button, onClick = onTutup)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Close, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Rangka semasa memuat: mencerminkan susun atur sebenar (RangkaMuat web). [status]: rangka
 * Status hari ini (true = kad tiga baris bila log masuk, false = kad log masuk, null = tiada).
 */
@Composable
private fun RangkaMuat(status: Boolean?) {
    val rangka = MaterialTheme.colorScheme.surfaceVariant
    // Kad langit (tinggi sebenar ~265-297dp bergantung pada cip), kemudian cip tarikh.
    val labelMemuat = stringResource(R.string.hari_memuat)
    Box(
        Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(28.dp)).background(rangka.copy(alpha = 0.6f))
            .semantics { contentDescription = labelMemuat },
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) {
            Row(
                Modifier.weight(1f).height(36.dp).clip(CircleShape).background(rangka.copy(alpha = 0.6f)).padding(start = 6.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(rangka))
                Box(Modifier.size(80.dp, 14.dp).clip(CircleShape).background(rangka))
            }
        }
    }
    Kad(Modifier.fillMaxWidth(), padding = 8.dp) {
        repeat(2) {
            Row(Modifier.fillMaxWidth()) {
                repeat(4) {
                    Column(
                        Modifier.weight(1f).padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(48.dp, 14.dp).clip(CircleShape).background(rangka))
                        Box(Modifier.size(64.dp, 16.dp).clip(CircleShape).background(rangka))
                    }
                }
            }
        }
    }
    if (status != null) RangkaStatus(status, rangka)
}

/** Rangka Status hari ini (web: app/page.tsx, bahagian "Status hari ini" dalam rangka). */
@Composable
private fun RangkaStatus(logMasuk: Boolean, rangka: Color) {
    val garis = @Composable { lebar: androidx.compose.ui.unit.Dp, tinggi: androidx.compose.ui.unit.Dp ->
        Box(Modifier.size(lebar, tinggi).clip(CircleShape).background(rangka))
    }
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(rangka))
            Box(Modifier.size(128.dp, 20.dp).clip(CircleShape).background(rangka))
        }
        if (logMasuk) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Kad(Modifier.fillMaxWidth()) {
                    // Solat: label, x/5 dan lima lencana.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { garis(48.dp, 16.dp); garis(28.dp, 14.dp) }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(5) { Box(Modifier.weight(1f).height(22.dp).clip(CircleShape).background(rangka)) }
                    }
                    Box(Modifier.fillMaxWidth().padding(vertical = 14.dp).height(1.dp).background(app.marisolat.ui.warnaPembahagi()))
                    // Zikir: label, x/5 dan lima bar.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { garis(128.dp, 16.dp); garis(28.dp, 14.dp) }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(5) { Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(rangka)) }
                    }
                    Box(Modifier.fillMaxWidth().padding(vertical = 14.dp).height(1.dp).background(app.marisolat.ui.warnaPembahagi()))
                    // Al-Quran: label dan bacaan.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { garis(64.dp, 16.dp); garis(80.dp, 14.dp) }
                }
                garis(176.dp, 14.dp)
            }
        } else {
            Kad(Modifier.fillMaxWidth()) {
                Box(Modifier.widthIn(max = 288.dp).fillMaxWidth().height(14.dp).clip(CircleShape).background(rangka))
                Box(Modifier.padding(top = 12.dp).size(96.dp, 14.dp).clip(CircleShape).background(rangka))
            }
        }
    }
}

@Composable
private fun GagalMuat(onCubaLagi: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.data_gagal_tajuk), style = paparan(36.sp, 40.sp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(
            stringResource(R.string.data_gagal_isi),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.widthIn(max = 384.dp),
        )
        ButangPil(stringResource(R.string.data_cuba_lagi), onClick = onCubaLagi)
    }
}

/** Tiada zon (TiadaZon web): tajuk paparan di tengah, butang utama dan butang hantu. */
@Composable
private fun PromptZon(mengesan: Boolean, ralat: RalatLokasi?, onKesan: () -> Unit, onPilih: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.zon_tiada_tajuk), style = paparan(36.sp, 40.sp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(
            stringResource(R.string.zon_tiada_isi),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.widthIn(max = 384.dp),
        )
        when (ralat) {
            RalatLokasi.DITOLAK -> Text(stringResource(R.string.zon_ditolak), color = MaterialTheme.colorScheme.error, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            RalatLokasi.GAGAL -> Text(stringResource(R.string.zon_gagal_kesan), color = MaterialTheme.colorScheme.error, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            RalatLokasi.TIADA_ZON -> Text(stringResource(R.string.zon_tiada_dijumpai), color = MaterialTheme.colorScheme.error, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            null -> {}
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ButangPil(stringResource(if (mengesan) R.string.zon_kesan_sedang else R.string.zon_kesan), enabled = !mengesan, onClick = onKesan)
            ButangPil(stringResource(R.string.zon_pilih), utama = false, onClick = onPilih)
        }
    }
}

@Composable
private fun teksTarikh(h: WaktuHari): Pair<String, String> {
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

/** Kad langit (HeroLangit web): tajuk kiraan detik, baris zon, cip kategori dan ⅓ malam, dan lengkung matahari. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KadLangit(
    hari: WaktuHari, offset: Int, sterus: Seterusnya?, kini: Instant, t: Tetapan, bahasa: String,
    semalam: WaktuHari?, esok: WaktuHari?, ditunai: Set<String>,
    cincin: Int?, onCincin: () -> Unit,
    onTukar: () -> Unit, onBukaKategori: () -> Unit, onBukaSepertiga: () -> Unit,
) {
    val fasa = when (offset) {
        -1 -> Fasa.MAGHRIB
        1 -> Fasa.SYURUK
        else -> fasaPada(hari, kini)
    }
    val (masihi, hijri) = teksTarikh(hari)
    val namaHari = stringArrayResource(R.array.nama_hari)[hari.tarikh.dayOfWeek.value % 7]
    val statik = offset != 0 || sterus == null
    val bentuk = RoundedCornerShape(28.dp)
    val tajukGaya = TextStyle(
        fontSize = 28.sp, lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.025).em, fontFeatureSettings = "tnum", color = Color.White,
    )
    val lembut = Color.White.copy(alpha = 0.9f)
    // Tajuk dengan cincin kemajuan di penjuru kanan atas; tajuk membalut di sebelahnya.
    @Composable fun Tajuk(teks: String) {
        Row(verticalAlignment = Alignment.Top) {
            Text(teks, style = tajukGaya, modifier = Modifier.weight(1f))
            if (cincin != null) CincinSolat(cincin, onCincin, Modifier.padding(start = 12.dp))
        }
    }
    Column(
        Modifier.fillMaxWidth().bayangKad(bentuk).clip(bentuk).kecerunan160(langit(fasa)).padding(16.dp),
    ) {
        when {
            offset != 0 -> {
                Text(stringResource(if (offset < 0) R.string.hari_semalam else R.string.hari_esok), style = tajukGaya)
                Text(
                    stringResource(R.string.langit_keterangan, namaHari, masihi, hijri),
                    color = lembut, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp),
                )
            }
            sterus == null -> Tajuk(stringResource(R.string.langit_selesai))
            else -> {
                val nama = stringResource(labelWaktu(sterus.waktu))
                Tajuk(stringResource(R.string.langit_dalam, nama, formatBakiRingkas(Duration.between(kini, sterus.masa), stringResource(R.string.unit_jam), stringResource(R.string.baki_sekejap))))
                FlowRow(
                    Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    val gaya = MaterialTheme.typography.bodyMedium.merge(TABULAR)
                    Text(stringResource(R.string.langit_pada, formatJam(sterus.masa)), color = lembut, style = gaya)
                    t.namaZon?.let {
                        Text("·", color = lembut, style = gaya)
                        Text(it, color = lembut, style = gaya, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 130.dp))
                    }
                    Text("·", color = lembut, style = gaya)
                    Text(
                        stringResource(R.string.langit_tukar), color = lembut, style = gaya,
                        textDecoration = TextDecoration.Underline, modifier = Modifier.ketikLuas(onClick = onTukar),
                    )
                }
                val kategori = remember(hari, semalam, esok, kini.epochSecond / 30) { kategoriSemasa(hari, kini, semalam, esok) }
                val malam = remember(hari, semalam, esok, kini.epochSecond / 60) { sepertigaMalam(hari, kini, semalam, esok) }
                run {
                    FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        kategori?.let { (k, tamat) ->
                            CipLangit(onClick = onBukaKategori) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                                Text(k.nama, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "· " + stringResource(R.string.langit_bertukar, formatJamMinit(Duration.between(kini, tamat), stringResource(R.string.unit_jam))),
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                        }
                        malam.let { j ->
                            val label = stringResource(R.string.langit_sepertiga_label, formatJam(j.dari), formatJam(j.subuh))
                            CipLangit(onClick = onBukaSepertiga, modifier = Modifier.semantics { contentDescription = label }) {
                                Icon(Icons.Outlined.DarkMode, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Text(stringResource(R.string.langit_sepertiga), fontWeight = FontWeight.SemiBold)
                                Text(formatJam(j.dari), color = Color.White.copy(alpha = 0.9f), style = androidx.compose.material3.LocalTextStyle.current.merge(TABULAR))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(if (statik) 28.dp else 4.dp))
        Lengkung(hari, kini, statik = statik, nampakMatahari = !statik && sterus?.esok == false, ditunai = ditunai)
    }
}

/** Cincin kemajuan solat hari ini (44dp, garisan 4dp); ketik untuk ke Jejak Ibadah. */
@Composable
private fun CincinSolat(kiraan: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val jumlah = SLOT.size
    val label = stringResource(R.string.langit_cincin, kiraan, jumlah)
    Box(
        // Bulatan 44: kawasan sentuh dilanjutkan ke 48 tanpa mengubah susun atur.
        modifier.ketikLuas(menegak = 2.dp, mendatar = 2.dp, onClick = onClick)
            .semantics { contentDescription = label }
            .size(44.dp)
            .drawBehind {
                val g = 4.dp.toPx()
                val tl = Offset(g / 2, g / 2)
                val uk = Size(size.width - g, size.height - g)
                drawArc(Color.White.copy(alpha = 0.25f), 0f, 360f, false, tl, uk, style = Stroke(g))
                val nisbah = (kiraan.toFloat() / jumlah).coerceIn(0f, 1f)
                if (nisbah > 0f) {
                    drawArc(Color.White, -90f, 360f * nisbah, false, tl, uk, style = Stroke(g, cap = StrokeCap.Round))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$kiraan/$jumlah",
            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun CipLangit(onClick: () -> Unit, modifier: Modifier = Modifier, isi: @Composable () -> Unit) {
    Row(
        // Cip setinggi 28: kawasan sentuh dilanjutkan ke 48 tanpa mengubah susun atur.
        modifier.ketikLuas(menegak = 10.dp, mendatar = 0.dp, onClick = onClick)
            .clip(CircleShape).background(Color.White.copy(alpha = 0.25f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides Color.White,
            androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.bodySmall.copy(color = Color.White),
        ) { isi() }
    }
}

private const val LW = 340f
private const val LH = 128f
private const val UFUK = 78f
private const val AMP = 52f
private const val PAD = 18f

/**
 * Perjalanan matahari hari ini (lengkung web): ketinggian dimodelkan sebagai sinus yang naik
 * pada Syuruk dan terbenam pada Maghrib, dengan lima waktu fardu ditanda di atasnya.
 * Dilukis secara natif dengan geometri yang sama (kotak 340 x 128).
 */
@Composable
private fun Lengkung(hari: WaktuHari, kini: Instant, statik: Boolean, nampakMatahari: Boolean, ditunai: Set<String>) {
    val ukur = rememberTextMeasurer()
    val label = SLOT.associateWith { stringResource(labelWaktu(waktuSlot(it))) }
    val warna = SLOT.associateWith { warnaWaktu(waktuSlot(it)) }
    val ketumpatan = LocalDensity.current
    Canvas(Modifier.fillMaxWidth().aspectRatio(LW / LH)) {
        val s = size.width / LW
        fun ms(w: Waktu) = hari.pada(w).toEpochMilli().toDouble()
        val syuruk = ms(Waktu.SYURUK)
        val maghrib = ms(Waktu.MAGHRIB)
        val mula = ms(Waktu.SUBUH) - 90 * 60_000
        val tamat = ms(Waktu.ISYAK) + 90 * 60_000
        fun x(m: Double) = ((PAD + (m - mula) / (tamat - mula) * (LW - PAD * 2)) * s).toFloat()
        fun y(m: Double) = ((UFUK - AMP * sin(PI * (m - syuruk) / (maghrib - syuruk))) * s).toFloat()

        val laluan = Path()
        for (i in 0..90) {
            val m = mula + (tamat - mula) * i / 90
            if (i == 0) laluan.moveTo(x(m), y(m)) else laluan.lineTo(x(m), y(m))
        }
        val ufuk = UFUK * s
        drawLine(Color.White.copy(alpha = 0.45f), Offset((PAD - 6) * s, ufuk), Offset((LW - PAD + 6) * s, ufuk), strokeWidth = 1 * s)
        clipRect(bottom = ufuk) {
            drawPath(laluan, Color.White, style = Stroke(width = 3 * s, cap = StrokeCap.Round))
        }
        clipRect(top = ufuk, bottom = size.height * 2) {
            drawPath(
                laluan, Color.White.copy(alpha = 0.6f),
                style = Stroke(width = 2 * s, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * s, 5 * s))),
            )
        }

        val k = kini.toEpochMilli().toDouble()
        if (nampakMatahari && k in mula..tamat) {
            val p = Offset(x(k), y(k))
            if (k > syuruk && k < maghrib) {
                drawCircle(Brush.radialGradient(listOf(Color(0xB3FFE27A), Color(0x00FFE27A)), center = p, radius = 18 * s), 18 * s, p)
                drawCircle(Color(0xFFFFE27A), 7.5f * s, p)
            } else {
                val bulan = Path().apply { addOval(Rect(p, 8 * s)) }
                val potong = Path().apply { addOval(Rect(Offset(p.x + 3.4f * s, p.y - 2.6f * s), 6.2f * s)) }
                drawPath(Path.combine(PathOperation.Difference, bulan, potong), Color.White)
            }
        }

        val gayaLabel = TextStyle(
            color = Color.White, fontWeight = FontWeight.Bold,
            fontSize = with(ketumpatan) { (11 * s).toSp() },
            shadow = Shadow(Color(0x33000000), blurRadius = 2f),
        )
        SLOT.forEach { sl ->
            val w = waktuSlot(sl)
            val m = ms(w)
            val c = Offset(x(m), y(m))
            val atas = w == Waktu.MAGHRIB || (w != Waktu.ISYAK && c.y <= ufuk)
            val sudah = sl in ditunai
            val masuk = m <= k
            val isi = when {
                sudah -> warna.getValue(sl)
                statik -> Color(0x2EFFFFFF)
                masuk -> Color(0x40FFFFFF)
                else -> Color(0x14FFFFFF)
            }
            drawCircle(isi, 8 * s, c)
            drawCircle(Color.White, 8 * s, c, style = Stroke(2 * s))
            if (sudah) {
                val tanda = Path().apply {
                    moveTo(c.x - 3.4f * s, c.y)
                    relativeLineTo(2.4f * s, 2.4f * s)
                    relativeLineTo(4.4f * s, -4.8f * s)
                }
                drawPath(tanda, Color.White, style = Stroke(2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val ukuran = ukur.measure(label.getValue(sl), gayaLabel)
            // SVG: garis dasar pada cy-13 (atas) atau cy+21 (bawah).
            val dasar = if (atas) c.y - 13 * s else c.y + 21 * s
            drawText(ukuran, topLeft = Offset(c.x - ukuran.size.width / 2f, dasar - ukuran.firstBaseline))
        }
    }
}

/**
 * Tarikh Masihi dan Hijri: dua lajur sama lebar (web: BarisTarikh). Kedua-dua pil sentiasa guna
 * langkah yang sama, iaitu langkah pertama yang muat untuk KEDUANYA (diukur):
 * 0 penuh + cip, 1 Masihi pendek + cip, 2 pendek tanpa cip, 3 pendek tanpa cip 13sp.
 */
@Composable
private fun BarisTarikh(hari: WaktuHari) {
    val (masihi, hijri) = teksTarikh(hari)
    val bulanPendek = stringArrayResource(R.array.nama_bulan_pendek)
    val d = hari.tarikh
    val masihiPendek = "${d.dayOfMonth} ${bulanPendek[d.monthValue - 1]} ${d.year}"
    val labelMasihi = stringResource(R.string.label_masihi)
    val labelHijri = stringResource(R.string.label_hijri)
    val pengukur = rememberTextMeasurer()
    val gaya = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val lajur = (maxWidth - 12.dp) / 2
        val langkah = with(LocalDensity.current) {
            val lebar = lajur.toPx()
            fun w(t: String, g: TextStyle) = pengukur.measure(t, g, maxLines = 1, softWrap = false).size.width.toFloat()
            // Dengan cip: 6 + 12 padding, cip 24, jarak 6 (48dp). Tanpa cip: 12 + 12 (24dp).
            val dgCip = 48.dp.toPx()
            val tanpa = 24.dp.toPx()
            fun perlu(penuh: String, pendek: String) = when {
                w(penuh, gaya) <= lebar - dgCip -> 0
                w(pendek, gaya) <= lebar - dgCip -> 1
                w(pendek, gaya) <= lebar - tanpa -> 2
                else -> 3
            }
            maxOf(perlu(masihi, masihiPendek), perlu(hijri, hijri))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CipTarikh(Icons.Outlined.CalendarMonth, 5, labelMasihi, masihi, if (langkah == 0) masihi else masihiPendek, langkah, Modifier.weight(1f))
            CipTarikh(Icons.Outlined.NightsStay, 0, labelHijri, hijri, hijri, langkah, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CipTarikh(ikon: ImageVector, i: Int, label: String, penuh: String, nilai: String, langkah: Int, modifier: Modifier) {
    val p = LocalPalet.current
    Row(
        modifier.bayangKad(CircleShape).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(
                start = if (langkah <= 1) 6.dp else 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp,
            )
            .heightIn(min = 24.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$label: $penuh" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (langkah <= 1) CipIkon(ikon, p.w[i], p.lembut[i], saiz = 24.dp, saizIkon = 14.dp)
        Text(
            nilai,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = if (langkah >= 3) 13.sp else MaterialTheme.typography.bodyMedium.fontSize),
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Grid lapan waktu (RelWaktu web): satu kad, empat lajur. Setiap waktu ada titik warnanya,
 * waktu seterusnya diisi rona lembut yang sama dan waktu yang berlalu dimalapkan.
 */
@Composable
private fun RelWaktu(hari: WaktuHari, seterusnya: Waktu?, kini: Instant?) {
    var dhuha by remember { mutableStateOf(false) }
    Kad(Modifier.fillMaxWidth(), padding = 8.dp, jarak = 4.dp) {
        Waktu.entries.chunked(4).forEach { baris ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                baris.forEach { w ->
                    val warna = warnaWaktu(w)
                    val akanDatang = w == seterusnya
                    val berlalu = kini != null && !akanDatang && hari.pada(w) < kini.minusSeconds(kini.epochSecond % 60)
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                            .background(if (akanDatang) warnaWaktuLembut(w) else Color.Transparent)
                            .then(
                                if (w == Waktu.DHUHA) Modifier.clickable(
                                    onClickLabel = stringResource(R.string.dhuha_tajuk),
                                    role = androidx.compose.ui.semantics.Role.Button,
                                ) { dhuha = true } else Modifier,
                            )
                            .padding(horizontal = 4.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(warna.copy(alpha = if (berlalu) 0.4f else 1f)))
                            Text(
                                stringResource(labelWaktu(w)),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (akanDatang) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (akanDatang) warna else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            if (w == Waktu.DHUHA) {
                                // Di atas rona waktu (akan datang), ikon memakai warna waktu itu, bukan kelabu.
                                Icon(
                                    Icons.Outlined.Info, null, Modifier.size(10.dp),
                                    tint = if (akanDatang) warna else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                )
                            }
                        }
                        Text(
                            formatJam(hari.pada(w)),
                            style = MaterialTheme.typography.bodyMedium.merge(TABULAR),
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                akanDatang -> warna
                                berlalu -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1, softWrap = false,
                        )
                    }
                }
            }
        }
    }
    if (dhuha) KiraanDhuha(hari) { dhuha = false }
}

/** Cara dhuha dikira (KiraanDhuha web), dalam helaian kaca seperti iOS. */
@Composable
private fun KiraanDhuha(hari: WaktuHari, onTutup: () -> Unit) {
    val subuh = formatJam(hari.pada(Waktu.SUBUH))
    val syuruk = formatJam(hari.pada(Waktu.SYURUK))
    val minit = { i: Instant -> i.epochSecond / 60 }
    val beza = (minit(hari.pada(Waktu.SYURUK)) - minit(hari.pada(Waktu.SUBUH))).toInt()
    val pertiga = (beza / 3.0).roundToInt()
    val mono = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
    val redup = MaterialTheme.colorScheme.onSurfaceVariant
    LembaranKaca(onTutup) { tutup ->
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    stringResource(R.string.dhuha_tajuk), style = paparan(24.sp, 30.sp),
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                val label = stringResource(R.string.privasi_tutup)
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { tutup { } }
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Close, null, Modifier.size(14.dp), tint = redup)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.dhuha_kenapa), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.dhuha_kenapa_isi), style = MaterialTheme.typography.bodyMedium, color = redup)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.dhuha_kiraan), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Dhuha = Syuruk + ⅓ × (Syuruk − Subuh)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp, vertical = 12.dp),
                )
                val n1 = pluralStringResource(R.plurals.dhuha_minit, beza, beza)
                val n2 = pluralStringResource(R.plurals.dhuha_minit, pertiga, pertiga)
                listOf(
                    "= $syuruk + ⅓ × ($syuruk − $subuh)",
                    "= $syuruk + ⅓ × $n1",
                    "= $syuruk + $n2",
                ).forEach { Text(it, style = mono, color = redup) }
                Text("= ${formatJam(hari.pada(Waktu.DHUHA))}", style = mono, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            }
            Text(stringResource(R.string.dhuha_kaedah_lain), style = MaterialTheme.typography.bodyMedium, color = redup)
        }
    }
}

/** Belum log masuk: kad pendek dengan pautan ke Jejak Ibadah (StatusHariIni web). */
@Composable
private fun StatusMasuk(onBuka: () -> Unit) {
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TajukBahagian(Icons.Outlined.Checklist, stringResource(R.string.status_tajuk))
        Kad(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.status_log_masuk), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PautanAnak(stringResource(R.string.status_mula), Modifier.padding(top = 12.dp), onBuka)
        }
    }
}

@Composable
private fun PautanAnak(teks: String, modifier: Modifier = Modifier, onKlik: () -> Unit) {
    Row(
        modifier.ketikLuas(onClick = onKlik),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(teks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
    }
}

/** Waktu fardu yang sedang berjalan, untuk ditonjolkan. */
private fun slotSemasa(h: WaktuHari, kini: Instant): String? = when {
    kini >= h.pada(Waktu.ISYAK) -> "isyak"
    kini >= h.pada(Waktu.MAGHRIB) -> "maghrib"
    kini >= h.pada(Waktu.ASAR) -> "asar"
    kini >= h.pada(Waktu.ZOHOR) -> "zohor"
    kini >= h.pada(Waktu.SUBUH) && kini < h.pada(Waktu.SYURUK) -> "subuh"
    else -> null
}

/** Ringkasan baca sahaja (StatusHariIni web): lencana solat, segmen zikir dan bacaan Al-Quran. */
@Composable
private fun StatusHariIni(s: StatusIbadah, hari: WaktuHari, kini: Instant, bahasa: String, uzur: Uzur?, onBuka: () -> Unit) {
    val konteks = LocalContext.current
    // Uzur hari ini: lencana solat kelabu, tiada tanda semak atau sorotan waktu semasa.
    val semasa = if (uzur == null) slotSemasa(hari, kini) else null
    val sempadan = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TajukBahagian(Icons.Outlined.Checklist, stringResource(R.string.status_tajuk))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Kad(Modifier.fillMaxWidth()) {
            val kananSolat = if (uzur == null) "${s.solat.size}/${SLOT.size}"
            else stringResource(if (uzur.jenis == "haid") R.string.uzur_label_haid else R.string.uzur_label_nifas)
            BarisStatus(stringResource(R.string.status_solat), null, kananSolat, pertama = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SLOT.forEach { sl ->
                        val w = waktuSlot(sl)
                        val sudah = uzur == null && sl in s.solat
                        val warna = warnaWaktu(w)
                        val kini_ = semasa == sl && !sudah
                        Box(
                            Modifier.weight(1f).alpha(if (uzur != null) 0.55f else 1f).clip(CircleShape)
                                .background(if (sudah) warnaWaktuLembut(w) else Color.Transparent)
                                .drawBehind {
                                    if (!sudah) {
                                        val r = size.height / 2
                                        drawRoundRect(
                                            if (kini_) warna else sempadan,
                                            topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                                            size = Size(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                                            style = Stroke(
                                                1.dp.toPx(),
                                                pathEffect = if (kini_) null else PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                                            ),
                                        )
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Tanda semak bersama warna supaya status tidak bergantung pada warna sahaja.
                            val nama = stringResource(labelWaktu(w))
                            val selesai = stringResource(R.string.jejak_selesai)
                            Row(
                                Modifier.semantics(mergeDescendants = true) {
                                    contentDescription = if (sudah) "$nama, $selesai" else nama
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (sudah) Icon(Icons.Filled.Check, null, Modifier.size(10.dp), tint = warna)
                                Text(
                                    nama,
                                    fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = if (sudah) warna else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            if (s.zikirAda) {
                BarisStatus(stringResource(R.string.status_zikir), Icons.Outlined.AutoAwesome, "${s.zikirSiap.size}/${SLOT.size}") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SLOT.forEach { sl ->
                            Box(
                                Modifier.weight(1f).height(8.dp).clip(CircleShape).background(
                                    if (sl in s.zikirSiap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                ),
                            )
                        }
                    }
                }
            }
            if (s.quranAda) {
                val unit = unitPapar(s.quranUnit, bahasa, s.quranHalaman)
                val siap = s.quranHalaman >= s.quranSasaran
                BarisStatus(
                    stringResource(R.string.status_quran), Icons.AutoMirrored.Outlined.MenuBook,
                    if (s.quranHalaman > 0) "${s.quranHalaman} $unit" else stringResource(R.string.status_belum_dibaca),
                    kananSiap = siap,
                ) {
                    s.quranPenanda?.let { p ->
                        val nama = stringArrayResource(R.array.surah_nama)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.status_terakhir) + ": ",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "${nama.getOrElse(p.surah - 1) { p.surah.toString() }} ${p.surah}:${p.ayat}",
                                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                            )
                            Text(" · ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                stringResource(R.string.status_buka),
                                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline,
                                modifier = Modifier.ketikLuas {
                                    bukaPautan(konteks, "https://quran.com/${p.surah}?startingVerse=${p.ayat}")
                                },
                            )
                        }
                    }
                }
            }
        }
        PautanAnak(stringResource(R.string.status_kemas_kini), onKlik = onBuka)
        }
    }
}

@Composable
private fun BarisStatus(
    label: String, ikon: ImageVector?, kanan: String, pertama: Boolean = false, kananSiap: Boolean = false,
    isi: @Composable () -> Unit,
) {
    if (!pertama) {
        Box(Modifier.fillMaxWidth().padding(vertical = 16.dp).height(1.dp).background(app.marisolat.ui.warnaPembahagi()))
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (ikon != null) {
                Icon(ikon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
            }
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            if (kananSiap) {
                Icon(Icons.Filled.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(4.dp))
            }
            Text(
                kanan,
                style = MaterialTheme.typography.bodyMedium.merge(TABULAR),
                fontWeight = if (kananSiap) FontWeight.SemiBold else FontWeight.Normal,
                color = if (kananSiap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        isi()
    }
}

