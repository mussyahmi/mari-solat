package app.marisolat.tetapan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.marisolat.R
import app.marisolat.solat.ApiSolat
import app.marisolat.solat.Zon
import kotlinx.coroutines.CancellationException

/** Senarai zon boleh dicari. Dikongsi dengan skrin Tetapan. */
@Composable
fun PilihZonDialog(api: ApiSolat, onPilih: (Zon) -> Unit, onTutup: () -> Unit) {
    var cari by remember { mutableStateOf("") }
    // null = memuat, Result.failure = gagal
    val senarai by produceState<Result<List<Zon>>?>(null, api) {
        value = try {
            Result.success(api.senaraiZon())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text(stringResource(R.string.zon_dialog_tajuk)) },
        text = {
            Column {
                OutlinedTextField(
                    value = cari,
                    onValueChange = { cari = it },
                    label = { Text(stringResource(R.string.zon_cari)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val hasil = senarai
                when {
                    hasil == null -> Text(stringResource(R.string.zon_memuat), Modifier.padding(top = 16.dp))
                    hasil.isFailure -> Text(
                        stringResource(R.string.zon_senarai_gagal), Modifier.padding(top = 16.dp),
                        color = MaterialTheme.colorScheme.error,
                    )
                    else -> {
                        val q = cari.trim().lowercase()
                        val tapis = hasil.getOrThrow().filter {
                            q.isEmpty() || it.daerah.lowercase().contains(q) ||
                                it.negeri.lowercase().contains(q) || it.jakimCode.lowercase().contains(q)
                        }
                        if (tapis.isEmpty()) {
                            Text(stringResource(R.string.zon_tiada_padanan), Modifier.padding(top = 16.dp))
                        } else {
                            LazyColumn(Modifier.heightIn(max = 360.dp).padding(top = 8.dp)) {
                                items(tapis, key = { it.jakimCode }) { z ->
                                    Column(Modifier.fillMaxWidth().clickable { onPilih(z) }.padding(vertical = 10.dp)) {
                                        Text(z.daerah, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            "${z.negeri} · ${z.jakimCode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onTutup) { Text(stringResource(R.string.zon_tutup)) } },
    )
}
