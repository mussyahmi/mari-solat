package app.marisolat.ui

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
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
import app.marisolat.akaun.LembaranAkaun
import app.marisolat.amalan.JejakSkrin
import androidx.credentials.exceptions.GetCredentialCancellationException
import kotlinx.coroutines.CancellationException
import app.marisolat.hariini.HariIniSkrin
import app.marisolat.kiblat.KiblatSkrin
import app.marisolat.ilmu.PembatalSkrin
import app.marisolat.kandungan.ApaBaruSkrin
import app.marisolat.kandungan.PrivasiSkrin
import app.marisolat.ilmu.RukunSkrin
import app.marisolat.ilmu.SyaratSahSkrin
import app.marisolat.ilmu.SyaratWajibSkrin
import app.marisolat.lagi.HalamanIlmu
import app.marisolat.lagi.LagiSkrin
import app.marisolat.tasbih.IstighfarSkrin
import app.marisolat.tasbih.TasbihSkrin
import androidx.navigation.NavType
import androidx.navigation.navArgument
import app.marisolat.waktu.KategoriSkrin
import app.marisolat.waktu.SepertigaSkrin
import app.marisolat.qada.QadaSkrin
import app.marisolat.peringatan.PeringatanSkrin
import app.marisolat.solat.Fasa
import app.marisolat.solat.MYT
import app.marisolat.solat.fasaPada
import app.marisolat.tetapan.SaizTeks
import app.marisolat.tetapan.TetapanSkrin
import androidx.compose.ui.unit.Density
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalRona
import app.marisolat.ui.tema.TemaMariSolat
import app.marisolat.ui.tema.modMalam
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.tema.warnaBasuh
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.withContext

/**
 * Lima tab, seperti bar telefon web dan SF Symbols di bar tab iOS (jam, daun, kalendar bertanda
 * untuk Qada, kompas, grid 2x2 untuk Lagi seperti web): ikon garis bila tidak dipilih, ikon penuh bila dipilih.
 */
private enum class Tab(val laluan: String, val label: Int, val ikon: ImageVector, val ikonPilih: ImageVector) {
    HARI_INI("hari-ini", R.string.tab_hari_ini, Icons.Outlined.Schedule, Icons.Filled.Schedule),
    JEJAK("jejak", R.string.tab_jejak, Icons.Outlined.Eco, Icons.Filled.Eco),
    QADA("qada", R.string.tab_qada, Icons.Outlined.EventAvailable, Icons.Filled.EventAvailable),
    KIBLAT("kiblat", R.string.tab_kiblat, Icons.Outlined.Explore, Icons.Filled.Explore),
    LAGI("lagi", R.string.tab_lagi, Icons.Outlined.GridView, Icons.Filled.GridView),
}

/** Laluan halaman Peringatan: bukan tab, dibuka dari Hari ini. */
private const val LALUAN_PERINGATAN = "peringatan"

/** Halaman yang ditolak di atas tab Lagi (bar kekal pada Lagi). */
private const val LALUAN_TETAPAN = "lagi/tetapan"
private const val LALUAN_PERINGATAN_LAGI = "lagi/peringatan"
private const val LALUAN_RUKUN = "lagi/rukun-solat"
private const val LALUAN_SYARAT_WAJIB = "lagi/syarat-wajib-solat"
private const val LALUAN_SYARAT_SAH = "lagi/syarat-sah-solat"
private const val LALUAN_PEMBATAL = "lagi/pembatal-solat"
private const val LALUAN_WAKTU_KATEGORI = "lagi/waktu-kategori"
private const val LALUAN_WAKTU_SEPERTIGA = "lagi/waktu-sepertiga"
private const val LALUAN_TASBIH = "lagi/tasbih"
private const val LALUAN_APA_BARU = "lagi/apa-baru"
private const val LALUAN_PRIVASI = "lagi/privasi"
private const val LALUAN_ISTIGHFAR = "lagi/istighfar?t={t}"
private fun laluanIstighfarLagi(ms: Long) = "lagi/istighfar?t=$ms"

/** Halaman waktu yang dibuka dari cip kad langit Hari ini, di atas tab Hari ini (seperti Peringatan). */
private const val LALUAN_HARI_KATEGORI = "hari-ini/waktu-kategori"
private const val LALUAN_HARI_SEPERTIGA = "hari-ini/waktu-sepertiga"
private const val LALUAN_HARI_PRIVASI = "hari-ini/privasi"
private const val LALUAN_HARI_ISTIGHFAR = "hari-ini/istighfar?t={t}"
private fun laluanIstighfarHari(ms: Long) = "hari-ini/istighfar?t=$ms"

/** Halaman yang ditolak di atas tab Hari ini (Peringatan dan dua halaman waktu). */
private fun halamanHariIni(laluan: String?) =
    laluan == LALUAN_PERINGATAN || laluan == LALUAN_HARI_KATEGORI || laluan == LALUAN_HARI_SEPERTIGA ||
        laluan == LALUAN_HARI_PRIVASI ||
        laluan?.startsWith("hari-ini/istighfar") == true

/** Tab yang memiliki [laluan], termasuk halaman yang ditolak di atasnya. */
private fun tabUntuk(laluan: String?): Tab? = when {
    halamanHariIni(laluan) -> Tab.HARI_INI
    laluan?.startsWith("lagi/") == true -> Tab.LAGI
    else -> Tab.entries.firstOrNull { it.laluan == laluan }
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
    // Saiz teks = skala fon telefon x pilihan; sp di seluruh aplikasi mengikutinya serta-merta.
    val kepadatanSistem = LocalDensity.current
    val ketumpatanTeks = remember(kepadatanSistem, t.saizTeks) {
        Density(kepadatanSistem.density, kepadatanSistem.fontScale * SaizTeks.skala(t.saizTeks))
    }
    CompositionLocalProvider(LocalDensity provides ketumpatanTeks) {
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
        val snack = remember { SnackbarHostState() }
        // "tukar" di kad langit Hari ini: Tetapan di dalam tab Lagi (senarai Lagi di bawahnya).
        val bukaTetapan = {
            ke(Tab.LAGI)
            nav.popBackStack(Tab.LAGI.laluan, inclusive = false)
            nav.navigate(LALUAN_TETAPAN) { launchSingleTop = true }
        }
        val pengguna by bekas.akaun.pengguna.collectAsState()
        var lembaranAkaun by remember { mutableStateOf(false) }
        val gagalMasuk = stringResource(R.string.tetapan_log_masuk_gagal)
        val basuh = warnaBasuh(fasa, LocalRona.current, LocalGelap.current)
        val latarKaca = rememberLatarKaca()
        val laluanSemasa = sekarang?.destination?.route
        val keadaanKepala = remember { KeadaanKepala() }
        val ketumpatan = LocalDensity.current
        // Anggaran awal (bar status + tinggi kepala) supaya bingkai pertama tidak melompat.
        val atasStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        var ruangKepala by remember { mutableStateOf(atasStatus + 64.dp) }
        Box(Modifier.fillMaxSize()) {
            // Sumber kabur bar kaca: latar, basuhan dan kandungan, tetapi bukan bar itu sendiri.
            Box(
                Modifier.fillMaxSize().sumberKaca(latarKaca).background(latar).drawBehind {
                    // radial-gradient(ellipse 130% 95% at 50% -10%, warna 0%, transparent 78%), di
                    // bahagian atas halaman: ia menatal pergi bersama kandungan, supaya kad tidak
                    // kelihatan berubah warna bila melintasinya (web: basuhan dalam kawasan tatal).
                    val ry = size.height * 0.95f
                    val rx = size.width * 1.3f
                    val atas = -keadaanKepala.anjakan(laluanSemasa).toFloat()
                    if (atas <= -size.height) return@drawBehind
                    val pusat = Offset(size.width / 2, atas - 0.1f * size.height)
                    withTransform({ scale(rx / ry, 1f, pivot = pusat) }) {
                        drawRect(
                            Brush.radialGradient(0f to basuh, 0.78f to Color.Transparent, center = pusat, radius = ry),
                            topLeft = Offset(pusat.x - ry, atas),
                            size = androidx.compose.ui.geometry.Size(2 * ry, size.height),
                        )
                    }
                },
            ) {
                // Tiada Scaffold: kepala dan bar kedua-duanya terapung, jadi tiada padding untuk diagihkan.
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                    // Kandungan memanjang ke kedua-dua tepi dan ditatal di belakang kepala serta bar
                    // kaca terapung; setiap skrin menambah ruangAtas() dan ruangBawah() supaya item
                    // pertama bermula di bawah kepala dan item terakhir boleh melepasi bar.
                    CompositionLocalProvider(
                        LocalRuangBar provides ruangBarKaca(),
                        LocalRuangKepala provides ruangKepala,
                        LocalKeadaanKepala provides keadaanKepala,
                        LocalSnackKaca provides snack,
                    ) {
                        // Tukar tab dan buka halaman serta-merta, sama seperti iOS dan web (DESIGN.md §9).
                        // Tanpa ini, Navigation Compose memudar silang setiap halaman selama 700 ms.
                        NavHost(
                            nav,
                            startDestination = Tab.HARI_INI.laluan,
                            enterTransition = { EnterTransition.None },
                            exitTransition = { ExitTransition.None },
                            popEnterTransition = { EnterTransition.None },
                            popExitTransition = { ExitTransition.None },
                        ) {
                            // Setiap skrin tahu laluannya supaya kedudukan tatalnya dilaporkan ke kepala.
                            fun skrin(tab: Tab, isi: @Composable () -> Unit) = composable(tab.laluan) {
                                CompositionLocalProvider(LocalLaluanSkrin provides tab.laluan, content = isi)
                            }
                            skrin(Tab.HARI_INI) {
                                HariIniSkrin(
                                    t.bahasa, onBukaJejak = { ke(Tab.JEJAK) }, onBukaTetapan = bukaTetapan,
                                    onBukaPeringatan = { nav.navigate(LALUAN_PERINGATAN) { launchSingleTop = true } },
                                    onBukaKategori = { nav.navigate(LALUAN_HARI_KATEGORI) { launchSingleTop = true } },
                                    onBukaSepertiga = { nav.navigate(LALUAN_HARI_SEPERTIGA) { launchSingleTop = true } },
                                    onBukaIstighfar = { nav.navigate(laluanIstighfarHari(it)) { launchSingleTop = true } },
                                    onBukaPrivasi = { nav.navigate(LALUAN_HARI_PRIVASI) { launchSingleTop = true } },
                                )
                            }
                            // Peringatan dibuka dari Hari ini, di atas tab itu (bar kekal pada Hari ini).
                            composable(LALUAN_PERINGATAN) {
                                CompositionLocalProvider(LocalLaluanSkrin provides LALUAN_PERINGATAN) {
                                    PeringatanSkrin(t.bahasa, onKembali = { nav.popBackStack() })
                                }
                            }
                            skrin(Tab.JEJAK) { JejakSkrin(t.bahasa, onBukaQada = { ke(Tab.QADA) }) }
                            skrin(Tab.QADA) { QadaSkrin(t.bahasa) }
                            skrin(Tab.KIBLAT) { KiblatSkrin(t.bahasa) }
                            skrin(Tab.LAGI) {
                                LagiSkrin(
                                    onTetapan = { nav.navigate(LALUAN_TETAPAN) { launchSingleTop = true } },
                                    onPeringatan = { nav.navigate(LALUAN_PERINGATAN_LAGI) { launchSingleTop = true } },
                                    onIlmu = { h ->
                                        val laluan = when (h) {
                                            HalamanIlmu.RUKUN -> LALUAN_RUKUN
                                            HalamanIlmu.SYARAT_WAJIB -> LALUAN_SYARAT_WAJIB
                                            HalamanIlmu.SYARAT_SAH -> LALUAN_SYARAT_SAH
                                            HalamanIlmu.PEMBATAL -> LALUAN_PEMBATAL
                                        }
                                        nav.navigate(laluan) { launchSingleTop = true }
                                    },
                                    onKategori = { nav.navigate(LALUAN_WAKTU_KATEGORI) { launchSingleTop = true } },
                                    onSepertiga = { nav.navigate(LALUAN_WAKTU_SEPERTIGA) { launchSingleTop = true } },
                                    onTasbih = { nav.navigate(LALUAN_TASBIH) { launchSingleTop = true } },
                                    onIstighfar = { nav.navigate(laluanIstighfarLagi(60_000L)) { launchSingleTop = true } },
                                    onApaBaru = { nav.navigate(LALUAN_APA_BARU) { launchSingleTop = true } },
                                )
                            }
                            // Empat halaman ilmu natif dari Lagi, di atas tab itu (bar kekal pada Lagi).
                            fun ilmu(laluan: String, isi: @Composable () -> Unit) = composable(laluan) {
                                CompositionLocalProvider(LocalLaluanSkrin provides laluan, content = isi)
                            }
                            ilmu(LALUAN_RUKUN) { RukunSkrin(t.bahasa) { nav.popBackStack() } }
                            ilmu(LALUAN_SYARAT_WAJIB) { SyaratWajibSkrin(t.bahasa) { nav.popBackStack() } }
                            ilmu(LALUAN_SYARAT_SAH) { SyaratSahSkrin(t.bahasa) { nav.popBackStack() } }
                            ilmu(LALUAN_PEMBATAL) { PembatalSkrin(t.bahasa) { nav.popBackStack() } }
                            // Dua halaman waktu natif: Kategori Waktu dan Satu Pertiga Malam. Butang panduan ke Tetapan.
                            ilmu(LALUAN_WAKTU_KATEGORI) {
                                KategoriSkrin(onKembali = { nav.popBackStack() }, onTetapan = { nav.navigate(LALUAN_TETAPAN) { launchSingleTop = true } })
                            }
                            ilmu(LALUAN_WAKTU_SEPERTIGA) {
                                SepertigaSkrin(onKembali = { nav.popBackStack() }, onTetapan = { nav.navigate(LALUAN_TETAPAN) { launchSingleTop = true } })
                            }
                            // Cip waktu di kad langit Hari ini: halaman yang sama, di atas tab Hari ini (kembali ke Hari ini).
                            ilmu(LALUAN_HARI_KATEGORI) {
                                KategoriSkrin(
                                    onKembali = { nav.popBackStack() }, onTetapan = { nav.navigate(LALUAN_TETAPAN) { launchSingleTop = true } },
                                    labelKembali = R.string.tab_hari_ini, keteranganKembali = R.string.peringatan_kembali,
                                )
                            }
                            ilmu(LALUAN_HARI_SEPERTIGA) {
                                SepertigaSkrin(
                                    onKembali = { nav.popBackStack() }, onTetapan = { nav.navigate(LALUAN_TETAPAN) { launchSingleTop = true } },
                                    labelKembali = R.string.tab_hari_ini, keteranganKembali = R.string.peringatan_kembali,
                                )
                            }
                            // Tasbih dan Nafas Istighfar natif. Kad Hari ini membuka Istighfar dengan tempoh dipilih (?t=ms).
                            // Apa yang baru dan Dasar privasi natif. Dari Tetapan, kembali ke Tetapan; dari Hari ini
                            // (notis privasi), kembali ke Hari ini; selain itu ke Lagi.
                            composable(LALUAN_APA_BARU) {
                                val dariTetapan = nav.previousBackStackEntry?.destination?.route == LALUAN_TETAPAN
                                CompositionLocalProvider(LocalLaluanSkrin provides LALUAN_APA_BARU) {
                                    ApaBaruSkrin(
                                        t.bahasa, onKembali = { nav.popBackStack() },
                                        labelKembali = if (dariTetapan) R.string.lagi_tetapan else R.string.tab_lagi,
                                        keteranganKembali = if (dariTetapan) R.string.kembali_tetapan else R.string.kembali_lagi,
                                    )
                                }
                            }
                            composable(LALUAN_PRIVASI) {
                                val dariTetapan = nav.previousBackStackEntry?.destination?.route == LALUAN_TETAPAN
                                CompositionLocalProvider(LocalLaluanSkrin provides LALUAN_PRIVASI) {
                                    PrivasiSkrin(
                                        t.bahasa, onKembali = { nav.popBackStack() },
                                        labelKembali = if (dariTetapan) R.string.lagi_tetapan else R.string.tab_lagi,
                                        keteranganKembali = if (dariTetapan) R.string.kembali_tetapan else R.string.kembali_lagi,
                                    )
                                }
                            }
                            ilmu(LALUAN_HARI_PRIVASI) {
                                PrivasiSkrin(
                                    t.bahasa, onKembali = { nav.popBackStack() },
                                    labelKembali = R.string.tab_hari_ini, keteranganKembali = R.string.peringatan_kembali,
                                )
                            }
                            ilmu(LALUAN_TASBIH) { TasbihSkrin(onKembali = { nav.popBackStack() }) }
                            val argT = listOf(navArgument("t") { type = NavType.LongType; defaultValue = 60_000L })
                            composable(LALUAN_ISTIGHFAR, argT) { e ->
                                CompositionLocalProvider(LocalLaluanSkrin provides LALUAN_ISTIGHFAR) {
                                    IstighfarSkrin(e.arguments?.getLong("t") ?: 60_000L, onKembali = { nav.popBackStack() })
                                }
                            }
                            composable(LALUAN_HARI_ISTIGHFAR, argT) { e ->
                                CompositionLocalProvider(LocalLaluanSkrin provides LALUAN_HARI_ISTIGHFAR) {
                                    IstighfarSkrin(
                                        e.arguments?.getLong("t") ?: 60_000L, onKembali = { nav.popBackStack() },
                                        labelKembali = R.string.tab_hari_ini, keteranganKembali = R.string.peringatan_kembali,
                                    )
                                }
                            }
                            // Tetapan dan Peringatan dari Lagi, di atas tab itu (bar kekal pada Lagi).
                            composable(LALUAN_TETAPAN) {
                                CompositionLocalProvider(LocalLaluanSkrin provides LALUAN_TETAPAN) {
                                    TetapanSkrin(
                                        t,
                                        onKembali = { nav.popBackStack() },
                                        // Seperti web: selepas zon dipilih atau dikesan, ke Hari ini dengan pengesahan.
                                        onZonBaru = { teks ->
                                            // Seperti web (router.push('/')) dan iOS: Hari ini dari atas,
                                            // tanpa Peringatan yang mungkin terbuka di atasnya.
                                            val lama = keadaanKepala.skrolUntuk(Tab.HARI_INI.laluan)
                                            nav.popBackStack(Tab.LAGI.laluan, inclusive = false)
                                            ke(Tab.HARI_INI)
                                            nav.popBackStack(Tab.HARI_INI.laluan, inclusive = false)
                                            skop.launch { keadaanKepala.keAtasSelepasDibina(Tab.HARI_INI.laluan, lama) }
                                            skop.launch { snack.showSnackbar(teks) }
                                        },
                                        onApaBaru = { nav.navigate(LALUAN_APA_BARU) { launchSingleTop = true } },
                                        onPrivasi = { nav.navigate(LALUAN_PRIVASI) { launchSingleTop = true } },
                                    )
                                }
                            }
                            composable(LALUAN_PERINGATAN_LAGI) {
                                CompositionLocalProvider(LocalLaluanSkrin provides LALUAN_PERINGATAN_LAGI) {
                                    PeringatanSkrin(
                                        t.bahasa, onKembali = { nav.popBackStack() },
                                        labelKembali = R.string.tab_lagi, keteranganKembali = R.string.kembali_lagi,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bar atas: biasa di bahagian paling atas, kaca sebaik sahaja kandungan ditatal di bawahnya.
            Kepala(
                bahasa = t.bahasa,
                gelap = gelap,
                kaca = keadaanKepala.ditatal(laluanSemasa),
                latar = latarKaca,
                onBahasa = { skop.launch { bekas.tetapan.ubah { it.copy(bahasa = if (t.bahasa == "ms") "en" else "ms") } } },
                onTema = { skop.launch { bekas.tetapan.ubah { it.copy(gelap = !gelap) } } },
                onAkaun = {
                    if (pengguna == null) {
                        aktiviti?.let { a ->
                            skop.launch {
                                try {
                                    bekas.akaun.masukGoogle(a)
                                } catch (e: GetCredentialCancellationException) {
                                    // Dibatalkan pengguna: tiada mesej.
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    snack.showSnackbar(gagalMasuk)
                                }
                            }
                        }
                    } else lembaranAkaun = true
                },
                onLogo = { if (halamanHariIni(laluanSemasa)) nav.popBackStack() else ke(Tab.HARI_INI) },
                modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { ruangKepala = with(ketumpatan) { it.height.toDp() } },
            )

            BarKaca(
                item = Tab.entries.map { ItemBar(it.ikon, it.ikonPilih, stringResource(it.label)) },
                aktif = tabUntuk(laluanSemasa)?.ordinal ?: -1,
                // Ketik semula tab Hari ini (termasuk semasa Peringatan terbuka): tutup Peringatan dan
                // tatal Hari ini ke atas, seperti iPhone. Tab lain: tukar tab seperti biasa.
                onPilih = {
                    val dipilih = Tab.entries[it]
                    val semula = dipilih == Tab.HARI_INI &&
                        (halamanHariIni(laluanSemasa) || laluanSemasa == Tab.HARI_INI.laluan)
                    if (semula) {
                        val tutup = halamanHariIni(laluanSemasa)
                        val lama = keadaanKepala.skrolUntuk(Tab.HARI_INI.laluan)
                        if (tutup) nav.popBackStack()
                        skop.launch {
                            // Selepas menutup Peringatan, Hari ini dibina semula dengan ScrollState
                            // baharu (kedudukan lama dipulihkan): tunggu ia mendaftar, kemudian tatal.
                            if (tutup) {
                                withTimeoutOrNull(1000) {
                                    snapshotFlow { keadaanKepala.skrolUntuk(Tab.HARI_INI.laluan) }
                                        .first { it != null && it !== lama }
                                }
                                withFrameNanos { }
                            }
                            keadaanKepala.keAtas(Tab.HARI_INI.laluan)
                        }
                    } else if (dipilih == Tab.QADA && laluanSemasa == Tab.QADA.laluan) {
                        // Ketik semula tab Qada: tatal ke atas (seperti iOS).
                        skop.launch { keadaanKepala.keAtas(Tab.QADA.laluan) }
                    } else if (dipilih == Tab.LAGI && tabUntuk(laluanSemasa) == Tab.LAGI) {
                        // Ketik semula tab Lagi: tutup Tetapan atau Peringatan (kembali ke senarai),
                        // atau tatal senarai ke atas, seperti iPhone.
                        if (laluanSemasa == Tab.LAGI.laluan) skop.launch { keadaanKepala.keAtas(Tab.LAGI.laluan) }
                        else {
                            // Dari halaman dalam: senarai dipapar dari atas, seperti iOS.
                            val lama = keadaanKepala.skrolUntuk(Tab.LAGI.laluan)
                            nav.popBackStack(Tab.LAGI.laluan, inclusive = false)
                            skop.launch { keadaanKepala.keAtasSelepasDibina(Tab.LAGI.laluan, lama) }
                        }
                    } else ke(dipilih)
                },
                latar = latarKaca,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CompositionLocalProvider(LocalSnackKaca provides snack) {
                if (lembaranAkaun && pengguna != null) {
                    LembaranAkaun(
                        st = bekas.bakiQada,
                        onTutup = { lembaranAkaun = false },
                        onQada = { lembaranAkaun = false; ke(Tab.QADA) },
                        onLogKeluar = { bekas.akaun.keluar() },
                    )
                }
            }

            // Di luar sumber kaca supaya kapsul boleh mengaburkan kandungan di belakangnya.
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = ruangBarKaca() + 16.dp)) {
                SnackKaca(it, latarKaca)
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
    kaca: Boolean,
    latar: LatarKaca,
    onBahasa: () -> Unit,
    onTema: () -> Unit,
    onAkaun: () -> Unit,
    onLogo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val pengguna by bekas.akaun.pengguna.collectAsState()
    val kurang = gerakDikurangkan()
    // Seperti kepala KiraPoket: pudar 300ms antara halaman biasa dan kaca (serta-merta jika
    // animasi dibuang dalam Tetapan sistem).
    val alfa by animateFloatAsState(if (kaca) 1f else 0f, if (kurang) snap() else tween(300), label = "kaca")
    val isi = MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
    // Web: border-border/60, iaitu alfa token --border DIDARAB 0.6 (gelap: putih 10% x 0.6 = 6%).
    val garis = MaterialTheme.colorScheme.outlineVariant.let { it.copy(alpha = it.alpha * 0.6f) }
    Box(
        // TalkBack membaca kepala dahulu walaupun ia dilukis selepas kandungan.
        modifier.fillMaxWidth().semantics { isTraversalGroup = true; traversalIndex = -1f },
    ) {
        // Bar selebar skrin di bawah (dan termasuk) bar status: di bahagian paling atas ia hanyalah
        // halaman (tiada latar, tiada garis); sebaik sahaja ada kandungan di bawahnya ia menjadi
        // kaca dengan garis halus di bawah. Hanya dilukis bila kelihatan.
        if (alfa > 0f) {
            LatarKacaRata(
                latar,
                isi = isi,
                modifier = Modifier.matchParentSize().graphicsLayer { alpha = alfa }.drawWithContent {
                    drawContent()
                    val tebal = 1.dp.toPx()
                    drawRect(garis, topLeft = Offset(0f, size.height - tebal), size = androidx.compose.ui.geometry.Size(size.width, tebal))
                },
            )
        }
        Box(Modifier.fillMaxWidth().statusBarsPadding()) {
            KandunganKepala(bahasa, gelap, pengguna, onBahasa, onTema, onAkaun, onLogo)
        }
    }
}

@Composable
private fun KandunganKepala(
    bahasa: String,
    gelap: Boolean,
    pengguna: com.google.firebase.auth.FirebaseUser?,
    onBahasa: () -> Unit,
    onTema: () -> Unit,
    onAkaun: () -> Unit,
    onLogo: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            // Bukan CircleShape: kapsul itu memotong sisi kiri jubin logo menjadi separuh bulatan.
            Modifier.clip(bentukLogo(40.dp)).clickable(onClick = onLogo),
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
                style = paparan(24.sp, 24.sp),
                // Kepala terapung di luar pembekal warna kandungan, jadi warna teks dinyatakan.
                color = MaterialTheme.colorScheme.onBackground,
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
