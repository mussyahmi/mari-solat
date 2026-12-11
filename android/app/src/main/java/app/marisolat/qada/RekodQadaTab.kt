package app.marisolat.qada

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.ButangPil
import app.marisolat.ui.Kad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.TABULAR
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.warnaPembahagi
import kotlin.math.max
import kotlin.math.min

/**
 * Tab Rekod (web: `tab === 'rekod'`; iOS RekodQadaTab.swift): kad "Qada hari ini" dengan +1 / -
 * setiap waktu dan Batal log, kemudian baki mengikut waktu (baca sahaja sehingga "Ubah baki"), dan
 * nota "Dikemas kini pada". Data dan tindakan datang daripada pemanggil.
 */
@Composable
internal fun RekodQadaTab(
    rekod: RekodQada,
    /** Tarikh tempatan semasa (`YYYY-MM-DD`), dikira semula pada setiap lukisan. */
    hariIni: String,
    /** Memuat atau menyimpan: kawalan dimatikan (ViewModel mengabaikan ketikan ketika itu). */
    sibuk: Boolean,
    ubahBaki: Boolean,
    onUbahBaki: (Boolean) -> Unit,
    onSatu: (SolatQada, Int) -> Unit,
    onBatal: () -> Unit,
    /** Tetapkan baki satu waktu (nombor ditaip). */
    onUbahKira: (SolatQada, Int) -> Unit,
    /** -/+ baki satu waktu, daripada baki terkini dalam ViewModel. */
    onTambahKira: (SolatQada, Int) -> Unit,
    /** Baki sedang ditaip (medan dibuka, belum disimpan): snapshot dari peranti lain dipegang. */
    onMenaip: (Boolean) -> Unit = {},
    /** Dikongsi dengan [ketikLuarMedan] pada skrin, supaya ketikan dalam medan tidak menutupnya. */
    ketikMedan: KetikMedan,
    modifier: Modifier = Modifier,
) {
    val jumlah = rekod.kira.jumlah
    val selesaiHariIni = bolehBatal(rekod, hariIni)
    Column(modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
        if (jumlah > 0 || selesaiHariIni) KadHariIni(rekod, selesaiHariIni, sibuk, onSatu, onBatal)
        BahagianBaki(rekod, jumlah, selesaiHariIni, sibuk, ubahBaki, onUbahBaki, onUbahKira, onTambahKira, onMenaip, ketikMedan)
    }
}

/** Sentuhan semasa bermula di dalam medan baki (ditanda oleh medan, dibaca oleh [ketikLuarMedan]). */
internal class KetikMedan {
    var dalam = false
}

/**
 * Ketik di mana-mana pada skrin Qada, di luar medan baki, melepaskan fokus; medan menyimpan nombor
 * yang ditaip bila hilang fokus (seperti Siap). Dibaca pada laluan Final selepas jari diangkat:
 * butang di bawah jari sudah bertindak pada laluan Main, dan tiada apa-apa dimakan di sini, jadi
 * satu ketikan menutup papan kekunci dan butang tetap bertindak. Seret (tatal) bukan ketikan.
 */
internal fun Modifier.ketikLuarMedan(medan: KetikMedan, fokus: FocusManager): Modifier =
    pointerInput(medan, fokus) {
        awaitEachGesture {
            // Laluan Initial bergerak dari induk ke anak: ini berjalan sebelum medan menanda sentuhannya.
            val turun = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            medan.dalam = false
            var ketik = true
            while (true) {
                val c = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == turun.id } ?: break
                if ((c.position - turun.position).getDistance() > viewConfiguration.touchSlop) ketik = false
                if (!c.pressed) break
            }
            if (ketik && !medan.dalam) fokus.clearFocus()
        }
    }

@Composable
private fun Pembahagi() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(warnaPembahagi()))
}

// ---- Qada hari ini ----

@Composable
private fun KadHariIni(
    rekod: RekodQada, selesaiHariIni: Boolean, sibuk: Boolean,
    onSatu: (SolatQada, Int) -> Unit, onBatal: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val log = if (selesaiHariIni) rekod.logHariIni else KiraQada.KOSONG
    val dibuat = log.jumlah
    val capai = dibuat >= rekod.kadarHarian
    Kad(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.qada_hari_ini),
                Modifier.weight(1f).alignByBaseline().semantics { heading() },
                style = paparan(24.sp, 30.sp),
            )
            Text(
                stringResource(R.string.qada_sasaran_hari, dibuat, rekod.kadarHarian),
                Modifier.alignByBaseline(),
                style = MaterialTheme.typography.bodyMedium.merge(TABULAR), fontWeight = FontWeight.SemiBold,
                color = if (capai) skema.primary else skema.onSurfaceVariant,
            )
        }
        Box(
            Modifier.padding(top = 12.dp).fillMaxWidth().height(8.dp).clip(CircleShape)
                .background(skema.surfaceVariant).clearAndSetSemantics { },
        ) {
            val nisbah = min(dibuat.toFloat() / max(rekod.kadarHarian, 1), 1f)
            if (nisbah > 0f) Box(Modifier.fillMaxWidth(nisbah).fillMaxHeight().clip(CircleShape).background(skema.primary))
        }
        Text(
            stringResource(if (capai) R.string.qada_sasaran_capai else R.string.qada_hari_ini_nota),
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
        )

        val baris = SolatQada.entries.filter { rekod.kira[it] > 0 || log[it] > 0 }
        Column(Modifier.padding(top = 8.dp)) {
            baris.forEachIndexed { i, s ->
                if (i > 0) Pembahagi()
                BarisHariIni(s, log[s], rekod, sibuk, onSatu)
            }
        }

        if (selesaiHariIni && rekod.sebelumLog != null) {
            Box(
                Modifier.padding(top = 4.dp).heightIn(min = 48.dp).alpha(if (sibuk) 0.5f else 1f)
                    .clickable(enabled = !sibuk, role = Role.Button, onClick = onBatal),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(stringResource(R.string.qada_batal_log), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BarisHariIni(s: SolatQada, kini: Int, rekod: RekodQada, sibuk: Boolean, onSatu: (SolatQada, Int) -> Unit) {
    val skema = MaterialTheme.colorScheme
    val p = LocalPalet.current
    val i = indeksQada(s)
    val nama = namaQada(s)
    Row(
        Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CipWaktuQada(s)
        Column(Modifier.weight(1f)) {
            Text(nama, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                stringResource(R.string.qada_baki, rekod.kira[s]),
                style = MaterialTheme.typography.bodySmall.merge(TABULAR), color = skema.onSurfaceVariant,
            )
        }
        if (kini > 0) {
            ButangBulatQada(
                Icons.Outlined.Remove, stringResource(R.string.qada_kurang_satu, nama),
                skema.onSurfaceVariant, skema.surfaceVariant, aktif = !sibuk,
            ) { onSatu(s, -1) }
            Text("$kini", Modifier.widthIn(min = 24.dp), style = angkaPaparan(20.sp), color = p.w[i], textAlign = TextAlign.Center)
        }
        val boleh = !sibuk && rekod.kira[s] > 0
        val labelSatu = stringResource(R.string.qada_satu_selesai, nama)
        Box(
            Modifier.alpha(if (boleh) 1f else 0.4f).heightIn(min = 48.dp).clip(CircleShape).background(p.lembut[i])
                .clickable(enabled = boleh, role = Role.Button) { onSatu(s, 1) }
                .clearAndSetSemantics { contentDescription = labelSatu }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("+1", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = p.w[i])
        }
    }
}

// ---- Baki mengikut waktu ----

@Composable
private fun BahagianBaki(
    rekod: RekodQada, jumlah: Int, selesaiHariIni: Boolean, sibuk: Boolean,
    ubahBaki: Boolean, onUbahBaki: (Boolean) -> Unit, onUbahKira: (SolatQada, Int) -> Unit,
    onTambahKira: (SolatQada, Int) -> Unit, onMenaip: (Boolean) -> Unit, ketikMedan: KetikMedan,
) {
    val skema = MaterialTheme.colorScheme
    val fokus = LocalFocusManager.current
    val mula = jumlah == 0 && !selesaiHariIni
    val boleh = ubahBaki || mula
    // Medan yang sedang ditaip dan teksnya (satu sahaja pada satu masa).
    var ditaip by remember { mutableStateOf<SolatQada?>(null) }
    var teks by remember { mutableStateOf("") }
    // Beritahu ViewModel bila baki mula atau berhenti ditaip, juga bila bahagian ini hilang.
    val menaip = ditaip != null
    val onMenaipKini by rememberUpdatedState(onMenaip)
    DisposableEffect(menaip) {
        onMenaipKini(menaip)
        onDispose { if (menaip) onMenaipKini(false) }
    }

    /** `commitPrayerEdit` web: kosong / bukan nombor menjadi 0 (Qada.kt mengehadkan negatif ke 0). */
    fun simpanTaip(s: SolatQada) {
        if (ditaip != s) return
        ditaip = null
        val nilai = teks.trim().toIntOrNull() ?: 0
        if (nilai != rekod.kira[s]) onUbahKira(s, max(0, nilai))
    }

    /**
     * -/+ baki, juga menutup papan kekunci. Baris yang sedang ditaip: nombor ditaip ±1 dalam satu
     * tulisan. Baris lain: nombor ditaip disimpan, kemudian ±1 daripada baki terkini (ViewModel
     * menyimpan kedua-duanya walaupun ketikan dan simpanan bertindih).
     */
    fun tambah(s: SolatQada, delta: Int) {
        val d = ditaip
        if (d == s) {
            ditaip = null
            onUbahKira(s, max(0, (teks.trim().toIntOrNull() ?: 0) + delta))
        } else {
            d?.let { simpanTaip(it) }
            onTambahKira(s, delta)
        }
        fokus.clearFocus()
    }

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.qada_baki_mengikut_waktu),
                Modifier.weight(1f).semantics { heading() },
                style = paparan(24.sp, 30.sp),
            )
            if (!ubahBaki) {
                ButangPil(stringResource(R.string.qada_ubah_baki), utama = false, enabled = !sibuk) { onUbahBaki(true) }
            }
        }
        if (boleh) {
            Text(
                stringResource(if (mula) R.string.qada_mula_baki else R.string.qada_ubah_baki_nota),
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
            )
        }
        Kad(Modifier.fillMaxWidth().padding(top = 16.dp), padding = 0.dp) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SolatQada.entries.forEachIndexed { i, s ->
                    if (i > 0) Pembahagi()
                    BarisBaki(
                        s, rekod.kira[s], boleh, sibuk,
                        ditaip = ditaip == s,
                        teks = teks,
                        onTeks = { teks = it },
                        onMulaTaip = {
                            ditaip?.let { d -> simpanTaip(d) }
                            teks = rekod.kira[s].toString()
                            ditaip = s
                        },
                        onSimpanTaip = { simpanTaip(s) },
                        onTambah = { delta -> tambah(s, delta) },
                        ketikMedan = ketikMedan,
                    )
                }
            }
        }
        if (ubahBaki) {
            ButangPil(stringResource(R.string.qada_siap_ubah), Modifier.padding(top = 16.dp)) {
                ditaip?.let { simpanTaip(it) }
                fokus.clearFocus()
                onUbahBaki(false)
            }
        }
        val dikemaskini = rekod.solatDikemaskini
        if (jumlah > 0 && !dikemaskini.isNullOrEmpty()) {
            val bulanPendek = stringArrayResource(R.array.nama_bulan_pendek)
            val nama = SolatQada.entries.associateWith { namaQada(it) }
            masaQada(rekod.masaDikemaskini, bulanPendek)?.let { masa ->
                Text(
                    "${stringResource(R.string.qada_dikemas_kini_pada)} ${namaDikemaskini(dikemaskini) { nama.getValue(it) }}, $masa",
                    Modifier.padding(top = 20.dp),
                    style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BarisBaki(
    s: SolatQada, n: Int, boleh: Boolean, sibuk: Boolean,
    ditaip: Boolean, teks: String, onTeks: (String) -> Unit,
    onMulaTaip: () -> Unit, onSimpanTaip: () -> Unit, onTambah: (Int) -> Unit, ketikMedan: KetikMedan,
) {
    val skema = MaterialTheme.colorScheme
    val p = LocalPalet.current
    val i = indeksQada(s)
    val nama = namaQada(s)
    val warnaNombor = if (n == 0) skema.onSurfaceVariant else p.w[i]
    Row(
        Modifier.heightIn(min = 60.dp).padding(vertical = if (boleh) 2.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CipWaktuQada(s)
        Text(nama, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        if (boleh) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ButangBulatQada(
                    Icons.Outlined.Remove, stringResource(R.string.qada_kurang, nama),
                    skema.onSurfaceVariant, skema.surfaceVariant, aktif = !sibuk && n > 0,
                ) { onTambah(-1) }
                val labelTaip = stringResource(R.string.qada_taip, nama)
                if (ditaip) {
                    MedanBaki(teks, onTeks, labelTaip, p.w[i], ketikMedan, onSimpanTaip)
                } else {
                    Box(
                        Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp)
                            .clickable(enabled = !sibuk, role = Role.Button, onClick = onMulaTaip)
                            .clearAndSetSemantics { contentDescription = labelTaip; stateDescription = "$n" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("$n", style = angkaPaparan(20.sp), color = warnaNombor)
                    }
                }
                ButangBulatQada(
                    Icons.Outlined.Add, stringResource(R.string.qada_tambah, nama),
                    p.w[i], p.lembut[i], aktif = !sibuk,
                ) { onTambah(1) }
            }
        } else {
            Text("$n", style = angkaPaparan(20.sp), color = warnaNombor)
        }
    }
}

/**
 * Medan nombor untuk menaip baki; hilang fokus menyimpan (onBlur web): Siap pada papan kekunci,
 * ketik di luar medan ([ketikLuarMedan]) atau tatal skrin.
 */
@Composable
private fun MedanBaki(
    teks: String, onTeks: (String) -> Unit, label: String, warna: androidx.compose.ui.graphics.Color,
    ketikMedan: KetikMedan, onSimpan: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val fokus = LocalFocusManager.current
    val papan = LocalSoftwareKeyboardController.current
    val peminta = remember { FocusRequester() }
    var pernahFokus by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        peminta.requestFocus()
        papan?.show()
    }
    BasicTextField(
        value = teks,
        onValueChange = { v -> onTeks(v.filter(Char::isDigit).take(6)) },
        singleLine = true,
        textStyle = angkaPaparan(20.sp).copy(color = warna, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(warna),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { fokus.clearFocus() }),
        modifier = Modifier.size(56.dp, 36.dp).clip(RoundedCornerShape(12.dp)).background(skema.surfaceVariant)
            // Sentuhan bermula di sini (laluan Initial, selepas skrin): ketikan ini bukan "di luar".
            .pointerInput(ketikMedan) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    ketikMedan.dalam = true
                }
            }
            .focusRequester(peminta)
            .onFocusChanged {
                if (it.isFocused) pernahFokus = true
                else if (pernahFokus) onSimpan()
            }
            .semantics { contentDescription = label },
        decorationBox = { dalam -> Box(contentAlignment = Alignment.Center) { dalam() } },
    )
}
