package app.cursair
import android.app.PendingIntent
import android.content.*
import android.os.Build
import kotlinx.coroutines.*

/** Runs a shell command in Termux and returns its output. */
object Termux {
  private var next = 0
  suspend fun run(c: Context, command: String): String {
    if (c.checkSelfPermission("com.termux.permission.RUN_COMMAND") != 0) return "Allow Termux access in Cursair Settings first"
    val action = "app.cursair.TERMUX_${next++}"
    val result = CompletableDeferred<String>()
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context, i: Intent) {
        val b = i.getBundleExtra("result")
        result.complete(if (b == null) "no result returned" else
          "exit ${b.getInt("exitCode", -1)}\nstdout:\n${(b.getString("stdout") ?: "").takeLast(4000)}\nstderr:\n${(b.getString("stderr") ?: "").takeLast(1500)}\n${b.getString("errmsg") ?: ""}")
      }
    }
    if (Build.VERSION.SDK_INT >= 33) c.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_NOT_EXPORTED)
    else c.registerReceiver(receiver, IntentFilter(action))
    try {
      val flags = PendingIntent.FLAG_ONE_SHOT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
      val reply = PendingIntent.getBroadcast(c, next, Intent(action).setPackage(c.packageName), flags)
      val home = "/data/data/com.termux/files"
      c.startForegroundService(Intent("com.termux.RUN_COMMAND").setClassName("com.termux", "com.termux.app.RunCommandService")
        .putExtra("com.termux.RUN_COMMAND_PATH", "$home/usr/bin/bash")
        .putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-lc", command))
        .putExtra("com.termux.RUN_COMMAND_WORKDIR", "$home/home")
        .putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
        .putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", reply))
      return withTimeoutOrNull(90_000) { result.await() } ?: "No result after 90 seconds; it may still be running"
    } finally { c.unregisterReceiver(receiver) }
  }
}
