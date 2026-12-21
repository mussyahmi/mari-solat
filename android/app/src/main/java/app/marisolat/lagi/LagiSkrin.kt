package app.marisolat.lagi

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import app.marisolat.BuildConfig
import app.marisolat.R
import app.marisolat.lokasi.adaIzinLokasi
import app.marisolat.lokasi.lokasiKasar
import app.marisolat.ui.CipIkon
import app.marisolat.ui.Kad
import app.marisolat.ui.LocalSnackKaca
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.bukaPautan
import app.marisolat.ui.ketikLuas
import app.marisolat.ui.mulaAktiviti
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import kotlinx.coroutines.launch

private const val PANGKAL_WEB = "https://marisolat.web.app"
private const val URL_MAKLUM_BALAS = "https://insigh.to/b/marisolat"

/** Empat halaman ilmu solat yang dibina natif (kandungan dari ilmu.json). */
enum class HalamanIlmu { RUKUN, SYARAT_WAJIB, SYARAT_SAH, PEMBATAL }

/** Ke mana item pergi: skrin dalam aplikasi, atau halaman web (sehingga dibina natif, fasa 2). */
sealed interface Tuju {
    data object Tetapan : Tuju
    data object Peringatan : Tuju
    data class Ilmu(val halaman: HalamanIlmu) : Tuju
    data object Kategori : Tuju
    data object Sepertiga : Tuju
    data object Tasbih : Tuju
    data object Istighfar : Tuju
    data class Laman(val laluan: String) : Tuju
}

/** Satu item senarai Lagi. [w] ialah warna palet yang sama seperti NavLinks.tsx web. */
class ItemLagi(val label: Int, val ikon: ImageVector, val w: Int, val tuju: Tuju)

class KumpulanLagi(val label: Int, val item: List<ItemLagi>)

/**
 * Kumpulan `lib/nav.ts` mengikut susunan web, tanpa item yang sudah menjadi tab (Waktu Solat,
 * Arah Kiblat, Qada Solat, Jejak Ibadah). Ikon dan warna mengikut NavLinks.tsx.
 */
val KUMPULAN_LAGI = listOf(
    KumpulanLagi(
        R.string.lagi_kump_waktu,
        listOf(
            ItemLagi(R.string.lagi_kategori, Icons.Outlined.Layers, 0, Tuju.Kategori),
            ItemLagi(R.string.lagi_sepertiga, Icons.Outlined.NightsStay, 5, Tuju.Sepertiga),
        ),
    ),
    KumpulanLagi(
        R.string.lagi_kump_amalan,
        listOf(
            ItemLagi(R.string.lagi_peringatan, Icons.Outlined.FavoriteBorder, 2, Tuju.Peringatan),
            ItemLagi(R.string.lagi_tasbih, Icons.Outlined.AutoAwesome, 4, Tuju.Tasbih),
            ItemLagi(R.string.lagi_istighfar, Icons.Outlined.Air, 5, Tuju.Istighfar),
        ),
    ),
    KumpulanLagi(
        R.string.lagi_kump_ilmu,
        listOf(
            ItemLagi(R.string.lagi_rukun, Icons.AutoMirrored.Outlined.MenuBook, 0, Tuju.Ilmu(HalamanIlmu.RUKUN)),
            ItemLagi(R.string.lagi_syarat_wajib, Icons.Outlined.Description, 1, Tuju.Ilmu(HalamanIlmu.SYARAT_WAJIB)),
            ItemLagi(R.string.lagi_syarat_sah, Icons.Outlined.VerifiedUser, 2, Tuju.Ilmu(HalamanIlmu.SYARAT_SAH)),
            ItemLagi(R.string.lagi_pembatal, Icons.Outlined.Block, 3, Tuju.Ilmu(HalamanIlmu.PEMBATAL)),
        ),
    ),
    KumpulanLagi(
        R.string.lagi_kump_lain,
        listOf(
            ItemLagi(R.string.lagi_tetapan, Icons.Outlined.Settings, 5, Tuju.Tetapan),
            ItemLagi(R.string.lagi_apa_baru, Icons.Outlined.CardGiftcard, 3, Tuju.Laman("apa-baru")),
        ),
    ),
)

/** URL carian masjid Google Maps, sama seperti CariMasjid.tsx web. */
fun urlCariMasjid(lat: Double, lng: Double) = "https://www.google.com/maps/search/masjid/@$lat,$lng,15z"

private fun bukaLaman(k: Context, laluan: String) = bukaPautan(k, "$PANGKAL_WEB/$laluan")

/**
 * Tab Lagi: cermin laci web (Header.tsx). Kumpulan nav dalam kad, kemudian kaki laci: Cari masjid
 * berdekatan, Beri maklum balas dan baris versi yang membuka Apa yang baru.
 */
@Composable
fun LagiSkrin(
    onTetapan: () -> Unit, onPeringatan: () -> Unit, onIlmu: (HalamanIlmu) -> Unit,
    onKategori: () -> Unit, onSepertiga: () -> Unit, onTasbih: () -> Unit, onIstighfar: () -> Unit,
) {
    val konteks = LocalContext.current
    val snack = LocalSnackKaca.current
    val skop = rememberCoroutineScope()
    val gagalMasjid = stringResource(R.string.lagi_masjid_gagal)

    // Kedudukan disimpan supaya ketikan kedua tidak meminta lokasi lagi (seperti web).
    var kedudukan by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var mencari by remember { mutableStateOf(false) }
    val bukaPeta = { lat: Double, lng: Double ->
        // Aplikasi Google Maps jika ada, jika tidak pelayar.
        mulaAktiviti(konteks, Intent(Intent.ACTION_VIEW, urlCariMasjid(lat, lng).toUri()))
    }
    val cari = {
        mencari = true
        skop.launch {
            val l = lokasiKasar(konteks, tepat = true)
            mencari = false
            if (l == null) snack.showSnackbar(gagalMasjid)
            else {
                kedudukan = l.latitude to l.longitude
                bukaPeta(l.latitude, l.longitude)
            }
        }
        Unit
    }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) cari() else skop.launch { snack.showSnackbar(gagalMasjid) }
    }
    val cariMasjid = {
        val k = kedudukan
        when {
            k != null -> bukaPeta(k.first, k.second)
            mencari -> {}
            adaIzinLokasi(konteks) -> cari()
            else -> minta.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala())
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas() + 16.dp, bottom = ruangBawah()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TajukHalaman(stringResource(R.string.tab_lagi))

        KUMPULAN_LAGI.forEach { k ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Label kumpulan seperti laci web: kecil, huruf besar dengan jarak huruf, malap.
                Text(
                    stringResource(k.label).uppercase(),
                    Modifier.padding(start = 12.dp).semantics { heading() },
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Kad(Modifier.fillMaxWidth(), padding = 8.dp) {
                    k.item.forEach { item ->
                        val web = item.tuju is Tuju.Laman
                        BarisLagi(
                            item.ikon, item.w, stringResource(item.label),
                            luar = web, petunjuk = if (web) stringResource(R.string.lagi_buka_laman) else null,
                        ) {
                            when (val t = item.tuju) {
                                Tuju.Tetapan -> onTetapan()
                                Tuju.Peringatan -> onPeringatan()
                                is Tuju.Ilmu -> onIlmu(t.halaman)
                                Tuju.Kategori -> onKategori()
                                Tuju.Sepertiga -> onSepertiga()
                                Tuju.Tasbih -> onTasbih()
                                Tuju.Istighfar -> onIstighfar()
                                is Tuju.Laman -> bukaLaman(konteks, t.laluan)
                            }
                        }
                    }
                }
            }
        }

        // Kaki laci web: Cari masjid dan Beri maklum balas bersama, kemudian versi.
        Kad(Modifier.fillMaxWidth(), padding = 8.dp) {
            BarisLagi(
                Icons.Outlined.PinDrop, 1, stringResource(R.string.lagi_cari_masjid),
                luar = true, petunjuk = stringResource(R.string.lagi_buka_peta), sibuk = mencari, onKlik = cariMasjid,
            )
            BarisLagi(
                Icons.AutoMirrored.Outlined.Chat, 5, stringResource(R.string.lagi_maklum_balas),
                luar = true, petunjuk = stringResource(R.string.lagi_buka_pelayar),
            ) {
                bukaPautan(konteks, URL_MAKLUM_BALAS)
            }
        }
        Text(
            stringResource(R.string.lagi_versi, BuildConfig.VERSION_NAME),
            // Rata kiri seperti laci web dan iOS, sejajar dengan label kumpulan.
            Modifier.padding(start = 12.dp).ketikLuas { bukaLaman(konteks, "apa-baru") },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Baris senarai: cip ikon berwarna, label, dan tanda keluar aplikasi ([luar]) atau anak panah
 * (dalam aplikasi). [petunjuk] memberitahu TalkBack ke mana ia dibuka. [sibuk]: pemutar
 * menggantikan tanda dan baris tidak boleh diketik (Cari masjid semasa mencari lokasi).
 */
@Composable
private fun BarisLagi(
    ikon: ImageVector, w: Int, label: String, luar: Boolean, petunjuk: String?,
    sibuk: Boolean = false, onKlik: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !sibuk, role = Role.Button, onClickLabel = petunjuk, onClick = onKlik)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CipIkon(ikon, w, saiz = 36.dp)
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        if (sibuk) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Icon(
                if (luar) Icons.AutoMirrored.Outlined.OpenInNew else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
