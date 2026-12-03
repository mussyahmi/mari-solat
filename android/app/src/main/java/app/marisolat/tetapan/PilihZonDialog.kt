package app.marisolat.tetapan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.marisolat.R
import app.marisolat.solat.ApiSolat
import app.marisolat.solat.Zon
import app.marisolat.ui.Kad
import app.marisolat.ui.tema.paparan
import kotlinx.coroutines.CancellationException

/**
 * Pemilih zon, gaya dialog zon di /tetapan web: tajuk paparan, pilih negeri dahulu kemudian zon
 * (daerah dengan pil kod), "← Semua negeri" untuk kembali. Medan carian ialah tambahan aplikasi:
 * bila diisi, ia menapis semua zon terus tanpa memilih negeri.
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
    val tinggiMaks = (LocalConfiguration.current.screenHeightDp * 0.8f).dp
    Dialog(onDismissRequest = onTutup) {
        Kad(Modifier.fillMaxWidth().heightIn(max = tinggiMaks), bentuk = RoundedCornerShape(28.dp), padding = 24.dp) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Semasa mencari, hasil merentas semua negeri: tajuk umum, tiada pautan kembali.
                    val mencari = cari.isNotBlank()
                    Text(negeri?.takeUnless { mencari } ?: stringResource(R.string.zon_dialog_tajuk), style = paparan(24.sp, 30.sp))
                    if (negeri != null && !mencari) {
                        Text(
                            stringResource(R.string.zon_semua_negeri),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clip(CircleShape).clickable { negeri = null },
                        )
                    } else {
                        Text(
                            stringResource(R.string.zon_pilih_negeri),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onTutup, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Outlined.Close, stringResource(R.string.zon_tutup),
                        Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextField(
                value = cari,
                onValueChange = { cari = it },
                placeholder = { Text(stringResource(R.string.zon_cari)) },
                leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(18.dp)) },
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
            val hasil = senarai
            Box(Modifier.padding(top = 8.dp)) {
                when {
                    hasil == null -> Text(
                        stringResource(R.string.zon_memuat), Modifier.padding(vertical = 24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    hasil.isFailure -> Column(Modifier.padding(vertical = 24.dp)) {
                        Text(stringResource(R.string.zon_senarai_gagal), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { cubaan++ }, shape = CircleShape, modifier = Modifier.padding(top = 16.dp)) {
                            Text(stringResource(R.string.data_cuba_lagi))
                        }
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
                                            .clickable { negeri = n }.padding(horizontal = 12.dp, vertical = 12.dp),
                                    )
                                }
                            } else if (zonDipapar.isEmpty()) {
                                item {
                                    Text(
                                        stringResource(R.string.zon_tiada_padanan), Modifier.padding(vertical = 24.dp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                items(zonDipapar, key = { it.jakimCode }) { z -> BarisZon(z, tunjukNegeri = q.isNotEmpty()) { onPilih(z) } }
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
