package app.marisolat

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import app.marisolat.lawatan.RekodLawatan
import app.marisolat.ui.Kerangka
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Bar sistem lutsinar sepenuhnya (tanpa skrim): basuhan latar dan bar bawah aplikasi
        // dilukis hingga ke tepi, seperti halaman web.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent { Kerangka() }
    }

    /** Rekod lawatan harian apabila aplikasi ke latar depan (sekali sehari, senyap). */
    override fun onStart() {
        super.onStart()
        val c = (application as MariSolatApp).container
        lifecycleScope.launch {
            RekodLawatan(c.ds) { c.tetapan.aliran.first().zon }.rekod(BuildConfig.VERSION_NAME)
        }
    }
}
