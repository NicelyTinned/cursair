package app.cursair
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable fun Workspace() {
  val c = LocalContext.current
  val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
    if (it.resultCode == Activity.RESULT_OK)
      c.startForegroundService(Intent(c, Capture::class.java).putExtra("code", it.resultCode).putExtra("data", it.data))
  }
  Text("Live workspace", style = MaterialTheme.typography.titleMedium)
  Row {
    Button({ ask.launch(c.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent()) }) { Text("Share screen") }
    TextButton({ c.stopService(Intent(c, Capture::class.java)) }) { Text("Stop sharing") }
  }
  Capture.frame?.let { Image(it.asImageBitmap(), "Screen preview", Modifier.fillMaxWidth().height(320.dp)) }
  Text("Agent: ${Agent.state}")
  Row {
    TextButton({ Agent.paused = !Agent.paused }) { Text(if (Agent.paused) "Resume" else "Pause") }
    TextButton({ Agent.live?.stop() }) { Text("Stop agent") }
  }
  Text(Agent.last)
}
