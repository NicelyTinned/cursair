package app.cursair
import android.app.Activity
import android.os.Bundle
import android.view.View
import android.webkit.*
import android.widget.*

class Browser : Activity() {
  companion object { var current: WebView? = null }
  override fun onResume() { super.onResume(); current = tabs.getOrNull(at) }
  override fun onPause() { current = null; super.onPause() }
  private val tabs = mutableListOf<WebView>()
  private var at = 0
  private lateinit var frame: FrameLayout
  private lateinit var url: EditText
  private lateinit var bar: ProgressBar

  override fun onCreate(s: Bundle?) {
    super.onCreate(s)
    url = EditText(this).apply { hint = "Address"; isSingleLine = true }
    bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
    frame = FrameLayout(this)
    val task = EditText(this).apply { hint = "Ask Cursair about this page"; isSingleLine = true }
    fun button(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }
    fun row(vararg v: View) = LinearLayout(this).apply { v.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f)) } }
    setContentView(LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; fitsSystemWindows = true
      addView(row(url, button("Go") { go() }))
      addView(row(button("‹") { tabs[at].goBack() }, button("›") { tabs[at].goForward() }, button("↻") { tabs[at].reload() },
        button("+") { newTab() }, button("⇄") { show((at + 1) % tabs.size) }, button("×") { close() }))
      addView(bar)
      addView(frame, LinearLayout.LayoutParams(-1, 0, 1f))
      addView(row(task, button("Run") {
        val model = (application as App).keys.p.getString("model", "")!!
        val a = Agent.live
        if (a == null || model.isBlank()) Toast.makeText(this@Browser, "Enable accessibility and pick a model", Toast.LENGTH_LONG).show()
        else a.run(task.text.toString(), model)
      }))
    })
    newTab()
  }
  private fun go() {
    val t = url.text.toString().trim()
    tabs[at].loadUrl(if (t.startsWith("https://") || t.startsWith("http://")) t else if ('.' in t && ' ' !in t) "https://$t" else "https://www.google.com/search?q=" + android.net.Uri.encode(t))
  }
  private fun newTab() {
    val w = WebView(this)
    w.settings.javaScriptEnabled = true; w.settings.domStorageEnabled = true
    w.settings.allowFileAccess = false; w.settings.allowContentAccess = false
    w.webViewClient = object : WebViewClient() {
      override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = r.url.scheme !in listOf("http", "https")
      override fun onPageFinished(v: WebView, u: String) { if (tabs.getOrNull(at) == v) url.setText(u) }
    }
    w.webChromeClient = object : WebChromeClient() {
      override fun onProgressChanged(v: WebView, p: Int) { bar.progress = p }
    }
    tabs.add(w); show(tabs.lastIndex); w.loadUrl("https://www.google.com")
  }
  private fun show(i: Int) { at = i; current = tabs[i]; frame.removeAllViews(); frame.addView(tabs[i]); url.setText(tabs[i].url ?: "") }
  private fun close() {
    if (tabs.size == 1) { finish(); return }
    frame.removeAllViews(); tabs.removeAt(at).destroy(); show(minOf(at, tabs.lastIndex))
  }
  override fun onDestroy() { frame.removeAllViews(); tabs.forEach { it.destroy() }; super.onDestroy() }
}
