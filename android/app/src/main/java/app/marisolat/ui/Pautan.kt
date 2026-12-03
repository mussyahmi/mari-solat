package app.marisolat.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import app.marisolat.R

/**
 * Mulakan aktiviti pertama dalam [calon] yang wujud pada peranti ini. Jika tiada satu pun
 * (cth. tiada pelayar, atau skrin tetapan dibuang pengeluar), papar toast dan jangan ranap.
 */
fun mulaAktiviti(k: Context, vararg calon: Intent) {
    for (i in calon) {
        try {
            k.startActivity(i)
            return
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }
    Toast.makeText(k, R.string.tiada_aplikasi, Toast.LENGTH_SHORT).show()
}

/** Buka pautan dalam Custom Tab; jika gagal, pelayar biasa; jika itu pun tiada, toast. */
fun bukaPautan(k: Context, url: String) {
    val uri = url.toUri()
    try {
        CustomTabsIntent.Builder().build().launchUrl(k, uri)
    } catch (_: ActivityNotFoundException) {
        mulaAktiviti(k, Intent(Intent.ACTION_VIEW, uri))
    }
}

/** Butiran aplikasi dalam Tetapan sistem: sandaran terakhir untuk skrin tetapan khusus. */
fun niatButiranApl(k: Context): Intent =
    Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", k.packageName, null))
