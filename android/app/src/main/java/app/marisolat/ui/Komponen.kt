package app.marisolat.ui

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.ui.tema.BentukKad
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.LocalRona
import app.marisolat.ui.tema.oklch
import app.marisolat.ui.tema.paparan

/** `--bayang-kad`: bayang lembut diwarnakan rona tema (cerah), hitam nipis (gelap). */
@Composable
fun Modifier.bayangKad(bentuk: Shape = BentukKad): Modifier {
    val warna = if (LocalGelap.current) Color.Black else oklch(0.3, 0.04, LocalRona.current)
    return shadow(if (LocalGelap.current) 1.dp else 3.dp, bentuk, clip = false, ambientColor = warna, spotColor = warna)
}

/**
 * Boleh diketik dengan kawasan sentuh yang lebih besar daripada rupanya (DESIGN.md §5, 48dp):
 * pad [menegak]/[mendatar] berada di dalam kawasan ketik, tetapi saiz yang dilaporkan kepada
 * susun atur kekal saiz asal, jadi pautan teks dan cip kecil tidak menolak kandungan lain.
 */
fun Modifier.ketikLuas(
    menegak: Dp = 14.dp,
    mendatar: Dp = 8.dp,
    role: Role? = Role.Button,
    onClick: () -> Unit,
): Modifier = this
    .layout { ukur, had ->
        val h = mendatar.roundToPx()
        val v = menegak.roundToPx()
        val p = ukur.measure(had.offset(2 * h, 2 * v))
        layout(p.width - 2 * h, p.height - 2 * v) { p.place(-h, -v) }
    }
    .clickable(role = role, onClick = onClick)
    .padding(horizontal = mendatar, vertical = menegak)

/**
 * Sempadan kad: alfa token `--border` didarab 0.7 (cerah: 70%; gelap: putih 10% x 0.7 = 7%).
 */
@Composable
fun warnaSempadan(): Color = MaterialTheme.colorScheme.outlineVariant.let { it.copy(alpha = it.alpha * 0.7f) }

/**
 * Pembahagi `divide-border/50`: pengubah legap Tailwind ialah `color-mix(… 50%, transparent)`, iaitu
 * alfa token DIDARAB (gelap: 10% x 50% = 5%).
 */
@Composable
fun warnaPembahagi(): Color = MaterialTheme.colorScheme.outlineVariant.let { it.copy(alpha = it.alpha * 0.5f) }

/**
 * Utiliti `kad` web: permukaan putih (kad gelap dalam mod gelap) bersudut 24dp, sempadan
 * nipis dan bayang lembut.
 */
@Composable
fun Kad(
    modifier: Modifier = Modifier,
    latar: Color = MaterialTheme.colorScheme.surfaceContainer,
    sempadan: Color? = warnaSempadan(),
    bentuk: Shape = BentukKad,
    onClick: (() -> Unit)? = null,
    padding: Dp = 20.dp,
    jarak: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .bayangKad(bentuk)
            .clip(bentuk)
            .background(latar)
            .then(if (sempadan != null) Modifier.border(1.dp, sempadan, bentuk) else Modifier)
            // Mod gelap: kilauan nipis di tepi atas supaya kad kelihatan timbul (web: inset 0 1px 0 putih 7%).
            .then(if (LocalGelap.current) Modifier.border(1.dp, KILAUAN_KAD, bentuk) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(jarak),
        content = content,
    )
}

private val KILAUAN_KAD = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.07f), 0.3f to Color.Transparent)

/** Cip ikon berwarna (size-10, rounded-2xl = bulat pada saiz ini). */
@Composable
fun CipIkon(ikon: ImageVector, warna: Color, lembut: Color, saiz: Dp = 40.dp, saizIkon: Dp = 20.dp) {
    Box(Modifier.size(saiz).clip(CircleShape).background(lembut), contentAlignment = Alignment.Center) {
        Icon(ikon, null, tint = warna, modifier = Modifier.size(saizIkon))
    }
}

/** Cip ikon dengan warna palet ke-[i] (0 = w1 ... 5 = w6), seperti `palet(i)` di web. */
@Composable
fun CipIkon(ikon: ImageVector, i: Int, saiz: Dp = 40.dp) {
    val p = LocalPalet.current
    CipIkon(ikon, p.w[i], p.lembut[i], saiz)
}

/** `KepalaKad` web: cip ikon dan tajuk paparan text-xl. */
@Composable
fun KepalaKad(ikon: ImageVector, i: Int, tajuk: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CipIkon(ikon, i)
        Text(tajuk, style = paparan(20.sp, 20.sp))
    }
}

/** Tajuk bahagian halaman utama: cip w2 dan tajuk paparan text-2xl. */
@Composable
fun TajukBahagian(ikon: ImageVector, tajuk: String, i: Int = 1) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CipIkon(ikon, i)
        Text(tajuk, style = paparan(24.sp, 30.sp))
    }
}

/** `PageShell` web: tajuk paparan text-4xl dan lede text-lg. */
@Composable
fun TajukHalaman(tajuk: String, lede: String? = null, aksi: (@Composable RowScope.() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tajuk, style = paparan(36.sp, 40.sp))
            if (lede != null) {
                Text(
                    lede,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 29.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        aksi?.invoke(this)
    }
}

/**
 * Kawalan segmen berbentuk pil (pemilih hari, Bahasa, Mod): latar muted, pilihan aktif
 * pada kad (accent dalam mod gelap) dengan teks tebal.
 */
@Composable
fun <T> PilSegmen(
    pilihan: List<Pair<T, String>>,
    terpilih: T,
    modifier: Modifier = Modifier,
    penuh: Boolean = false,
    padatMenegak: Dp = 8.dp,
    /** Mod gelap: label aktif dalam accent-foreground (pil Tetapan) atau foreground (pemilih hari). */
    teksAksenGelap: Boolean = false,
    ikon: (@Composable (T, Boolean) -> Unit)? = null,
    /** Pratonton di atas label (dua baris), cth "Aa" pada saiz pilihan; warna teks diberi. */
    atas: (@Composable (T, Boolean, Color) -> Unit)? = null,
    onPilih: (T) -> Unit,
) {
    val gelap = LocalGelap.current
    Row(modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp)) {
        pilihan.forEach { (kod, label) ->
            val aktif = kod == terpilih
            Row(
                (if (penuh) Modifier.weight(1f) else Modifier)
                    .then(if (aktif) Modifier.shadow(1.dp, CircleShape) else Modifier)
                    .clip(CircleShape)
                    .background(
                        when {
                            !aktif -> Color.Transparent
                            gelap -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                    )
                    .clickable { onPilih(kod) }
                    // Lebar penuh: pad kecil supaya "Bahasa Melayu" muat bersama ikon tanda.
                    .padding(horizontal = if (penuh) 8.dp else 16.dp, vertical = padatMenegak),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val warna = when {
                    !aktif -> MaterialTheme.colorScheme.onSurfaceVariant
                    gelap && teksAksenGelap -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                CompositionLocalProvider(LocalContentColor provides warna) { ikon?.invoke(kod, aktif) }
                Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                    atas?.invoke(kod, aktif, warna)
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal,
                        color = warna,
                        // Teks besar sistem: balut ke baris kedua, jangan potong.
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Butang pil (ButangPil iOS, butang pil web): `utama` = latar primary dengan teks onPrimary;
 * selain itu butang garis (DESIGN.md §11). Teks 14/500, pad mendatar 20, tinggi minimum 48
 * (sasaran sentuh Android, DESIGN.md §5), 60% bila dimatikan.
 */
@Composable
fun ButangPil(
    label: String,
    modifier: Modifier = Modifier,
    utama: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.6f)
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (utama) skema.primary else Color.Transparent)
            .then(if (utama) Modifier else Modifier.border(1.dp, skema.outline, CircleShape))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (utama) skema.onPrimary else skema.onSurface,
        )
    }
}

/**
 * Pautan kembali di atas halaman yang ditolak di atas tab (Peringatan, Tetapan), seperti butang
 * belakang bar navigasi iOS: anak panah dan nama tab asal. Belakang sistem turut berfungsi.
 */
@Composable
fun PautanKembali(label: String, keterangan: String, onKembali: () -> Unit) {
    Row(
        Modifier.padding(bottom = 12.dp).ketikLuas(menegak = 12.dp, mendatar = 4.dp, onClick = onKembali)
            .semantics(mergeDescendants = true) { contentDescription = keterangan },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    }
}
