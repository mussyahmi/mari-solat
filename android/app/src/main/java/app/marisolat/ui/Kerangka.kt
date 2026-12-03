package app.marisolat.ui

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.amalan.JejakSkrin
import app.marisolat.hariini.HariIniSkrin
import app.marisolat.kiblat.KiblatSkrin
import app.marisolat.solat.Fasa
import app.marisolat.solat.MYT
import app.marisolat.solat.fasaPada
import app.marisolat.tetapan.TetapanSkrin
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalRona
import app.marisolat.ui.tema.TemaMariSolat
import app.marisolat.ui.tema.modMalam
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.tema.warnaBasuh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

/** Empat tab spec; ikon sepadan dengan bar bawah web (Clock3, Sprout, Compass) dan gear untuk Tetapan. */
private enum class Tab(val laluan: String, val label: Int, val ikon: ImageVector) {
    HARI_INI("hari-ini", R.string.tab_hari_ini, Icons.Outlined.Schedule),
    JEJAK("jejak", R.string.tab_jejak, Icons.Outlined.Eco),
    KIBLAT("kiblat", R.string.tab_kiblat, Icons.Outlined.Explore),
    TETAPAN("tetapan", R.string.tab_tetapan, Icons.Outlined.Settings),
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

    // Widget mengikut warna tema dan mod aplikasi: lukis semula bila salah satunya berubah.
    val konteksApl = LocalContext.current.applicationContext
    LaunchedEffect(t.aksen, t.gelap) { app.marisolat.widget.KemasWidget.kemas(konteksApl) }

    // Fasa hari untuk basuhan latar, dibaca dari cakera seperti cache web; tiada data = siang.
    val fasa by produceState(Fasa.SIANG, t.zon) {
        while (true) {
            value = withContext(Dispatchers.IO) {
                t.zon?.let { z -> bekas.storWaktu.hari(z, LocalDate.now(MYT)) }?.let { fasaPada(it, Instant.now()) }
            } ?: Fasa.SIANG
            delay(60_000)
        }
    }

    val gelap = t.gelap ?: isSystemInDarkTheme()
    TemaMariSolat(aksen = t.aksen, gelap = gelap) {
        val latar = MaterialTheme.colorScheme.background
        val aktiviti = androidx.activity.compose.LocalActivity.current
        // Latar tetingkap ikut tema sebenar (bukan warna neutral XML) selepas tetapan dibaca.
        SideEffect { aktiviti?.window?.setBackgroundDrawable(ColorDrawable(latar.toArgb())) }
        // Bar sistem lutsinar, ikon ikut mod aplikasi (bukan mod sistem), juga selepas mod ditukar
        // dalam aplikasi tanpa aktiviti dicipta semula.
        LaunchedEffect(gelap) {
            val gaya = if (gelap) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            (aktiviti as? ComponentActivity)?.let { a ->
                a.enableEdgeToEdge(statusBarStyle = gaya, navigationBarStyle = gaya)
            }
        }

        val nav = rememberNavController()
        val sekarang by nav.currentBackStackEntryAsState()
        val ke = { tab: Tab ->
            nav.navigate(tab.laluan) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        val skop = rememberCoroutineScope()
        val basuh = warnaBasuh(fasa, LocalRona.current, LocalGelap.current)
        Box(
            Modifier.fillMaxSize().background(latar).drawBehind {
                // radial-gradient(ellipse 130% 95% at 50% -10%, warna 0%, transparent 78%)
                val ry = size.height * 0.95f
                val rx = size.width * 1.3f
                val pusat = Offset(size.width / 2, -0.1f * size.height)
                withTransform({ scale(rx / ry, 1f, pivot = pusat) }) {
                    drawRect(
                        Brush.radialGradient(0f to basuh, 0.78f to Color.Transparent, center = pusat, radius = ry),
                        topLeft = Offset(pusat.x - ry, 0f),
                        size = androidx.compose.ui.geometry.Size(2 * ry, size.height),
                    )
                }
            },
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                topBar = {
                    Kepala(
                        bahasa = t.bahasa,
                        gelap = gelap,
                        onBahasa = { skop.launch { bekas.tetapan.ubah { it.copy(bahasa = if (t.bahasa == "ms") "en" else "ms") } } },
                        onTema = { skop.launch { bekas.tetapan.ubah { it.copy(gelap = !gelap) } } },
                        onAkaun = { ke(Tab.TETAPAN) },
                        onLogo = { ke(Tab.HARI_INI) },
                    )
                },
                bottomBar = {
                    Column {
                        HorizontalDivider(color = warnaSempadan())
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                            tonalElevation = 0.dp,
                        ) {
                            Tab.entries.forEach { tab ->
                                val aktif = sekarang?.destination?.route == tab.laluan
                                NavigationBarItem(
                                    selected = aktif,
                                    onClick = { ke(tab) },
                                    icon = { Icon(tab.ikon, contentDescription = null) },
                                    label = {
                                        Text(
                                            stringResource(tab.label),
                                            fontSize = 11.sp,
                                            fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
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
                    }
                },
            ) { padding ->
                NavHost(
                    nav, startDestination = Tab.HARI_INI.laluan,
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                ) {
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
}

/**
 * Kepala web (components/Header.tsx): logo dan "Mari:Solat", kemudian togol bahasa (label
 * ialah bahasa sasaran), togol tema dan butang akaun di sudut.
 */
@Composable
private fun Kepala(
    bahasa: String,
    gelap: Boolean,
    onBahasa: () -> Unit,
    onTema: () -> Unit,
    onAkaun: () -> Unit,
    onLogo: () -> Unit,
) {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val pengguna by bekas.akaun.pengguna.collectAsState()
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.clip(CircleShape).clickable(onClick = onLogo),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Logo(saiz = 40.dp)
            val utama = MaterialTheme.colorScheme.primary
            Text(
                buildAnnotatedString {
                    append("Mari")
                    withStyle(SpanStyle(color = utama)) { append(":") }
                    append("Solat")
                },
                style = paparan(22.sp, 22.sp),
            )
        }
        Spacer(Modifier.weight(1f))
        val labelBahasa = stringResource(R.string.kepala_tukar_bahasa)
        TextButton(onClick = onBahasa, modifier = Modifier.semantics { contentDescription = labelBahasa }) {
            Text(
                if (bahasa == "ms") "EN" else "BM",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        IconButton(onClick = onTema) {
            Icon(
                if (gelap) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = stringResource(if (gelap) R.string.kepala_ke_cerah else R.string.kepala_ke_gelap),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        val u = pengguna
        IconButton(onClick = onAkaun) {
            val huruf = (u?.displayName ?: u?.email)?.trim()?.firstOrNull()?.uppercaseChar()
            if (u != null && huruf != null) {
                val labelAkaun = stringResource(R.string.kepala_akaun)
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                        .semantics(mergeDescendants = true) { contentDescription = labelAkaun },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        huruf.toString(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = stringResource(R.string.kepala_akaun),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
