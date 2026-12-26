package app.cursair
import android.webkit.WebView
import kotlinx.coroutines.CompletableDeferred
import org.json.*

/** DOM access for the built-in browser. Page content is untrusted. */
object Web {
  private const val LABEL = "(e.innerText||e.getAttribute('aria-label')||e.placeholder||e.name||'').trim().slice(0,80)"
  private suspend fun js(w: WebView, code: String): String {
    val d = CompletableDeferred<String>(); w.evaluateJavascript(code) { d.complete(it) }; return d.await()
  }
  suspend fun scan(w: WebView): List<String> {
    val a = JSONArray(js(w, """(()=>[...document.querySelectorAll('a,button,input:not([type=password]):not([type=hidden]),textarea,select,[role=button]')]
      .filter(e=>e.getClientRects().length).slice(0,80).map((e,i)=>{e.dataset.cursair=i;return $LABEL}))()""").let { if (it == "null") "[]" else it })
    return (0 until a.length()).map { a.getString(it) }
  }
  /** Screen position of an element, after scrolling it into view. */
  suspend fun locate(w: WebView, id: Int): Pair<Float, Float>? {
    val r = js(w, """(()=>{const e=document.querySelector('[data-cursair="$id"]');if(!e)return null;e.scrollIntoView({block:'center'});
      const b=e.getBoundingClientRect();return [(b.x+b.width/2)*devicePixelRatio,(b.y+b.height/2)*devicePixelRatio]})()""")
    if (r == "null") return null
    val at = IntArray(2); w.getLocationOnScreen(at)
    val a = JSONArray(r)
    return at[0] + a.getDouble(0).toFloat() to at[1] + a.getDouble(1).toFloat()
  }
  /** Acts only if the element still has the label that was shown to the model and the user. */
  suspend fun act(w: WebView, id: Int, label: String, text: String?): Boolean {
    val op = if (text == null) "e.click()" else
      "if(!('value' in e))return false;e.value=${JSONObject.quote(text)};e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}))"
    return js(w, """(()=>{const e=document.querySelector('[data-cursair="$id"]');if(!e||$LABEL!==${JSONObject.quote(label)})return false;$op;return true})()""") == "true"
  }
}
