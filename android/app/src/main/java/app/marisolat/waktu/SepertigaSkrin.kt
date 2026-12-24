package app.marisolat.waktu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.hariini.formatJam
import app.marisolat.solat.Malam
import app.marisolat.solat.Waktu
import app.marisolat.solat.sepertigaMalam
import app.marisolat.ui.Kad
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.indeksSeksyen
import app.marisolat.ui.tema.indeksWaktu
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.warnaPembahagi
import java.time.Duration
import java.time.Instant

private enum class Keadaan { SEBELUM, BERLANGSUNG, TAMAT }

/** Warna bahagian Satu Pertiga Malam (biru, WARNA_SEKSYEN): header, kiraan, bar dan langkah. */
private val W_MALAM get() = indeksSeksyen("/satu-pertiga-malam")

/** Penanda dalam teks supaya perkataan berwarna boleh diletakkan di tengah ayat yang diterjemah: A = w4, B = w1, C = w6. */
private fun tanda(s: String, a: Char) = "$a$s${a + 1}"

private fun anotasi(teks: String, gaya: Map<Char, SpanStyle>): AnnotatedString = buildAnnotatedString {
    var buka: Char? = null
    for (c in teks) {
        when {
            buka == null && gaya.containsKey(c) -> { buka = c; pushStyle(gaya.getValue(c)) }
            buka != null && c == buka + 1 -> { buka = null; pop() }
            else -> append(c)
        }
    }
}

/** Satu Pertiga Malam (app/satu-pertiga-malam web): kad kiraan detik bertema malam, kemudian cara ia dikira. */
@Composable
fun SepertigaSkrin(
    onKembali: () -> Unit, onTetapan: () -> Unit,
    labelKembali: Int = R.string.tab_lagi, keteranganKembali: Int = R.string.kembali_lagi,
) {
    val kini = rememberKini()
    var percubaan by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val data = rememberDataWaktu(kini, percubaan)
    val dibukaPada = remember { Instant.now() }
    val beku = remember { arrayOfNulls<Malam>(1) }
    RangkaWaktu(stringResource(R.string.sp_tajuk), stringResource(R.string.sp_lede), onKembali, labelKembali, keteranganKembali) {
        when (data) {
            DataWaktu.Memuat -> RangkaMuatWaktu(280.dp, false, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            DataWaktu.TiadaZon -> KadPanduan(
                stringResource(R.string.sp_tiada_zon_tajuk), stringResource(R.string.sp_tiada_zon_teks),
                stringResource(R.string.kat_ke_tetapan), onTetapan,
            )
            DataWaktu.Ralat -> KadPanduan(
                stringResource(R.string.data_gagal_tajuk), stringResource(R.string.data_gagal_isi),
                stringResource(R.string.data_cuba_lagi), { percubaan++ },
            )
            is DataWaktu.Ada -> {
                // Malam dikira sekali bila data tiba, seperti web: bila Subuh lalu semasa skrin terbuka,
                // kad menunjukkan "Telah berlalu" dengan kiraan sifar, bukan terus beralih ke malam berikutnya.
                // Dikira dengan saat skrin dibuka dan dibekukan: muatan semula data di latar tidak mengubahnya.
                val malam = beku[0] ?: sepertigaMalam(data.hari, dibukaPada, data.semalam, data.esok).also { beku[0] = it }
                val keadaan = when {
                    kini < malam.dari -> Keadaan.SEBELUM
                    kini < malam.subuh -> Keadaan.BERLANGSUNG
                    else -> Keadaan.TAMAT
                }
                KadKiraan(malam, keadaan, kini)
                Butiran(malam)
            }
        }
    }
}

@Composable
private fun KadKiraan(malam: Malam, keadaan: Keadaan, kini: Instant) {
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    val kad = skema.surfaceContainer.copy(alpha = 0.8f)
    val lembut = skema.onSurface.copy(alpha = 0.7f)
    val baki = when (keadaan) {
        Keadaan.BERLANGSUNG -> Duration.between(kini, malam.subuh).toMillis()
        Keadaan.SEBELUM -> Duration.between(kini, malam.dari).toMillis()
        Keadaan.TAMAT -> 0L
    }
    val jumlah = Duration.between(malam.maghrib, malam.subuh).toMillis().toDouble()
    val kadarMula = (Duration.between(malam.maghrib, malam.dari).toMillis() / jumlah).toFloat()
    val kadarKini = (Duration.between(malam.maghrib, kini).toMillis() / jumlah).coerceIn(0.0, 1.0).toFloat()
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(p.lembut[5], p.lembut[0])))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(p.w[W_MALAM]), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.NightsStay, null, tint = skema.onPrimary, modifier = Modifier.size(20.dp))
            }
            Text(
                stringResource(
                    when (keadaan) {
                        Keadaan.BERLANGSUNG -> R.string.sp_berakhir_dalam
                        Keadaan.TAMAT -> R.string.sp_telah_berlalu
                        Keadaan.SEBELUM -> R.string.sp_bermula_dalam
                    },
                ),
                Modifier.weight(1f).semantics { heading() }, style = paparan(24.sp, 24.sp),
            )
        }
        Text(
            "${jamPendek(malam.dari)} – ${jamPendek(malam.subuh)} AM",
            Modifier.clip(CircleShape).background(kad).padding(horizontal = 12.dp, vertical = 4.dp),
            color = p.w[W_MALAM], fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
        )

        KiraTurun(baki, if (keadaan == Keadaan.TAMAT) p.w[W_MALAM].copy(alpha = 0.4f) else p.w[W_MALAM])

        Text(
            stringResource(
                when (keadaan) {
                    Keadaan.BERLANGSUNG -> R.string.sp_sedang_berjalan
                    Keadaan.TAMAT -> R.string.sp_telah_berakhir
                    Keadaan.SEBELUM -> R.string.sp_sehingga_masuk
                },
            ),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp), color = lembut,
        )

        // Jalur malam: Maghrib ke Subuh, sepertiga terakhir diwarnakan.
        Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(kad))
                Box(Modifier.offset(x = maxWidth * kadarMula).width(maxWidth * (1f - kadarMula)).height(12.dp).clip(CircleShape).background(p.w[W_MALAM]))
                if (keadaan != Keadaan.TAMAT) {
                    Box(
                        Modifier.offset(x = maxWidth * kadarKini - 8.dp).size(16.dp).clip(CircleShape)
                            .background(skema.surfaceContainer).border(3.dp, p.w[W_MALAM], CircleShape),
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                val kecil = MaterialTheme.typography.bodySmall
                Text(stringResource(R.string.waktu_maghrib), style = kecil, color = lembut)
                Text(
                    stringResource(R.string.sp_terakhir_bermula, jamPendek(malam.dari)), Modifier.weight(1f),
                    style = kecil.copy(fontWeight = FontWeight.SemiBold), color = p.w[W_MALAM], textAlign = TextAlign.Center,
                )
                Text(stringResource(R.string.waktu_subuh), style = kecil, color = lembut)
            }
        }
    }
}

/** Kiraan detik jam/minit/saat; jam disembunyikan bila sifar (`KiraTurun` web). */
@Composable
private fun KiraTurun(ms: Long, warna: Color) {
    val baki = maxOf(ms, 0)
    val j = baki / 3_600_000
    val m = baki % 3_600_000 / 60_000
    val s = baki % 60_000 / 1000
    val besar = with(LocalDensity.current) { (LocalConfiguration.current.screenWidthDp * 0.14f).dp.toSp() }
    val unit = buildList {
        if (j > 0) add(j to R.string.sp_jam)
        add(m to R.string.sp_minit)
        add(s to R.string.sp_saat)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        unit.forEach { (nilai, label) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(nilai.toString().padStart(2, '0'), style = angkaPaparan(besar), color = warna)
                Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        }
    }
}

private fun minit(a: Instant, b: Instant) = Math.round(Duration.between(a, b).toMillis() / 60_000.0).toInt()

/** Jubin ringkasan dan penerangan kiraan dengan angka sebenar malam ini. */
@Composable
private fun Butiran(malam: Malam) {
    val p = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    val senyap = skema.onSurfaceVariant
    val tempohMalam = minit(malam.maghrib, malam.subuh)
    // Seperti web: sepertiga dibundarkan daripada tempoh malam / 3, bukan tiga kali ganda bahagian bulat.
    val tempohPertiga = Math.round(Duration.between(malam.maghrib, malam.subuh).toMillis() / 3.0 / 60_000.0).toInt()
    val maghrib = formatJam(malam.maghrib)
    val subuh = formatJam(malam.subuh)
    val malamJ = tempohMalam / 60; val malamM = tempohMalam % 60
    val pertigaJ = tempohPertiga / 60; val pertigaM = tempohPertiga % 60
    val gayaKata = mapOf(
        '\u0001' to SpanStyle(fontWeight = FontWeight.Medium, color = p.w[3]),
        '\u0003' to SpanStyle(fontWeight = FontWeight.Medium, color = p.w[0]),
        '\u0005' to SpanStyle(fontWeight = FontWeight.SemiBold, color = p.w[5]),
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Jubin(maghrib, stringResource(R.string.waktu_maghrib), indeksWaktu(Waktu.MAGHRIB), Modifier.weight(1f).fillMaxHeight())
            Jubin(subuh, stringResource(R.string.waktu_subuh), indeksWaktu(Waktu.SUBUH), Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Jubin(stringResource(R.string.sp_tempoh, malamJ, malamM), stringResource(R.string.sp_tempoh_malam), W_MALAM, Modifier.weight(1f).fillMaxHeight())
            Jubin(stringResource(R.string.sp_tempoh, pertigaJ, pertigaM), stringResource(R.string.sp_satu_pertiga), W_MALAM, Modifier.weight(1f).fillMaxHeight())
        }
    }

    Kad(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sp_cara_dikira), style = paparan(24.sp, 30.sp), modifier = Modifier.semantics { heading() })
        Text(
            anotasi(
                stringResource(
                    R.string.sp_pengenalan,
                    tanda(stringResource(R.string.sp_kata_maghrib), '\u0001'),
                    tanda(stringResource(R.string.sp_kata_subuh), '\u0003'),
                ),
                gayaKata,
            ),
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp), color = senyap,
        )
        Text(
            stringResource(R.string.sp_langkah_tajuk), Modifier.padding(top = 28.dp).semantics { heading() },
            style = paparan(18.sp, 28.sp),
        )
        val langkah = listOf(
            stringResource(R.string.sp_l1_tajuk) to stringResource(R.string.sp_l1_teks, maghrib, subuh),
            stringResource(R.string.sp_l2_tajuk) to stringResource(R.string.sp_l2_teks, subuh, maghrib, malamJ, malamM),
            stringResource(R.string.sp_l3_tajuk) to stringResource(R.string.sp_l3_teks, pertigaJ, pertigaM),
            stringResource(R.string.sp_l4_tajuk) to stringResource(R.string.sp_l4_teks, subuh, pertigaJ, pertigaM, jamPendek(malam.dari)),
        )
        Column(Modifier.padding(top = 12.dp)) {
            langkah.forEachIndexed { i, (tajuk, teks) ->
                if (i > 0) HorizontalDivider(color = warnaPembahagi())
                val w = W_MALAM
                Row(
                    Modifier.fillMaxWidth().padding(top = if (i == 0) 4.dp else 16.dp, bottom = if (i == langkah.lastIndex) 0.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(16.dp)).background(p.lembut[w]), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", style = angkaPaparan(18.sp), color = p.w[w])
                    }
                    Column(Modifier.weight(1f)) {
                        Text(tajuk, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                        Text(teks, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp), color = senyap)
                    }
                }
            }
        }
    }

    Kad(Modifier.fillMaxWidth()) {
        CipBulat(Icons.Outlined.Schedule, W_MALAM)
        Text(stringResource(R.string.sp_bukan_tengah_malam), Modifier.padding(top = 16.dp).semantics { heading() }, style = paparan(18.sp, 28.sp))
        val tengah = Instant.ofEpochMilli(malam.maghrib.toEpochMilli() + (malam.subuh.toEpochMilli() - malam.maghrib.toEpochMilli()) / 2)
        Text(
            anotasi(stringResource(R.string.sp_tengah_malam, tanda(jamPendek(tengah), '\u0005')), gayaKata),
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp), color = senyap,
        )
    }
    Kad(Modifier.fillMaxWidth()) {
        CipBulat(Icons.Outlined.AutoAwesome, W_MALAM)
        Text(stringResource(R.string.sp_kenapa_disebut), Modifier.padding(top = 16.dp).semantics { heading() }, style = paparan(18.sp, 28.sp))
        Text(stringResource(R.string.sp_sebab), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp), color = senyap)
    }
    Text(
        stringResource(R.string.sp_sumber), Modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp), color = senyap,
    )
}

/** Jubin berwarna lembut: nilai besar, label kecil di bawah. */
@Composable
private fun Jubin(nilai: String, label: String, w: Int, modifier: Modifier) {
    val p = LocalPalet.current
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(p.lembut[w]).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(nilai, style = angkaPaparan(24.sp), color = p.w[w])
        Text(label, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
    }
}

/** Cip ikon 40dp pada kad (web: size-10 rounded-2xl). */
@Composable
private fun CipBulat(ikon: androidx.compose.ui.graphics.vector.ImageVector, w: Int) {
    val p = LocalPalet.current
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(16.dp)).background(p.lembut[w]), contentAlignment = Alignment.Center) {
        Icon(ikon, null, tint = p.w[w], modifier = Modifier.size(20.dp))
    }
}
