package app.marisolat.peringatan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.ui.Kad
import app.marisolat.ui.TajukBahagian
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.bayangKad
import app.marisolat.ui.ketikLuas
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.TABULAR
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Nama topik dalam bahasa antara muka. */
@Composable
fun namaTopik(t: Topik): String = stringResource(
    when (t) {
        Topik.KEIBUBAPAAN -> R.string.peringatan_topik_keibubapaan
        Topik.SABAR -> R.string.peringatan_topik_sabar
        Topik.SOLAT -> R.string.peringatan_topik_solat
        Topik.ZIKIR -> R.string.peringatan_topik_zikir
        Topik.QURAN -> R.string.peringatan_topik_quran
        Topik.RAHMAT -> R.string.peringatan_topik_rahmat
    },
)

/**
 * Cip pil tapisan (cip web): yang dipilih dalam rona lembut warnanya dengan teks warna itu
 * (atau foreground penuh bagi "Semua"); yang lain kad putih berbayang. 40dp tinggi, kawasan
 * sentuh 48dp.
 */
@Composable
private fun Cip(
    label: String,
    dipilih: Boolean,
    warna: Int?,
    onClick: () -> Unit,
    depan: (@Composable () -> Unit)? = null,
) {
    val palet = LocalPalet.current
    val skema = MaterialTheme.colorScheme
    val (latar, teks) = when {
        !dipilih -> skema.surfaceContainer to skema.onSurface.copy(alpha = 0.8f)
        warna == null -> skema.onSurface to skema.background
        else -> palet.lembut[warna] to palet.w[warna]
    }
    Row(
        Modifier.ketikLuas(menegak = 4.dp, mendatar = 0.dp, onClick = onClick)
            .semantics { selected = dipilih }
            .then(if (!dipilih) Modifier.bayangKad(CircleShape) else Modifier)
            .clip(CircleShape).background(latar)
            .heightIn(min = 40.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides teks) { depan?.invoke() }
        Text(
            label, style = MaterialTheme.typography.bodyMedium, color = teks,
            fontWeight = if (dipilih) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

/** Cip topik dengan titik warnanya; titik mengikut warna teks bila dipilih (`bg-current`). */
@Composable
private fun CipTopik(t: Topik, dipilih: Boolean, titik: Boolean, onClick: () -> Unit) {
    val palet = LocalPalet.current
    Cip(namaTopik(t), dipilih, t.warna, onClick, depan = if (!titik) null else {
        { Box(Modifier.size(8.dp).clip(CircleShape).background(if (dipilih) LocalContentColor.current else palet.w[t.warna])) }
    })
}

private fun kodTapis(t: Tapis): String = when (t) {
    Tapis.Semua -> "semua"
    Tapis.Disimpan -> "disimpan"
    is Tapis.IkutTopik -> t.topik.id
}

private fun dariKod(k: String): Tapis = when (k) {
    "semua" -> Tapis.Semua
    "disimpan" -> Tapis.Disimpan
    else -> Topik.entries.firstOrNull { it.id == k }?.let { Tapis.IkutTopik(it) } ?: Tapis.Semua
}

/**
 * Halaman Peringatan (app/peringatan web): tajuk dan lede, cip tapisan (Semua, setiap topik dalam
 * warnanya, Disimpan), enam kad sehalaman dengan butang halaman dan julat "1–6 daripada 60".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeringatanSkrin(bahasa: String, onKembali: () -> Unit) {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val stor = bekas.peringatan
    val simpanan by stor.simpanan.collectAsState(initial = emptyList())
    val skop = rememberCoroutineScope()
    val skrol = rememberSkrolKepala()

    var kod by rememberSaveable { mutableStateOf("semua") }
    var halaman by rememberSaveable { mutableIntStateOf(1) }
    val tapisan = dariKod(kod)
    val senarai = tapis(tapisan, simpanan)
    val jumlah = jumlahHalaman(senarai.size)
    // Membuang simpanan boleh mengecilkan senarai di bawah halaman semasa.
    val semasa = minOf(halaman, jumlah)
    val pilih = { t: Tapis -> kod = kodTapis(t); halaman = 1 }
    val pergi = { n: Int ->
        halaman = n
        skop.launch { skrol.animateScrollTo(0) }
        Unit
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(skrol)
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas(), bottom = ruangBawah()),
    ) {
        // Kembali ke Hari ini (butang belakang bar navigasi iOS); belakang sistem turut berfungsi.
        val labelKembali = stringResource(R.string.peringatan_kembali)
        Row(
            Modifier.padding(bottom = 12.dp).ketikLuas(menegak = 12.dp, mendatar = 4.dp, onClick = onKembali)
                .semantics(mergeDescendants = true) { contentDescription = labelKembali },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(
                stringResource(R.string.tab_hari_ini), style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
            )
        }

        TajukHalaman(stringResource(R.string.peringatan_tajuk), stringResource(R.string.peringatan_lede))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Cip(stringResource(R.string.peringatan_semua), tapisan == Tapis.Semua, null, { pilih(Tapis.Semua) })
            Topik.entries.forEach { t ->
                CipTopik(t, tapisan == Tapis.IkutTopik(t), titik = true) { pilih(Tapis.IkutTopik(t)) }
            }
            Cip(stringResource(R.string.peringatan_disimpan), tapisan == Tapis.Disimpan, 3, { pilih(Tapis.Disimpan) }, depan = {
                Icon(Icons.Outlined.FavoriteBorder, null, modifier = Modifier.size(14.dp))
            })
        }

        Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (tapisan == Tapis.Disimpan && senarai.isEmpty()) {
                Kad(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.peringatan_tiada_simpan),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            potongHalaman(senarai, semasa).forEachIndexed { i, p ->
                androidx.compose.runtime.key(p.id) {
                    KadPeringatan(
                        p, kedudukan = i, bahasa = bahasa,
                        disimpan = p.id in simpanan,
                        onTogolSimpan = { skop.launch { stor.togolSimpan(p.id) } },
                    )
                }
            }
        }

        if (jumlah > 1) {
            NavHalaman(semasa, jumlah, senarai.size, pergi)
        }
    }
}

@Composable
private fun NavHalaman(semasa: Int, jumlah: Int, bilangan: Int, pergi: (Int) -> Unit) {
    val skema = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ButangBulat(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.peringatan_sebelum), semasa > 1) { pergi(semasa - 1) }
            nomborHalaman(semasa, jumlah).forEach { n ->
                if (n == null) {
                    Text("…", Modifier.width(24.dp), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                } else {
                    val ini = n == semasa
                    val label = stringResource(R.string.peringatan_halaman, n)
                    Box(
                        Modifier.ketikLuas(menegak = 4.dp, mendatar = 0.dp) { pergi(n) }
                            .semantics { contentDescription = label; selected = ini }
                            .bayangKad(CircleShape).size(40.dp).clip(CircleShape)
                            .background(if (ini) skema.primary else skema.surfaceContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$n", style = MaterialTheme.typography.bodyMedium.merge(TABULAR), fontWeight = FontWeight.SemiBold,
                            color = if (ini) skema.onPrimary else skema.onSurface.copy(alpha = 0.7f),
                        )
                    }
                }
            }
            ButangBulat(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.peringatan_selepas), semasa < jumlah) { pergi(semasa + 1) }
        }
        val (a, b) = julat(semasa, bilangan)
        Text(
            stringResource(R.string.peringatan_julat, a, b, bilangan),
            style = MaterialTheme.typography.bodySmall.merge(TABULAR), color = skema.onSurfaceVariant,
        )
    }
}

@Composable
private fun ButangBulat(ikon: androidx.compose.ui.graphics.vector.ImageVector, label: String, aktif: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.alpha(if (aktif) 1f else 0.3f)
            .then(if (aktif) Modifier.ketikLuas(menegak = 4.dp, mendatar = 0.dp, onClick = onClick) else Modifier)
            .semantics { contentDescription = label }
            .bayangKad(CircleShape).size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(ikon, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Peringatan hari ini di Hari ini (PeringatanHariIni web): satu ayat dan satu hadis mengikut topik
 * pilihan, "Lain" untuk pasangan seterusnya, dan pautan ke semua peringatan.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeringatanHariIni(tarikh: LocalDate, bahasa: String, onLihatSemua: () -> Unit, modifier: Modifier = Modifier) {
    val bekas = (LocalContext.current.applicationContext as MariSolatApp).container
    val stor = bekas.peringatan
    val topik by stor.topik.collectAsState(initial = null)
    val simpanan by stor.simpanan.collectAsState(initial = emptyList())
    val skop = rememberCoroutineScope()
    var anjakan by rememberSaveable { mutableIntStateOf(0) }
    var pilih by rememberSaveable { mutableStateOf(false) }
    val semasa = topik ?: return // tunggu bacaan pertama, seperti web menunggu localStorage
    val utama = MaterialTheme.colorScheme.primary

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { TajukBahagian(Icons.Outlined.AutoAwesome, stringResource(R.string.peringatan_hari_ini), i = 0) }
            Text(
                stringResource(R.string.peringatan_lain), style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = utama,
                modifier = Modifier.ketikLuas { anjakan++ },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            val gaya = MaterialTheme.typography.bodyMedium
            Text(stringResource(R.string.peringatan_fokus) + ": ", style = gaya, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(namaTopik(semasa), style = gaya, color = MaterialTheme.colorScheme.onSurface)
            Text(" · ", style = gaya, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(if (pilih) R.string.peringatan_siap else R.string.peringatan_tukar),
                style = gaya, fontWeight = FontWeight.SemiBold, color = utama,
                modifier = Modifier.ketikLuas(mendatar = 4.dp) { pilih = !pilih },
            )
        }
        if (pilih) {
            FlowRow(
                Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Topik.entries.forEach { t ->
                    CipTopik(t, t == semasa, titik = false) {
                        anjakan = 0
                        pilih = false
                        skop.launch { stor.pilihTopik(t) }
                    }
                }
            }
        }
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            pasanganHari(semasa, hariKe(tarikh), anjakan).forEachIndexed { i, p ->
                androidx.compose.runtime.key(p.id) {
                    KadPeringatan(
                        p, kedudukan = i + anjakan * 2, bahasa = bahasa,
                        disimpan = p.id in simpanan,
                        onTogolSimpan = { skop.launch { stor.togolSimpan(p.id) } },
                    )
                }
            }
        }
        Row(
            Modifier.padding(top = 8.dp).ketikLuas(onClick = onLihatSemua),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(R.string.peringatan_lihat_semua), style = MaterialTheme.typography.bodyMedium, color = utama, fontWeight = FontWeight.SemiBold)
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = utama, modifier = Modifier.size(16.dp))
        }
    }
}
