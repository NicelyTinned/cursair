package app.cursair
import androidx.compose.runtime.*
import androidx.lifecycle.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONObject

class HistoryViewModel(private val store: SessionStore) : ViewModel() {
  val query = MutableStateFlow("")
  val list = combine(store.all, query) { all, q -> all.filter { Core.matches(q, it.goal, it.status, it.actions) } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  fun clear() = store.clear()
}

class ModelsViewModel(private val keys: Keys) : ViewModel() {
  var models by mutableStateOf(listOf<JSONObject>())
  var note by mutableStateOf("")
  fun fetch(done: () -> Unit) = viewModelScope.launch {
    note = "Testing…"
    try {
      val k = keys.next()
      models = withContext(Dispatchers.IO) { api(k, "models?pageSize=1000") }.getJSONArray("models").objects()
        .filter { it.optString("supportedGenerationMethods").contains("GenerateContent", true) }
      note = "Connected: ${models.size} models"
    } catch (e: Exception) { note = "Error: ${e.message}" }
    done()
  }
}
