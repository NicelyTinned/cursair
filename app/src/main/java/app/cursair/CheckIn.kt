package app.cursair
import android.app.*
import android.content.*
import android.os.*
import org.json.JSONObject
import java.util.Calendar

/** A daily 9:00 notification with battery and the next calendar item. Off by default. */
class CheckIn : BroadcastReceiver() {
  override fun onReceive(c: Context, i: Intent) {
    if (i.action != ACTION) return
    val battery = c.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    val next = if (c.checkSelfPermission("android.permission.READ_CALENDAR") == 0)
      Assist.run(c, "calendar", JSONObject()).lines().drop(1).firstOrNull() ?: "" else ""
    val nm = c.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel("checkin", "Check-in", NotificationManager.IMPORTANCE_DEFAULT))
    val body = "Battery $battery%." + if (next.isNotBlank()) " Next: $next" else ""
    nm.notify(42, Notification.Builder(c, "checkin").setSmallIcon(R.drawable.icon).setContentTitle("Cursair check-in").setContentText(body).setAutoCancel(true).build())
  }
  companion object {
    const val ACTION = "app.cursair.CHECKIN"
    fun schedule(c: Context, on: Boolean) {
      val am = c.getSystemService(AlarmManager::class.java)
      val pi = PendingIntent.getBroadcast(c, 9, Intent(c, CheckIn::class.java).setAction(ACTION), PendingIntent.FLAG_IMMUTABLE)
      if (!on) { am.cancel(pi); return }
      val at = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        if (timeInMillis < System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
      }
      am.setInexactRepeating(AlarmManager.RTC_WAKEUP, at.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }
  }
}
