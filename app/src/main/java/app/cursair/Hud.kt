package app.cursair
import android.content.Context
import android.graphics.*
import android.view.*

/** The glowing core: ring, rotating arcs and tick dots. Used on Home and floating over apps. */
fun Canvas.core(x: Float, y: Float, r: Float, color: Int, label: String, level: Float, font: Typeface?) {
  val t = System.currentTimeMillis() % 360_000 / 1000f
  val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
  val pulse = r * (1f + level * .12f)
  for ((w, a) in listOf(.34f to 25, .2f to 55, .09f to 120)) { p.color = color; p.alpha = a; p.strokeWidth = r * w; drawCircle(x, y, pulse, p) }
  p.color = Color.WHITE; p.strokeWidth = r * .04f; drawCircle(x, y, pulse, p)
  fun arc(k: Float, start: Float, sweep: Float) = drawArc(x - r * k, y - r * k, x + r * k, y + r * k, start, sweep, false, p)
  p.strokeWidth = r * .03f; arc(1.3f, t * 40, 80f); arc(1.3f, t * 40 + 190, 45f)
  p.strokeWidth = r * .08f; arc(1.45f, -t * 25, 35f)
  p.style = Paint.Style.FILL; p.alpha = 150
  for (i in 0 until 48) { val a = i * Math.PI / 24 + t * .05; drawCircle(x + (r * 1.7f * Math.cos(a)).toFloat(), y + (r * 1.7f * Math.sin(a)).toFloat(), r * .015f, p) }
  p.color = Color.WHITE; p.alpha = 255; p.textAlign = Paint.Align.CENTER; p.textSize = r * .28f; p.letterSpacing = .15f
  p.typeface = font; drawText(label, x, y + p.textSize / 3, p)
}

class HudView(c: Context, private val onTap: () -> Unit) : View(c) {
  var label = "CURSAIR"; var color = 0xFF38A8FF.toInt()
  private val line = Paint().apply { this.color = 0x22FFFFFF; strokeWidth = 2f }
  private val font = c.resources.getFont(R.font.cyber)
  override fun onDraw(c: Canvas) {
    val step = width / 12f
    var g = 0f
    while (g <= width) { c.drawLine(g, 0f, g, height.toFloat(), line); g += step }
    g = 0f
    while (g <= height) { c.drawLine(0f, g, width.toFloat(), g, line); g += step }
    val w = width.toFloat()
    for ((a, b) in listOf((w * .25f to 8f) to (w * .35f to 8f), (w * .35f to 8f) to (w * .4f to 34f), (w * .4f to 34f) to (w * .6f to 34f), (w * .6f to 34f) to (w * .65f to 8f), (w * .65f to 8f) to (w * .75f to 8f)))
      c.drawLine(a.first, a.second, b.first, b.second, line)
    c.core(w / 2, height / 2f, w * .2f, color, label, Voice.level, font)
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = this@HudView.color; textSize = width * .032f; typeface = font }
    val battery = context.getSystemService(android.os.BatteryManager::class.java).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
    c.drawText(java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date()), 30f, 70f, text)
    c.drawText("PWR $battery%", w - 190f, 70f, text)
    c.drawText(Voice.status.take(34).uppercase(), 30f, height - 34f, text)
    text.strokeWidth = 4f
    for ((x, dx) in listOf(8f to 60f, w - 8f to -60f)) for ((y, dy) in listOf(8f to 60f, height - 8f to -60f)) { c.drawLine(x, y, x + dx, y, text); c.drawLine(x, y, x, y + dy, text) }
    postInvalidateDelayed(33)
  }
  override fun onTouchEvent(e: MotionEvent): Boolean {
    val inside = Math.hypot((e.x - width / 2).toDouble(), (e.y - height / 2).toDouble()) < width * .28
    if (e.action == MotionEvent.ACTION_UP && inside) onTap()
    return inside
  }
}
