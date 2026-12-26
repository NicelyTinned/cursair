package app.cursair
import kotlinx.coroutines.*

fun CoroutineScope.launchFetch(keys: Keys, done: (List<String>) -> Unit) = launch {
  try {
    val k = keys.next()
    val all = withContext(Dispatchers.IO) { api(k, "models?pageSize=1000") }.getJSONArray("models")
    done((0 until all.length()).map { all.getJSONObject(it) }
      .filter { it.optString("supportedGenerationMethods").contains("bidiGenerateContent") }
      .map { it.getString("name").removePrefix("models/") })
  } catch (e: Exception) { Voice.status = "Error: ${e.message}" }
}
