package app.cursair
import android.content.Context
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.*

/** Offline wake word. No audio leaves the phone while this is listening. */
class Wake(private val c: Context, private val onWake: () -> Unit, private val onError: (String) -> Unit) : RecognitionListener {
  private var model: Model? = null
  private var service: SpeechService? = null
  private var wanted = false
  fun start() {
    stop(); wanted = true
    if (model != null) run()
    else StorageService.unpack(c, "model-en-us", "model", { m: Model -> model = m; run() }, { e: java.io.IOException -> onError("Wake model missing: ${e.message}") })
  }
  private fun run() {
    if (!wanted || service != null) return
    try { service = SpeechService(Recognizer(model, 16000f, "[\"jarvis\", \"[unk]\"]"), 16000f).also { it.startListening(this) } }
    catch (e: Exception) { onError("Wake word failed: ${e.message}") }
  }
  fun stop() { wanted = false; service?.stop(); service?.shutdown(); service = null }
  override fun onResult(hypothesis: String?) { if (wanted && hypothesis?.contains("jarvis") == true) { stop(); onWake() } }
  override fun onPartialResult(hypothesis: String?) {}
  override fun onFinalResult(hypothesis: String?) {}
  override fun onError(exception: Exception?) { stop(); onError("Wake word failed: ${exception?.message}") }
  override fun onTimeout() {}
}
