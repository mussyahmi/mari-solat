package app.marisolat.lagi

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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import app.marisolat.qada.lucide
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.CipIkon
import app.marisolat.ui.tema.indeksSeksyen
import app.marisolat.ui.Kad
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah

internal const val URL_MAKLUM_BALAS = "https://insigh.to/b/marisolat"

/** Empat halaman ilmu solat yang dibina natif (kandungan dari ilmu.json). */
enum class HalamanIlmu { RUKUN, SYARAT_WAJIB, SYARAT_SAH, PEMBATAL }

/** Ke mana item pergi: skrin dalam aplikasi. */
sealed interface Tuju {
    data object Peringatan : Tuju
    data class Ilmu(val halaman: HalamanIlmu) : Tuju
    data object Kategori : Tuju
    data object Sepertiga : Tuju
    data object Tasbih : Tuju
    data object Istighfar : Tuju
}

/** Satu item senarai Lagi. [w] ialah warna palet yang sama seperti NavLinks.tsx web. */
class ItemLagi(val label: Int, val ikon: ImageVector, val w: Int, val tuju: Tuju)

class KumpulanLagi(val label: Int, val item: List<ItemLagi>)

/** Gelang manik tasbih: Lucide CircleDashed, sama dengan web (bukan bintang kilau, yang kini bermaksud ciri AI). */
private val IKON_TASBIH = lucide(
    "CircleDashed", "M10.1 2.182a10 10 0 0 1 3.8 0", "M13.9 21.818a10 10 0 0 1-3.8 0", "M17.609 3.721a10 10 0 0 1 2.69 2.7",
    "M2.182 13.9a10 10 0 0 1 0-3.8", "M20.279 17.609a10 10 0 0 1-2.7 2.69", "M21.818 10.1a10 10 0 0 1 0 3.8",
    "M3.721 6.391a10 10 0 0 1 2.7-2.69", "M6.391 20.279a10 10 0 0 1-2.69-2.7",
)

/**
 * Baris senarai: cip ikon berwarna, label, dan tanda keluar aplikasi ([luar]) atau anak panah
 * (dalam aplikasi). [petunjuk] memberitahu TalkBack ke mana ia dibuka. [sibuk]: pemutar
 * menggantikan tanda dan baris tidak boleh diketik (Cari masjid semasa mencari lokasi).
 */
@Composable
internal fun BarisLagi(
    ikon: ImageVector, w: Int, label: String, luar: Boolean, petunjuk: String?,
    sibuk: Boolean = false, tanda: Boolean = true, onKlik: () -> Unit,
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
        } else if (tanda) {
            Icon(
                if (luar) Icons.AutoMirrored.Outlined.OpenInNew else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Kumpulan `lib/nav.ts` mengikut susunan web, tanpa item yang sudah menjadi tab (Waktu Solat,
 * Arah Kiblat, Qada Solat, Jejak Ibadah). Ikon dan warna mengikut NavLinks.tsx.
 */
val KUMPULAN_LAGI = listOf(
    KumpulanLagi(
        R.string.lagi_kump_waktu,
        listOf(
            ItemLagi(R.string.lagi_kategori, Icons.Outlined.Layers, indeksSeksyen("/kategori-solat"), Tuju.Kategori),
            ItemLagi(R.string.lagi_sepertiga, Icons.Outlined.NightsStay, indeksSeksyen("/satu-pertiga-malam"), Tuju.Sepertiga),
        ),
    ),
    KumpulanLagi(
        R.string.lagi_kump_amalan,
        listOf(
            ItemLagi(R.string.lagi_peringatan, Icons.Outlined.FavoriteBorder, indeksSeksyen("/peringatan"), Tuju.Peringatan),
            ItemLagi(R.string.lagi_tasbih, IKON_TASBIH, indeksSeksyen("/tasbih"), Tuju.Tasbih),
            ItemLagi(R.string.lagi_istighfar, Icons.Outlined.Air, indeksSeksyen("/istighfar"), Tuju.Istighfar),
        ),
    ),
    KumpulanLagi(
        R.string.lagi_kump_ilmu,
        listOf(
            ItemLagi(R.string.lagi_rukun, Icons.AutoMirrored.Outlined.MenuBook, indeksSeksyen("/rukun-solat"), Tuju.Ilmu(HalamanIlmu.RUKUN)),
            ItemLagi(R.string.lagi_syarat_wajib, Icons.Outlined.Description, indeksSeksyen("/syarat-wajib-solat"), Tuju.Ilmu(HalamanIlmu.SYARAT_WAJIB)),
            ItemLagi(R.string.lagi_syarat_sah, Icons.Outlined.VerifiedUser, indeksSeksyen("/syarat-sah-solat"), Tuju.Ilmu(HalamanIlmu.SYARAT_SAH)),
            ItemLagi(R.string.lagi_pembatal, Icons.Outlined.Block, indeksSeksyen("/pembatal-solat"), Tuju.Ilmu(HalamanIlmu.PEMBATAL)),
        ),
    ),
)

/**
 * Tab Lagi: kumpulan nav dalam kad, kemudian Tetapan (juga di lembaran akaun; di sini kerana tab Lagi
 * ialah tempat pertama orang mencarinya). Apa yang baru dan Maklum balas hanya di lembaran akaun.
 */
@Composable
fun LagiSkrin(
    onPeringatan: () -> Unit, onIlmu: (HalamanIlmu) -> Unit,
    onKategori: () -> Unit, onSepertiga: () -> Unit, onTasbih: () -> Unit, onIstighfar: () -> Unit,
    onTetapan: () -> Unit,
) {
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
                        BarisLagi(
                            item.ikon, item.w, stringResource(item.label),
                            luar = false, petunjuk = null,
                        ) {
                            when (val t = item.tuju) {
                                Tuju.Peringatan -> onPeringatan()
                                is Tuju.Ilmu -> onIlmu(t.halaman)
                                Tuju.Kategori -> onKategori()
                                Tuju.Sepertiga -> onSepertiga()
                                Tuju.Tasbih -> onTasbih()
                                Tuju.Istighfar -> onIstighfar()
                            }
                        }
                    }
                }
            }
        }

        // Warna dan ikon sama dengan baris Tetapan di lembaran akaun.
        Kad(Modifier.fillMaxWidth(), padding = 8.dp) {
            BarisLagi(Icons.Outlined.Settings, 5, stringResource(R.string.lagi_tetapan), luar = false, petunjuk = null, onKlik = onTetapan)
        }
    }
}

