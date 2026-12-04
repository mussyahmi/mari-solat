package app.marisolat.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.marisolat.R

/**
 * Bucu jubin logo pada [saiz]: rx 15 daripada 64 (components/Logo.tsx, ios/MariSolat/UI/Logo.swift).
 * Apa-apa klip atau riak di sekeliling logo mesti guna bentuk ini, bukan CircleShape: kapsul
 * setinggi logo memotong sisi kiri jubin menjadi separuh bulatan dan logo kelihatan herot.
 */
fun bentukLogo(saiz: Dp = 40.dp) = RoundedCornerShape(saiz * (15f / 64f))

/** Tanda MariSolat: mihrab di atas kecerunan Sky yang tetap, tidak mengikut tema. Sumber sama dengan components/Logo.tsx. */
@Composable
fun Logo(modifier: Modifier = Modifier, saiz: Dp = 40.dp) {
    Image(
        painter = painterResource(R.drawable.logo_tanda),
        contentDescription = stringResource(R.string.logo_desc),
        modifier = modifier.size(saiz),
    )
}
