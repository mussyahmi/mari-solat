package app.marisolat.qada

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.Exposure
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.BentukMenuKaca
import app.marisolat.ui.ButangPil
import app.marisolat.ui.CipIkon
import app.marisolat.ui.Kad
import app.marisolat.ui.KepalaKad
import app.marisolat.ui.isiKacaPop
import app.marisolat.ui.tema.BentukKad
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.paparan
import java.time.LocalDate

/** Teks badan dengan jarak baris iOS (`lineSpacing(5)` pada 16). */
@Composable
private fun gayaPerenggan() = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)

/**
 * Tab Cabaran (web: `tab === 'cabaran'`; iOS CabaranQadaTab.swift): jubin "Bulan ini" atau nota
 * belum sertai, "Bersama" dengan pemilih bulan dan tiga jumlah tanpa nama atau kedudukan, dan tiga
 * kad maklumat.
 */
@Composable
internal fun CabaranQadaTab(
    cabaranSaya: PesertaCabaran?,
    /** Jumlah bersama bagi [bulanBersama]; null jika belum dimuat (atau gagal). */
    bersama: Triple<Int, Int, Int>?,
    bulanBersama: String,
    memuatBersama: Boolean,
    bulan: String,
    onBulan: (String) -> Unit,
    muatBersama: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val skema = MaterialTheme.colorScheme
    LaunchedEffect(bulan) { muatBersama(bulan) }
    Column(modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(stringResource(R.string.qada_bulan_ini), Modifier.semantics { heading() }, style = paparan(24.sp, 30.sp))
        if (cabaranSaya != null) {
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Jubin(cabaranSaya.streak, R.string.qada_streak_semasa, 4)
                    Jubin(cabaranSaya.longestStreak, R.string.qada_streak_terpanjang, 0)
                }
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Jubin(cabaranSaya.totalQada, R.string.qada_selesai, 2)
                    Jubin(cabaranSaya.activeDays, R.string.qada_hari_aktif, 5)
                }
            }
        } else {
            Text(stringResource(R.string.qada_belum_sertai), Modifier.padding(top = 12.dp), color = skema.onSurfaceVariant)
        }

        Bersama(bersama, bulanBersama, memuatBersama, bulan, onBulan, muatBersama, Modifier.padding(top = 48.dp))

        Column(Modifier.padding(top = 48.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            KadKenapa()
            KadKiraan()
            KadSamaran()
        }
    }
}

// ---- Bersama ----

@Composable
private fun Bersama(
    bersama: Triple<Int, Int, Int>?, bulanBersama: String, memuatBersama: Boolean,
    bulan: String, onBulan: (String) -> Unit, muatBersama: (String) -> Unit, modifier: Modifier,
) {
    val skema = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.qada_bersama_tajuk),
                Modifier.weight(1f).semantics { heading() },
                style = paparan(24.sp, 30.sp),
            )
            PemilihBulan(bulan, onBulan)
        }
        Text(
            stringResource(R.string.qada_bersama_nota), Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant,
        )
        val kunci = listOf(R.string.qada_jumlah_peserta, R.string.qada_jumlah_qada_bersama, R.string.qada_jumlah_hari_bersama)
        Box(Modifier.padding(top = 20.dp)) {
            // Permintaan untuk bulan ini belum selesai: rangka jubin.
            if (memuatBersama || bulanBersama != bulan) {
                val labelMemuat = stringResource(R.string.qada_memuat)
                Row(
                    Modifier.height(IntrinsicSize.Min).clearAndSetSemantics { contentDescription = labelMemuat },
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    kunci.forEach { k ->
                        // Jubin sama dengan di bawah; isi tidak kelihatan menetapkan tinggi yang sama.
                        Box(Modifier.weight(1f).fillMaxHeight().clip(BentukKad).background(skema.surfaceVariant)) {
                            IsiJubin(0, k, 0, Modifier.alpha(0f))
                        }
                    }
                }
            } else if (bersama != null) {
                val (peserta, qada, hari) = bersama
                if (peserta == 0) {
                    Kad(Modifier.fillMaxWidth(), padding = 16.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CipIkon(Icons.Outlined.Group, 2)
                            Text(stringResource(R.string.qada_belum_ada_peserta), Modifier.padding(top = 8.dp), color = skema.onSurfaceVariant)
                        }
                    }
                } else {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Jubin(peserta, kunci[0], 0)
                        Jubin(qada, kunci[1], 2)
                        Jubin(hari, kunci[2], 5)
                    }
                }
            } else {
                // Gagal dimuat (tost sudah dipaparkan): beri jalan untuk cuba lagi.
                ButangPil(stringResource(R.string.data_cuba_lagi), utama = false) { muatBersama(bulan) }
            }
        }
    }
}

@Composable
private fun PemilihBulan(bulan: String, onBulan: (String) -> Unit) {
    val skema = MaterialTheme.colorScheme
    val namaBulan = stringArrayResource(R.array.nama_bulan)
    val pilihan = remember { pilihanBulan(LocalDate.now()) }
    var buka by remember { mutableStateOf(false) }

    /** "Disember 2026" daripada "2026-12". */
    fun label(k: String): String {
        val p = k.split("-").mapNotNull { it.toIntOrNull() }
        return if (p.size == 2 && p[1] in 1..12) "${namaBulan[p[1] - 1]} ${p[0]}" else k
    }

    val labelPilih = stringResource(R.string.qada_pilih_bulan)
    Box {
        Row(
            Modifier.heightIn(min = 48.dp).clip(CircleShape).background(skema.surfaceVariant)
                .clickable(role = Role.DropdownList) { buka = true }
                .semantics { contentDescription = labelPilih; stateDescription = label(bulan) }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label(bulan), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = skema.onSurface)
            Icon(Icons.Filled.UnfoldMore, null, Modifier.size(14.dp), tint = skema.onSurface)
        }
        DropdownMenu(
            expanded = buka,
            onDismissRequest = { buka = false },
            // Menu ialah tetingkap timbul tanpa kabur latar, jadi isian legap (seperti menu Surah).
            shape = BentukMenuKaca,
            containerColor = isiKacaPop(kabur = false),
            border = BorderStroke(0.5.dp, if (LocalGelap.current) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f)),
        ) {
            pilihan.forEach { k ->
                DropdownMenuItem(
                    text = { Text(label(k)) },
                    onClick = { buka = false; if (k != bulan) onBulan(k) },
                    trailingIcon = if (k == bulan) ({ Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }) else null,
                )
            }
        }
    }
}

// ---- Jubin ----

@Composable
private fun IsiJubin(n: Int, kunci: Int, i: Int, modifier: Modifier = Modifier) {
    val p = LocalPalet.current
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$n", style = angkaPaparan(30.sp), color = p.w[i])
        Text(stringResource(kunci), style = MaterialTheme.typography.bodySmall, color = p.w[i])
    }
}

@Composable
private fun RowScope.Jubin(n: Int, kunci: Int, i: Int) {
    val p = LocalPalet.current
    Box(Modifier.weight(1f).fillMaxHeight().clip(BentukKad).background(p.lembut[i]).semantics(mergeDescendants = true) { }) {
        IsiJubin(n, kunci, i)
    }
}

// ---- Kad maklumat ----

@Composable
private fun KadKenapa() {
    val skema = MaterialTheme.colorScheme
    Kad(Modifier.fillMaxWidth()) {
        KepalaKad(Icons.Outlined.FavoriteBorder, 3, stringResource(R.string.qada_kenapa_tajuk))
        Text(stringResource(R.string.qada_kenapa_1), Modifier.padding(top = 16.dp), style = gayaPerenggan(), color = skema.onSurfaceVariant)
        Text(stringResource(R.string.qada_kenapa_2), Modifier.padding(top = 12.dp), style = gayaPerenggan(), color = skema.onSurfaceVariant)
    }
}

@Composable
private fun KadKiraan() {
    val skema = MaterialTheme.colorScheme
    val p = LocalPalet.current
    Kad(Modifier.fillMaxWidth()) {
        KepalaKecil(Icons.Outlined.Exposure, 5, stringResource(R.string.qada_cara_dikira))
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            stringArrayResource(R.array.qada_nota_kiraan).forEach { nota ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Titik di tengah baris pertama (tinggi baris 26).
                    Box(Modifier.padding(top = 10.dp).size(6.dp).clip(CircleShape).background(p.w[5]))
                    Text(nota, style = gayaPerenggan(), color = skema.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun KadSamaran() {
    Kad(Modifier.fillMaxWidth()) {
        KepalaKecil(Icons.Outlined.Person, 0, stringResource(R.string.qada_nama_samaran))
        Text(
            stringResource(R.string.qada_nama_samaran_huraian), Modifier.padding(top = 16.dp),
            style = gayaPerenggan(), color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Tajuk kad text-lg (web: h3 `paparan text-lg`). */
@Composable
private fun KepalaKecil(ikon: ImageVector, i: Int, tajuk: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CipIkon(ikon, i)
        Text(tajuk, Modifier.semantics { heading() }, style = paparan(18.sp, 24.sp))
    }
}
