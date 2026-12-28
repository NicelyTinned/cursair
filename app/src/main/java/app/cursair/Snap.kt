package app.cursair
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.*
import android.util.Base64
import kotlinx.coroutines.*

/** One still from the back camera, only when asked. Nothing is stored. */
object Snap {
  suspend fun capture(c: Context): String? {
    if (c.checkSelfPermission("android.permission.CAMERA") != 0) return null
    val cams = c.getSystemService(CameraManager::class.java)
    val id = cams.cameraIdList.firstOrNull { cams.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK } ?: return null
    val done = CompletableDeferred<String?>()
    val thread = HandlerThread("snap").apply { start() }
    val h = Handler(thread.looper)
    val reader = ImageReader.newInstance(640, 480, ImageFormat.JPEG, 1)
    var cam: CameraDevice? = null
    fun finish(v: String?) { done.complete(v); cam?.close(); cam = null; reader.close(); thread.quitSafely() }
    reader.setOnImageAvailableListener({ r ->
      val bytes = r.acquireLatestImage()?.use { img -> img.planes[0].buffer.let { b -> ByteArray(b.remaining()).also { b.get(it) } } }
      finish(bytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) })
    }, h)
    try {
      cams.openCamera(id, object : CameraDevice.StateCallback() {
        override fun onOpened(camera: CameraDevice) {
          cam = camera
          camera.createCaptureSession(listOf(reader.surface), object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(s: CameraCaptureSession) {
              s.capture(camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply { addTarget(reader.surface) }.build(), null, h)
            }
            override fun onConfigureFailed(s: CameraCaptureSession) = finish(null)
          }, h)
        }
        override fun onDisconnected(camera: CameraDevice) = finish(null)
        override fun onError(camera: CameraDevice, error: Int) = finish(null)
      }, h)
    } catch (e: Exception) { finish(null) }
    return withTimeoutOrNull(6000) { done.await() } ?: run { finish(null); null }
  }
}
