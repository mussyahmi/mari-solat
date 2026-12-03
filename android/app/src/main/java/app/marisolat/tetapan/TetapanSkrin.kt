package app.marisolat.tetapan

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
fun TetapanSkrin(t: Tetapan) {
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
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.tab_tetapan), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        // Zon
        Seksyen(R.string.tetapan_zon, LocalPalet.current.w2, LocalPalet.current.w2Lembut) {
            Text(stringResource(R.string.tetapan_zon_semasa), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(t.namaZon ?: stringResource(R.string.tetapan_zon_tiada), style = MaterialTheme.typography.titleLarge)
            if (t.zon != null) {
                Text(
                    stringResource(if (t.zonManual) R.string.tetapan_zon_manual else R.string.tetapan_zon_auto),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (kesanGagal) {
                Text(stringResource(R.string.tetapan_kesan_gagal), color = MaterialTheme.colorScheme.error)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (adaIzinLokasi(konteks)) vm.kesan(konteks)
                        else mintaLokasi.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    enabled = !mengesan,
                    shape = CircleShape,
                ) { Text(stringResource(if (mengesan) R.string.zon_kesan_sedang else R.string.tetapan_kesan_semula)) }
                OutlinedButton(onClick = { dialogZon = true }, shape = CircleShape) {
                    Text(stringResource(R.string.zon_pilih))
                }
            }
        }

        // Azan
        Seksyen(R.string.tetapan_azan, LocalPalet.current.w4, LocalPalet.current.w4Lembut) {
            BarisSuis(stringResource(R.string.tetapan_azan_utama), t.azanAktif, warna = null) { hidup ->
                vm.setAzan(hidup)
                if (hidup && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    konteks.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) mintaNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (t.azanAktif) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                WAKTU_FARDU.forEach { w ->
                    BarisSuis(stringResource(labelWaktu(w)), w in t.azanWaktu, warna = warnaWaktu(w)) { vm.setWaktu(w, it) }
                }
                Text(stringResource(R.string.tetapan_azan_senyap), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Seksyen(R.string.tetapan_bahasa, LocalPalet.current.w6, LocalPalet.current.w6Lembut) {
            Pil(
                listOf("ms" to R.string.bahasa_ms, "en" to R.string.bahasa_en),
                terpilih = t.bahasa,
            ) {
                // Disimpan sahaja; Kerangka menerap bahasa (satu cipta semula) selepas tulisan ini.
                vm.setBahasa(it)
            }
        }

        // Rupa
        Seksyen(R.string.tetapan_rupa, LocalPalet.current.w1, LocalPalet.current.w1Lembut) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val gelap = t.gelap ?: isSystemInDarkTheme()
                RONA_AKSEN.keys.forEach { id ->
                    Swatch(id, t.aksen == id, gelap) { vm.setAksen(id) }
                }
            }
            Text(stringResource(R.string.tetapan_mod), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Pil(
                listOf("cerah" to R.string.tetapan_cerah, "gelap" to R.string.tetapan_gelap, "sistem" to R.string.tetapan_ikut_sistem),
                terpilih = when (t.gelap) { false -> "cerah"; true -> "gelap"; null -> "sistem" },
            ) { vm.setGelap(when (it) { "cerah" -> false; "gelap" -> true; else -> null }) }
        }

        // Akaun
        Seksyen(R.string.tetapan_akaun, LocalPalet.current.w3, LocalPalet.current.w3Lembut) {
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
                    Text(stringResource(R.string.tetapan_akaun_tiada), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (logMasukGagal) Text(stringResource(R.string.tetapan_log_masuk_gagal), color = MaterialTheme.colorScheme.error)
                Button(
                    onClick = { konteks.aktiviti()?.let(vm::logMasuk) },
                    shape = CircleShape,
                ) { Text(stringResource(R.string.tetapan_log_masuk)) }
            } else {
                u.displayName?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                u.email?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                val sibuk = padam == PadamKeadaan.MEMADAM
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = vm::logKeluar, enabled = !sibuk, shape = CircleShape) {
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

        // Tentang
        Seksyen(R.string.tetapan_tentang, LocalPalet.current.w5, LocalPalet.current.w5Lembut) {
            Text(stringResource(R.string.tetapan_versi, BuildConfig.VERSION_NAME), color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { bukaLaman(konteks, "apa-baru") }, shape = CircleShape) {
                    Text(stringResource(R.string.tetapan_apa_baru))
                }
                OutlinedButton(onClick = { bukaLaman(konteks, "privasi") }, shape = CircleShape) {
                    Text(stringResource(R.string.tetapan_privasi))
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
    if (dialogPadam) {
        AlertDialog(
            onDismissRequest = { dialogPadam = false },
            title = { Text(stringResource(R.string.tetapan_padam_tajuk)) },
            text = { Text(stringResource(R.string.tetapan_padam_isi)) },
            confirmButton = {
                TextButton(onClick = {
                    dialogPadam = false
                    konteks.aktiviti()?.let(vm::padamAkaun)
                }) { Text(stringResource(R.string.tetapan_padam_sahkan), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { dialogPadam = false }) { Text(stringResource(R.string.tetapan_batal)) }
            },
        )
    }
}

@Composable
private fun Seksyen(judul: Int, warna: Color, lembut: Color, isi: @Composable () -> Unit) {
    Card(
        shape = BentukKad,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(warna))
                Text(stringResource(judul), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = warna)
            }
            isi()
        }
    }
}

@Composable
private fun BarisSuis(label: String, hidup: Boolean, warna: Color?, onUbah: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        warna?.let { Box(Modifier.size(10.dp).clip(CircleShape).background(it)) }
        Text(label, Modifier.weight(1f).padding(start = if (warna != null) 12.dp else 0.dp), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = hidup, onCheckedChange = onUbah)
    }
}

@Composable
private fun Nota(isi: Int, butang: Int, onKlik: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(LocalPalet.current.w5Lembut).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(isi))
        OutlinedButton(onClick = onKlik, shape = CircleShape) { Text(stringResource(butang)) }
    }
}

/** Pil pilihan tunggal, gaya sama dengan pemilih hari di skrin Hari ini. */
@Composable
private fun Pil(pilihan: List<Pair<String, Int>>, terpilih: String, onPilih: (String) -> Unit) {
    Row(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp)) {
        pilihan.forEach { (kod, label) ->
            val aktif = kod == terpilih
            Box(
                Modifier.clip(CircleShape)
                    .background(if (aktif) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent)
                    .clickable { onPilih(kod) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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

/** Bulatan warna aksen, dipaparkan dengan rona tema sendiri. */
@Composable
private fun Swatch(id: String, terpilih: Boolean, gelap: Boolean, onKlik: () -> Unit) {
    val nama = stringResource(LABEL_AKSEN.getValue(id))
    TemaMariSolat(aksen = id, gelap = gelap) {
        val warna = MaterialTheme.colorScheme.primary
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(warna)
                .then(if (terpilih) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                .clickable(onClickLabel = nama) { onKlik() },
            contentAlignment = Alignment.Center,
        ) {
            if (terpilih) Icon(Icons.Filled.Check, contentDescription = nama, tint = MaterialTheme.colorScheme.onPrimary)
        }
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
