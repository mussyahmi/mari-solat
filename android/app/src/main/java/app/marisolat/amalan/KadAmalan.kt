package app.marisolat.amalan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WbTwilight
import app.marisolat.ui.AlertKaca
import app.marisolat.ui.BentukMenuKaca
import app.marisolat.ui.isiKacaPop
import app.marisolat.ui.tema.LocalGelap
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.integerArrayResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.marisolat.R
import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import app.marisolat.ui.tema.BentukKad
import app.marisolat.ui.tema.LocalPalet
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

private fun ikonAmalan(a: Amalan): ImageVector = when {
    a.jenis == "solat" -> Icons.Filled.WbTwilight
    a.jenis == "zikir" -> Icons.Filled.Spa
    adalahQuran(a) -> Icons.AutoMirrored.Filled.MenuBook
    a.jenis == "jadual" -> Icons.Filled.EventAvailable
    else -> Icons.Filled.TrackChanges
}

/** Kad putih dengan cip ikon berwarna dan tajuk; setiap amalan ada warnanya sendiri. */
@Composable
private fun KadDasar(a: Amalan, subtajuk: String?, content: @Composable () -> Unit) {
    val p = LocalPalet.current
    val i = indeksWarna(a)
    app.marisolat.ui.Kad(Modifier.fillMaxWidth(), jarak = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Amalan lalai memakai warna tema (PALET_UTAMA web); yang lain warna paletnya sendiri.
            if (adalahLalai(a)) {
                app.marisolat.ui.CipIkon(ikonAmalan(a), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, saiz = 44.dp)
            } else {
                app.marisolat.ui.CipIkon(ikonAmalan(a), p.w[i], p.lembut[i], saiz = 44.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(a.nama, fontWeight = FontWeight.SemiBold)
                if (subtajuk != null) {
                    Text(subtajuk, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KadSolat(a: Amalan, log: LogHari?, onTogol: (Waktu) -> Unit) {
    val dibuat = log?.solat.orEmpty()
    KadDasar(a, stringResource(R.string.jejak_solat_siap, dibuat.count { it in SLOT })) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WAKTU_FARDU.forEach { w ->
                val nama = stringResource(labelWaktuFardu(w))
                val aktif = w.name.lowercase() in dibuat
                FilterChip(
                    selected = aktif,
                    onClick = { onTogol(w) },
                    label = { Text(nama) },
                    leadingIcon = if (aktif) ({ Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(16.dp)) }) else null,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = warnaWaktu(w),
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true, selected = aktif,
                        borderColor = warnaWaktu(w).copy(alpha = 0.5f), selectedBorderColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KadZikir(a: Amalan, log: LogHari?, onTogol: (Waktu, String) -> Unit) {
    val item = a.item.orEmpty()
    val n = log?.n ?: item.size
    KadDasar(a, stringResource(R.string.jejak_selepas_setiap)) {
        if (item.isEmpty()) return@KadDasar
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WAKTU_FARDU.forEach { w ->
                val slot = log?.slot?.get(w.name.lowercase()).orEmpty()
                val lengkap = slotLengkap(log, w.name.lowercase(), item.size)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(warnaWaktu(w)))
                        Text(stringResource(labelWaktuFardu(w)), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.jejak_waktu_kira, minOf(slot.size, n), n),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (lengkap) warnaWaktu(w) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item.forEach { z ->
                            val aktif = z.id in slot
                            FilterChip(
                                selected = aktif,
                                onClick = { onTogol(w, z.id) },
                                label = { Text(z.nama) },
                                leadingIcon = if (aktif) ({ Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(16.dp)) }) else null,
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = warnaWaktuLembut(w),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedLeadingIconColor = warnaWaktu(w),
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true, selected = aktif,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant, selectedBorderColor = warnaWaktu(w),
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Pengira(a: Amalan, jumlah: Int, sasaran: Int, unit: String, onUbah: (Int) -> Unit) {
    val warna = LocalPalet.current.w[indeksWarna(a)]
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(
            onClick = { onUbah(-1) },
            enabled = jumlah > 0,
            colors = IconButtonDefaults.filledTonalIconButtonColors(),
        ) { Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.jejak_kurang)) }
        Text(
            stringResource(R.string.jejak_kira, jumlah, sasaran, unit),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (jumlah >= sasaran) warna else MaterialTheme.colorScheme.onSurface,
        )
        IconButton(
            onClick = { onUbah(1) },
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = warna, contentColor = Color.White),
        ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.jejak_tambah)) }
    }
}

/**
 * Pengira muka surat, sasaran hari ini beserta baki (Quran sahaja) dan penanda bacaan terakhir.
 * [baki] ialah baki terkumpul sebelum hari ini; [dilunas] > 0 jika hari ini melunaskan baki.
 */
@Composable
fun KadQuran(
    a: Amalan, log: LogHari?, bahasa: String, baki: Int, dilunas: Int,
    onUbah: (Int) -> Unit, onBuka: (Penanda) -> Unit, onSimpanPenanda: (Int, Int) -> Unit,
) {
    val sasaran = maxOf(a.sasaran ?: 1, 1)
    val unit = unitPapar(a.unit, bahasa, sasaran)
    val nama = stringArrayResource(R.array.surah_nama)
    var dialog by remember { mutableStateOf(false) }
    val sub = if (baki > 0) stringResource(R.string.jejak_perlu, sasaran + baki, unit, sasaran, baki)
    else stringResource(R.string.jejak_sasaran, sasaran, unit)
    KadDasar(a, sub) {
        Pengira(a, log?.jumlah ?: 0, sasaran, unit, onUbah)
        if (dilunas > 0) {
            Text(stringResource(R.string.jejak_dilunas, dilunas), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
        }
        val p = a.penanda
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.jejak_terakhir), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (p != null) "${nama.getOrElse(p.surah - 1) { p.surah.toString() }} ${p.surah}:${p.ayat}" else stringResource(R.string.jejak_tiada_penanda),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                )
            }
            if (p != null) TextButton(onClick = { onBuka(p) }) { Text(stringResource(R.string.jejak_buka)) }
            TextButton(onClick = { dialog = true }) { Text(stringResource(R.string.jejak_kemas)) }
        }
    }
    if (dialog) DialogPenanda(a.penanda, onSimpan = { s, y -> dialog = false; onSimpanPenanda(s, y) }, onTutup = { dialog = false })
}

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
    AlertKaca(
        onTutup = onTutup,
        tajuk = { Text(stringResource(R.string.jejak_terakhir)) },
        isi = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.jejak_penanda_huraian), style = MaterialTheme.typography.bodyMedium)
                Box {
                    OutlinedButton(onClick = { menu = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Text("${stringResource(R.string.jejak_surah)}: $surah. ${nama[surah - 1]}", Modifier.weight(1f))
                    }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        // Menu ialah tetingkap timbul tanpa kabur latar, jadi isian hampir legap.
                        shape = BentukMenuKaca,
                        containerColor = isiKacaPop(kabur = false),
                        border = BorderStroke(0.5.dp, if (LocalGelap.current) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f)),
                    ) {
                        nama.forEachIndexed { i, n ->
                            DropdownMenuItem(text = { Text("${i + 1}. $n") }, onClick = { surah = i + 1; menu = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = teksAyat,
                    onValueChange = { v -> teksAyat = v.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.jejak_ayat, maks)) },
                    isError = !sah,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        sahkan = { Button(onClick = { onSimpan(surah, ayat!!) }, enabled = sah) { Text(stringResource(R.string.jejak_simpan)) } },
        batal = { TextButton(onClick = onTutup) { Text(stringResource(R.string.jejak_batal)) } },
    )
}

/** Amalan `sasaran` biasa: pengira tanpa baki. */
@Composable
fun KadSasaran(a: Amalan, log: LogHari?, bahasa: String, onUbah: (Int) -> Unit) {
    val sasaran = maxOf(a.sasaran ?: 1, 1)
    val unit = unitPapar(a.unit, bahasa, sasaran)
    KadDasar(a, stringResource(R.string.jejak_sasaran, sasaran, unit)) {
        Pengira(a, log?.jumlah ?: 0, sasaran, unit, onUbah)
    }
}

/** Amalan berjadual (puasa sunat dsb.): satu togol selesai, dipaparkan pada hari yang dijadualkan sahaja. */
@Composable
fun KadJadual(a: Amalan, log: LogHari?, onTogol: () -> Unit) {
    val siap = log?.selesai == true
    val warna = LocalPalet.current.w[indeksWarna(a)]
    KadDasar(a, null) {
        FilterChip(
            selected = siap,
            onClick = onTogol,
            label = { Text(stringResource(if (siap) R.string.jejak_selesai else R.string.jejak_belum_selesai)) },
            leadingIcon = if (siap) ({ Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(16.dp)) }) else null,
            shape = CircleShape,
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = warna, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White,
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true, selected = siap, borderColor = warna.copy(alpha = 0.5f), selectedBorderColor = Color.Transparent,
            ),
        )
    }
}
