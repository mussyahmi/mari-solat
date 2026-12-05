package app.marisolat.tetapan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.solat.ApiSolat
import app.marisolat.solat.Zon
import app.marisolat.ui.ButangPil
import app.marisolat.ui.ketikLuas
import app.marisolat.ui.LembaranKaca
import app.marisolat.ui.tema.paparan
import kotlinx.coroutines.CancellationException

/**
 * Pemilih zon (PilihZonSkrin iOS, dialog zon di /tetapan web), dibentangkan sebagai helaian kaca:
 * tajuk paparan, pilih negeri dahulu kemudian zon (daerah dengan pil kod), "← Semua negeri" untuk
 * kembali. Medan carian ialah tambahan aplikasi: bila diisi, ia menapis semua zon terus tanpa
 * memilih negeri. Hari ini dan Tetapan berkongsi helaian ini.
 */
@Composable
fun PilihZonDialog(api: ApiSolat, onPilih: (Zon) -> Unit, onTutup: () -> Unit) {
    var cari by remember { mutableStateOf("") }
    var negeri by remember { mutableStateOf<String?>(null) }
    var cubaan by remember { mutableIntStateOf(0) }
    // null = memuat, Result.failure = gagal
    val senarai by produceState<Result<List<Zon>>?>(null, api, cubaan) {
        value = null
        value = try {
            Result.success(api.senaraiZon())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    val skema = MaterialTheme.colorScheme
    LembaranKaca(onTutup, Modifier.fillMaxHeight(), penuh = true) { tutup ->
        val mencari = cari.isNotBlank()
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Semasa mencari, hasil merentas semua negeri: tajuk umum, tiada pautan kembali.
                Text(
                    negeri?.takeUnless { mencari } ?: stringResource(R.string.zon_dialog_tajuk),
                    style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() },
                )
                if (negeri != null && !mencari) {
                    Text(
                        stringResource(R.string.zon_semua_negeri),
                        style = MaterialTheme.typography.bodyMedium, color = skema.primary,
                        modifier = Modifier.ketikLuas { negeri = null },
                    )
                } else {
                    Text(
                        stringResource(R.string.zon_pilih_negeri),
                        style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            // Sasaran 48 (Android), dianjak ke sudut supaya ikon sejajar dengan tepi kandungan.
            Box(
                Modifier.offset(x = 12.dp, y = (-12).dp).size(48.dp).clip(CircleShape)
                    .clickable(role = Role.Button) { tutup { } },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Close, stringResource(R.string.zon_tutup), Modifier.size(14.dp), tint = skema.onSurfaceVariant)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp).heightIn(min = 48.dp)
                .clip(CircleShape).background(skema.surfaceVariant).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Search, null, Modifier.size(15.dp), tint = skema.onSurfaceVariant)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (cari.isEmpty()) {
                    Text(stringResource(R.string.zon_cari), style = MaterialTheme.typography.bodyLarge, color = skema.onSurfaceVariant)
                }
                BasicTextField(
                    value = cari,
                    onValueChange = { cari = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = skema.onSurface),
                    cursorBrush = SolidColor(skema.primary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Search,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        val hasil = senarai
        Box(Modifier.weight(1f)) {
            when {
                hasil == null -> Text(
                    stringResource(R.string.zon_memuat), Modifier.padding(vertical = 24.dp),
                    color = skema.onSurfaceVariant,
                )
                hasil.isFailure -> Column(Modifier.padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.zon_senarai_gagal), color = skema.onSurfaceVariant)
                    ButangPil(stringResource(R.string.data_cuba_lagi)) { cubaan++ }
                }
                else -> {
                    val semua = hasil.getOrThrow()
                    val q = cari.trim().lowercase()
                    val zonDipapar = when {
                        q.isNotEmpty() -> semua.filter {
                            it.daerah.lowercase().contains(q) || it.negeri.lowercase().contains(q) ||
                                it.jakimCode.lowercase().contains(q)
                        }
                        negeri != null -> semua.filter { it.negeri == negeri }
                        else -> null
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (zonDipapar == null) {
                            items(semua.map { it.negeri }.distinct(), key = { it }) { n ->
                                Text(
                                    n,
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                        .clickable { negeri = n }.padding(12.dp),
                                )
                            }
                        } else if (zonDipapar.isEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.zon_tiada_padanan), Modifier.padding(vertical = 24.dp),
                                    color = skema.onSurfaceVariant,
                                )
                            }
                        } else {
                            items(zonDipapar, key = { it.jakimCode }) { z ->
                                BarisZon(z, tunjukNegeri = q.isNotEmpty()) { tutup { onPilih(z) } }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Satu zon: daerah dibiar membalut (satu zon boleh meliputi tujuh daerah) dan pil kod JAKIM. */
@Composable
private fun BarisZon(z: Zon, tunjukNegeri: Boolean, onKlik: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable(onClick = onKlik)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(z.daerah, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
            if (tunjukNegeri) {
                Text(z.negeri, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            z.jakimCode,
            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}
