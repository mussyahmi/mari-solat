package app.marisolat.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Gambar yang sudah dimuat, supaya membuka menu semula tidak memuat turun lagi. */
private val CACHE = LruCache<String, Bitmap>(4)

private suspend fun muat(url: String): Bitmap? = CACHE.get(url) ?: withContext(Dispatchers.IO) {
    runCatching {
        val sambung = URL(url).openConnection() as HttpURLConnection
        sambung.connectTimeout = 8000
        sambung.readTimeout = 8000
        try {
            sambung.inputStream.use { BitmapFactory.decodeStream(it) }
        } finally {
            sambung.disconnect()
        }
    }.getOrNull()?.also { CACHE.put(url, it) }
}

/**
 * Gambar akaun Google; huruf pertama dalam bulatan warna tema jika tiada gambar, semasa dimuat
 * atau jika gagal (luar talian). Sama seperti web dan iOS.
 */
@Composable
fun AvatarAkaun(nama: String?, emel: String?, foto: String?, saiz: Dp, modifier: Modifier = Modifier) {
    val skema = MaterialTheme.colorScheme
    val gambar by produceState(foto?.let { CACHE.get(it) }, foto) { value = foto?.let { muat(it) } }
    val huruf = (nama ?: emel)?.trim()?.firstOrNull()?.uppercaseChar()
    Box(modifier.size(saiz).clip(CircleShape).background(skema.primary), contentAlignment = Alignment.Center) {
        if (huruf != null) Text(huruf.toString(), color = skema.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        else Icon(Icons.Outlined.Person, null, tint = skema.onPrimary)
        gambar?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

/** Data Google terkini (diperbaharui setiap kali log masuk); profil Firebase disalin sekali sahaja semasa akaun dicipta. */
private val FirebaseUser.google get() = providerData.firstOrNull { it.providerId == "google.com" }
val FirebaseUser.namaPapar: String? get() = google?.displayName?.takeIf { it.isNotBlank() } ?: displayName?.takeIf { it.isNotBlank() }
val FirebaseUser.fotoPapar: String? get() = (google?.photoUrl ?: photoUrl)?.toString()
