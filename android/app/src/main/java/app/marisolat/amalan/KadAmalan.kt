package app.marisolat.amalan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import app.marisolat.ui.bayangKad
import app.marisolat.ui.warnaSempadan
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.key
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import app.marisolat.ui.warnaPembahagi
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.integerArrayResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import app.marisolat.ui.BentukMenuKaca
import app.marisolat.ui.ButangPil
import app.marisolat.ui.ketikLuas
import androidx.compose.material3.minimumInteractiveComponentSize
import app.marisolat.ui.LembaranKaca
import app.marisolat.ui.isiKacaPop
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.TABULAR
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.tema.warnaAmaran
import app.marisolat.ui.tema.warnaWaktu
import app.marisolat.ui.tema.warnaWaktuLembut

/** Indeks palet bagi amalan ini, sama dengan `warnaAmalan` web. */
fun indeksWarna(a: Amalan): Int = Math.floorMod(a.warna ?: a.susunan, 6)

fun labelWaktuFardu(w: Waktu): Int = when (w) {
    Waktu.SUBUH -> R.string.waktu_subuh
    Waktu.ZOHOR -> R.string.waktu_zohor
    Waktu.ASAR -> R.string.waktu_asar
    Waktu.MAGHRIB -> R.string.waktu_maghrib
    Waktu.ISYAK -> R.string.waktu_isyak
    else -> error("Bukan waktu fardu")
}

internal fun ikonAmalan(a: Amalan): ImageVector = when {
    a.jenis == "solat" -> Icons.Filled.WbTwilight
    a.jenis == "zikir" -> Icons.Filled.Spa
    adalahQuran(a) -> Icons.AutoMirrored.Filled.MenuBook
    a.jenis == "jadual" -> Icons.Filled.EventAvailable
    else -> Icons.Filled.TrackChanges
}

/**
 * Tajuk bahagian di atas kad (`TajukBahagian` web): cip 36 ikon amalan, nama paparan 20, lencana Lalai
 * bagi amalan permulaan, dan [kanan] di hujung (butang Haid / Nifas pada Solat).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun TajukAmalan(a: Amalan, kanan: (@Composable () -> Unit)? = null) {
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    val lalai = adalahLalai(a)
    val i = indeksWarna(a)
    // Seperti flex-wrap web: bila nama, lencana dan butang tidak muat, butang jatuh ke baris sendiri di kanan.
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().semantics { heading() },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(16.dp)).background(if (lalai) skema.primaryContainer else p.lembut[i]),
                contentAlignment = Alignment.Center,
            ) { Icon(ikonAmalan(a), null, Modifier.size(18.dp), tint = if (lalai) skema.primary else p.w[i]) }
            // Nama dibalut (sehingga dua baris), tidak dipotong.
            Text(a.namaTampil(), Modifier.weight(1f, fill = false), style = paparan(20.sp, 26.sp), maxLines = 2)
            if (lalai) LencanaLalai()
        }
        if (kanan != null) Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { kanan() }
    }
}

/**
 * Bahagian amalan: tajuk (nama) di atas, kemudian kad putih yang tajuknya ialah status ([tajuk]) dengan
 * [subtajuk] di bawahnya; sama seperti web. [pudar] hanya memudarkan kad, bukan tajuk.
 */
@Composable
private fun KadDasar(
    a: Amalan, tajuk: String, subtajuk: String?, kanan: (@Composable () -> Unit)? = null, pudar: Float = 1f,
    kepalaAtas: (@Composable () -> Unit)? = null, siap: Boolean = false,
    onBulatan: (() -> Unit)? = null, labelBulatan: String? = null, content: @Composable () -> Unit,
) {
    val p = LocalPalet.current
    val i = indeksWarna(a)
    val skema = MaterialTheme.colorScheme
    val warna = if (adalahLalai(a)) skema.primary else p.w[i]
    val latar = if (siap) (if (adalahLalai(a)) skema.primaryContainer.copy(alpha = 0.7f) else p.lembut[i]).compositeOver(skema.surfaceContainer) else skema.surfaceContainer
    val sempadan = if (siap) warna.copy(alpha = 0.35f) else app.marisolat.ui.warnaSempadan()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TajukAmalan(a, kepalaAtas)
        app.marisolat.ui.Kad(Modifier.fillMaxWidth(), latar = latar, sempadan = sempadan, jarak = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Bulatan status 56 (web KepalaAmalan): ikon dalam cincin 3dp bertinta; penuh bergradien dengan tanda semak bila siap.
                Box(
                    Modifier.alpha(pudar).size(56.dp).clip(CircleShape)
                        .then(
                            if (siap) Modifier.background(Brush.linearGradient(listOf(warna, warna.copy(alpha = 0.8f))))
                            else Modifier.background(skema.surfaceContainer).border(3.dp, warna.copy(alpha = 0.35f), CircleShape),
                        )
                        .then(
                            if (onBulatan != null) Modifier.clickable(role = Role.Checkbox, onClick = onBulatan)
                                .semantics { selected = siap; if (labelBulatan != null) contentDescription = labelBulatan }
                            else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (siap) Icon(Icons.Filled.Check, null, Modifier.size(28.dp), tint = inkAtas(warna))
                    else Icon(ikonAmalan(a), null, Modifier.size(24.dp), tint = warna)
                }
                Column(Modifier.weight(1f).alpha(pudar), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(tajuk, fontWeight = FontWeight.SemiBold)
                    if (subtajuk != null) {
                        Text(subtajuk, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                // Tanpa weight: butang mengambil lebar sebenarnya sahaja (had 180dp), dan tajuk mendapat selebihnya.
                if (kanan != null) Box(Modifier.widthIn(max = 180.dp)) { kanan() }
            }
            Column(Modifier.alpha(pudar), verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
        }
    }
}

/**
 * Cip togol berbentuk pil (CipTogol iOS, FilterChip web): tanda semak apabila aktif. Tinggi
 * minimum 34 (kawasan sentuh 48, DESIGN.md §5), teks 14/500, tanda 12 tebal, pad 10 di kiri bila
 * aktif (14 bila tidak).
 */
@Composable
private fun CipTogol(
    label: String,
    aktif: Boolean,
    latarAktif: Color,
    teksAktif: Color,
    ikonAktif: Color,
    sempadan: Color,
    sempadanAktif: Color,
    labelAksesibiliti: String? = null,
    enabled: Boolean = true,
    aksi: () -> Unit,
) {
    val bentuk = CircleShape
    Row(
        Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 34.dp)
            .clip(bentuk)
            .background(if (aktif) latarAktif else Color.Transparent)
            .border(1.dp, if (aktif) sempadanAktif else sempadan, bentuk)
            .clickable(enabled = enabled, role = Role.Checkbox, onClick = aksi)
            .semantics(mergeDescendants = true) {
                selected = aktif
                if (labelAksesibiliti != null) contentDescription = labelAksesibiliti
            }
            .padding(start = if (aktif) 10.dp else 14.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (aktif) Icon(Icons.Filled.Check, null, Modifier.size(12.dp), tint = ikonAktif)
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (aktif) teksAktif else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val FORMAT_JAM: java.time.format.DateTimeFormatter =
    java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH).withZone(app.marisolat.solat.MYT)

private fun jam(m: Map<Waktu, java.time.Instant>?, w: Waktu): String? = m?.get(w)?.let(FORMAT_JAM::format)

/**
 * Lima baris waktu (web `SenaraiSolat`): nama, masa (Subuh disertai Syuruk), tag "sekarang" pada
 * waktu berjalan, dan bulatan tanda. [masa] kosong = baris tanpa masa. [boleh] false = tiada bulatan
 * (tarikh sebelum amalan bermula, seperti web).
 */
@Composable
fun KadSolat(
    a: Amalan, log: LogHari?, uzur: String? = null,
    masa: Map<Waktu, java.time.Instant>? = null, kini: java.time.Instant? = null, boleh: Boolean = true,
    kepala: (@Composable () -> Unit)? = null,
    onTogol: (Waktu) -> Unit,
) {
    val dibuat = log?.solat.orEmpty()
    val skema = MaterialTheme.colorScheme
    val semasa = if (kini != null) waktuSemasa(masa, kini) else null
    val syuruk = stringResource(R.string.waktu_syuruk)
    // Gaya "tidak dijadualkan hari ini" yang sama (opacity-55 web): kad dipudarkan dan tidak boleh ditanda.
    // Butang Haid / Nifas dalam kepala tidak dipudarkan, hanya selebihnya kad.
    Box {
        // Hari uzur: tiada kiraan "n daripada 5", label uzur sudah cukup.
        KadDasar(
            a,
            if (uzur != null) stringResource(if (uzur == "haid") R.string.uzur_label_haid else R.string.uzur_label_nifas)
            else stringResource(R.string.jejak_solat_siap, dibuat.count { it in SLOT }),
            if (uzur != null) null else stringResource(R.string.jejak_lima_waktu),
            pudar = if (uzur != null) 0.55f else 1f, kepalaAtas = kepala,
            siap = uzur == null && dibuat.count { it in SLOT } == SLOT.size,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WAKTU_FARDU.forEach { w ->
                    val nama = stringResource(labelWaktuFardu(w))
                    val ada = w.name.lowercase() in dibuat
                    val sekarang = semasa == w
                    val warna = warnaWaktu(w)
                    val masaTeks = jam(masa, w)?.let { m ->
                        if (w == Waktu.SUBUH) jam(masa, Waktu.SYURUK)?.let { "$m · $syuruk $it" } ?: m else m
                    }
                    val bentuk = RoundedCornerShape(16.dp)
                    val label = stringResource(R.string.jejak_tanda_solat, nama)
                    Row(
                        Modifier.fillMaxWidth().clip(bentuk)
                            .background(if (sekarang) warnaWaktuLembut(w) else skema.surfaceVariant.copy(alpha = 0.5f))
                            .border(1.dp, if (sekarang) warna.copy(alpha = 0.45f) else skema.outlineVariant.copy(alpha = 0.5f), bentuk)
                            .padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(nama, fontWeight = FontWeight.Bold)
                                if (sekarang) {
                                    Text(
                                        stringResource(R.string.jejak_sekarang), style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold, color = skema.onSurface,
                                        modifier = Modifier.clip(CircleShape).background(skema.surface.copy(alpha = 0.7f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            if (masaTeks != null) {
                                Text(
                                    masaTeks, style = MaterialTheme.typography.bodySmall.merge(TABULAR),
                                    color = if (sekarang) skema.onSurface else skema.onSurfaceVariant,
                                )
                            }
                        }
                        if (boleh) {
                            // Sasaran sentuh 48, bulatan kelihatan 36 seperti web (size-9).
                            Box(
                                Modifier.size(48.dp).clip(CircleShape)
                                    .clickable(enabled = uzur == null, role = Role.Checkbox) { onTogol(w) }
                                    .semantics { contentDescription = label; selected = ada },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape)
                                        .then(if (ada) Modifier.background(warna) else Modifier.border(2.5.dp, warna.copy(alpha = 0.55f), CircleShape)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (ada) Icon(Icons.Filled.Check, null, Modifier.size(20.dp), tint = inkAtas(warna))
                                }
                            }
                        }
                    }
                }
            }
            val im = jam(masa, Waktu.IMSAK)
            val sy = jam(masa, Waktu.SYURUK)
            val dh = jam(masa, Waktu.DHUHA)
            if (im != null && sy != null && dh != null) {
                Text(
                    "${stringResource(R.string.waktu_imsak)} $im · $syuruk $sy · ${stringResource(R.string.waktu_dhuha)} $dh",
                    style = MaterialTheme.typography.bodySmall.merge(TABULAR), color = skema.onSurfaceVariant,
                )
            }
        }
    }
}

/** Warna teks/ikon di atas isian [warna]: onPrimary bagi primary; selainnya dakwat gelap pada mod gelap (palet terang). */
@Composable
fun inkAtas(warna: Color): Color {
    val skema = MaterialTheme.colorScheme
    return when {
        warna == skema.primary -> skema.onPrimary
        LocalGelap.current -> Color(0xFF1B1B1F)
        else -> Color.White
    }
}

/** Amalan yang tidak dijadualkan pada hari dipilih: kad dipudarkan (opacity-55 web) dengan tajuk "Tiada jadual hari ini". */
@Composable
fun KadPudar(a: Amalan) {
    Box(Modifier.alpha(0.55f)) {
        KadDasar(
            a, stringResource(R.string.jejak_tiada_jadual_hari),
            if (a.jenis == "jadual") teksJadual(a.jadual) else stringResource(R.string.jejak_belum_bermula),
        ) {}
    }
}

/** Bar kemajuan 8dp ke arah jumlah perlu hari ini (web `h-2`); [amaran] mewarnakannya dengan warna amaran. */
@Composable
private fun BarKemajuan(kadar: Double, warna: Color) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth(kadar.toFloat().coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(warna))
    }
}

/**
 * Kad Zikir: lima segmen, satu baris bagi setiap waktu (bulatan tanda semua, kiraan, anak panah) yang
 * membuka senarai zikir, dan senarai boleh
 * diubah terus di sini (web `BarisZikir`). Setiap perubahan disimpan serta-merta.
 */
@Composable
fun KadZikir(
    a: Amalan, log: LogHari?, hariIni: Boolean, sekarang: String?,
    onTogol: (Waktu, String) -> Unit,
    onTulisSlot: (Waktu, List<String>) -> Unit,
    onSimpanSenarai: (List<ItemZikir>) -> Unit,
    onBuang: (ItemZikir) -> Unit,
) {
    val item = a.item.orEmpty()
    val n = item.size
    val skema = MaterialTheme.colorScheme
    val warna = if (adalahLalai(a)) skema.primary else LocalPalet.current.w[indeksWarna(a)]
    var ubah by remember { mutableStateOf(false) }
    // Satu waktu terbuka pada satu masa; hari ini bermula dengan waktu semasa terbuka (web `buka`).
    // Kunci pada `sekarang != null`: waktu solat dimuat selepas kad muncul, jadi buka sekali lagi apabila ia tiba.
    var buka by remember(hariIni, sekarang != null) { mutableStateOf(if (hariIni) sekarang else null) }
    val bukaLabel = stringResource(R.string.jejak_zikir_terbuka)
    val tutupLabel = stringResource(R.string.jejak_zikir_tertutup)
    // Nama yang sedang ditaip (belum dikemas), supaya Siap menyimpannya walau medan masih berfokus.
    val draf = remember { mutableStateMapOf<String, String>() }
    val fokusUtama = LocalFocusManager.current
    val papar = logPapar(log, n, hariIni)
    val siap = bilWaktuSiap(log, n, hariIni)
    val labelUbah = stringResource(R.string.jejak_zikir_ubah_senarai)
    KadDasar(
        a, stringResource(R.string.jejak_zikir_bil_waktu, siap), stringResource(R.string.jejak_selepas_setiap), siap = siap == SLOT.size,
        kanan = {
            Row(
                Modifier.heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (ubah) warna else skema.surfaceVariant)
                    .clickable(role = Role.Button) {
                        if (ubah) {
                            fokusUtama.clearFocus()
                            val baru = terapkanNama(item, draf)
                            if (baru != item) onSimpanSenarai(baru)
                            draf.clear()
                        }
                        ubah = !ubah
                    }
                    .semantics { contentDescription = labelUbah; selected = ubah }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val teks = if (ubah) inkAtas(warna) else skema.primary
                Icon(if (ubah) Icons.Filled.Check else Icons.Filled.Edit, null, Modifier.size(16.dp), tint = teks)
                if (ubah) Text(stringResource(R.string.jejak_zikir_siap), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = teks)
            }
        },
    ) {
        if (ubah) {
            SenaraiUbah(item, warna, draf, onSimpanSenarai, onBuang)
            return@KadDasar
        }
        // Lima segmen, satu bagi setiap waktu: sekali pandang berapa yang tinggal.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            segmenWaktu(papar, n).forEach { sg ->
                Box(
                    Modifier.weight(1f).height(8.dp).clip(CircleShape).background(
                        when (sg) {
                            Segmen.PENUH -> warna
                            Segmen.SEPARA -> warna.copy(alpha = 0.4f)
                            Segmen.KOSONG -> skema.outlineVariant
                        },
                    ),
                )
            }
        }
        if (item.isEmpty()) return@KadDasar
        Column {
            WAKTU_FARDU.forEach { w ->
                val kunci = w.name.lowercase()
                val slot = papar?.slot?.get(kunci).orEmpty()
                val lengkap = slotLengkap(papar, kunci, n)
                val terbuka = buka == kunci
                val namaWaktu = stringResource(labelWaktuFardu(w))
                val labelSemua = stringResource(R.string.jejak_tanda_waktu, namaWaktu)
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Bulatan menanda semua zikir waktu itu sekali gus (web tulisSlot); selebihnya baris membuka senarai.
                        Box(
                            Modifier.size(48.dp).clip(CircleShape)
                                .clickable(role = Role.Checkbox) { onTulisSlot(w, if (lengkap) emptyList() else item.map { it.id }) }
                                .semantics { contentDescription = labelSemua; selected = lengkap },
                            contentAlignment = Alignment.Center,
                        ) { TandaBulat(lengkap, separa = !lengkap && slot.isNotEmpty(), warna = warna) }
                        Row(
                            Modifier.weight(1f).heightIn(min = 48.dp)
                                .clickable(role = Role.Button) { buka = if (terbuka) null else kunci }
                                .semantics { stateDescription = if (terbuka) bukaLabel else tutupLabel },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(namaWaktu, style = MaterialTheme.typography.bodyMedium)
                            if (kunci == sekarang) {
                                Text(stringResource(R.string.jejak_sekarang), style = MaterialTheme.typography.bodySmall, color = skema.primary)
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                stringResource(R.string.jejak_waktu_kira, minOf(slot.size, n), n),
                                style = MaterialTheme.typography.bodyMedium.merge(TABULAR), color = skema.onSurfaceVariant,
                            )
                            Icon(
                                Icons.Filled.KeyboardArrowDown, null,
                                Modifier.size(20.dp).rotate(if (terbuka) 180f else 0f), tint = skema.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                    }
                    if (terbuka) {
                        Column(Modifier.fillMaxWidth().padding(start = 36.dp, bottom = 8.dp)) {
                            item.forEach { z ->
                                val ada = z.id in slot
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        Modifier.weight(1f).heightIn(min = 48.dp)
                                            .clickable(role = Role.Checkbox) { onTogol(w, z.id) }
                                            .semantics(mergeDescendants = true) { selected = ada },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        TandaKotak(ada, warna)
                                        Text(
                                            z.nama, style = MaterialTheme.typography.bodyMedium,
                                            color = if (ada) skema.onSurfaceVariant else skema.onSurface,
                                            textDecoration = if (ada) TextDecoration.LineThrough else null,
                                        )
                                    }
                                    // Buang terus; tersasar dibetulkan dengan Buat asal pada toast.
                                    if (item.size > 1) {
                                        val labelBuang = stringResource(R.string.jejak_zikir_buang_n, z.nama)
                                        Box(
                                            Modifier.heightIn(min = 48.dp).clip(CircleShape)
                                                .clickable(role = Role.Button) { onBuang(z) }
                                                .semantics { contentDescription = labelBuang }
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(stringResource(R.string.jejak_zikir_buang), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = skema.error)
                                        }
                                    }
                                }
                            }
                            Box(
                                Modifier.heightIn(min = 48.dp).clip(CircleShape)
                                    .clickable(role = Role.Button) { onTulisSlot(w, if (lengkap) emptyList() else item.map { it.id }) }
                                    .padding(end = 12.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    stringResource(if (lengkap) R.string.jejak_kosongkan else R.string.jejak_tanda_semua),
                                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = warna,
                                )
                            }
                        }
                    }
                    if (w != WAKTU_FARDU.last()) Box(Modifier.fillMaxWidth().height1().background(warnaPembahagi()))
                }
            }
        }
        // Jalan pintas untuk menambah zikir: membuka mod ubah terus pada medan tambah.
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CircleShape)
                .border(1.dp, warna.copy(alpha = 0.4f), CircleShape)
                .clickable(role = Role.Button) { ubah = true },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.Add, null, Modifier.size(16.dp), tint = warna)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.jejak_zikir_tambah), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = warna)
        }
    }
}

/** Bulatan tanda waktu (web `TandaBulat`): penuh bila lengkap, sempadan warna separa bila sebahagian. */
@Composable
private fun TandaBulat(aktif: Boolean, separa: Boolean, warna: Color) {
    Box(
        Modifier.size(24.dp).clip(CircleShape)
            .then(
                if (aktif) Modifier.background(warna)
                else Modifier.border(2.dp, if (separa) warna.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant, CircleShape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (aktif) Icon(Icons.Filled.Check, null, Modifier.size(14.dp), tint = inkAtas(warna))
    }
}

/** Kotak tanda zikir (web `TandaKotak`): segi empat bulat 20dp. */
@Composable
private fun TandaKotak(aktif: Boolean, warna: Color) {
    val bentuk = RoundedCornerShape(6.dp)
    Box(
        Modifier.size(20.dp).clip(bentuk)
            .then(if (aktif) Modifier.background(warna) else Modifier.border(2.dp, MaterialTheme.colorScheme.outlineVariant, bentuk)),
        contentAlignment = Alignment.Center,
    ) {
        if (aktif) Icon(Icons.Filled.Check, null, Modifier.size(12.dp), tint = inkAtas(warna))
    }
}

/** Mod ubah senarai zikir (web): nama dikemas apabila hilang fokus atau Selesai, naik/turun, buang, tambah. */
@Composable
private fun SenaraiUbah(item: List<ItemZikir>, warna: Color, draf: MutableMap<String, String>, onSimpan: (List<ItemZikir>) -> Unit, onBuang: (ItemZikir) -> Unit) {
    val skema = MaterialTheme.colorScheme
    var baru by remember { mutableStateOf("") }
    val tambah = {
        val senarai = tambahItem(item, baru)
        if (senarai !== item) { onSimpan(senarai); baru = "" }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(skema.surfaceVariant.copy(alpha = 0.5f)).padding(horizontal = 12.dp)) {
        item.forEachIndexed { i, z ->
            if (i > 0) Box(Modifier.fillMaxWidth().height1().background(warnaPembahagi()))
            key(z.id) {
                var teks by remember(z.nama) { mutableStateOf(z.nama) }
                val simpanNama = {
                    // Sudah dikemas oleh Siap/naik/turun jika tiada draf lagi: jangan tulis semula senarai lama.
                    if (draf.remove(z.id) != null) {
                        val nama = teks.trim()
                        if (nama.isNotEmpty() && nama != z.nama) onSimpan(namaItem(item, z.id, nama)) else teks = z.nama
                    }
                }
                val fokus = LocalFocusManager.current
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    var sudahFokus by remember { mutableStateOf(false) }
                    BasicTextField(
                        value = teks,
                        onValueChange = { teks = it.take(60); draf[z.id] = teks },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = skema.onSurface),
                        cursorBrush = SolidColor(skema.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { fokus.clearFocus() }),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically)
                            .onFocusChanged { f -> if (f.isFocused) sudahFokus = true else if (sudahFokus) { sudahFokus = false; simpanNama() } }
                            .semantics { contentDescription = z.nama },
                    )
                    IkonTindakan(Icons.Filled.ArrowUpward, stringResource(R.string.jejak_naik), aktif = i > 0) { fokus.clearFocus(); onSimpan(alihItem(terapkanNama(item, draf), i, -1)); draf.clear() }
                    IkonTindakan(Icons.Filled.ArrowDownward, stringResource(R.string.jejak_turun), aktif = i < item.size - 1) { fokus.clearFocus(); onSimpan(alihItem(terapkanNama(item, draf), i, 1)); draf.clear() }
                    val boleh = bolehBuangItem(item)
                    val labelBuang = stringResource(R.string.jejak_zikir_buang_n, z.nama)
                    Box(
                        Modifier.alpha(if (boleh) 1f else 0.25f).heightIn(min = 48.dp).clip(CircleShape)
                            .clickable(enabled = boleh, role = Role.Button) { onBuang(z) }
                            .semantics { contentDescription = labelBuang }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.jejak_zikir_buang), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = skema.error)
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val petunjuk = stringResource(R.string.jejak_zikir_baru)
        val labelTambah = stringResource(R.string.jejak_zikir_tambah)
        BasicTextField(
            value = baru,
            onValueChange = { baru = it.take(60) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = skema.onSurface),
            cursorBrush = SolidColor(skema.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { tambah() }),
            modifier = Modifier.weight(1f).semantics { contentDescription = labelTambah },
            decorationBox = { medan ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CircleShape).background(skema.surfaceVariant).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (baru.isEmpty()) Text(petunjuk, style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant.copy(alpha = 0.7f))
                    medan()
                }
            },
        )
        val boleh = baru.trim().isNotEmpty()
        val labelTambah2 = stringResource(R.string.jejak_zikir_tambah)
        Box(
            Modifier.size(48.dp).alpha(if (boleh) 1f else 0.4f).clip(CircleShape)
                .clickable(enabled = boleh, role = Role.Button) { tambah() }
                .semantics { contentDescription = labelTambah2 },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(warna), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, null, Modifier.size(20.dp), tint = inkAtas(warna))
            }
        }
    }
}

/** Pengira: bulatan 44 dalam sasaran 48 (tolak sekunder, tambah warna amalan) dan kiraan 24/600 berdigit selari. */
@Composable
private fun Pengira(a: Amalan, jumlah: Int, sasaran: Int, unit: String, onUbah: (Int) -> Unit) {
    val warna = LocalPalet.current.w[indeksWarna(a)]
    val skema = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BulatPengira(
            Icons.Filled.Remove, stringResource(R.string.jejak_kurang), skema.secondary, skema.onSecondary,
            aktif = jumlah > 0,
        ) { onUbah(-1) }
        Spacer(Modifier.width(8.dp).weight(1f))
        Text(
            stringResource(R.string.jejak_kira, jumlah, sasaran, unit),
            style = MaterialTheme.typography.bodyLarge.merge(TABULAR).copy(fontSize = 24.sp, lineHeight = 30.sp),
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = if (jumlah >= sasaran) warna else skema.onSurface,
        )
        Spacer(Modifier.width(8.dp).weight(1f))
        BulatPengira(Icons.Filled.Add, stringResource(R.string.jejak_tambah), warna, inkAtas(warna), aktif = true) { onUbah(1) }
    }
}

@Composable
private fun BulatPengira(ikon: ImageVector, label: String, latar: Color, warna: Color, aktif: Boolean, onKlik: () -> Unit) {
    // Sasaran sentuh 48 (Android), bulatan kelihatan 44 seperti iOS.
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .clickable(enabled = aktif, role = Role.Button, onClick = onKlik)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(44.dp).alpha(if (aktif) 1f else 0.4f).clip(CircleShape).background(latar),
            contentAlignment = Alignment.Center,
        ) {
            // Tanda tebal (SF Symbols 18 semibold); ikon Material diisi sudah setebal itu.
            Icon(ikon, null, Modifier.size(18.dp), tint = warna)
        }
    }
}

/**
 * Kad Quran seperti web (`KadQuran` seragam): bulatan status, tajuk dan subtajuk, pengira kapsul di kanan,
 * dan satu baris penanda bacaan terakhir. Nama amalan di atas kad (`TajukBahagian`), status ialah tajuk kad (`tunjukNama={false}` web).
 * [hariIni] ialah hari yang dipilih ialah hari ini; [baki] baki terkumpul sebelum hari ini; [dilunas] > 0
 * jika hari ini melunaskan baki.
 */
@Composable
fun KadQuran(
    a: Amalan, log: LogHari?, bahasa: String, baki: Int, dilunas: Int, hariIni: Boolean,
    onUbah: (Int) -> Unit, onBuka: (Penanda) -> Unit, onSimpanPenanda: (Int, Int) -> Unit,
) {
    val sasaran = maxOf(a.sasaran ?: 1, 1)
    val nama = stringArrayResource(R.array.surah_nama)
    var dialog by remember { mutableStateOf(false) }
    val dibuat = log?.jumlah ?: 0
    val k = kemajuanSasaran(sasaran, baki, dibuat)
    val siap = k.siap
    val skema = MaterialTheme.colorScheme
    val amaran = warnaAmaran()
    val status = stringResource(
        if (siap) (if (hariIni) R.string.jejak_q_dibaca else R.string.jejak_q_dibaca_lepas)
        else (if (hariIni) R.string.jejak_q_belum else R.string.jejak_q_belum_lepas),
    )
    val subtajuk = if (siap && baki > 0) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = amaran)) { append(stringResource(R.string.jejak_dilunas, baki)) }
        }
    } else if (baki > 0) {
        val unitPerlu = unitPapar(a.unit, bahasa, k.perlu)
        buildAnnotatedString {
            append(stringResource(R.string.jejak_q_perlu, k.perlu, unitPerlu))
            // Titik kekal di hujung baris pertama (ruang tak putus sebelumnya), ruang biasa selepasnya.
            append("\u00A0· ")
            // Sasaran + baki satu unit: baris putus selepas "·", tidak di dalamnya.
            append("$sasaran\u00A0+\u00A0")
            withStyle(SpanStyle(color = amaran)) { append(stringResource(R.string.jejak_q_baki, baki).replace(' ', '\u00A0')) }
        }
    } else {
        val u = unitPapar(a.unit, bahasa, 2)
        buildAnnotatedString {
            append(stringResource(R.string.jejak_q_unit_dibaca, u.replaceFirstChar { it.uppercase() }))
        }
    }
    val p = a.penanda
    val tajukPenanda = if (p != null) "${nama.getOrElse(p.surah - 1) { p.surah.toString() }} ${p.surah}:${p.ayat}" else stringResource(R.string.jejak_tiada_penanda)
    val latar = if (siap) skema.primaryContainer.copy(alpha = 0.7f).compositeOver(skema.surfaceContainer) else skema.surfaceContainer
    val sempadan = if (siap) skema.primary.copy(alpha = 0.35f) else warnaSempadan()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TajukAmalan(a)
        app.marisolat.ui.Kad(Modifier.fillMaxWidth(), latar = latar, sempadan = sempadan, padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Bulatan status: cincin 3dp bertinta tema dengan mushaf, atau penuh dengan tanda semak bila siap.
                Box(
                    Modifier.size(56.dp).clip(CircleShape)
                        .then(
                            if (siap) Modifier.background(Brush.linearGradient(listOf(skema.primary, skema.primary.copy(alpha = 0.8f))))
                            else Modifier.background(skema.surfaceContainer).border(3.dp, skema.primary.copy(alpha = 0.35f), CircleShape),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (siap) Icon(Icons.Filled.Check, null, Modifier.size(28.dp), tint = skema.onPrimary)
                    else IkonMushaf(skema.primary, Modifier.size(36.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(status, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtajuk, style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
                }
                // + / - juga menggerakkan penanda satu muka surat (jika ada), melalui laluan yang sama dengan Kemas kini.
                PengiraKapsul(dibuat) { dlt ->
                    onUbah(dlt)
                    a.penanda?.let { pn ->
                        val baru = if (dlt > 0) tambahMuka(pn) else tolakMuka(pn)
                        onSimpanPenanda(baru.surah, baru.ayat)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 16.dp).height(1.dp).background(skema.onSurface.copy(alpha = 0.05f)))
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.Bookmark, null, Modifier.size(16.dp), tint = skema.primary)
                Text("${stringResource(R.string.jejak_terakhir)}:", style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant, maxLines = 1)
                Text(tajukPenanda, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                ButangTeks(stringResource(R.string.jejak_kemas)) { dialog = true }
                if (p != null) ButangTeks(stringResource(R.string.jejak_buka), garis = true) { onBuka(p) }
            }
        }
    }
    if (dialog) DialogPenanda(a.penanda, onSimpan = { s, y -> onSimpanPenanda(s, y) }, onTutup = { dialog = false })
}

/** Pengira kapsul web: [-] kiraan [+], butang 44 (sasaran 48 pada skrin sentuh), kiraan 20 berdigit selari. */
@Composable
private fun PengiraKapsul(jumlah: Int, onUbah: (Int) -> Unit) {
    val skema = MaterialTheme.colorScheme
    Row(
        Modifier.bayangKad(CircleShape).clip(CircleShape).background(skema.surfaceContainer)
            .border(1.dp, skema.outlineVariant.copy(alpha = 0.6f), CircleShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PetakKapsul(Icons.Filled.Remove, stringResource(R.string.jejak_kurang), skema.onSurface, aktif = jumlah > 0) { onUbah(-1) }
        Text(
            jumlah.toString(), Modifier.width(28.dp),
            style = paparan(20.sp, 24.sp).merge(TABULAR),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        PetakKapsul(Icons.Filled.Add, stringResource(R.string.jejak_tambah), skema.primary, aktif = true) { onUbah(1) }
    }
}

@Composable
private fun PetakKapsul(ikon: ImageVector, label: String, warna: Color, aktif: Boolean, onKlik: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).alpha(if (aktif) 1f else 0.3f)
            .clickable(enabled = aktif, role = Role.Button, onClick = onKlik)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(ikon, null, Modifier.size(18.dp), tint = warna) }
}

/** Mushaf terbuka di atas rehal (IkonMushaf web, viewBox 32). */
@Composable
private fun IkonMushaf(warna: Color, modifier: Modifier = Modifier) {
    val halaman = Color.White
    Canvas(modifier) {
        val k = size.width / 32f
        fun o(x: Float, y: Float) = Offset(x * k, y * k)
        val tebal = 2.2f * k
        // Rehal.
        drawLine(warna, o(9f, 28f), o(22f, 18f), tebal, StrokeCap.Round)
        drawLine(warna, o(23f, 28f), o(10f, 18f), tebal, StrokeCap.Round)
        val kiri = Path().apply {
            moveTo(16f * k, 11f * k); cubicTo(12.5f * k, 8.6f * k, 8.5f * k, 8.4f * k, 4.5f * k, 9.6f * k)
            lineTo(4.5f * k, 20.6f * k); cubicTo(8.5f * k, 19.4f * k, 12.5f * k, 19.6f * k, 16f * k, 22f * k); close()
        }
        val kanan = Path().apply {
            moveTo(16f * k, 11f * k); cubicTo(19.5f * k, 8.6f * k, 23.5f * k, 8.4f * k, 27.5f * k, 9.6f * k)
            lineTo(27.5f * k, 20.6f * k); cubicTo(23.5f * k, 19.4f * k, 19.5f * k, 19.6f * k, 16f * k, 22f * k); close()
        }
        val garis = Stroke(1.6f * k, join = StrokeJoin.Round)
        drawPath(kiri, halaman); drawPath(kiri, warna, style = garis)
        drawPath(kanan, warna.copy(alpha = 0.18f)); drawPath(kanan, warna, style = garis)
        val baris = Stroke(1f * k, cap = StrokeCap.Round)
        val teks = warna.copy(alpha = 0.55f)
        for ((x0, y0, x1, y1) in listOf(
            listOf(7.5f, 12.6f, 13.5f, 13f), listOf(7.5f, 15.4f, 13.5f, 15.8f),
            listOf(18.5f, 13f, 24.5f, 12.6f), listOf(18.5f, 15.8f, 24.5f, 15.4f),
        )) drawLine(teks, o(x0, y0), o(x1, y1), baris.width, StrokeCap.Round)
        // Bintang kecil.
        val bintang = Path().apply {
            moveTo(16f * k, 3.2f * k); lineTo(16.7f * k, 4.8f * k); lineTo(18.3f * k, 5.5f * k); lineTo(16.7f * k, 6.2f * k)
            lineTo(16f * k, 7.8f * k); lineTo(15.3f * k, 6.2f * k); lineTo(13.7f * k, 5.5f * k); lineTo(15.3f * k, 4.8f * k); close()
        }
        drawPath(bintang, Color(0xFFFFC94A))
    }
}

/** Butang teks baris penanda: 14/600 primary, tinggi minimum 40 (kawasan sentuh 48); [garis] bagi pautan Buka. */
@Composable
private fun ButangTeks(label: String, garis: Boolean = false, onKlik: () -> Unit) {
    Box(
        Modifier.ketikLuas(menegak = 4.dp, mendatar = 0.dp, onClick = onKlik).heightIn(min = 40.dp).padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
            textDecoration = if (garis) TextDecoration.Underline else null,
        )
    }
}

/** Bacaan terakhir (DialogPenanda iOS): helaian kaca dengan pemilih surah dan medan ayat. */
@Composable
private fun DialogPenanda(asal: Penanda?, onSimpan: (Int, Int) -> Unit, onTutup: () -> Unit) {
    val nama = stringArrayResource(R.array.surah_nama)
    val bilAyat = integerArrayResource(R.array.surah_ayat)
    var surah by remember { mutableIntStateOf(asal?.surah?.coerceIn(1, 114) ?: 1) }
    var teksAyat by remember { mutableStateOf((asal?.ayat ?: 1).toString()) }
    var menu by remember { mutableStateOf(false) }
    val maks = bilAyat[surah - 1]
    val ayat = teksAyat.toIntOrNull()
    val sah = ayat != null && ayat in 1..maks
    val skema = MaterialTheme.colorScheme
    val bentuk = RoundedCornerShape(16.dp)
    LembaranKaca(onTutup, penuh = true) { tutup ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.jejak_terakhir), style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.jejak_penanda_huraian), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
            var lebarMedan by remember { mutableIntStateOf(0) }
            val ketumpatan = androidx.compose.ui.platform.LocalDensity.current
            val tinggiBaris = 48.dp
            Box {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(bentuk).border(1.dp, skema.outline, bentuk)
                        .onSizeChanged { lebarMedan = it.width }
                        .clickable(role = Role.DropdownList) { menu = true }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${stringResource(R.string.jejak_surah)}: $surah. ${nama[surah - 1]}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        fontWeight = FontWeight.Medium, color = skema.onSurface,
                    )
                    Icon(Icons.Filled.UnfoldMore, null, Modifier.size(18.dp), tint = skema.onSurfaceVariant)
                }
                val tatal = androidx.compose.foundation.rememberScrollState()
                // Buka dengan surah semasa kelihatan (jika boleh di tengah) seperti menu iPhone.
                LaunchedEffect(menu) {
                    if (menu) with(ketumpatan) { tatal.scrollTo(((surah - 1) * tinggiBaris.roundToPx() - 3 * tinggiBaris.roundToPx()).coerceAtLeast(0)) }
                }
                DropdownMenu(
                    expanded = menu,
                    onDismissRequest = { menu = false },
                    scrollState = tatal,
                    // Selebar medan, di bawahnya, setinggi kira-kira tujuh baris dan menatal di dalam.
                    modifier = Modifier.width(with(ketumpatan) { lebarMedan.toDp() }).heightIn(max = tinggiBaris * 7),
                    offset = androidx.compose.ui.unit.DpOffset(0.dp, 4.dp),
                    // Menu ialah tetingkap timbul tanpa kabur latar, jadi isian legap.
                    shape = BentukMenuKaca,
                    containerColor = isiKacaPop(kabur = false),
                    border = BorderStroke(0.5.dp, if (LocalGelap.current) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f)),
                ) {
                    nama.forEachIndexed { i, n ->
                        val dipilih = i + 1 == surah
                        DropdownMenuItem(
                            text = { Text("${i + 1}. $n", fontWeight = if (dipilih) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = if (dipilih) ({ Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = skema.primary) }) else null,
                            modifier = Modifier.heightIn(min = tinggiBaris).semantics { selected = dipilih },
                            onClick = { surah = i + 1; menu = false },
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.jejak_ayat, maks),
                    style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium,
                    color = if (sah) skema.onSurfaceVariant else skema.error,
                )
                val label = stringResource(R.string.jejak_ayat, maks)
                BasicTextField(
                    value = teksAyat,
                    onValueChange = { v -> teksAyat = v.filter(Char::isDigit).take(3) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = skema.onSurface),
                    cursorBrush = SolidColor(skema.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
                    decorationBox = { medan ->
                        Box(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .border(1.dp, if (sah) skema.outline else skema.error, bentuk)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) { medan() }
                    },
                )
            }
            Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ButangPil(stringResource(R.string.jejak_batal), utama = false) { tutup { } }
                ButangPil(stringResource(R.string.jejak_simpan), enabled = sah) {
                    val y = ayat ?: return@ButangPil
                    tutup { onSimpan(surah, y) }
                }
            }
        }
    }
}

/** Amalan `sasaran` biasa: pengira tanpa baki. */
@Composable
fun KadSasaran(a: Amalan, log: LogHari?, bahasa: String, onUbah: (Int) -> Unit) {
    val sasaran = maxOf(a.sasaran ?: 1, 1)
    val unit = unitPapar(a.unit, bahasa, sasaran)
    val k = kemajuanSasaran(sasaran, 0, log?.jumlah ?: 0)
    KadDasar(
        a, stringResource(if (k.siap) R.string.jejak_tercapai else R.string.jejak_belum_selesai),
        stringResource(R.string.jejak_sasaran, sasaran, unit), siap = k.siap,
    ) {
        Pengira(a, log?.jumlah ?: 0, sasaran, unit, onUbah)
        BarKemajuan(k.kadar, LocalPalet.current.w[indeksWarna(a)])
    }
}

/** Amalan berjadual (puasa sunat dsb.): satu togol selesai, dipaparkan pada hari yang dijadualkan sahaja. */
@Composable
fun KadJadual(a: Amalan, log: LogHari?, syawal: Int? = null, onTogol: () -> Unit) {
    val siap = log?.selesai == true
    val warna = LocalPalet.current.w[indeksWarna(a)]
    // Web: baris "n / 6 hari Syawal ini" bagi Syawal, selainnya teks jadual.
    val sub = if (syawal != null) stringResource(R.string.jejak_syawal_ini, syawal, SASARAN_SYAWAL) else teksJadual(a.jadual)
    KadDasar(
        a, stringResource(if (siap) R.string.jejak_selesai else R.string.jejak_belum_selesai), sub,
        siap = siap, onBulatan = onTogol, labelBulatan = a.namaTampil(),
    ) {}
}
