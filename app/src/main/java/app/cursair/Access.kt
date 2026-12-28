package app.cursair
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

@Composable fun Access() {
  val c = LocalContext.current
  val prefs = remember { (c.applicationContext as App).keys.p }
  var free by remember { mutableStateOf(prefs.getBoolean("freeShell", false)) }
  val termux = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
  TextButton({ termux.launch("com.termux.permission.RUN_COMMAND") }) { Text("Allow Termux access") }
  androidx.compose.foundation.layout.Row { Switch(free, { free = it; prefs.edit().putBoolean("freeShell", it).apply() }); Text("  Run commands without asking") }
  val data = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
  TextButton({ data.launch("android.permission.READ_CONTACTS") }) { Text("Allow contacts") }
  TextButton({ data.launch("android.permission.READ_CALENDAR") }) { Text("Allow calendar") }
  TextButton({ data.launch("android.permission.READ_SMS") }) { Text("Allow SMS") }
  TextButton({ data.launch("android.permission.READ_CALL_LOG") }) { Text("Allow call log") }
  TextButton({ data.launch("android.permission.ACCESS_COARSE_LOCATION") }) { Text("Allow location") }
  TextButton({ data.launch("android.permission.BLUETOOTH_CONNECT") }) { Text("Allow Bluetooth") }
  TextButton({ c.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }) { Text("Allow Do Not Disturb control") }
  TextButton({ c.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }) { Text("Notification access") }
  var memory by remember { mutableStateOf(Assist.memory(c)) }
  Text("Memory: " + memory.joinToString("; ").ifBlank { "empty" })
  TextButton({ Assist.forgetAll(c); memory = emptyList() }) { Text("Clear memory") }
  val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
    if (uri != null) {
      c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      prefs.edit().putString("folder", uri.toString()).apply()
    }
  }
  TextButton({ pick.launch(null) }) { Text("Share a folder for the agent to read") }
  TextButton({ prefs.edit().remove("folder").apply() }) { Text("Stop sharing the folder") }
  TextButton({ c.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${c.packageName}"))) }) { Text("Allow brightness control") }
}
