package app.marisolat.qada

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.amalan.tunjukToast
import app.marisolat.solat.Waktu
import app.marisolat.ui.ButangPil
import app.marisolat.ui.CipIkon
import app.marisolat.ui.Kad
import app.marisolat.ui.LocalSnackKaca
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.tema.BentukKad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.indeksSeksyen
import app.marisolat.ui.tema.indeksWaktu
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.warnaPembahagi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/*
 * Tab Qada Solat: port app/qada-solat/page.tsx web dan QadaSkrin.swift iOS (rujukan rupa): kad log
 * masuk, kepala, kad baki, rekod, rangka muat. Semua I/O dalam
 * QadaViewModel; logik tulen dalam Qada.kt.
 */

// ---- Bantuan dikongsi ----

/** Ikon Lucide 24x24 bergaris 2 (sama dengan IKON_WAKTU web), diwarnakan oleh `Icon`. */
internal fun lucide(nama: String, vararg laluan: String): ImageVector =
    ImageVector.Builder(nama, 24.dp, 24.dp, 24f, 24f).apply {
        laluan.forEach {
            addPath(
                addPathNodes(it), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

private val IKON_SUBUH = lucide(
    "Sunrise", "M12 2v8", "m4.93 10.93 1.41 1.41", "M2 18h2", "M20 18h2", "m19.07 10.93-1.41 1.41",
    "M22 22H2", "m8 6 4-4 4 4", "M16 18a4 4 0 0 0-8 0",
)
private val IKON_ZOHOR = lucide(
    "Sun", "M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0", "M12 2v2", "M12 20v2", "m4.93 4.93 1.41 1.41",
    "m17.66 17.66 1.41 1.41", "M2 12h2", "M20 12h2", "m6.34 17.66-1.41 1.41", "m19.07 4.93-1.41 1.41",
)
private val IKON_ASAR = lucide(
    "SunMedium", "M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0", "M12 3v1", "M12 20v1", "M3 12h1", "M20 12h1",
    "m18.364 5.636-.707.707", "m6.343 17.657-.707.707", "m5.636 5.636.707.707", "m17.657 17.657.707.707",
)
private val IKON_MAGHRIB = lucide(
    "Sunset", "M12 10V2", "m4.93 10.93 1.41 1.41", "M2 18h2", "M20 18h2", "m19.07 10.93-1.41 1.41",
    "M22 22H2", "m16 6-4 4-4-4", "M16 18a4 4 0 0 0-8 0",
)
private val IKON_ISYAK = lucide("Moon", "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z")

/** Ikon cuaca setiap waktu (IKON_WAKTU web: Sunrise, Sun, SunMedium, Sunset, Moon). */
internal fun ikonQada(s: SolatQada): ImageVector = when (s) {
    SolatQada.SUBUH -> IKON_SUBUH
    SolatQada.ZOHOR -> IKON_ZOHOR
    SolatQada.ASAR -> IKON_ASAR
    SolatQada.MAGHRIB -> IKON_MAGHRIB
    SolatQada.ISYAK -> IKON_ISYAK
}

/** Warna bahagian Qada Solat (merah jambu, WARNA_SEKSYEN): tiga jubin statistik. */
private val W_QADA get() = indeksSeksyen("/qada-solat")

/** Indeks palet waktu (WARNA_WAKTU), sama dengan grid waktu Hari ini. */
internal fun indeksQada(s: SolatQada): Int = indeksWaktu(Waktu.valueOf(s.name))

/** Nama waktu yang dipaparkan ("Subuh"). */
@Composable
internal fun namaQada(s: SolatQada): String = stringResource(
    when (s) {
        SolatQada.SUBUH -> R.string.waktu_subuh
        SolatQada.ZOHOR -> R.string.waktu_zohor
        SolatQada.ASAR -> R.string.waktu_asar
        SolatQada.MAGHRIB -> R.string.waktu_maghrib
        SolatQada.ISYAK -> R.string.waktu_isyak
    },
)

/** Cip ikon waktu bersaiz 36 (CipWaktu kecil web). */
@Composable
internal fun CipWaktuQada(s: SolatQada) {
    val p = LocalPalet.current
    val i = indeksQada(s)
    CipIkon(ikonQada(s), p.w[i], p.lembut[i], saiz = 36.dp, saizIkon = 16.dp)
}

/** `formatMalayDate` web: "9 Dis 2026" / "9 Dec 2026". */
internal fun tarikhQada(d: LocalDate, bulanPendek: Array<String>): String =
    "${d.dayOfMonth} ${bulanPendek[d.monthValue - 1]} ${d.year}"

/** `formatMalayDateTime` web: "9 Dis, 1:05 PM", waktu tempatan peranti; null jika ISO tidak sah. */
internal fun masaQada(iso: String, bulanPendek: Array<String>): String? {
    val t = runCatching { Instant.parse(iso) }.getOrNull() ?: return null
    val z = t.atZone(ZoneId.systemDefault())
    val h = z.hour
    val jam = if (h % 12 == 0) 12 else h % 12
    return "${z.dayOfMonth} ${bulanPendek[z.monthValue - 1]}, $jam:${String.format(Locale.ROOT, "%02d", z.minute)} ${if (h < 12) "AM" else "PM"}"
}

/** "subuh, zohor" kepada "Subuh, Zohor" (`capitalize` web). */
internal fun namaDikemaskini(s: String, nama: (SolatQada) -> String): String =
    s.split(",").joinToString(", ") { bhg ->
        val k = bhg.trim()
        SolatQada.entries.firstOrNull { it.kunci == k }?.let(nama) ?: k.replaceFirstChar { it.uppercase() }
    }

/**
 * Butang bulat kecil (-/+). Rupanya [saiz]; ruang susun aturnya [kotak]; kawasan sentuhnya sentiasa
 * 48dp (DESIGN.md §5), walaupun lebih besar daripada kotak (seperti `ketikLuas`).
 */
@Composable
internal fun ButangBulatQada(
    ikon: ImageVector,
    label: String,
    warna: Color,
    latar: Color,
    modifier: Modifier = Modifier,
    saiz: Dp = 36.dp,
    kotak: Dp = 48.dp,
    aktif: Boolean = true,
    aksi: () -> Unit,
) {
    Box(
        modifier
            .layout { ukur, _ ->
                val sentuh = maxOf(48.dp, kotak).roundToPx()
                val k = kotak.roundToPx()
                val p = ukur.measure(Constraints.fixed(sentuh, sentuh))
                layout(k, k) { p.place((k - sentuh) / 2, (k - sentuh) / 2) }
            }
            .clip(CircleShape)
            .clickable(enabled = aktif, role = Role.Button, onClick = aksi)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(saiz).alpha(if (aktif) 1f else 0.35f).clip(CircleShape).background(latar),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, null, tint = warna, modifier = Modifier.size(saiz * 0.45f))
        }
    }
}

// ---- Skrin ----

@Composable
fun QadaSkrin(bahasa: String) {
    val konteks = LocalContext.current
    val aktiviti = LocalActivity.current
    val bekas = (konteks.applicationContext as MariSolatApp).container
    val vm: QadaViewModel = viewModel(factory = QadaViewModel.Kilang(bekas))
    val k by vm.keadaan.collectAsState()
    val pengguna by bekas.akaun.pengguna.collectAsState()
    val uid = pengguna?.uid
    val snack = LocalSnackKaca.current
    val skop = rememberCoroutineScope()

    // uid yang muatnya sudah dimulakan; sebelum itu rangka dipaparkan (bukan sifar, bukan ralat).
    var dimuatUntuk by remember { mutableStateOf<String?>(null) }
    // Akaun bertukar atau log keluar: tutup Ubah baki (seperti onChange(uid) iOS).
    var ubahBaki by rememberSaveable(uid) { mutableStateOf(false) }
    var sedangMasuk by remember { mutableStateOf(false) }
    var ralatMasuk by remember { mutableStateOf(false) }

    // Setiap kali tab muncul dan bila uid bertukar: dengar dokumen Qada secara langsung, supaya
    // perubahan di web atau telefon lain kelihatan dalam satu dua saat. `muat` menetapkan `memuat`
    // serta-merta, jadi rangka kekal sehingga pelayan menjawab.
    LaunchedEffect(uid) {
        dimuatUntuk = null
        if (uid != null) {
            vm.muat(uid)
            dimuatUntuk = uid
            // Qada automatik: sekali setiap kali tab muncul (suis hidup; jika tidak ia tidak berbuat apa-apa).
            bekas.qadaAuto.selaraskan()
        }
    }
    // Apl kembali aktif dengan tab ini terbuka: pasang semula pendengar (seperti scenePhase iOS).
    // Kawalan dimatikan sehingga pelayan menjawab, supaya rekod lapuk dari sebelum apl digantung tidak
    // ditimpa ke atas log di web atau telefon lain. Resume pertama datang bersama komposisi dan sudah
    // dipasang di atas, jadi dilangkau: satu pasang sahaja setiap resume. Data yang dimuat kekal
    // dipaparkan (tiada rangka).
    // Apl tidak kelihatan, atau tab lain dipilih: berhenti mendengar (pendengar, pemasa dan semakan
    // hari 60 saat), seperti onDisappear dan apl digantung pada iOS. Resume memasangnya semula.
    val uidKini by rememberUpdatedState(uid)
    var resumePertama by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        if (resumePertama) resumePertama = false else uidKini?.let(vm::muat)
        onPauseOrDispose { vm.henti() }
    }

    // Dikira semula setiap minit: selepas tengah malam kad "hari ini" dan Batal tidak lagi memaparkan
    // log semalam walaupun skrin terbuka tanpa sentuhan (TimelineView iOS).
    val hariIni by produceState(tarikhTempatan(LocalDate.now())) {
        while (true) {
            value = tarikhTempatan(LocalDate.now())
            delay(60_000)
        }
    }

    // Tost sepanjang skrin hidup: ralat 6 saat, berjaya 3 saat (iOS). Teks diselesaikan dengan
    // konteks aktiviti supaya bahasa aplikasi semasa digunakan.
    LaunchedEffect(vm) {
        vm.pesan.collectLatest { p ->
            val ms = if (p is PesanQada.Dikurang) 3000L else 6000L
            withTimeoutOrNull(ms) { snack.showSnackbar(p.teks(konteks), duration = SnackbarDuration.Indefinite) }
        }
    }

    val mesejGagalAuto = stringResource(R.string.qada_auto_gagal)

    fun masuk() {
        val a = aktiviti ?: return
        if (sedangMasuk) return
        sedangMasuk = true
        ralatMasuk = false
        skop.launch {
            try {
                bekas.akaun.masukGoogle(a)
            } catch (e: GetCredentialCancellationException) {
                // Dibatalkan pengguna: tiada mesej.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ralatMasuk = true
            } finally {
                sedangMasuk = false
            }
        }
    }

    // Ketik di luar medan baki atau mula menatal: lepaskan fokus, jadi papan kekunci tutup dan nombor
    // yang ditaip disimpan (RekodQadaTab). Seret sahaja, bukan tatal oleh aturcara (bawa medan ke pandangan).
    val fokus = LocalFocusManager.current
    val ketikMedan = remember { KetikMedan() }
    val skrol = rememberSkrolKepala()
    LaunchedEffect(skrol, fokus) {
        skrol.interactionSource.interactions.collect { if (it is DragInteraction.Start) fokus.clearFocus() }
    }
    Column(
        Modifier.fillMaxSize().ketikLuarMedan(ketikMedan, fokus).verticalScroll(skrol)
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas() + 16.dp, bottom = ruangBawah()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when {
            uid == null -> KadMasukQada(sedangMasuk, ralatMasuk, ::masuk)
            k.rekodDimuat -> {
                val sibuk = k.memuat || k.menyimpan
                KepalaQada()
                NotisQadaAuto(bahasa)
                KadBakiQada(k.rekod, sibuk, bahasa, vm::ubahKadar)
                RekodQadaTab(
                    rekod = k.rekod,
                    hariIni = hariIni,
                    sibuk = sibuk,
                    ubahBaki = ubahBaki,
                    onUbahBaki = { ubahBaki = it },
                    onSatu = vm::qadaSatu,
                    onBatal = vm::batal,
                    onUbahKira = vm::ubahKira,
                    onTambahKira = vm::tambahKira,
                    onMenaip = vm::aturMenaip,
                    ketikMedan = ketikMedan,
                )
                KadSuisQadaAuto { skop.launch { tunjukToast(snack, mesejGagalAuto, 6000) } }
            }
            dimuatUntuk != uid || k.memuat -> RangkaQada()
            // Muat gagal: tiada tulisan sehingga muat berjaya, jadi tiada kawalan (bukan baki sifar).
            else -> GagalMuatQada { vm.muat(uid) }
        }
    }
}

// ---- Gagal muat ----

/** Muat gagal: tajuk, sebab dan Cuba lagi, tanpa baki atau kawalan. */
@Composable
private fun GagalMuatQada(onCubaLagi: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.qada_tajuk), style = paparan(36.sp, 40.sp), modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.qada_gagal_muat), color = MaterialTheme.colorScheme.onSurfaceVariant)
        ButangPil(stringResource(R.string.data_cuba_lagi), onClick = onCubaLagi)
    }
}

// ---- Belum log masuk ----

/** Kad log masuk web: cip lima waktu, tajuk, huraian, butang Google dan nota peribadi. */
@Composable
private fun KadMasukQada(sedang: Boolean, ralat: Boolean, onMasuk: () -> Unit) {
    val skema = MaterialTheme.colorScheme
    Kad(Modifier.fillMaxWidth(), padding = 24.dp) {
        Row(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SolatQada.entries.forEach { CipWaktuQada(it) }
        }
        Text(
            stringResource(R.string.qada_jejak_tajuk),
            style = paparan(36.sp, 40.sp),
            modifier = Modifier.padding(top = 24.dp).semantics { heading() },
        )
        Text(
            stringResource(R.string.qada_jejak_huraian),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 29.sp),
            color = skema.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (ralat) {
            Text(
                stringResource(R.string.tetapan_log_masuk_gagal),
                style = MaterialTheme.typography.bodyMedium, color = skema.error,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        ButangPil(
            stringResource(if (sedang) R.string.jejak_masuk_sedang else R.string.jejak_masuk),
            Modifier.padding(top = 24.dp),
            enabled = !sedang,
            onClick = onMasuk,
        )
        Text(
            stringResource(R.string.qada_rekod_peribadi),
            style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

// ---- Kepala ----

/** Tajuk halaman. */
@Composable
private fun KepalaQada() {
    Text(
        stringResource(R.string.qada_tajuk),
        style = paparan(36.sp, 40.sp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).semantics { heading() },
    )
}

// ---- Kad baki ----

/** Jawapan utama skrin: baki qada, dengan kadar harian, streak dan anggaran siap sebaris di bawahnya. */
@Composable
private fun KadBakiQada(rekod: RekodQada, sibuk: Boolean, bahasa: String, onKadar: (Int) -> Unit) {
    val skema = MaterialTheme.colorScheme
    val p = LocalPalet.current
    val jumlah = rekod.kira.jumlah
    val anggaran = anggaranSiap(jumlah, rekod.kadarHarian, bahasa, LocalDate.now())
    val lembut = skema.onPrimaryContainer.copy(alpha = 0.8f)
    val bulanPendek = stringArrayResource(R.array.nama_bulan_pendek)
    Column(Modifier.fillMaxWidth().clip(BentukKad).background(skema.primaryContainer).padding(16.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.qada_baki_qada), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = lembut)
                Text("$jumlah", style = angkaPaparan(48.sp), color = skema.primary)
            }
            Text(
                stringResource(if (jumlah == 0) R.string.qada_tiada_baki else R.string.qada_solat_lagi),
                Modifier.weight(1f).padding(bottom = 6.dp),
                style = MaterialTheme.typography.bodyMedium, color = lembut, textAlign = TextAlign.End,
            )
        }
        if (jumlah > 0 || anggaran != null) {
            Row(
                Modifier.padding(top = 16.dp).fillMaxWidth().height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(16.dp)).background(skema.surfaceContainer.copy(alpha = 0.6f))
                    .padding(vertical = 12.dp),
            ) {
                Lajur(Icons.Outlined.EventAvailable, W_QADA, stringResource(R.string.qada_kadar_harian)) {
                    Row(Modifier.height(28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        ButangBulatQada(
                            Icons.Outlined.Remove, stringResource(R.string.qada_kurang_kadar), p.w[W_QADA], skema.surfaceVariant,
                            saiz = 26.dp, kotak = 28.dp, aktif = !sibuk && rekod.kadarHarian > 1,
                        ) { onKadar(-1) }
                        Text(
                            "${rekod.kadarHarian}", Modifier.widthIn(min = 20.dp),
                            style = angkaPaparan(20.sp), color = p.w[W_QADA], textAlign = TextAlign.Center,
                        )
                        ButangBulatQada(
                            Icons.Outlined.Add, stringResource(R.string.qada_tambah_kadar), p.w[W_QADA], skema.surfaceVariant,
                            saiz = 26.dp, kotak = 28.dp, aktif = !sibuk,
                        ) { onKadar(1) }
                    }
                }
                Pemisah()
                val streak = rekod.streak
                Lajur(Icons.Outlined.LocalFireDepartment, W_QADA, stringResource(R.string.qada_streak), Modifier.semantics(mergeDescendants = true) { }) {
                    Row(Modifier.height(28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("$streak", Modifier.alignByBaseline(), style = angkaPaparan(20.sp), color = p.w[W_QADA])
                        Text(pluralStringResource(R.plurals.qada_hari, streak), Modifier.alignByBaseline(), style = MaterialTheme.typography.bodySmall, color = lembut)
                    }
                }
                Pemisah()
                Lajur(Icons.Outlined.CalendarToday, W_QADA, stringResource(R.string.qada_anggaran_selesai)) {
                    if (anggaran != null) {
                        val tarikh = tarikhQada(anggaran.tarikh, bulanPendek)
                        Column(
                            Modifier.clearAndSetSemantics { contentDescription = "${anggaran.label}, $tarikh" },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(Modifier.height(28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${anggaran.nilai}", Modifier.alignByBaseline(), style = angkaPaparan(20.sp), color = p.w[W_QADA])
                                Text(anggaran.unit, Modifier.alignByBaseline(), style = MaterialTheme.typography.bodySmall, color = lembut)
                            }
                            Text(tarikh, fontSize = 11.sp, lineHeight = 13.sp, color = lembut, maxLines = 1, softWrap = false)
                        }
                    } else {
                        Box(Modifier.height(28.dp), contentAlignment = Alignment.Center) {
                            Text("-", style = MaterialTheme.typography.bodyMedium, color = lembut)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Pemisah() {
    Box(
        Modifier.fillMaxHeight().padding(vertical = 2.dp).width(1.dp)
            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)),
    )
}

@Composable
private fun RowScope.Lajur(ikon: ImageVector, i: Int, label: String, modifier: Modifier = Modifier, isi: @Composable () -> Unit) {
    val p = LocalPalet.current
    Column(
        modifier.weight(1f).padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(ikon, null, tint = p.w[i], modifier = Modifier.size(12.dp))
            Text(
                label, fontSize = 11.sp, lineHeight = 13.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        isi()
    }
}

// ---- Rangka muat ----

/**
 * Rangka muat (RangkaMuat web), blok demi blok dengan susun atur log masuk: tajuk,
 * kad baki (tanpa jalur statistik), tajuk "Baki mengikut waktu" dan butang, dua baris
 * nota, dan kad lima baris.
 */
@Composable
private fun RangkaQada() {
    val skema = MaterialTheme.colorScheme
    val batang = skema.surfaceVariant
    val atasAksen = skema.surfaceContainer.copy(alpha = 0.6f)
    val labelMemuat = stringResource(R.string.qada_memuat)
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = labelMemuat },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.qada_tajuk), Modifier.fillMaxWidth().padding(bottom = 8.dp), style = paparan(36.sp, 40.sp))
        Row(
            Modifier.fillMaxWidth().clip(BentukKad).background(skema.primaryContainer).padding(16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.qada_baki_qada), style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium, color = skema.onPrimaryContainer.copy(alpha = 0.8f),
                )
                Box(Modifier.size(40.dp, 52.dp).clip(RoundedCornerShape(12.dp)).background(atasAksen))
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.padding(bottom = 8.dp).size(144.dp, 14.dp).clip(CircleShape).background(atasAksen))
        }
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.qada_baki_mengikut_waktu), Modifier.weight(1f), style = paparan(24.sp, 30.sp))
                Box(Modifier.clip(CircleShape).background(batang)) {
                    ButangPil(stringResource(R.string.qada_ubah_baki), Modifier.alpha(0f), utama = false) { }
                }
            }
            Column(Modifier.padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(batang))
                Box(Modifier.fillMaxWidth(0.4f).height(14.dp).clip(CircleShape).background(batang))
            }
            Kad(Modifier.fillMaxWidth().padding(top = 8.dp), padding = 0.dp) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    SolatQada.entries.forEachIndexed { i, _ ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(warnaPembahagi()))
                        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(batang))
                            Box(Modifier.size(64.dp, 16.dp).clip(CircleShape).background(batang))
                            Spacer(Modifier.weight(1f))
                            Box(Modifier.size(48.dp, 24.dp).clip(CircleShape).background(batang))
                        }
                    }
                }
            }
        }
        // Kad suis qada automatik (dimasukkan dalam rangka, seperti web).
        Kad(Modifier.fillMaxWidth(), padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(200.dp, 16.dp).clip(CircleShape).background(batang))
                    Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(batang))
                    Box(Modifier.size(120.dp, 14.dp).clip(CircleShape).background(batang))
                }
                Box(Modifier.size(52.dp, 32.dp).clip(CircleShape).background(batang))
            }
        }
    }
}
