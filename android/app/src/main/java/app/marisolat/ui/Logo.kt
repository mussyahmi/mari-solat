package app.marisolat.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.marisolat.R

/** Tanda MariSolat: mihrab di atas kecerunan Sky yang tetap, tidak mengikut tema. Sumber sama dengan components/Logo.tsx. */
@Composable
fun Logo(modifier: Modifier = Modifier, saiz: Dp = 40.dp) {
    Image(
        painter = painterResource(R.drawable.logo_tanda),
        contentDescription = stringResource(R.string.logo_desc),
        modifier = modifier.size(saiz),
    )
}
