package app.cursair
import android.content.Context
import android.graphics.*
import android.view.View
import android.widget.*
import org.json.JSONObject

class Chart(c: Context, private val values: List<Float>, private val labels: List<String>, private val line: Boolean, color: Int) : View(c) {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeWidth = 6f; textSize = 24f }
  override fun onDraw(c: Canvas) {
    val top = maxOf(values.maxOf { it }, 0f); val low = minOf(values.minOf { it }, 0f)
    val span = (top - low).takeIf { it > 0f } ?: 1f
    val step = width.toFloat() / values.size
    fun y(v: Float) = 30f + (height - 70f) * (top - v) / span
    values.forEachIndexed { i, v ->
      val x = step * i + step / 2
      if (!line) c.drawRect(x - step * .35f, minOf(y(v), y(0f)), x + step * .35f, maxOf(y(v), y(0f)), p)
      else { c.drawCircle(x, y(v), 8f, p); if (i > 0) c.drawLine(x - step, y(values[i - 1]), x, y(v), p) }
      c.drawText(if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v), x - step * .35f, y(maxOf(v, 0f)) - 10f, p)
      c.drawText(labels.getOrElse(i) { "" }.take(6), x - step * .35f, height - 8f, p)
    }
  }
}

fun panelView(c: Context, a: JSONObject, jarvis: Boolean, close: () -> Unit): View {
  val accent = if (jarvis) 0xFF38E1FF.toInt() else 0xFFB9A9FF.toInt()
  val font = if (jarvis) c.resources.getFont(R.font.cyber) else Typeface.DEFAULT
  fun text(s: String, size: Float) = TextView(c).apply { text = s; textSize = size; typeface = font; setTextColor(if (jarvis) accent else Color.WHITE) }
  return LinearLayout(c).apply {
    orientation = LinearLayout.VERTICAL; setPadding(28, 20, 28, 20)
    background = android.graphics.drawable.GradientDrawable().apply {
      setColor(if (jarvis) 0xCC04141C.toInt() else 0xF517152B.toInt()); cornerRadius = if (jarvis) 4f else 28f; setStroke(3, accent)
    }
    addView(text("✕  " + a.optString("title").take(60), 17f).apply { setOnClickListener { close() } })
    addView(text(a.optString("text").take(500), 14f).apply { maxLines = 10 })
    val v = a.optJSONArray("values")
    val values = (0 until minOf(v?.length() ?: 0, 12)).map { v!!.optDouble(it, 0.0).toFloat() }.filter { it.isFinite() }
    val l = a.optJSONArray("labels")
    if (values.isNotEmpty()) addView(Chart(c, values, (0 until (l?.length() ?: 0)).map { l!!.optString(it) }, a.optString("chart") == "line", accent),
      LinearLayout.LayoutParams(-1, 300))
  }
}
