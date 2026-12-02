package app.marisolat

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("MariSolat")
                    // Sementara: Task 12 memindahkan butang ini ke Tetapan.
                    if (BuildConfig.DEBUG) UjiAzan()
                }
            }
        }
    }

    @Composable
    private fun UjiAzan() {
        val skop = rememberCoroutineScope()
        var status by remember { mutableStateOf("") }
        val jadual = {
            skop.launch {
                (application as MariSolatApp).container.penjadual.uji()
                status = "Azan ujian dijadualkan dalam 1 minit"
            }
        }
        val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { jadual() }
        Button(onClick = {
            val perlu = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (perlu) minta.launch(Manifest.permission.POST_NOTIFICATIONS) else jadual()
        }) { Text("Uji azan dalam 1 minit") }
        if (status.isNotEmpty()) Text(status)
    }
}
