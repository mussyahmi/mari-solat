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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.AlertKaca
import app.marisolat.ui.ButangPil
import app.marisolat.ui.LembaranKaca
import app.marisolat.ui.PilSegmen
import app.marisolat.ui.tema.paparan
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** "yyyy-MM-dd" ke milisaat UTC tengah malam (format DatePicker Material) dan sebaliknya. */
private fun keMilis(s: String): Long = LocalDate.parse(s).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun keTarikh(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()

/** Pil bersempadan seperti PIL web; [lembut] = isian warna utama (uzur aktif). */
@Composable
private fun PilUzur(label: String, ikon: Boolean = false, lembut: Boolean = false, enabled: Boolean = true, aksi: () -> Unit) {
    val skema = MaterialTheme.colorScheme
    val warna = if (lembut) skema.primary else skema.onSurface
    // Pil kekal 34 tinggi; kawasan sentuh dibesarkan ke 48.
    Row(
        Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .background(if (lembut) skema.primary.copy(alpha = 0.1f) else androidx.compose.ui.graphics.Color.Transparent)
            .border(1.dp, if (lembut) skema.primary.copy(alpha = 0.4f) else skema.outlineVariant, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = aksi)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (ikon) Icon(Icons.Outlined.WaterDrop, null, Modifier.size(14.dp), tint = warna)
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = warna, maxLines = 1, softWrap = false)
    }
}

/** "22 Dis" daripada "2026-12-22". */
@Composable
private fun tarikhPendek(s: String): String {
    val bulan = stringArrayResource(R.array.nama_bulan_pendek)
    val d = LocalDate.parse(s)
    return "${d.dayOfMonth} ${bulan[d.monthValue - 1]}"
}

/**
 * Butang Haid / Nifas di Jejak Ibadah (ButangUzur web, iOS): lembaran untuk tambah atau ubah
 * rekod. Butang mengikut hari dipilih: jika [dipilih] dalam satu rekod, rekod itu dibuka untuk
 * diubah. Pil "Tamat awal" hanya bila hari dipilih ialah hari ini.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ButangUzur(stor: StorUzur, hariIni: String, dipilih: String, modifier: Modifier = Modifier, kanan: Boolean = false, onSembunyi: () -> Unit = {}) {
    val senarai by stor.senarai.collectAsState()
    val sibuk by stor.sibuk.collectAsState()
    val skop = rememberCoroutineScope()
    var buka by remember { mutableStateOf(false) }
    var gagal by remember { mutableStateOf(false) }
    val sembunyi by stor.sembunyi.collectAsState()
    val aktif = uzurPada(senarai, dipilih)
    if (!tunjukButangUzur(sembunyi, aktif)) return

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = if (kanan) Alignment.End else Alignment.Start) {
        FlowRow(
            horizontalArrangement = if (kanan) Arrangement.spacedBy(8.dp, Alignment.End) else Arrangement.spacedBy(8.dp),
            modifier = Modifier,
            verticalArrangement = Arrangement.spacedBy(0.dp)) {
            val label = if (aktif == null) stringResource(R.string.uzur_butang)
            else stringResource(
                if (aktif.jenis == "haid") R.string.uzur_haid_hingga else R.string.uzur_nifas_hingga,
                tarikhPendek(aktif.tamat),
            )
            PilUzur(label, ikon = true, lembut = aktif != null) { buka = true }
            if (aktif != null && dipilih == hariIni) {
                PilUzur(stringResource(R.string.uzur_tamat_awal), enabled = !sibuk) {
                    // Satu tulisan pada satu masa; StorUzur mengabaikan ketikan berganda.
                    skop.launch { gagal = !stor.tamatkan(aktif, hariIni) }
                }
            }
        }
        if (gagal) {
            Text(stringResource(R.string.uzur_gagal), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
    }
    if (buka) LembaranUzur(stor, hariIni, aktif, onSembunyi) { buka = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LembaranUzur(stor: StorUzur, hariIni: String, ada: Uzur?, onSembunyi: () -> Unit, onTutup: () -> Unit) {
    val skema = MaterialTheme.colorScheme
    val skop = rememberCoroutineScope()
    val sibuk by stor.sibuk.collectAsState()
    var jenis by remember { mutableStateOf(ada?.jenis ?: "haid") }
    var mula by remember { mutableStateOf(ada?.mula ?: hariIni) }
    var tamat by remember { mutableStateOf(ada?.tamat ?: tamatLalai("haid", hariIni)) }
    // Tamat yang disunting sendiri tidak lagi mengikut panjang lalai.
    var tamatDiubah by remember { mutableStateOf(ada != null) }
    var gagal by remember { mutableStateOf(false) }
    var sahPadam by remember { mutableStateOf(false) }
    val sah = sahUzur(Uzur(ada?.id ?: "", jenis, mula, tamat), hariIni)

    LembaranKaca(onTutup) { tutup ->
        val selesai = { kerja: suspend () -> Boolean ->
            gagal = false
            skop.launch { if (kerja()) tutup { } else gagal = true }
            Unit
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(stringResource(R.string.uzur_tajuk), style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() })
            PilSegmen(
                listOf("haid" to stringResource(R.string.uzur_haid), "nifas" to stringResource(R.string.uzur_nifas)),
                terpilih = jenis, penuh = true, padatMenegak = 10.dp,
            ) { j ->
                jenis = j
                if (!tamatDiubah) tamat = tamatLalai(j, mula)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MedanTarikh(stringResource(R.string.uzur_mula), mula, Modifier.weight(1f), hingga = hariIni) { s ->
                    mula = s
                    if (!tamatDiubah) tamat = tamatLalai(jenis, s)
                }
                MedanTarikh(stringResource(R.string.uzur_tamat), tamat, dari = mula, modifier = Modifier.weight(1f)) { s ->
                    tamat = s
                    tamatDiubah = true
                }
            }
            if (gagal) {
                Text(stringResource(R.string.uzur_gagal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = skema.error)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ada != null) {
                    Box48(stringResource(R.string.uzur_padam), skema.error, enabled = !sibuk) { sahPadam = true }
                }
                Spacer(Modifier.weight(1f))
                ButangPil(stringResource(R.string.uzur_batal), utama = false) { tutup { } }
                ButangPil(stringResource(R.string.uzur_simpan), enabled = sah && !sibuk) {
                    selesai { stor.simpan(ada?.id, jenis, mula, tamat) }
                }
            }
            // Hanya pada lembaran tambah: pengguna yang tidak memerlukan butang ini boleh menyembunyikannya.
            if (ada == null) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(
                        onClick = { tutup { onSembunyi() } },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            stringResource(R.string.uzur_sembunyi), style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium, color = skema.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        // Padam rekod mengubah kiraan Solat, jadi minta pengesahan dahulu (DESIGN.md §11).
        if (sahPadam && ada != null) {
            AlertKaca(
                onTutup = { sahPadam = false },
                tajuk = { Text(stringResource(R.string.uzur_padam_tajuk)) },
                isi = { Text(stringResource(R.string.uzur_padam_isi), color = skema.onSurface) },
                sahkan = {
                    Button(
                        onClick = { sahPadam = false; selesai { stor.padam(ada.id) } },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = skema.error, contentColor = skema.onError),
                    ) { Text(stringResource(R.string.uzur_padam_sahkan)) }
                },
                batal = {
                    OutlinedButton(
                        onClick = { sahPadam = false },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = skema.onSurface),
                    ) { Text(stringResource(R.string.uzur_batal)) }
                },
            )
        }
    }
}

/** Butang teks dengan sasaran sentuh 48 (Padam rekod). */
@Composable
private fun Box48(label: String, warna: androidx.compose.ui.graphics.Color, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = warna, maxLines = 1, softWrap = false)
    }
}

/** Sudut medan input, 16 dp (DESIGN.md §6: input bukan pil). */
private val BENTUK_MEDAN = RoundedCornerShape(16.dp)

/** Medan tarikh: kotak bersempadan yang membuka pemilih tarikh Material 3; [dari] / [hingga] inklusif. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MedanTarikh(
    label: String, nilai: String, modifier: Modifier = Modifier,
    dari: String? = null, hingga: String? = null, tanpaLabel: Boolean = false, onUbah: (String) -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val bulan = stringArrayResource(R.array.nama_bulan_pendek)
    var buka by remember { mutableStateOf(false) }
    val d = LocalDate.parse(nilai)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!tanpaLabel) Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(BENTUK_MEDAN).border(1.dp, skema.outline, BENTUK_MEDAN)
                .clickable(role = Role.Button) { buka = true }.padding(horizontal = 16.dp)
                .semantics { contentDescription = label },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${d.dayOfMonth} ${bulan[d.monthValue - 1]} ${d.year}",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp), fontWeight = FontWeight.Medium, color = skema.onSurface,
            )
        }
    }
    if (buka) {
        val minMs = dari?.let(::keMilis)
        val maksMs = hingga?.let(::keMilis)
        val keadaan = rememberDatePickerState(
            initialSelectedDateMillis = keMilis(nilai),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    (minMs == null || utcTimeMillis >= minMs) && (maksMs == null || utcTimeMillis <= maksMs)
            },
        )
        DatePickerDialog(
            onDismissRequest = { buka = false },
            confirmButton = {
                TextButton({
                    keadaan.selectedDateMillis?.let { onUbah(keTarikh(it)) }
                    buka = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = { TextButton({ buka = false }) { Text(stringResource(R.string.uzur_batal)) } },
        ) { DatePicker(keadaan) }
    }
}
