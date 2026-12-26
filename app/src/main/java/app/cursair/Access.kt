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
