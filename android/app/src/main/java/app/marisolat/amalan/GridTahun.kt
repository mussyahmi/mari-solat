package app.marisolat.amalan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.marisolat.R
import java.time.LocalDate

/**
 * Grid GitHub bagi paparan Tahun (web `GridAmalan`, cabang `tahun`): satu lajur setiap minggu
 * Isnin-Ahad penuh, petak 12dp berjarak 3dp, label hari Isn/Rab/Jum/Ahd sahaja, tiada label bulan.
 * Petak di luar [dari]...[hingga] kosong dan tidak boleh ditekan.
 */
@Composable
internal fun GridTahun(
    dari: String,
    hingga: String,
    petak: Map<String, Petak>,
    hariIni: String,
    dipilih: String,
    awal: String,
    onPilih: (String) -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val huruf = stringArrayResource(R.array.jejak_hari_pendek)
    val bulan = stringArrayResource(R.array.nama_bulan)
    // Isi ke Isnin sebelum `dari` dan Ahad selepas `hingga` supaya setiap lajur ialah satu minggu penuh.
    val minggu = remember(dari, hingga) {
        val d0 = LocalDate.parse(dari)
        val tamat = LocalDate.parse(hingga)
        var s = d0.minusDays(((d0.dayOfWeek.value - 1) % 7).toLong())
        val m = ArrayList<List<LocalDate>>()
        while (!s.isAfter(tamat)) {
            m += List(7) { s.plusDays(it.toLong()) }
            s = s.plusDays(7)
        }
        m
    }
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Column(Modifier.padding(end = 4.dp).width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            // Isn, Sel, Rab, ... Ahd: label pada baris genap sahaja (Isn, Rab, Jum, Ahd).
            listOf(1, 2, 3, 4, 5, 6, 0).forEachIndexed { i, h ->
                Box(Modifier.height(12.dp), contentAlignment = Alignment.CenterStart) {
                    if (i % 2 == 0) {
                        Text(
                            huruf[h], fontSize = 11.sp, lineHeight = 12.sp, maxLines = 1, softWrap = false,
                            overflow = TextOverflow.Visible, color = skema.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        minggu.forEach { m ->
            // Lajur yang memegang hari dipilih dilukis di atas lajur jiran supaya garis luarnya tidak terpotong.
            Column(Modifier.zIndex(if (m.any { it.toString() == dipilih }) 1f else 0f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                m.forEach { d ->
                    val s = d.toString()
                    if (s < dari || s > hingga) {
                        Spacer(Modifier.size(12.dp))
                    } else {
                        val label = "${d.dayOfMonth} ${bulan[d.monthValue - 1]} ${d.year}"
                        val pilih = s == dipilih
                        val garis = skema.onSurface
                        Box(
                            Modifier.size(12.dp)
                                .then(if (pilih) Modifier.zIndex(1f) else Modifier)
                                // Garis luar 2dp, jarak 2dp, warna foreground.
                                .drawWithContent {
                                    drawContent()
                                    if (pilih) {
                                        val t = 2.dp.toPx()
                                        val j = 2.dp.toPx() + t / 2
                                        drawRoundRect(
                                            garis, Offset(-j, -j), Size(size.width + 2 * j, size.height + 2 * j),
                                            CornerRadius(3.dp.toPx() + j), style = Stroke(t),
                                        )
                                    }
                                }
                                .clip(RoundedCornerShape(3.dp))
                                .gayaPetak(petak[s], 3.dp)
                                .clickable(enabled = s <= hariIni && s >= awal, role = Role.Button) { onPilih(s) }
                                .semantics { contentDescription = label },
                        )
                    }
                }
            }
        }
    }
}
