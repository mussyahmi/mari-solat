package app.marisolat.amalan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.Kad
import app.marisolat.ui.PilSegmen
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.TABULAR
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.warnaPembahagi

/**
 * Bahagian "Ringkasan" tab Ringkasan (web `Pencapaian`): suis tempoh, navigasi, kad statistik, dan
 * matriks (Minggu, Bulan) atau grid tahunan. Hanya baca; menekan hari membuka tab Hari ini.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Pencapaian(
    susun: List<Amalan>,
    log: Map<String, LogTahun>,
    hariIni: String,
    dipilih: String,
    awalRekod: String,
    hijri: Hijri,
    uzur: List<Uzur>,
    bahasa: String,
    kod: Int,
    onKod: (Int) -> Unit,
    anjakan: Int,
    onAnjakan: (Int) -> Unit,
    onPilihHari: (String) -> Unit,
    onUbah: (Amalan) -> Unit,
    onPadam: (Amalan) -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val p = LocalPalet.current
    val res = LocalContext.current.resources
    val ctxBahasa = LocalContext.current.bahasaSemasa()
    val paparanKini = Paparan.entries[kod]
    val (dari, hingga) = julat(paparanKini, anjakan, hariIni)

    // Penilaian setiap amalan untuk julat yang dipaparkan.
    val nilaian = remember(susun, log, dari, hingga, hariIni, hijri, uzur) {
        susun.map { a -> a to nilai(a, log[a.id] ?: emptyMap(), dari, hingga, hariIni, hijri, uzur).petak }
    }
    val semua = remember(nilaian, dari, hingga, hariIni) { keseluruhan(nilaian.map { it.second }, dari, hingga, hariIni) }
    val kiraan = remember(nilaian, hariIni) { nilaian.map { kira(it.second, hariIni) } }
    val kiraSemua = remember(semua, hariIni) { kira(semua, hariIni) }
    val kadar = kadarSimpan(kiraan)
    val sasaran = susun.firstOrNull { adalahQuran(it) }
    val baki = sasaran?.let { bakiSebelum(it, log[it.id] ?: emptyMap(), tambahHari(hariIni, 1), hariIni, hijri) }
    val streak = remember(susun, log, hariIni, hijri, uzur) {
        susun.associate { a -> a.id to berturut(a, log[a.id] ?: emptyMap(), hariIni, hijri, uzur) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.jejak_pencapaian), style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() })
            PilSegmen(
                listOf(
                    Paparan.MINGGU to stringResource(R.string.jejak_paparan_minggu),
                    Paparan.BULAN to stringResource(R.string.jejak_paparan_bulan),
                    Paparan.TAHUN to stringResource(R.string.jejak_paparan_tahun),
                ),
                terpilih = paparanKini, padatMenegak = 12.dp, teksAksenGelap = true,
                onPilih = { onKod(it.ordinal); onAnjakan(0) },
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AnakPanah(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.jejak_sebelum), aktif = dari > awalRekod) { onAnjakan(anjakan + 1) }
            Text(
                tajukJulat(paparanKini, dari, hingga, bahasa), Modifier.widthIn(min = 144.dp),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium.merge(TABULAR),
            )
            AnakPanah(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.jejak_selepas), aktif = anjakan > 0) { onAnjakan(anjakan - 1) }
        }

        // Kad statistik: 2, atau 3 bila ada amalan Quran.
        // Tinggi sama untuk semua kad, seperti grid web (item diregang).
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val stat = buildList {
                add(Pair(stringResource(R.string.jejak_stat_hari_lengkap), buildAnnotatedString {
                    append("${kiraSemua.siap}")
                    // "/ perlu" pada 50% legap, seperti `opacity-50` web.
                    withStyle(SpanStyle(color = skema.primary.copy(alpha = 0.5f))) { append(" / ${kiraSemua.perlu}") }
                }))
                add(Pair(stringResource(R.string.jejak_stat_kadar), AnnotatedString("$kadar%")))
                if (sasaran != null && baki != null) {
                    add(Pair(stringResource(R.string.jejak_stat_baki, unitPapar(sasaran.unit, bahasa, baki)), AnnotatedString("$baki")))
                }
            }
            // Warna tema (PALET_UTAMA web), bukan pelangi.
            stat.forEach { (label, nilaiTeks) ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp)).background(skema.primaryContainer).padding(16.dp)) {
                    Text(nilaiTeks, style = angkaPaparan(30.sp), color = skema.primary)
                    Text(label, Modifier.padding(top = 8.dp), fontSize = 12.sp, lineHeight = 16.sp, color = skema.primary)
                }
            }
        }

        val ringkasan = { kr: Kiraan, n: Int ->
            buildAnnotatedString {
                append(if (kr.perlu > 0) res.getString(R.string.jejak_ringkas, kr.siap, kr.perlu) else res.getString(R.string.jejak_belum_rekod))
                if (n > 1) withStyle(SpanStyle(color = skema.primary)) { append(" · " + res.getString(R.string.jejak_ringkas_streak, n)) }
            }
        }
        val baris = buildList {
            add(BarisMatriks("semua", res.getString(R.string.jejak_keseluruhan), semua, ringkasan(kiraSemua, 0), null, true, null, null, ""))
            nilaian.forEachIndexed { i, (a, pt) ->
                add(
                    BarisMatriks(
                        a.id, namaPapar(a.nama, ctxBahasa), pt, ringkasan(kiraan[i], streak[a.id] ?: 0), p.w[indeksWarna(a)], false,
                        { onUbah(a) }, if (bolehPadam(a)) ({ onPadam(a) }) else null,
                        res.getString(R.string.jejak_padam_amalan, namaPapar(a.nama, ctxBahasa)),
                    ),
                )
            }
        }

        if (paparanKini == Paparan.TAHUN) {
            // 365 lajur tidak muat sebagai jadual: setiap amalan kekal dengan grid GitHub sendiri.
            Kad(Modifier.fillMaxWidth(), padding = 0.dp) {
                baris.forEachIndexed { i, b ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height1().background(warnaPembahagi()))
                    Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlowRow(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    b.nama, fontSize = if (b.utama) 18.sp else 16.sp, fontWeight = FontWeight.Medium,
                                    modifier = Modifier.clickable(enabled = b.onUbah != null, role = Role.Button) { b.onUbah?.invoke() }
                                        .heightIn(min = 24.dp),
                                )
                                if (b.onPadam != null) {
                                    Text(
                                        stringResource(R.string.jejak_padam), Modifier.padding(start = 4.dp).clip(CircleShape)
                                            .clickable(role = Role.Button) { b.onPadam.invoke() }
                                            .semantics { contentDescription = b.labelPadam }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 14.sp, fontWeight = FontWeight.Medium, color = skema.error,
                                    )
                                }
                            }
                            Text(b.ringkasan, style = MaterialTheme.typography.bodyMedium.merge(TABULAR), color = skema.onSurfaceVariant)
                        }
                        GridTahun(dari, hingga, b.petak, hariIni, dipilih, awalRekod, onPilihHari)
                    }
                }
            }
        } else {
            Kad(Modifier.fillMaxWidth(), padding = 0.dp) {
                Column(Modifier.padding(top = 20.dp, start = 20.dp)) {
                    MatriksAmalan(baris, dari, hingga, hariIni, dipilih, awalRekod, onPilihHari)
                }
                Legenda(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp))
            }
        }
    }
}

/** Legenda enam keadaan petak, di bawah matriks (web `Legenda`). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legenda(modifier: Modifier) {
    val skema = MaterialTheme.colorScheme
    val item = listOf(
        Petak.Penuh to R.string.jejak_legenda_lengkap,
        Petak.Separa(0.5) to R.string.jejak_legenda_sebahagian,
        Petak.Qada(1) to R.string.jejak_legenda_qada,
        Petak.Terlepas to R.string.jejak_legenda_terlepas,
        Petak.Kosong to R.string.jejak_legenda_belum,
        Petak.Tiada to R.string.jejak_legenda_tiada,
    )
    Column(modifier) {
        Box(Modifier.fillMaxWidth().height1().background(warnaPembahagi()))
        FlowRow(
            Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item.forEach { (pt, nama) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).gayaPetak(pt, 3.dp))
                    Text(stringResource(nama), fontSize = 12.sp, lineHeight = 16.sp, color = skema.onSurfaceVariant)
                }
            }
        }
    }
}
