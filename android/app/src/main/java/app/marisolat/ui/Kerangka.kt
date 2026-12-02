package app.marisolat.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import app.marisolat.BuildConfig
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.amalan.JejakSkrin
import app.marisolat.hariini.HariIniSkrin
import app.marisolat.ui.tema.RONA_AKSEN
import app.marisolat.ui.tema.TemaMariSolat
import kotlinx.coroutines.launch

private enum class Tab(val laluan: String, val label: Int, val ikon: ImageVector) {
    HARI_INI("hari-ini", R.string.tab_hari_ini, Icons.Filled.WbSunny),
    JEJAK("jejak", R.string.tab_jejak, Icons.Filled.Checklist),
    KIBLAT("kiblat", R.string.tab_kiblat, Icons.Filled.Explore),
    TETAPAN("tetapan", R.string.tab_tetapan, Icons.Filled.Settings),
}

@Composable
fun Kerangka() {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val tetapan by bekas.tetapan.aliran.collectAsState(initial = null)
    val t = tetapan ?: return // tunggu bacaan pertama supaya tiada kelipan tema lalai

    // Bahasa aplikasi mengikut Tetapan; jadual semula supaya teks notifikasi turut berubah.
    LaunchedEffect(t.bahasa) {
        val sasaran = LocaleListCompat.forLanguageTags(t.bahasa)
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != sasaran.toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(sasaran)
        }
        bekas.penjadual.jadualSemula()
    }

    TemaMariSolat(aksen = t.aksen, gelap = t.gelap ?: isSystemInDarkTheme()) {
        val nav = rememberNavController()
        val sekarang by nav.currentBackStackEntryAsState()
        val ke = { tab: Tab ->
            nav.navigate(tab.laluan) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Tab.entries.forEach { tab ->
                        val aktif = sekarang?.destination?.route == tab.laluan
                        NavigationBarItem(
                            selected = aktif,
                            onClick = { ke(tab) },
                            icon = { Icon(tab.ikon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(nav, startDestination = Tab.HARI_INI.laluan, modifier = Modifier.padding(padding)) {
                composable(Tab.HARI_INI.laluan) {
                    HariIniSkrin(t.bahasa, onBukaJejak = { ke(Tab.JEJAK) }, onBukaTetapan = { ke(Tab.TETAPAN) })
                }
                composable(Tab.JEJAK.laluan) { JejakSkrin(t.bahasa) }
                composable(Tab.KIBLAT.laluan) { Sementara(Tab.KIBLAT.label) }
                composable(Tab.TETAPAN.laluan) { TetapanSementara(bahasa = t.bahasa, aksen = t.aksen) }
            }
        }
    }
}

/** Skrin ganti sehingga tugas berkaitan menggantikannya. */
@Composable
private fun Sementara(label: Int) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = spacedBy(12.dp)) {
            Logo()
            Text(stringResource(label), style = MaterialTheme.typography.titleLarge)
        }
    }
}

private val LABEL_AKSEN = mapOf(
    "ungu" to R.string.aksen_ungu, "biru" to R.string.aksen_biru, "teal" to R.string.aksen_teal,
    "hijau" to R.string.aksen_hijau, "merah" to R.string.aksen_merah, "jingga" to R.string.aksen_jingga,
)

/** Sementara: Tugas 12 menggantikannya. Cukup untuk menguji tema, bahasa dan azan ujian. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TetapanSementara(bahasa: String, aksen: String) {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val skop = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.tab_tetapan), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.tetapan_bahasa), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = spacedBy(8.dp)) {
            listOf("ms" to R.string.bahasa_ms, "en" to R.string.bahasa_en).forEach { (kod, label) ->
                FilterChip(
                    selected = bahasa == kod,
                    onClick = { skop.launch { bekas.tetapan.ubah { it.copy(bahasa = kod) } } },
                    label = { Text(stringResource(label)) },
                    shape = RoundedCornerShape(50),
                )
            }
        }
        Text(stringResource(R.string.tetapan_rupa), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = spacedBy(8.dp)) {
            RONA_AKSEN.keys.forEach { id ->
                FilterChip(
                    selected = aksen == id,
                    onClick = { skop.launch { bekas.tetapan.ubah { it.copy(aksen = id) } } },
                    label = { Text(stringResource(LABEL_AKSEN.getValue(id))) },
                    shape = RoundedCornerShape(50),
                )
            }
        }
        if (BuildConfig.DEBUG) UjiAzan()
    }
}

/** Hanya binaan nyahpepijat: menjadualkan azan ujian dalam seminit. */
@Composable
private fun UjiAzan() {
    val konteks = LocalContext.current
    val bekas = (konteks.applicationContext as MariSolatApp).container
    val skop = rememberCoroutineScope()
    var siap by remember { mutableStateOf(false) }
    val jadual = {
        skop.launch {
            bekas.penjadual.uji()
            siap = true
        }
        Unit
    }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { jadual() }
    Button(onClick = {
        val perlu = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            konteks.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (perlu) minta.launch(Manifest.permission.POST_NOTIFICATIONS) else jadual()
    }) { Text(stringResource(R.string.uji_azan)) }
    if (siap) Text(stringResource(R.string.uji_azan_siap))
}
