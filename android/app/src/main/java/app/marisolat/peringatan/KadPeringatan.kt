package app.marisolat.peringatan

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.ui.ButangPil
import app.marisolat.ui.bayangKad
import app.marisolat.ui.bukaPautan
import app.marisolat.ui.ketikLuas
import app.marisolat.ui.mulaAktiviti
import app.marisolat.ui.tema.Amiri
import app.marisolat.ui.tema.BentukKad
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.oklch
import app.marisolat.ui.tema.paparan
import kotlinx.coroutines.CancellationException
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/** Bahasa teks yang dipaparkan: Inggeris, BM, atau kedua-duanya (bahasa antara muka dahulu). */
private enum class Mod { EN, BM, DUA }

private sealed interface KeadaanTeks {
    data object Memuat : KeadaanTeks
    data object Gagal : KeadaanTeks
    data class Ada(val teks: Teks) : KeadaanTeks
}

/** Bintang lapan (rub el hizb) untuk corak latar di sudut kad, dalam kotak 100 x 100. */
private fun bintang(): Path = Path().apply {
    val titik = listOf(
        50f to 0f, 61f to 26f, 85f to 15f, 74f to 39f, 100f to 50f, 74f to 61f, 85f to 85f, 61f to 74f,
        50f to 100f, 39f to 74f, 15f to 85f, 26f to 61f, 0f to 50f, 26f to 39f, 15f to 15f, 39f to 26f,
    )
    titik.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
    close()
}

private val BINTANG = bintang()

/** Warna sRGB ke OKLCH (l, c, h dalam darjah), untuk `oklch(from var(--wN) ...)` web. */
private fun keOklch(w: Color): Triple<Double, Double, Double> {
    fun lin(v: Float): Double = v.toDouble().let { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
    val r = lin(w.red); val g = lin(w.green); val b = lin(w.blue)
    val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    val ll = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
    val a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
    val bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
    return Triple(ll, hypot(a, bb), Math.toDegrees(atan2(bb, a)))
}

/** `linear-gradient(<sudut>deg, ...)` CSS, dilukis pada saiz sebenar. */
private fun Modifier.kecerunanCss(sudut: Double, vararg henti: Pair<Float, Color>) = drawBehind {
    val t = Math.toRadians(sudut)
    val arah = Offset(sin(t).toFloat(), -cos(t).toFloat())
    val panjang = kotlin.math.abs(size.width * sin(t)).toFloat() + kotlin.math.abs(size.height * cos(t)).toFloat()
    drawRect(Brush.linearGradient(*henti, start = center - arah * (panjang / 2), end = center + arah * (panjang / 2)))
}

private fun kongsi(k: Context, isi: String, tajuk: String) {
    val niat = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, isi) }
    mulaAktiviti(k, Intent.createChooser(niat, tajuk))
}

/**
 * Satu ayat atau hadis (KadPeringatan web), dengan teks diambil dari sumber asalnya. Warna kad
 * berputar mengikut [kedudukan] dalam senarai; ikon membezakan Al-Quran dan hadis.
 */
@Composable
fun KadPeringatan(
    p: Peringatan,
    kedudukan: Int?,
    bahasa: String,
    disimpan: Boolean,
    onTogolSimpan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val konteks = LocalContext.current
    val sumber = (konteks.applicationContext as MariSolatApp).container.teksPeringatan
    val palet = LocalPalet.current
    val i = warnaKad(p, kedudukan)
    val w = palet.w[i]
    val lembut = palet.lembut[i]
    val kad = MaterialTheme.colorScheme.surfaceContainer
    val redup = MaterialTheme.colorScheme.onSurfaceVariant
    val depan = MaterialTheme.colorScheme.onSurface

    var cuba by rememberSaveable(p.id) { mutableIntStateOf(0) }
    val keadaan by produceState<KeadaanTeks>(
        sumber.segera(p.id)?.let { KeadaanTeks.Ada(it) } ?: KeadaanTeks.Memuat, p.id, cuba,
    ) {
        if (value is KeadaanTeks.Ada) return@produceState
        value = KeadaanTeks.Memuat
        value = try {
            KeadaanTeks.Ada(sumber.teks(p))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            KeadaanTeks.Gagal
        }
    }
    val teks = (keadaan as? KeadaanTeks.Ada)?.teks

    var mod by rememberSaveable(p.id) { mutableIntStateOf(Mod.DUA.ordinal) }
    var penuh by rememberSaveable(p.id) { mutableIntStateOf(0) }
    val modSemasa = Mod.entries[mod]
    // Bahasa antara muka didahulukan; yang satu lagi menjadi petikan di bawah.
    val utama = when (modSemasa) { Mod.DUA -> if (bahasa == "en") Mod.EN else Mod.BM; else -> modSemasa }
    val kedua = if (modSemasa == Mod.DUA) (if (utama == Mod.EN) Mod.BM else Mod.EN) else null
    val hadis = p is Peringatan.Hadis
    // Hadis membawa sanad penuh, jadi ia dipendekkan sehingga diminta.
    val panjang = hadis && penuh == 0
    val ruj = rujukan(p, teks?.surah)
    val labelIndonesia = stringResource(R.string.peringatan_indonesia)

    @Composable
    fun BlokTeks(k: Mod, petikan: Boolean) {
        val t = teks ?: return
        val isi = if (k == Mod.EN) t.en else t.bm
        Column(
            if (petikan) {
                Modifier.padding(top = 16.dp).drawBehind {
                    drawRect(w, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height))
                }.padding(start = 16.dp + 3.dp)
            } else Modifier,
        ) {
            Text(
                isi,
                style = if (petikan) MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp)
                else MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                color = depan.copy(alpha = if (petikan) 0.75f else 0.9f),
                maxLines = if (panjang) (if (petikan) 4 else 6) else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
            if (k == Mod.BM && hadis) {
                Text(labelIndonesia, fontSize = 11.sp, lineHeight = 14.sp, color = redup, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }

    val gelap = LocalGelap.current
    Box(
        modifier.fillMaxWidth()
            .bayangKad(BentukKad)
            .clip(BentukKad)
            .kecerunanCss(170.0, 0f to lembut, 0.62f to kad, 1f to kad)
            .border(1.dp, w.copy(alpha = 0.3f), BentukKad)
            .then(if (gelap) Modifier.border(1.dp, Brush.verticalGradient(0f to Color.White.copy(alpha = 0.07f), 0.3f to Color.Transparent), BentukKad) else Modifier),
    ) {
        // Corak bintang lapan yang pudar di sudut: hiasan, bukan kandungan.
        Canvas(
            Modifier.align(Alignment.TopEnd).offset(x = 40.dp, y = (-40).dp).size(176.dp).rotate(12f).alpha(0.16f)
                .clearAndSetSemantics { },
        ) {
            val s = size.width / 100f
            scale(s, s, pivot = Offset.Zero) {
                drawPath(BINTANG, w)
                scale(0.55f, 0.55f, pivot = Offset(50f, 50f)) {
                    drawPath(BINTANG, w, style = Stroke(width = 3f))
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (l, c, h) = keOklch(w)
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(16.dp))
                        .kecerunanCss(135.0, 0f to oklch(l + 0.16, c, h - 30), 1f to oklch(l + 0.04, c, h)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (hadis) Icons.Outlined.HistoryEdu else Icons.AutoMirrored.Outlined.MenuBook,
                        null, tint = Color.White, modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (hadis) R.string.peringatan_hadis else R.string.peringatan_quran).uppercase(),
                        fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.1.em, color = w,
                    )
                    Text(
                        ruj, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                        color = depan.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                val labelHati = stringResource(if (disimpan) R.string.peringatan_buang else R.string.peringatan_simpan)
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onTogolSimpan)
                        .semantics { contentDescription = labelHati; selected = disimpan },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (disimpan) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, null,
                        tint = if (disimpan) palet.w4 else redup, modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(Modifier.padding(top = 20.dp)) {
                when (val k = keadaan) {
                    KeadaanTeks.Gagal -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.peringatan_gagal), style = MaterialTheme.typography.bodyMedium, color = redup)
                        ButangPil(stringResource(R.string.data_cuba_lagi), utama = false, onClick = { cuba++ })
                    }
                    KeadaanTeks.Memuat -> RangkaTeks()
                    is KeadaanTeks.Ada -> {
                        val t = k.teks
                        if (p is Peringatan.Ayat && t.arab != null) {
                            // Ayat sebagai pusat kad, ditutup penanda nombor ayat tradisional.
                            Text(
                                buildAnnotatedString {
                                    append(t.arab)
                                    append(" ")
                                    withStyle(SpanStyle(color = w, fontSize = 24.sp)) { append("﴿${angkaArab(p.ayat)}﴾") }
                                },
                                style = TextStyle(
                                    fontFamily = Amiri, fontSize = 30.sp, lineHeight = 63.sp,
                                    textAlign = TextAlign.Center, textDirection = TextDirection.Rtl, color = depan,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 16.dp).clearAndSetSemantics { },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(Modifier.weight(1f).height(1.dp).background(w.copy(alpha = 0.2f)))
                                Text("✦", fontSize = 12.sp, color = w)
                                Box(Modifier.weight(1f).height(1.dp).background(w.copy(alpha = 0.2f)))
                            }
                        }
                        if (hadis) {
                            Box(Modifier.padding(start = 28.dp)) {
                                Text(
                                    "“", style = paparan(48.sp, 48.sp), color = w.copy(alpha = 0.3f),
                                    modifier = Modifier.offset(x = (-32).dp, y = (-12).dp).clearAndSetSemantics { },
                                )
                                BlokTeks(utama, false)
                            }
                        } else {
                            BlokTeks(utama, false)
                        }
                        kedua?.let { BlokTeks(it, true) }
                        if (hadis) {
                            Text(
                                stringResource(if (penuh == 1) R.string.peringatan_ringkas else R.string.peringatan_baca_penuh),
                                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = w,
                                modifier = Modifier.padding(top = 12.dp).ketikLuas { penuh = 1 - penuh },
                            )
                        }
                    }
                }
            }

            // Kaki: pilihan bahasa, Kongsi dan sumber asal.
            Box(Modifier.padding(top = 20.dp).fillMaxWidth().height(1.dp).background(w.copy(alpha = 0.2f)))
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(CircleShape).background(lembut).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(Mod.EN to "EN", Mod.BM to "BM", Mod.DUA to stringResource(R.string.peringatan_kedua)).forEach { (k, label) ->
                        val aktif = modSemasa == k
                        Text(
                            label,
                            fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                            // Di atas rona lembut: warna kad itu sendiri, bukan kelabu (DESIGN.md §3).
                            color = if (aktif) Color.White else w,
                            modifier = Modifier
                                .ketikLuas(menegak = 10.dp, mendatar = 0.dp) { mod = k.ordinal }
                                .semantics { selected = aktif }
                                .clip(CircleShape)
                                .background(if (aktif) w else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                val tajukKongsi = stringResource(R.string.peringatan_kongsi)
                Row(
                    Modifier.alpha(if (teks != null) 1f else 0.4f)
                        .then(
                            if (teks != null) Modifier.ketikLuas(mendatar = 4.dp) {
                                val isiUtama = if (utama == Mod.EN) teks.en else teks.bm
                                val isi = (teks.arab?.let { "$it\n\n" } ?: "") + "$isiUtama\n\n($ruj)\n${pautan(p)}"
                                kongsi(konteks, isi, tajukKongsi)
                            } else Modifier,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.Share, null, tint = w, modifier = Modifier.size(16.dp))
                    Text(tajukKongsi, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = w)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    if (hadis) "Sunnah.com" else "Quran.com",
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = redup,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.ketikLuas(mendatar = 4.dp) { bukaPautan(konteks, pautan(p)) },
                )
            }
        }
    }
}

/** Rangka semasa teks dimuat: baris Arab di tengah dan dua baris terjemahan (Skeleton web). */
@Composable
private fun RangkaTeks() {
    val rangka = MaterialTheme.colorScheme.surfaceVariant
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(0.8f).height(32.dp).clip(RoundedCornerShape(8.dp)).background(rangka))
        Box(Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(8.dp)).background(rangka))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth(0.66f).height(20.dp).clip(RoundedCornerShape(8.dp)).background(rangka))
        }
    }
}
