package app.cursair
import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@Composable fun VoicePanel() {
  val c = LocalContext.current
  val keys = remember { (c.applicationContext as App).keys }
  var model by remember { mutableStateOf(keys.p.getString("live", "")!!) }
  var models by remember { mutableStateOf(listOf<String>()) }
  val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
    if (it[Manifest.permission.RECORD_AUDIO] == true) c.startForegroundService(Intent(c, Voice::class.java))
    else Voice.status = "Microphone permission denied"
  }
  fun save(m: String) { model = m; keys.p.edit().putString("live", m).apply() }
  OutlinedTextField(model, { save(it.trim()) }, Modifier.fillMaxWidth(), label = { Text("Live model ID") })
  val scope = rememberCoroutineScope()
  TextButton({ scope.launchFetch(keys) { models = it } }) { Text("Fetch Live models") }
  models.forEach { m -> TextButton({ save(m); models = emptyList() }) { Text(m) } }
  Row {
    Button({
      if (model.isBlank()) Voice.status = "Choose a Live model"
      else ask.launch(if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS) else arrayOf(Manifest.permission.RECORD_AUDIO))
    }) { Text("Start voice") }
    TextButton({ Voice.muted = !Voice.muted }) { Text(if (Voice.muted) "Unmute" else "Mute") }
    TextButton({ c.stopService(Intent(c, Voice::class.java)) }) { Text("End") }
  }
  Text(Voice.status)
  LinearProgressIndicator(progress = { Voice.level }, modifier = Modifier.fillMaxWidth())
  Text(Voice.log)
}
