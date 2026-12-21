package app.marisolat.amalan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.TABULAR
import app.marisolat.ui.tema.oklch
import app.marisolat.ui.tema.warnaAmaran
import java.time.DayOfWeek
import java.time.LocalDate

/** Satu baris matriks: Keseluruhan atau satu amalan. */
internal class BarisMatriks(
    val id: String,
    val nama: String,
    val petak: Map<String, Petak>,
    val ringkasan: AnnotatedString,
    /** Titik warna di sebelah nama; null bagi Keseluruhan. */
    val warna: Color?,
    val utama: Boolean,
    val onUbah: (() -> Unit)?,
    val onPadam: (() -> Unit)?,
    val labelPadam: String,
)

/**
 * Warna setiap keadaan (web `kelasPetak` / `gayaPetak`): seragam untuk semua baris, sepadan dengan
 * legenda. Semua petak memakai warna utama; warna amalan hanya titik di sebelah nama.
 */
@Composable
internal fun Modifier.gayaPetak(p: Petak?, jejari: Dp): Modifier {
    val skema = MaterialTheme.colorScheme
    val bentuk = RoundedCornerShape(jejari)
    val sempadan = skema.outlineVariant
    return when (p) {
        is Petak.Penuh -> background(skema.primary, bentuk)
        // Tiga tona, seperti grid GitHub: sedikit, separuh, hampir.
        is Petak.Separa -> background(skema.primary.copy(alpha = if (p.kadar < 0.34) 0.3f else if (p.kadar < 0.67) 0.52f else 0.75f), bentuk)
        is Petak.Qada -> background(warnaAmaran(), bentuk)
        // batu-600 dalam gelap, batu-300 dalam cerah (globals.css).
        is Petak.Terlepas -> background(if (LocalGelap.current) oklch(0.505, 0.019, 157.0) else oklch(0.878, 0.013, 153.0), bentuk)
        is Petak.Kosong -> background(skema.surfaceVariant, bentuk)
            .border(1.dp, sempadan.copy(alpha = sempadan.alpha * 0.6f), bentuk)
        // Bergaris putus, seperti kalendar kertas: hari ini tidak dikira langsung.
        else -> drawBehind {
            val tebal = 1.dp.toPx()
            drawRoundRect(
                color = sempadan,
                topLeft = Offset(tebal / 2, tebal / 2),
                size = Size(size.width - tebal, size.height - tebal),
                cornerRadius = CornerRadius(jejari.toPx()),
                style = Stroke(tebal, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
            )
        }
    }
}

private val LEBAR_LAJUR = 28.dp
private val JARAK_LAJUR = 4.dp
private val JARAK_ISNIN = 8.dp
private val TINGGI_BARIS = 40.dp

/** Tarikh dibaca tatal: "5 Disember 2026". */
@Composable
internal fun teksTarikh(s: String): String {
    val d = LocalDate.parse(s)
    return "${d.dayOfMonth} ${stringArrayResource(R.array.nama_bulan)[d.monthValue - 1]} ${d.year}"
}

/**
 * Semua amalan dalam satu jadual: baris = amalan, lajur = hari (web `MatriksAmalan`). Lajur nama
 * berada di luar kawasan tatal dan bukan melekat, jadi tidak perlu latar padu.
 *
 * Kad pembungkus tidak memberi padding kanan: kawasan tatal sampai ke tepi kad, dan kandungannya
 * ada ruang 20dp di hujung, seperti `-mr-5 pr-5` web.
 */
@Composable
internal fun MatriksAmalan(
    baris: List<BarisMatriks>,
    dari: String,
    hingga: String,
    hariIni: String,
    dipilih: String,
    /** Hari paling awal yang boleh dibuka (sebelum itu semua amalan tiada). */
    awal: String,
    onPilih: (String) -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val huruf = stringArrayResource(R.array.jejak_hari_pendek)
    val bulan = stringArrayResource(R.array.nama_bulan)
    class Hari(val s: String, val d: LocalDate, val awalMinggu: Boolean)
    val hari = remember(dari, hingga) {
        val h = ArrayList<Hari>()
        var d = LocalDate.parse(dari)
        val tamat = LocalDate.parse(hingga)
        while (!d.isAfter(tamat)) {
            h += Hari(d.toString(), d, h.isNotEmpty() && d.dayOfWeek == DayOfWeek.MONDAY)
            d = d.plusDays(1)
        }
        h
    }
    val kepadatan = LocalDensity.current

    Row(Modifier.fillMaxWidth()) {
        // Lajur nama: 128dp termasuk jarak kanan 12dp.
        Column(Modifier.width(128.dp).padding(end = 12.dp)) {
            Box(Modifier.height(TINGGI_BARIS))
            baris.forEach { b -> LajurNama(b) }
        }

        BoxWithConstraints(Modifier.weight(1f)) {
            val kawasan = with(kepadatan) { maxWidth.toPx() }
            // Hari ini di hujung kanan; pada telefon ia tersembunyi tanpa ini. Setiap tempoh baharu
            // (julat berubah) memulakan keadaan tatal baharu, jadi tidak tertinggal di ruang kosong.
            val mula = with(kepadatan) {
                val i = hari.indexOfFirst { it.s == hariIni }
                if (i < 0) 0 else {
                    val isnin = hari.take(i + 1).count { it.awalMinggu }
                    val kiri = i * (LEBAR_LAJUR + JARAK_LAJUR).toPx() + isnin * JARAK_ISNIN.toPx()
                    maxOf(0, (kiri - kawasan + LEBAR_LAJUR.toPx() + 24.dp.toPx()).toInt())
                }
            }
            key(dari, hingga, kawasan) {
                val tatal = rememberScrollState(mula)
                Column(
                    Modifier
                        // Tepi kiri dipudarkan supaya petak yang terpotong kelihatan bersambung.
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = 20.dp.toPx()),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        .horizontalScroll(tatal)
                        .padding(end = 20.dp),
                ) {
                    Row(
                        Modifier.height(TINGGI_BARIS).padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(JARAK_LAJUR),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        hari.forEach { h ->
                            val kini = h.s == hariIni
                            val pilih = h.s == dipilih
                            Column(
                                Modifier.padding(start = if (h.awalMinggu) JARAK_ISNIN else 0.dp).width(LEBAR_LAJUR),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    huruf[h.d.dayOfWeek.value % 7].take(1), fontSize = 11.sp, lineHeight = 11.sp,
                                    color = skema.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                                Box(
                                    Modifier.padding(top = 3.dp).size(20.dp).clip(CircleShape)
                                        .then(if (pilih) Modifier.background(skema.onSurface) else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        h.d.dayOfMonth.toString(), fontSize = 11.sp, lineHeight = 12.sp, style = TABULAR.copy(fontSize = 11.sp, lineHeight = 12.sp),
                                        fontWeight = if (kini || pilih) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            pilih -> skema.background
                                            kini -> skema.primary
                                            else -> skema.onSurfaceVariant.copy(alpha = 0.7f)
                                        },
                                    )
                                }
                            }
                        }
                    }
                    baris.forEach { b ->
                        Row(
                            Modifier.height(TINGGI_BARIS),
                            horizontalArrangement = Arrangement.spacedBy(JARAK_LAJUR),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            hari.forEach { h ->
                                val boleh = h.s <= hariIni && h.s >= awal
                                val label = "${b.nama} · ${h.d.dayOfMonth} ${bulan[h.d.monthValue - 1]} ${h.d.year}"
                                Box(
                                    Modifier.padding(start = if (h.awalMinggu) JARAK_ISNIN else 0.dp).size(LEBAR_LAJUR)
                                        .clip(RoundedCornerShape(6.dp))
                                        .gayaPetak(b.petak[h.s], 6.dp)
                                        .clickable(enabled = boleh, role = Role.Button) { onPilih(h.s) }
                                        .semantics { contentDescription = label },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Nama amalan, titik warna, "Padam" dan ringkasan kecil; sasaran sentuh 48dp dilebarkan oleh Compose tanpa mengubah susun atur. */
@Composable
private fun LajurNama(b: BarisMatriks) {
    val skema = MaterialTheme.colorScheme
    Column(Modifier.height(TINGGI_BARIS), verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).clickable(enabled = b.onUbah != null, role = Role.Button) { b.onUbah?.invoke() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!b.utama && b.warna != null) Box(Modifier.size(8.dp).background(b.warna, CircleShape))
                Text(
                    b.nama, fontSize = 14.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontWeight = if (b.utama) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (b.utama) skema.onSurface else skema.onSurface.copy(alpha = 0.8f),
                )
            }
            if (b.onPadam != null) {
                val label = b.labelPadam
                Text(
                    stringResource(R.string.jejak_padam), fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium,
                    color = skema.error, textAlign = TextAlign.Center,
                    modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { b.onPadam.invoke() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .semantics { contentDescription = label },
                )
            }
        }
        Text(
            b.ringkasan, Modifier.padding(top = 2.dp), fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, style = TABULAR.copy(fontSize = 11.sp, lineHeight = 13.sp),
            color = skema.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}
