package app.cursair
import android.Manifest
import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable private fun Flag(p: SharedPreferences, key: String, label: String, onChange: (Boolean) -> Unit = {}) {
  var on by remember { mutableStateOf(p.getBoolean(key, false)) }
  Row { Switch(on, { on = it; p.edit().putBoolean(key, it).apply(); onChange(it) }); Text("  $label") }
}

/** Modes and optional Home Assistant, shown in Settings. */
@Composable fun Modes() {
  val c = LocalContext.current
  val keys = remember { (c.applicationContext as App).keys }
  val p = keys.p
  val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
  Text("Modes (apply from your next session)")
  Flag(p, "recognize", "Recognition: Jarvis can look through the camera") { if (it) camera.launch(Manifest.permission.CAMERA) }
  Flag(p, "translate", "Translation mode: speech in, translated speech out")
  Flag(p, "transcribe", "Transcription panel on the Workspace")
  Flag(p, "checkin", "Daily 9:00 check-in notification") { CheckIn.schedule(c, it) }
  var lang by remember { mutableStateOf(p.getString("targetLang", "en")!!) }
  OutlinedTextField(lang, { lang = it.trim(); p.edit().putString("targetLang", lang).apply() }, label = { Text("Translate into (e.g. en, fr, ja)") })
  var model by remember { mutableStateOf(p.getString("translateModel", "gemini-4-live-translate")!!) }
  OutlinedTextField(model, { model = it.trim(); p.edit().putString("translateModel", model).apply() }, label = { Text("Translation model") })
  Text("Home Assistant (optional)")
  var url by remember { mutableStateOf(keys.homeUrl()) }
  var token by remember { mutableStateOf("") }
  OutlinedTextField(url, { url = it.trim() }, label = { Text("Home Assistant URL") })
  OutlinedTextField(token, { token = it.trim() }, label = { Text("Long-lived access token") }, visualTransformation = PasswordVisualTransformation())
  TextButton({ keys.setHome(url, token.ifBlank { null }); token = "" }) { Text("Save Home Assistant") }
}
