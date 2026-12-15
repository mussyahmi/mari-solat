package app.marisolat.tetapan

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.CipIkon
import app.marisolat.ui.Kad
import app.marisolat.akaun.LembaranSamaran
import app.marisolat.ui.LocalSnackKaca
import app.marisolat.ui.KepalaKad
import app.marisolat.ui.PautanKembali
import app.marisolat.ui.PilSegmen
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.bayangKad
import app.marisolat.ui.tema.oklch
import app.marisolat.ui.tema.paparan
import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import app.marisolat.ui.AlertKaca
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.marisolat.BuildConfig
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.lokasi.adaIzinLokasi
import app.marisolat.ui.bukaPautan
import app.marisolat.ui.mulaAktiviti
import app.marisolat.ui.niatButiranApl
import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import app.marisolat.ui.tema.BentukKad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.RONA_AKSEN
import app.marisolat.ui.tema.TemaMariSolat
import app.marisolat.ui.tema.warnaWaktu
import kotlinx.coroutines.launch

private const val PANGKAL_WEB = "https://marisolat.web.app"

private fun Context.aktiviti(): Activity? {
    var c = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun bukaLaman(k: Context, laluan: String) {
    bukaPautan(k, "$PANGKAL_WEB/$laluan")
}

private fun perluIzinTepat(k: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !k.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private fun labelWaktu(w: Waktu) = when (w) {
    Waktu.IMSAK -> R.string.waktu_imsak; Waktu.SUBUH -> R.string.waktu_subuh
    Waktu.SYURUK -> R.string.waktu_syuruk; Waktu.DHUHA -> R.string.waktu_dhuha
    Waktu.ZOHOR -> R.string.waktu_zohor; Waktu.ASAR -> R.string.waktu_asar
    Waktu.MAGHRIB -> R.string.waktu_maghrib; Waktu.ISYAK -> R.string.waktu_isyak
}

private val LABEL_AKSEN = mapOf(
    "ungu" to R.string.aksen_ungu, "biru" to R.string.aksen_biru, "teal" to R.string.aksen_teal,
    "hijau" to R.string.aksen_hijau, "merah" to R.string.aksen_merah, "jingga" to R.string.aksen_jingga,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TetapanSkrin(t: Tetapan, onKembali: (() -> Unit)? = null, onZonBaru: (String) -> Unit = {}) {
    val konteks = LocalContext.current
    val bekas = (konteks.applicationContext as MariSolatApp).container
    val vm: TetapanViewModel = viewModel(factory = TetapanViewModel.Kilang(bekas))
    val pengguna by vm.akaun.pengguna.collectAsState()
    val mengesan by vm.mengesan.collectAsState()
    val kesanGagal by vm.kesanGagal.collectAsState()
    val padam by vm.padam.collectAsState()
    val logMasukGagal by vm.logMasukGagal.collectAsState()
    var dialogZon by remember { mutableStateOf(false) }
    var dialogPadam by remember { mutableStateOf(false) }
    var dialogSamaran by remember { mutableStateOf(false) }
    val samaran by vm.samaran.collectAsState()

    // Seperti web: zon dipilih atau dikesan, kembali ke Hari ini dengan pengesahan ringkas.
    LaunchedEffect(vm) {
        vm.zonBaru.collect { (manual, daerah) ->
            onZonBaru(konteks.getString(if (manual) R.string.zon_ditetapkan else R.string.zon_dikesan, daerah))
        }
    }

    // Keadaan kebenaran dibaca semula setiap kali skrin disambung (pengguna kembali dari Tetapan sistem).
    var perluTepat by remember { mutableStateOf(perluIzinTepat(konteks)) }
    var notifBoleh by remember { mutableStateOf(NotificationManagerCompat.from(konteks).areNotificationsEnabled()) }
    LifecycleResumeEffect(Unit) {
        val sebelum = perluTepat
        perluTepat = perluIzinTepat(konteks)
        notifBoleh = NotificationManagerCompat.from(konteks).areNotificationsEnabled()
        if (sebelum && !perluTepat && t.azanAktif) vm.jadualSemula()
        onPauseOrDispose { }
    }

    val mintaNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifBoleh = NotificationManagerCompat.from(konteks).areNotificationsEnabled()
    }
    val mintaLokasi = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.kesan(konteks) else vm.izinLokasiDitolak()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala()).padding(start = 16.dp, end = 16.dp, top = ruangAtas() + if (onKembali == null) 16.dp else 0.dp, bottom = ruangBawah()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Ditolak dari Lagi: pautan kembali di atas tajuk, seperti Peringatan (tanpa jarak lajur di antaranya).
        Column {
            onKembali?.let { PautanKembali(stringResource(R.string.tab_lagi), stringResource(R.string.kembali_lagi), it) }
            TajukHalaman(stringResource(R.string.tab_tetapan), stringResource(R.string.tetapan_lede))
        }

        // Zon: satu-satunya fakta utama halaman ini, dipaparkan sebesar tajuk.
        Kad(Modifier.fillMaxWidth()) {
            KepalaKad(Icons.Outlined.LocationOn, 2, stringResource(R.string.tetapan_zon_anda))
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val nama = t.namaZon
                Text(
                    nama ?: stringResource(R.string.tetapan_zon_tiada),
                    style = paparan(36.sp, 38.sp),
                    color = if (nama == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                t.zon?.let {
                    Text(
                        it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                if (kesanGagal) {
                    Text(stringResource(R.string.tetapan_kesan_gagal), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
            FlowRow(
                Modifier.padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(onClick = { dialogZon = true }, shape = CircleShape, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)) {
                    Icon(Icons.Outlined.Edit, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.zon_pilih))
                }
                // Satu tindakan utama sahaja (DESIGN.md §5): Pilih zon pejal, yang lain bergaris.
                OutlinedButton(
                    onClick = {
                        if (adaIzinLokasi(konteks)) vm.kesan(konteks)
                        else mintaLokasi.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    enabled = !mengesan,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    if (mengesan) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurface)
                    else Icon(Icons.Outlined.MyLocation, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (mengesan) R.string.tetapan_mengesan else R.string.tetapan_kesan_semula))
                }
            }
            BahagianIkutLokasi(t, vm, Modifier.padding(top = 24.dp))
        }

        Kad(Modifier.fillMaxWidth()) {
            KepalaKad(Icons.Outlined.Info, 5, stringResource(R.string.tetapan_cara_tajuk))
            Text(stringResource(R.string.tetapan_cara1), Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
            Text(stringResource(R.string.tetapan_cara2), Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
        }

        // Azan: khusus aplikasi (azan web dimatikan), gaya kad yang sama.
        Kad(Modifier.fillMaxWidth(), jarak = 12.dp) {
            KepalaKad(Icons.Outlined.NotificationsActive, 1, stringResource(R.string.tetapan_azan))
            Spacer(Modifier.height(4.dp))
            BarisSuis(stringResource(R.string.tetapan_azan_utama), t.azanAktif, warna = null) { hidup ->
                vm.setAzan(hidup)
                if (hidup && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    konteks.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) mintaNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (t.azanAktif) {
                HorizontalDivider(color = app.marisolat.ui.warnaPembahagi())
                WAKTU_FARDU.forEach { w ->
                    BarisSuis(stringResource(labelWaktu(w)), w in t.azanWaktu, warna = warnaWaktu(w)) { vm.setWaktu(w, it) }
                }
                Text(stringResource(R.string.tetapan_azan_senyap), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                if (perluTepat) {
                    Nota(R.string.tetapan_tepat_isi, R.string.tetapan_tepat_butang) {
                        mulaAktiviti(
                            konteks,
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${konteks.packageName}")),
                            niatButiranApl(konteks),
                        )
                    }
                }
                if (!notifBoleh) {
                    Nota(R.string.tetapan_notif_disekat, R.string.tetapan_notif_butang) {
                        mulaAktiviti(
                            konteks,
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, konteks.packageName),
                            niatButiranApl(konteks),
                        )
                    }
                }
            }
            if (BuildConfig.DEBUG) UjiAzanDebug()
        }

        // Bahasa
        Kad(Modifier.fillMaxWidth()) {
            KepalaKad(Icons.Outlined.Translate, 0, stringResource(R.string.tetapan_bahasa))
            PilSegmen(
                listOf("ms" to stringResource(R.string.bahasa_ms), "en" to stringResource(R.string.bahasa_en)),
                terpilih = t.bahasa,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                penuh = true,
                teksAksenGelap = true,
                ikon = { _, aktif -> if (aktif) Icon(Icons.Filled.Check, null, Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary) },
            ) {
                // Disimpan sahaja; Kerangka menerap bahasa (satu cipta semula) selepas tulisan ini.
                vm.setBahasa(it)
            }
        }

        // Rupa
        Kad(Modifier.fillMaxWidth()) {
            KepalaKad(Icons.Outlined.Palette, 3, stringResource(R.string.tetapan_rupa))
            Text(stringResource(R.string.tetapan_warna_tema), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RONA_AKSEN.forEach { (id, rona) -> Swatch(id, rona, t.aksen == id) { vm.setAksen(id) } }
            }
            Text(stringResource(R.string.tetapan_mod), Modifier.padding(top = 20.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PilSegmen(
                listOf(
                    "cerah" to stringResource(R.string.tetapan_cerah),
                    "gelap" to stringResource(R.string.tetapan_gelap),
                    "sistem" to stringResource(R.string.tetapan_sistem),
                ),
                terpilih = when (t.gelap) { false -> "cerah"; true -> "gelap"; null -> "sistem" },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                penuh = true,
                teksAksenGelap = true,
                ikon = { kod, _ ->
                    Icon(
                        when (kod) { "cerah" -> Icons.Outlined.LightMode; "gelap" -> Icons.Outlined.DarkMode; else -> Icons.Outlined.BrightnessAuto },
                        null, Modifier.size(14.dp),
                    )
                },
            ) { vm.setGelap(when (it) { "cerah" -> false; "gelap" -> true; else -> null }) }
            Text(stringResource(R.string.tetapan_saiz_teks), Modifier.padding(top = 20.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PilSegmen(
                listOf(
                    "kecil" to stringResource(R.string.tetapan_saiz_kecil),
                    "sederhana" to stringResource(R.string.tetapan_saiz_sederhana),
                    "normal" to stringResource(R.string.tetapan_saiz_normal),
                ),
                terpilih = SaizTeks.sah(t.saizTeks),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                penuh = true,
                teksAksenGelap = true,
                atas = { kod, aktif, warna ->
                    Text("Aa", color = warna, fontSize = (SaizTeks.CONTOH[kod] ?: 16f).sp, fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal)
                },
            ) { vm.setSaizTeks(it) }
        }

        // Akaun: di web ia di butang avatar kepala; di sini satu kad.
        Kad(Modifier.fillMaxWidth(), jarak = 12.dp) {
            KepalaKad(Icons.Outlined.Person, 5, stringResource(R.string.tetapan_akaun))
            Spacer(Modifier.height(4.dp))
            when (padam) {
                PadamKeadaan.MEMADAM -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.tetapan_memadam))
                }
                PadamKeadaan.AKAUN_KEKAL -> Text(stringResource(R.string.tetapan_padam_separuh), color = MaterialTheme.colorScheme.error)
                PadamKeadaan.GAGAL -> Text(stringResource(R.string.tetapan_padam_gagal), color = MaterialTheme.colorScheme.error)
                PadamKeadaan.SIAP -> Text(stringResource(R.string.tetapan_padam_siap))
                PadamKeadaan.SEDIA -> {}
            }
            val u = pengguna
            if (u == null) {
                if (padam != PadamKeadaan.SIAP) {
                    Text(stringResource(R.string.tetapan_akaun_tiada), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                if (logMasukGagal) Text(stringResource(R.string.tetapan_log_masuk_gagal), color = MaterialTheme.colorScheme.error)
                OutlinedButton(
                    onClick = { konteks.aktiviti()?.let(vm::logMasuk) },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) { Text(stringResource(R.string.tetapan_log_masuk)) }
            } else {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .clickable { vm.bukaSamaran(); dialogSamaran = true }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.samaran_label), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.weight(1f))
                    Text(
                        samaran ?: stringResource(R.string.samaran_pilih),
                        fontWeight = FontWeight.SemiBold,
                        color = if (samaran == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                u.email?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
                val sibuk = padam == PadamKeadaan.MEMADAM
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = vm::logKeluar, enabled = !sibuk, shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    ) {
                        Text(stringResource(R.string.tetapan_log_keluar))
                    }
                    OutlinedButton(
                        onClick = {
                            // Selepas separuh berjaya, cuba semula terus tanpa dialog kedua.
                            if (padam == PadamKeadaan.AKAUN_KEKAL) konteks.aktiviti()?.let(vm::padamAkaun)
                            else dialogPadam = true
                        },
                        enabled = !sibuk,
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(if (padam == PadamKeadaan.AKAUN_KEKAL) R.string.tetapan_padam_cuba else R.string.tetapan_padam))
                    }
                }
            }
        }

        KadPautan(Icons.Outlined.CardGiftcard, 2, stringResource(R.string.tetapan_apa_baru), stringResource(R.string.tetapan_versi, BuildConfig.VERSION_NAME)) {
            bukaLaman(konteks, "apa-baru")
        }
        KadPautan(Icons.Outlined.VerifiedUser, 4, stringResource(R.string.tetapan_privasi), stringResource(R.string.tetapan_privasi_huraian)) {
            bukaLaman(konteks, "privasi")
        }

        // Aplikasi lain: satu-satunya rujukan kepada aplikasi lain, di Tetapan sahaja (seperti web).
        Kad(Modifier.fillMaxWidth()) {
            KepalaKad(Icons.Outlined.GridView, 4, stringResource(R.string.tetapan_aplikasi_lain))
            Row(
                Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .clickable { bukaPautan(konteks, "https://kirapoket.web.app") }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    painterResource(R.drawable.kirapoket), null,
                    Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)),
                )
                Column(Modifier.weight(1f)) {
                    Text("KiraPoket", fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.tetapan_kirapoket), Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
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
    if (dialogSamaran && pengguna != null) LembaranSamaran(bekas.samaran) { dialogSamaran = false }
    if (dialogPadam) {
        AlertKaca(
            onTutup = { dialogPadam = false },
            tajuk = { Text(stringResource(R.string.tetapan_padam_tajuk)) },
            // Apa yang berubah, kemudian (kecil, malap) apa yang kekal (DESIGN.md §11).
            isi = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.tetapan_padam_isi), color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.tetapan_padam_kekal), style = MaterialTheme.typography.bodySmall)
                }
            },
            sahkan = {
                Button(
                    onClick = {
                        dialogPadam = false
                        konteks.aktiviti()?.let(vm::padamAkaun)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text(stringResource(R.string.tetapan_padam_sahkan)) }
            },
            batal = {
                OutlinedButton(
                    onClick = { dialogPadam = false },
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) { Text(stringResource(R.string.tetapan_batal)) }
            },
        )
    }
}

@Composable
private fun BarisSuis(label: String, hidup: Boolean, warna: Color?, onUbah: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        warna?.let { Box(Modifier.size(10.dp).clip(CircleShape).background(it)) }
        Text(label, Modifier.weight(1f).padding(start = if (warna != null) 12.dp else 0.dp))
        Switch(checked = hidup, onCheckedChange = onUbah)
    }
}

@Composable
internal fun Nota(isi: Int, butang: Int, onKlik: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(LocalPalet.current.w5Lembut).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(isi), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onKlik, shape = CircleShape) { Text(stringResource(butang)) }
    }
}

/** Kad pautan (Apa yang baru, Dasar privasi): cip ikon, tajuk, huraian dan anak panah. */
@Composable
private fun KadPautan(ikon: ImageVector, i: Int, tajuk: String, huraian: String, onKlik: () -> Unit) {
    Kad(Modifier.fillMaxWidth(), onClick = onKlik) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CipIkon(ikon, i)
            Column(Modifier.weight(1f)) {
                Text(tajuk, fontWeight = FontWeight.SemiBold)
                Text(huraian, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Bulatan warna tema seperti PemilihAksen web: `oklch(0.6 0.15 rona)`, cincin bila dipilih. */
@Composable
private fun Swatch(id: String, rona: Double, terpilih: Boolean, onKlik: () -> Unit) {
    val nama = stringResource(LABEL_AKSEN.getValue(id))
    Box(
        // Sasaran sentuh 48 (Android) pada bulatan luar; bulatan warna kelihatan kekal 36 seperti iOS.
        Modifier.size(48.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = nama) { onKlik() }
            .semantics { contentDescription = nama; selected = terpilih }
            .then(if (terpilih) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
            .padding(6.dp)
            .bayangKad(CircleShape)
            .clip(CircleShape)
            .background(oklch(0.6, 0.15, rona)),
        contentAlignment = Alignment.Center,
    ) {
        if (terpilih) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

/** Hanya binaan nyahpepijat: menjadualkan azan ujian dalam seminit. */
@Composable
private fun UjiAzanDebug() {
    val konteks = LocalContext.current
    val bekas = (konteks.applicationContext as MariSolatApp).container
    val skop = androidx.compose.runtime.rememberCoroutineScope()
    var siap by remember { mutableStateOf(false) }
    val jadual = {
        skop.launch {
            bekas.penjadual.uji()
            siap = true
        }
        Unit
    }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { jadual() }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    OutlinedButton(onClick = {
        val perlu = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            konteks.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (perlu) minta.launch(Manifest.permission.POST_NOTIFICATIONS) else jadual()
    }, shape = CircleShape) { Text(stringResource(R.string.uji_azan)) }
    if (siap) Text(stringResource(R.string.uji_azan_siap))
}
