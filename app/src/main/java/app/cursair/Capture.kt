package app.cursair
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.hardware.display.*
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import androidx.compose.runtime.*

class Capture : Service() {
  companion object { var frame by mutableStateOf<Bitmap?>(null) }
  private val main = Handler(Looper.getMainLooper())
  private var projection: MediaProjection? = null
  private var display: VirtualDisplay? = null
  private var reader: ImageReader? = null
  override fun onBind(i: Intent?): IBinder? = null

  @Suppress("DEPRECATION")
  override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
    val data = i?.getParcelableExtra<Intent>("data")
    if (data == null) { stopSelf(); return START_NOT_STICKY }
    if (projection != null) return START_NOT_STICKY
    getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("s", "Screen capture", NotificationManager.IMPORTANCE_LOW))
    val stop = PendingIntent.getService(this, 1, Intent(this, Capture::class.java), PendingIntent.FLAG_IMMUTABLE)
    val n = Notification.Builder(this, "s").setSmallIcon(R.drawable.icon).setContentTitle("Cursair is capturing your screen")
      .addAction(Notification.Action.Builder(null, "Stop", stop).build()).build()
    if (Build.VERSION.SDK_INT >= 29) startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) else startForeground(2, n)
    val p = getSystemService(MediaProjectionManager::class.java).getMediaProjection(i.getIntExtra("code", 0), data)!!
    projection = p
    p.registerCallback(object : MediaProjection.Callback() { override fun onStop() { stopSelf() } }, main)
    val m = resources.displayMetrics
    val real = Point()
    @Suppress("DEPRECATION") getSystemService(DisplayManager::class.java).getDisplay(android.view.Display.DEFAULT_DISPLAY).getRealSize(real)
    val w = 720; val h = 720 * real.y / real.x
    val r = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2); reader = r
    display = p.createVirtualDisplay("cursair", w, h, m.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, null)
    poll()
    return START_NOT_STICKY
  }
  private fun poll() {
    reader?.acquireLatestImage()?.use { img ->
      val plane = img.planes[0]
      val full = Bitmap.createBitmap(plane.rowStride / plane.pixelStride, img.height, Bitmap.Config.ARGB_8888)
      full.copyPixelsFromBuffer(plane.buffer)
      frame = Bitmap.createBitmap(full, 0, 0, img.width, img.height)
    }
    main.postDelayed({ poll() }, 300)
  }
  override fun onDestroy() {
    main.removeCallbacksAndMessages(null); display?.release(); reader?.close(); reader = null
    projection?.stop(); frame = null; super.onDestroy()
  }
}
