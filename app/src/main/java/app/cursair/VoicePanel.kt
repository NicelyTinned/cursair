package app.cursair
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val needed = if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
  else arrayOf(Manifest.permission.RECORD_AUDIO)

private fun voice(c: Context, action: String) = c.startForegroundService(Intent(c, Voice::class.java).setAction(action))

private fun ready(c: Context): Boolean {
  val keys = (c.applicationContext as App).keys
  if (Agent.live == null) Voice.status = "Enable accessibility in Settings"
  else if (keys.p.getString("live", "")!!.isBlank()) Voice.status = "Choose a model in Models"
  else return true
  return false
}

@Composable fun VoicePanel() {
  val c = LocalContext.current
  fun talk() { voice(c, "talk"); (c as Activity).moveTaskToBack(true) }
  val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
    if (it[Manifest.permission.RECORD_AUDIO] == true) talk() else Voice.status = "Microphone permission denied"
  }
  val spin by rememberInfiniteTransition(label = "core").animateFloat(0f, 360f,
    infiniteRepeatable(tween(if (Voice.inSession) 2500 else 9000, easing = LinearEasing)), label = "spin")
  val jarvis = remember(Voice.status) { (c.applicationContext as App).keys.p.getBoolean("jarvis", false) }
  Box(contentAlignment = Alignment.Center) {
  Canvas(Modifier.size(220.dp)) {
    val cyan = Color(if (jarvis) 0xFF38E1FF else 0xFF795BFF)
    val grow = 1f - Voice.level * .08f
    listOf(1f to 1f, .9f to -1.6f, .8f to 2.3f).forEach { (r, speed) ->
      val d = size.minDimension * r * grow
      drawArc(cyan, spin * speed, 250f, false, Offset((size.width - d) / 2, (size.height - d) / 2), Size(d, d), style = Stroke(3.dp.toPx()))
    }
  }
  Button({
    if (Voice.inSession) c.startService(Intent(c, Voice::class.java).setAction("sleep"))
    else if (ready(c)) ask.launch(needed)
  }, Modifier.size(140.dp), shape = CircleShape) { Text(if (Voice.inSession) "End" else "Talk") }
  }
  Text(Voice.status)
}

/** Turning this on starts standby by itself; no need to tap Talk. */
@Composable fun WakeChip() {
  val c = LocalContext.current
  val prefs = remember { (c.applicationContext as App).keys.p }
  fun set(value: Boolean) { Voice.wakeOn = value; prefs.edit().putBoolean("wake", value).apply() }
  val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
    if (it[Manifest.permission.RECORD_AUDIO] == true) { set(true); voice(c, "standby") } else Voice.status = "Microphone permission denied"
  }
  LaunchedEffect(Unit) {
    Voice.wakeOn = prefs.getBoolean("wake", false)
    // Resume standby after a restart.
    if (Voice.wakeOn && Agent.live != null && c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) voice(c, "standby")
  }
  FilterChip(Voice.wakeOn, {
    if (Voice.wakeOn) { set(false); c.stopService(Intent(c, Voice::class.java)) }
    else if (ready(c)) ask.launch(needed)
  }, { Text("Wake word") })
}
