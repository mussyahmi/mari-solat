package app.marisolat.amalan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.ButangPil
import app.marisolat.ui.CipIkon
import app.marisolat.ui.Kad
import app.marisolat.ui.LembaranKaca
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.warnaPembahagi
import kotlinx.coroutines.launch
import java.util.Locale

/* ── Amalan saya (tab Ringkasan, web `page.tsx` ~843-880) ───────────── */

/** Teks jadual satu amalan, seperti `teksJadual` web. */
@Composable
internal fun teksJadual(j: Jadual?): String {
    val hari = stringArrayResource(R.array.nama_hari)
    return when (j) {
        null, Jadual.Harian -> stringResource(R.string.jejak_jadual_setiap_hari)
        is Jadual.Hari -> j.hari.sortedBy { (it + 6) % 7 }.joinToString(", ") { hari[it] }
        is Jadual.HijriTarikh -> stringResource(R.string.jejak_jadual_hijri, j.tarikh.sorted().joinToString(", "))
        Jadual.Syawal -> stringResource(R.string.jejak_jadual_syawal, SASARAN_SYAWAL)
    }
}

/** Senarai semua amalan dengan susun semula, ubah dan padam. [senarai] sudah disusun. */
@Composable
fun AmalanSaya(
    senarai: List<Amalan>,
    bahasa: String,
    onAlih: (Int, Int) -> Unit,
    onUbah: (Amalan) -> Unit,
    onPadam: (Amalan) -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val p = LocalPalet.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(R.string.jejak_amalan_saya), style = paparan(24.sp, 30.sp),
            modifier = Modifier.semantics { heading() },
        )
        Kad(Modifier.fillMaxWidth(), padding = 16.dp) {
            senarai.forEachIndexed { i, a ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height1().background(warnaPembahagi()))
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Amalan lalai memakai warna tema (PALET_UTAMA web); yang lain warna paletnya sendiri.
                        if (adalahLalai(a)) {
                            CipIkon(ikonAmalan(a), skema.primary, skema.primaryContainer, saiz = 36.dp, saizIkon = 16.dp)
                        } else {
                            val k = indeksWarna(a)
                            CipIkon(ikonAmalan(a), p.w[k], p.lembut[k], saiz = 36.dp, saizIkon = 16.dp)
                        }
                        Column(Modifier.weight(1f)) {
                            // Nama dibalut, bukan dipotong: mesti terbaca penuh pada skrin sempit.
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                itemVerticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(a.nama, fontWeight = FontWeight.Medium)
                                if (adalahLalai(a)) LencanaLalai()
                            }
                            Text(
                                when (a.jenis) {
                                    "sasaran" -> stringResource(
                                        R.string.jejak_sehari, a.sasaran ?: 1, unitPapar(a.unit, bahasa, a.sasaran ?: 1),
                                    )
                                    "zikir" -> stringResource(R.string.jejak_zikir_waktu, a.item?.size ?: 0)
                                    "solat" -> stringResource(R.string.jejak_lima_waktu)
                                    else -> teksJadual(a.jadual)
                                },
                                style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
                            )
                        }
                    }
                    // Tindakan di baris sendiri: tiga sasaran 48dp tidak muat di sebelah nama pada skrin sempit.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        // Solat dan Zikir sentiasa di atas, jadi tiada anak panah untuknya.
                        if (a.jenis == "solat" || a.jenis == "zikir") {
                            val nota = stringResource(R.string.jejak_disemat_nota)
                            Box(
                                Modifier.size(48.dp).semantics { contentDescription = nota },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.PushPin, null, Modifier.size(16.dp), tint = skema.onSurfaceVariant.copy(alpha = 0.6f))
                            }
                        } else {
                            IkonTindakan(Icons.Filled.ArrowUpward, stringResource(R.string.jejak_naik), aktif = bolehNaik(i)) { onAlih(i, -1) }
                            IkonTindakan(Icons.Filled.ArrowDownward, stringResource(R.string.jejak_turun), aktif = bolehTurun(i, senarai.size)) { onAlih(i, 1) }
                        }
                        IkonTindakan(Icons.Filled.Edit, stringResource(R.string.jejak_ubah, a.nama)) { onUbah(a) }
                        if (bolehPadam(a)) {
                            val label = stringResource(R.string.jejak_padam_amalan, a.nama)
                            Box(
                                Modifier.heightIn(min = 48.dp).clip(CircleShape)
                                    .clickable(role = Role.Button) { onPadam(a) }
                                    .padding(horizontal = 12.dp)
                                    .semantics { contentDescription = label },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    stringResource(R.string.jejak_padam), style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium, color = skema.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun Modifier.height1(): Modifier = this.heightIn(min = 1.dp, max = 1.dp)

/** Ikon boleh ketik, sasaran 48dp; 25% bila dimatikan (web `disabled:opacity-25`). */
@Composable
internal fun IkonTindakan(ikon: androidx.compose.ui.graphics.vector.ImageVector, label: String, aktif: Boolean = true, onKlik: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .clickable(enabled = aktif, role = Role.Button, onClick = onKlik)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(ikon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (aktif) 1f else 0.25f))
    }
}

/** Lencana "Lalai" (web `LencanaLalai`). */
@Composable
private fun LencanaLalai() {
    val nota = stringResource(R.string.jejak_lalai_nota)
    Box(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp).semantics { contentDescription = nota },
    ) {
        Text(
            stringResource(R.string.jejak_lalai).uppercase(Locale.ROOT), fontSize = 11.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/* ── Borang amalan (web `BorangAmalan.tsx`) ─────────────────────────── */

@Composable
private fun LabelBorang(teks: String) {
    Text(
        teks.uppercase(Locale.ROOT), style = MaterialTheme.typography.bodySmall,
        letterSpacing = 1.2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun MedanBorang(
    nilai: String,
    onUbah: (String) -> Unit,
    modifier: Modifier = Modifier,
    petunjuk: String = "",
    maks: Int = 60,
    papanKekunci: KeyboardOptions = KeyboardOptions.Default,
    tindakan: KeyboardActions = KeyboardActions.Default,
    label: String? = null,
) {
    val skema = MaterialTheme.colorScheme
    BasicTextField(
        value = nilai,
        onValueChange = { onUbah(it.take(maks)) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = skema.onSurface),
        cursorBrush = SolidColor(skema.primary),
        keyboardOptions = papanKekunci,
        keyboardActions = tindakan,
        modifier = modifier.then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
        decorationBox = { medan ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).border(1.dp, skema.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (nilai.isEmpty() && petunjuk.isNotEmpty()) {
                    Text(petunjuk, style = MaterialTheme.typography.bodyLarge, color = skema.onSurfaceVariant.copy(alpha = 0.7f))
                }
                medan()
            }
        },
    )
}

/** Cip pil togol (web `cip`): terisi primary bila aktif. */
@Composable
private fun CipPilihan(label: String, aktif: Boolean, lebar: Dp? = null, onKlik: () -> Unit) {
    val skema = MaterialTheme.colorScheme
    Box(
        Modifier.minimumInteractiveComponentSize().then(if (lebar != null) Modifier.width(lebar) else Modifier)
            .heightIn(min = 34.dp).clip(CircleShape)
            .background(if (aktif) skema.primary else Color.Transparent)
            .border(1.dp, if (aktif) skema.primary else skema.outline, CircleShape)
            .clickable(role = Role.Checkbox, onClick = onKlik)
            .padding(horizontal = if (lebar != null) 0.dp else 14.dp)
            .semantics { selected = aktif },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = MaterialTheme.typography.bodyMedium,
            color = if (aktif) skema.onPrimary else skema.onSurface,
        )
    }
}

private val JENIS_BORANG = listOf("sasaran", "solat", "zikir", "jadual")

@Composable
private fun namaJenis(k: String) = stringResource(
    when (k) {
        "sasaran" -> R.string.borang_jenis_sasaran
        "solat" -> R.string.borang_jenis_solat
        "zikir" -> R.string.borang_jenis_zikir
        else -> R.string.borang_jenis_jadual
    },
)

@Composable
private fun huraianJenis(k: String) = stringResource(
    when (k) {
        "sasaran" -> R.string.borang_jenis_sasaran_huraian
        "solat" -> R.string.borang_jenis_solat_huraian
        "zikir" -> R.string.borang_jenis_zikir_huraian
        else -> R.string.borang_jenis_jadual_huraian
    },
)

/**
 * Lembaran amalan baru (asal null) atau ubah. [onSimpan] dan [onPadam] mengembalikan benar bila
 * berjaya; lembaran ditutup dan, bila gagal, mesej tinggal di dalamnya supaya draf tidak hilang.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LembaranBorang(
    asal: Amalan?,
    hariIni: String,
    onTutup: () -> Unit,
    onSimpan: suspend (DrafAmalan, String) -> Boolean,
    onPadam: (suspend () -> Boolean)?,
) {
    val skema = MaterialTheme.colorScheme
    val p = LocalPalet.current
    val gelap = LocalGelap.current
    val skop = rememberCoroutineScope()
    val unitLalai = stringResource(R.string.borang_unit_lalai)
    val unitGanti = stringResource(R.string.borang_unit_ganti)
    val namaHari = stringArrayResource(R.array.nama_hari)
    // Dilekap semula setiap kali dibuka supaya draf bermula dari asal.
    var d by remember { mutableStateOf(asal?.let(::drafDari) ?: drafBaru(hariIni, unitLalai)) }
    var itemBaru by remember { mutableStateOf("") }
    var menyimpan by remember { mutableStateOf(false) }
    var sahPadam by remember { mutableStateOf(false) }
    var gagal by remember { mutableStateOf<Int?>(null) }
    val sah = sahDraf(d)

    fun tambah() {
        d = d.copy(item = tambahItem(d.item, itemBaru))
        itemBaru = ""
    }

    LembaranKaca(onTutup, penuh = true) { tutup ->
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text(
                stringResource(if (asal != null) R.string.borang_ubah else R.string.borang_baru),
                style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() },
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabelBorang(stringResource(R.string.borang_nama))
                MedanBorang(
                    d.nama, { d = d.copy(nama = it) }, Modifier.fillMaxWidth(),
                    petunjuk = stringResource(R.string.borang_contoh_nama),
                    label = stringResource(R.string.borang_nama),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabelBorang(stringResource(R.string.borang_warna))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    repeat(6) { i ->
                        val pilih = d.warna == i
                        val label = stringResource(R.string.borang_warna_n, i + 1)
                        Box(
                            Modifier.size(48.dp).clip(CircleShape)
                                .clickable(role = Role.RadioButton) { d = d.copy(warna = i) }
                                .semantics { contentDescription = label; selected = pilih },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(42.dp).then(if (pilih) Modifier.border(2.dp, skema.onSurface, CircleShape) else Modifier)
                                    .padding(if (pilih) 4.dp else 3.dp),
                            ) {
                                Box(
                                    Modifier.fillMaxSize().clip(CircleShape).background(p.w[i]),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    // Warna palet gelap cerah: tanda semak gelap supaya kontras.
                                    if (pilih) Icon(
                                        Icons.Filled.Check, null, Modifier.size(16.dp),
                                        tint = if (gelap) Color(0xFF1B1B1F) else Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Jenis menentukan bagaimana rekod lama dinilai, jadi ia tidak boleh ditukar selepas amalan dicipta.
            if (asal == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabelBorang(stringResource(R.string.borang_jenis))
                    Column {
                        JENIS_BORANG.forEachIndexed { n, k ->
                            if (n > 0) Box(Modifier.fillMaxWidth().height1().background(warnaPembahagi()))
                            val pilih = d.jenis == k
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .clickable(role = Role.RadioButton) { d = d.copy(jenis = k) }
                                    .padding(vertical = 12.dp).semantics { selected = pilih },
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier.padding(top = 2.dp).size(20.dp).clip(CircleShape)
                                        .background(if (pilih) skema.primary else Color.Transparent)
                                        .border(1.dp, if (pilih) skema.primary else skema.outline, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (pilih) Icon(Icons.Filled.Check, null, Modifier.size(12.dp), tint = skema.onPrimary)
                                }
                                Column {
                                    Text(namaJenis(k), fontWeight = FontWeight.Medium)
                                    Text(huraianJenis(k), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            if (d.jenis == "sasaran") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.width(112.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LabelBorang(stringResource(R.string.borang_sehari))
                        MedanBorang(
                            d.sasaran?.toString() ?: "", { d = d.copy(sasaran = sasaranDariTeks(it)) }, Modifier.fillMaxWidth(),
                            papanKekunci = KeyboardOptions(keyboardType = KeyboardType.Number),
                            label = stringResource(R.string.borang_sehari),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LabelBorang(stringResource(R.string.borang_unit))
                        MedanBorang(
                            d.unit ?: "", { d = d.copy(unit = it) }, Modifier.fillMaxWidth(),
                            petunjuk = unitLalai, maks = 20, label = stringResource(R.string.borang_unit),
                        )
                    }
                }
            }

            if (d.jenis == "zikir") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LabelBorang(stringResource(R.string.borang_selepas_solat))
                    Column {
                        d.item.forEachIndexed { i, it ->
                            if (i > 0) Box(Modifier.fillMaxWidth().height1().background(warnaPembahagi()))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                BasicTextField(
                                    value = it.nama,
                                    onValueChange = { v -> d = d.copy(item = namaItem(d.item, it.id, v.take(60))) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = skema.onSurface),
                                    cursorBrush = SolidColor(skema.primary),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically),
                                )
                                IkonTindakan(Icons.Filled.ArrowUpward, stringResource(R.string.borang_naik), aktif = i > 0) {
                                    d = d.copy(item = alihItem(d.item, i, -1))
                                }
                                IkonTindakan(Icons.Filled.ArrowDownward, stringResource(R.string.borang_turun), aktif = i < d.item.size - 1) {
                                    d = d.copy(item = alihItem(d.item, i, 1))
                                }
                                Box(
                                    Modifier.heightIn(min = 48.dp).clip(CircleShape)
                                        .clickable(role = Role.Button) { d = d.copy(item = buangItem(d.item, it.id)) }
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(stringResource(R.string.borang_buang), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MedanBorang(
                            itemBaru, { itemBaru = it }, Modifier.weight(1f),
                            petunjuk = stringResource(R.string.borang_contoh_zikir),
                            papanKekunci = KeyboardOptions(imeAction = ImeAction.Done),
                            tindakan = KeyboardActions(onDone = { tambah() }),
                            label = stringResource(R.string.borang_tambah),
                        )
                        val bolehTambah = itemBaru.trim().isNotEmpty()
                        Row(
                            Modifier.alpha(if (bolehTambah) 1f else 0.4f).heightIn(min = 48.dp).clip(CircleShape)
                                .border(1.dp, skema.outline, CircleShape)
                                .clickable(enabled = bolehTambah, role = Role.Button) { tambah() }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Add, null, Modifier.size(16.dp), tint = skema.onSurface)
                            Text(stringResource(R.string.borang_tambah), style = MaterialTheme.typography.bodyMedium, color = skema.onSurface)
                        }
                    }
                }
            }

            if (d.jenis == "jadual") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabelBorang(stringResource(R.string.borang_bila))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "hari" to R.string.borang_jadual_hari, "hijri" to R.string.borang_jadual_hijri,
                            "syawal" to R.string.borang_jadual_syawal, "harian" to R.string.borang_jadual_harian,
                        ).forEach { (k, teks) ->
                            CipPilihan(stringResource(teks), jenisJadual(d.jadual) == k) { d = d.copy(jadual = jadualUntuk(k)) }
                        }
                    }
                    when (val j = d.jadual) {
                        is Jadual.Hari -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            URUTAN_HARI_BORANG.forEach { h ->
                                CipPilihan(namaHari[h], h in j.hari) { d = d.copy(jadual = togolHari(j, h)) }
                            }
                        }
                        is Jadual.HijriTarikh -> FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (1..30).forEach { t ->
                                CipPilihan(t.toString(), t in j.tarikh, lebar = 48.dp) { d = d.copy(jadual = togolTarikhHijri(j, t)) }
                            }
                        }
                        Jadual.Syawal -> Text(
                            stringResource(R.string.borang_syawal, SASARAN_SYAWAL),
                            style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
                        )
                        Jadual.Harian -> {}
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabelBorang(stringResource(R.string.borang_mula))
                MedanTarikh(
                    stringResource(R.string.borang_mula), d.mula, Modifier.fillMaxWidth(), hingga = hariIni, tanpaLabel = true,
                ) { d = d.copy(mula = it) }
                Text(stringResource(R.string.borang_mula_huraian), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
            }

            gagal?.let {
                Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = skema.error)
            }

            if (sahPadam && asal != null && onPadam != null) {
                // Pengesahan padam menggantikan baris butang: Padam hanya menjadi butang utama di sini.
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.borang_padam_sedia), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.borang_padam_kekal), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                        ButangPil(stringResource(R.string.borang_batal), utama = false, enabled = !menyimpan) { sahPadam = false }
                        Box(
                            Modifier.alpha(if (menyimpan) 0.6f else 1f).heightIn(min = 48.dp).clip(CircleShape).background(skema.error)
                                .clickable(enabled = !menyimpan, role = Role.Button) {
                                    menyimpan = true
                                    gagal = null
                                    skop.launch {
                                        val ok = onPadam()
                                        menyimpan = false
                                        if (ok) tutup { } else gagal = R.string.jejak_gagal_padam
                                    }
                                }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.borang_padam), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = skema.onError)
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (asal != null && onPadam != null) {
                        Box(
                            Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.Button) { sahPadam = true }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.borang_padam), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = skema.error)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    ButangPil(stringResource(R.string.borang_batal), utama = false) { tutup { } }
                    ButangPil(stringResource(R.string.borang_simpan), enabled = sah && !menyimpan) {
                        menyimpan = true
                        gagal = null
                        skop.launch {
                            val ok = onSimpan(d, unitGanti)
                            menyimpan = false
                            if (ok) tutup { } else gagal = R.string.jejak_gagal_simpan_amalan
                        }
                    }
                }
            }
        }
    }
}
