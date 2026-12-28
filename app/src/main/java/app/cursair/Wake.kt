package app.cursair
import ai.onnxruntime.*
import android.content.Context
import android.media.*
import android.os.Handler
import android.os.Looper
import java.nio.FloatBuffer
import kotlin.concurrent.thread

/** "Hey Jarvis" with openWakeWord, fully on the phone. */
class Wake(private val c: Context, private val onWake: () -> Unit, private val onError: (String) -> Unit) {
  private val main = Handler(Looper.getMainLooper())
  private val env = OrtEnvironment.getEnvironment()
  private fun load(name: String) = env.createSession(c.assets.open("$name.onnx").use { it.readBytes() })
  private val models by lazy { Triple(load("melspectrogram"), load("embedding_model"), load("hey_jarvis_v0.1")) }
  @Volatile private var wanted = false
  private var worker: Thread? = null

  private fun infer(s: OrtSession, data: FloatArray, vararg shape: Long): FloatArray =
    OnnxTensor.createTensor(env, FloatBuffer.wrap(data), shape).use { input ->
      s.run(mapOf(s.inputNames.first() to input)).use { out ->
        val b = (out.get(0) as OnnxTensor).floatBuffer
        FloatArray(b.remaining()).also { b.get(it) }
      }
    }

  fun start() {
    stop(); wanted = true
    worker = thread { try { listen() } catch (e: Exception) { main.post { if (wanted) onError("Wake word failed: ${e.message}") } } }
  }
  fun stop() { wanted = false; worker?.join(600); worker = null }

  @Suppress("MissingPermission")
  private fun listen() {
    val (mel, embed, word) = models
    val min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
    val rec = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 12800))
    try {
      rec.startRecording()
      val chunk = ShortArray(1280)          // 80 ms
      val raw = FloatArray(1760)            // chunk plus overlap
      val spec = FloatArray(76 * 32) { 1f } // last 76 mel frames
      val features = FloatArray(16 * 96)    // last 16 embeddings
      var seen = 0
      while (wanted) {
        var n = 0
        while (n < chunk.size && wanted) { val r = rec.read(chunk, n, chunk.size - n); if (r <= 0) error("microphone read $r"); n += r }
        if (!wanted) break
        raw.copyInto(raw, 0, 1280)
        for (i in chunk.indices) raw[480 + i] = chunk[i].toFloat()
        val frames = infer(mel, raw, 1, 1760)
        spec.copyInto(spec, 0, frames.size)
        for (i in frames.indices) spec[spec.size - frames.size + i] = frames[i] / 10f + 2f
        features.copyInto(features, 0, 96)
        infer(embed, spec, 1, 76, 32, 1).copyInto(features, features.size - 96)
        if (++seen > 16 && infer(word, features, 1, 16, 96)[0] > 0.5f) {
          main.post { if (wanted) { wanted = false; onWake() } }
          break
        }
      }
    } finally { rec.release() }
  }
}
