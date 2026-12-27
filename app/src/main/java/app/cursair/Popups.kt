package app.cursair
import android.content.Context
import android.graphics.*
import android.text.SpannableStringBuilder
import android.text.style.*
import android.view.*
import android.widget.*
import org.json.JSONObject

class Chart(c: Context, private val values: List<Float>, private val labels: List<String>, private val kind: String, color: Int) : View(c) {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeWidth = 6f; textSize = 24f }
  override fun onDraw(c: Canvas) {
    if (kind == "pie") {
      val total = values.sumOf { maxOf(it, 0f).toDouble() }.toFloat().takeIf { it > 0f } ?: return
      val d = height - 20f; var start = -90f; val base = p.color
      values.forEachIndexed { i, v ->
        p.color = base; p.alpha = 255 - i * 190 / values.size
        val sweep = maxOf(v, 0f) / total * 360f
        c.drawArc(10f, 10f, 10f + d, 10f + d, start, sweep - 1f, true, p); start += sweep
        c.drawText("${labels.getOrElse(i) { "" }.take(14)} ${(v / total * 100).toInt()}%", d + 40f, 40f + i * 30f, p)
      }
      p.color = base; return
    }
    if (kind == "progress") {
      val row = height.toFloat() / values.size
      values.forEachIndexed { i, v ->
        val y = i * row; p.alpha = 60; c.drawRect(0f, y + row * .55f, width.toFloat(), y + row * .8f, p)
        p.alpha = 255; c.drawRect(0f, y + row * .55f, width * v.coerceIn(0f, 100f) / 100f, y + row * .8f, p)
        c.drawText("${labels.getOrElse(i) { "" }.take(24)}  ${v.toInt()}%", 0f, y + row * .4f, p)
      }
      return
    }
    val top = maxOf(values.maxOf { it }, 0f); val low = minOf(values.minOf { it }, 0f)
    val span = (top - low).takeIf { it > 0f } ?: 1f
    val step = width.toFloat() / values.size
    fun y(v: Float) = 30f + (height - 70f) * (top - v) / span
    values.forEachIndexed { i, v ->
      val x = step * i + step / 2
      if (kind != "line") c.drawRect(x - step * .35f, minOf(y(v), y(0f)), x + step * .35f, maxOf(y(v), y(0f)), p)
      else { c.drawCircle(x, y(v), 8f, p); if (i > 0) c.drawLine(x - step, y(values[i - 1]), x, y(v), p) }
      c.drawText(if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v), x - step * .35f, y(maxOf(v, 0f)) - 10f, p)
      c.drawText(labels.getOrElse(i) { "" }.take(6), x - step * .35f, height - 8f, p)
    }
  }
}

/** "# " heading, "- " bullet, **bold**. */
fun rich(source: String): CharSequence {
  val out = SpannableStringBuilder()
  source.lines().forEach { raw ->
    val heading = raw.startsWith("# ")
    val line = if (heading) raw.drop(2) else if (raw.startsWith("- ")) "•  " + raw.drop(2) else raw
    val start = out.length
    line.split("**").forEachIndexed { i, part ->
      val from = out.length; out.append(part)
      if (i % 2 == 1) out.setSpan(StyleSpan(Typeface.BOLD), from, out.length, 0)
    }
    if (heading) { out.setSpan(StyleSpan(Typeface.BOLD), start, out.length, 0); out.setSpan(RelativeSizeSpan(1.3f), start, out.length, 0) }
    out.append('\n')
  }
  return out
}

/** Floating windows that stay until closed: drag the title, resize from the corner. */
class Popups(private val c: Context) {
  private val wm = c.getSystemService(WindowManager::class.java)
  private val open = LinkedHashMap<String, Pair<View, WindowManager.LayoutParams>>()
  private val colors = mapOf("purple" to 0xFFB9A9FF, "blue" to 0xFF38A8FF, "cyan" to 0xFF38E1FF, "green" to 0xFF5EE08A,
    "red" to 0xFFFF6B6B, "orange" to 0xFFFFA94D, "pink" to 0xFFFF7AC6, "yellow" to 0xFFFFD43B)

  fun close(id: String) {
    val ids = if (id == "all") open.keys.toList() else listOf(id)
    ids.forEach { key -> open.remove(key)?.let { wm.removeView(it.first) } }
  }

  /** All values are percentages of the screen; anything left out stays as it is. */
  fun arrange(a: JSONObject): String {
    val id = a.optString("id")
    val (view, at) = open[id] ?: return "no such popup. Open: ${open.keys.joinToString()}"
    val screen = c.resources.displayMetrics
    val w = screen.widthPixels; val h = screen.heightPixels
    if (a.has("width")) at.width = (w * a.optInt("width") / 100).coerceIn(300, w)
    if (a.has("height")) at.height = (h * a.optInt("height") / 100).coerceIn(220, maxOf(220, h - 100))
    at.x = (if (a.has("x")) w * a.optInt("x") / 100 else at.x).coerceIn(0, maxOf(0, w - at.width))
    at.y = (if (a.has("y")) h * a.optInt("y") / 100 else at.y).coerceIn(0, maxOf(0, h - at.height - 100))
    wm.updateViewLayout(view, at)
    return describe()
  }
  fun describe(): String {
    val s = c.resources.displayMetrics
    return if (open.isEmpty()) "no popups open" else open.entries.joinToString("; ") { (id, v) ->
      val p = v.second
      "$id at x=${p.x * 100 / s.widthPixels} y=${p.y * 100 / s.heightPixels} width=${p.width * 100 / s.widthPixels} height=${p.height * 100 / s.heightPixels}"
    }
  }

  fun show(a: JSONObject, jarvis: Boolean, from: PointF): String {
    val id = a.optString("id").ifBlank { a.optString("title").ifBlank { "popup" } }
    val old = open[id]?.second // an update keeps its place and size
    close(id)
    if (open.size >= 6) close(open.keys.first())
    val screen = c.resources.displayMetrics
    val accent = colors[a.optString("color")]?.toInt() ?: if (jarvis) 0xFF38E1FF.toInt() else 0xFFB9A9FF.toInt()
    val font = if (jarvis) c.resources.getFont(R.font.cyber) else Typeface.DEFAULT
    fun text(s: CharSequence, size: Float, color: Int) = TextView(c).apply { text = s; textSize = size; typeface = font; setTextColor(color) }

    val title = text(a.optString("title").take(60), 17f, accent)
    val x = text("  ✕  ", 18f, accent)
    val bar = LinearLayout(c).apply { addView(title, LinearLayout.LayoutParams(0, -2, 1f)); addView(x) }
    val body = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; addView(text(rich(a.optString("text").take(4000)), 14f, Color.WHITE)) }
    val v = a.optJSONArray("values"); val l = a.optJSONArray("labels")
    val values = (0 until minOf(v?.length() ?: 0, 12)).map { v!!.optDouble(it, 0.0).toFloat() }.filter { it.isFinite() }
    if (values.isNotEmpty()) body.addView(Chart(c, values, (0 until (l?.length() ?: 0)).map { l!!.optString(it) }, a.optString("chart"), accent),
      LinearLayout.LayoutParams(-1, 300))
    val html = a.optString("html")
    if (html.isNotBlank()) body.addView(android.webkit.WebView(c).apply {
      // Model-written UI: scripts run, but no network, files or navigation.
      settings.javaScriptEnabled = true; settings.blockNetworkLoads = true; settings.allowFileAccess = false; settings.allowContentAccess = false
      webViewClient = object : android.webkit.WebViewClient() {
        override fun shouldOverrideUrlLoading(v: android.webkit.WebView, r: android.webkit.WebResourceRequest) = true
      }
      setBackgroundColor(0)
      loadDataWithBaseURL(null, "<meta name=viewport content='width=device-width'><style>body{color:#fff;font-family:monospace;margin:0}</style>$html", "text/html", "utf-8", null)
    }, LinearLayout.LayoutParams(-1, 520))
    val handle = text("◢", 20f, accent).apply { gravity = Gravity.END }
    val box = LinearLayout(c).apply {
      orientation = LinearLayout.VERTICAL; setPadding(24, 16, 16, 8)
      background = android.graphics.drawable.GradientDrawable().apply {
        setColor(if (jarvis) 0xE604141C.toInt() else 0xF517152B.toInt()); cornerRadius = if (jarvis) 4f else 28f; setStroke(3, accent)
      }
      addView(bar); addView(ScrollView(c).apply { addView(body) }, LinearLayout.LayoutParams(-1, 0, 1f)); addView(handle)
    }

    val width = (screen.widthPixels * .72f).toInt()
    box.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
    val natural = bar.measuredHeight + body.measuredHeight + handle.measuredHeight + 40
    val height = natural.coerceIn(220, (screen.heightPixels * .55f).toInt())
    val at = WindowManager.LayoutParams(width, height, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply {
      gravity = Gravity.TOP or Gravity.LEFT
      this.x = (from.x.toInt() + open.size * 40).coerceIn(0, maxOf(0, screen.widthPixels - width))
      y = (from.y.toInt() + open.size * 60).coerceIn(0, maxOf(0, screen.heightPixels - height - 100))
    }
    fun drag(view: View, move: (Int, Int, IntArray) -> Unit) {
      var downX = 0f; var downY = 0f; var start = IntArray(4)
      view.setOnTouchListener { _, e ->
        if (e.action == MotionEvent.ACTION_DOWN) { downX = e.rawX; downY = e.rawY; start = intArrayOf(at.x, at.y, at.width, at.height) }
        else if (e.action == MotionEvent.ACTION_MOVE && box.isAttachedToWindow) {
          move((e.rawX - downX).toInt(), (e.rawY - downY).toInt(), start); wm.updateViewLayout(box, at)
        }
        true
      }
    }
    drag(title) { dx, dy, s ->
      at.x = (s[0] + dx).coerceIn(0, maxOf(0, screen.widthPixels - at.width))
      at.y = (s[1] + dy).coerceIn(0, maxOf(0, screen.heightPixels - at.height))
    }
    drag(handle) { dx, dy, s ->
      at.width = (s[2] + dx).coerceIn(300, maxOf(300, screen.widthPixels - at.x))
      at.height = (s[3] + dy).coerceIn(220, maxOf(220, screen.heightPixels - at.y))
    }
    old?.let { at.x = it.x; at.y = it.y; at.width = it.width; at.height = it.height }
    x.setOnClickListener { close(id) }
    val drop = a.optBoolean("drop")
    if (drop) { at.x = (screen.widthPixels - at.width) / 2; at.y = 30 }
    wm.addView(box, at); open[id] = box to at
    if (drop) { box.translationY = -at.height.toFloat(); box.animate().translationY(0f).setDuration(350).start() }
    if (jarvis) android.animation.ObjectAnimator.ofFloat(box, "alpha", 0f, 1f, .3f, 1f, .6f, 1f).apply { duration = 600; start() }
    return "shown with id $id"
  }
}
