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
import app.marisolat.kiblat.KiblatSkrin
import app.marisolat.tetapan.TetapanSkrin
import app.marisolat.ui.tema.RONA_AKSEN
import app.marisolat.ui.tema.TemaMariSolat
import app.marisolat.ui.tema.modMalam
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

    // Mod gelap dalam aplikasi turut menentukan bar sistem dan latar tetingkap (bukan Compose sahaja).
    // Nilai sama tidak berbuat apa-apa, jadi tiada gelung cipta semula.
    LaunchedEffect(t.gelap) { AppCompatDelegate.setDefaultNightMode(modMalam(t.gelap)) }

    // Bahasa aplikasi mengikut Tetapan; jadual semula supaya teks notifikasi turut berubah.
    // Semasa aktiviti mula, bahasa yang dipilih di pemilih bahasa sistem (Android 13+) diterima
    // ke dalam Tetapan, bukan dibatalkan.
    val mula = remember { booleanArrayOf(true) }
    LaunchedEffect(t.bahasa) {
        val semasa = AppCompatDelegate.getApplicationLocales()[0]?.language
        if (mula[0]) {
            mula[0] = false
            if ((semasa == "ms" || semasa == "en") && semasa != t.bahasa) {
                bekas.tetapan.ubah { it.copy(bahasa = semasa) }
                return@LaunchedEffect // kesan ini bermula semula dengan bahasa baharu
            }
        }
        if (semasa != t.bahasa) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(t.bahasa))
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
                composable(Tab.KIBLAT.laluan) { KiblatSkrin(t.bahasa) }
                composable(Tab.TETAPAN.laluan) { TetapanSkrin(t) }
            }
        }
    }
}
