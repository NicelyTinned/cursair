package app.cursair
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable fun VoicePanel() {
  val c = LocalContext.current
  val keys = remember { (c.applicationContext as App).keys }
  val on = Voice.status == "Standby" || Voice.status == "Listening" || Voice.status == "Connecting…" || Voice.status == "Reconnecting…"
  fun begin() {
    c.startForegroundService(Intent(c, Voice::class.java))
    (c as Activity).moveTaskToBack(true)
  }
  val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
    if (it[Manifest.permission.RECORD_AUDIO] == true) begin() else Voice.status = "Microphone permission denied"
  }
  Button({
    if (on) c.stopService(Intent(c, Voice::class.java))
    else if (Agent.live == null) Voice.status = "Enable accessibility in Settings"
    else if (keys.p.getString("live", "")!!.isBlank()) Voice.status = "Choose a model in Models"
    else ask.launch(if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS) else arrayOf(Manifest.permission.RECORD_AUDIO))
  }, Modifier.size(140.dp), shape = CircleShape) { Text(if (on) "End" else "Talk") }
  Text(Voice.status)
}
