package app.cursair
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject

class Main : ComponentActivity() {
  private val store by lazy { (application as App).sessions }
  private val history by viewModels<HistoryViewModel> { viewModelFactory { initializer { HistoryViewModel(store) } } }
  private val catalog by viewModels<ModelsViewModel> { viewModelFactory { initializer { ModelsViewModel((application as App).keys) } } }
  override fun onCreate(s: Bundle?) {
    super.onCreate(s)
    val keys = (application as App).keys
    baseUrl = keys.p.getString("base", baseUrl)!!
    setContent {
      MaterialTheme(if (keys.p.getBoolean("light", false)) lightColorScheme(primary = Color(0xFF795BFF)) else darkColorScheme(background = Color(0xFF090A14), surface = Color(0xFF17152B), primary = Color(0xFF795BFF), onPrimary = Color.White)) {
        val inter = FontFamily(Font(R.font.inter))
        val t = MaterialTheme.typography
        MaterialTheme(typography = t.copy(headlineLarge = t.headlineLarge.copy(fontFamily = inter), titleMedium = t.titleMedium.copy(fontFamily = inter),
          bodyLarge = t.bodyLarge.copy(fontFamily = inter), bodyMedium = t.bodyMedium.copy(fontFamily = inter), bodySmall = t.bodySmall.copy(fontFamily = inter),
          labelLarge = t.labelLarge.copy(fontFamily = inter), labelMedium = t.labelMedium.copy(fontFamily = inter))) {
        var tab by remember { mutableIntStateOf(0) }
        Scaffold(bottomBar = {
          NavigationBar {
            listOf("Home", "Sessions", "Models", "Settings").forEachIndexed { i, t ->
              NavigationBarItem(tab == i, { tab = i }, { Text("●") }, label = { Text(t) })
            }
          }
        }) { pad ->
          key(tab) {
            Column(Modifier.padding(pad).padding(20.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
              when (tab) { 0 -> Home(keys); 1 -> History(); 2 -> Models(keys); else -> Config(keys) }
            }
          }
        }
      }
      }
    }
  }

  @Composable fun Home(keys: Keys) {
    var goal by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val model = keys.p.getString("model", "")!!
    Text("Cursair", style = MaterialTheme.typography.headlineLarge)
    Text("Your cursor, your co-pilot.")
    Text("Model: ${model.ifBlank { "none" }} · ${keys.count()} key(s)")
    OutlinedTextField(goal, { goal = it }, Modifier.fillMaxWidth(), placeholder = { Text("What would you like me to do?") })
    Button({
      val a = Agent.live
      if (a == null) note = "Enable Cursair in Settings first"
      else if (goal.isBlank() || model.isBlank()) note = "Enter a task and choose a model"
      else { moveTaskToBack(true); a.run(goal, model) }
    }) { Text("Start session") }
    Text(note)
    VoicePanel()
    Workspace()
    Button({ startActivity(Intent(this, Browser::class.java)) }) { Text("Open browser") }
    listOf("Open the clock app", "Scroll down and read this page").forEach { e -> TextButton({ goal = e }) { Text(e) } }
    val recent by store.all.collectAsState(emptyList())
    recent.take(3).forEach { Text("Recent: ${it.goal}") }
  }

  @Composable fun History() {
    val q by history.query.collectAsState()
    val list by history.list.collectAsState()
    OutlinedTextField(q, { history.query.value = it }, label = { Text("Search") })
    TextButton({ history.clear() }) { Text("Clear history") }
    list.forEach {
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
          Text(it.goal)
          Text("${java.util.Date(it.time)}\n${it.status}\n${it.actions}")
        }
      }
    }
  }

  @Composable fun Models(keys: Keys) {
    var model by remember { mutableStateOf(keys.p.getString("model", "")!!) }
    var q by remember { mutableStateOf("") }
    var list by remember { mutableStateOf(keys.all()) }
    var mode by remember { mutableStateOf(keys.p.getString("mode", "round")!!) }
    var name by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    fun choose(m: String) { model = m; keys.p.edit().putString("model", m).apply() }
    Text("API keys · selection: $mode")
    Row { listOf("round", "random", "preferred").forEach { m -> TextButton({ mode = m; keys.p.edit().putString("mode", m).apply() }) { Text(m) } } }
    list.forEach { k ->
      val id = k.getLong("id")
      fun change(edit: () -> Unit) { edit(); keys.save(list); list = keys.all() }
      Text("${k.getString("name")} •••• ${if (k.optBoolean("invalid")) "INVALID" else if (k.optBoolean("on")) "on" else "off"}\n${k.optInt("requests")} requests, ${k.optInt("errors")} errors" +
        (if (k.has("used")) ", last ${java.util.Date(k.getLong("used"))}" else ""))
      Row {
        TextButton({ change { k.put("on", !k.optBoolean("on")).put("invalid", false) } }) { Text("On/off") }
        TextButton({ keys.p.edit().putLong("preferred", id).apply(); catalog.note = "Preferred: ${k.getString("name")}" }) { Text("Prefer") }
        TextButton({ keys.save(list.filter { it.getLong("id") != id }); list = keys.all() }) { Text("Delete") }
      }
    }
    OutlinedTextField(name, { name = it }, label = { Text("Key name") })
    OutlinedTextField(secret, { secret = it }, label = { Text("Gemini API key") }, visualTransformation = PasswordVisualTransformation())
    Button({ if (secret.isNotBlank()) { keys.add(name.ifBlank { "Key" }, secret.trim()); name = ""; secret = ""; list = keys.all() } }) { Text("Add key") }
    OutlinedTextField(model, { choose(it.trim()) }, label = { Text("Agent model ID") })
    TextButton({ catalog.fetch { list = keys.all() } }) { Text("Test connection / refresh models") }
    Text(catalog.note)
    OutlinedTextField(q, { q = it }, label = { Text("Search models") })
    val found = catalog.models.filter { q.isBlank() || it.getString("name").contains(q, true) }
    found.groupBy { it.optString("supportedGenerationMethods").contains("bidiGenerateContent") }.forEach { (live, group) ->
      Text(if (live) "Live audio" else "General and agent", style = MaterialTheme.typography.titleMedium)
      group.forEach { m ->
        val id = m.getString("name").removePrefix("models/")
        TextButton({ if (live) { keys.p.edit().putString("live", id).apply(); catalog.note = "Live model: $id" } else choose(id) }) {
          Text("${m.optString("displayName")}\n$id\nInput limit ${m.optInt("inputTokenLimit")} tokens")
        }
      }
    }
  }

  @Composable fun Config(keys: Keys) {
    var shots by remember { mutableStateOf(keys.p.getBoolean("shots", false)) }
    var base by remember { mutableStateOf(keys.p.getString("base", baseUrl)!!) }
    Text("Accessibility access lets Cursair read and operate the screen. Screen text is sent to Gemini during a session.")
    Button({ startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Accessibility settings") }
    var test by remember { mutableStateOf("") }
    Button({
      val a = Agent.live
      if (a == null) test = "Service NOT running. Turn Cursair off and on in Accessibility settings."
      else { test = "Testing in 5 seconds"; moveTaskToBack(true); a.diagnose() }
    }) { Text("Test screen access") }
    Text(test)
    Row { Switch(shots, { shots = it; keys.p.edit().putBoolean("shots", it).apply() }); Text("  Send screenshots (Android 11+)") }
    OutlinedTextField(base, {
      base = it.trim().trimEnd('/')
      if (base.startsWith("https://")) { keys.p.edit().putString("base", base).apply(); baseUrl = base }
    }, label = { Text("API or private relay URL (https)") })
    Text("A relay receives your key and screen data. Use only one you control.")
    TextButton({ store.clear(); keys.p.edit().clear().apply(); recreate() }) { Text("Delete all local data") }
    Setting(keys, "size", "Cursor size %", 100, 50..200)
    Setting(keys, "steps", "Max steps per task", 20, 1..50)
    Setting(keys, "minutes", "Session timeout (minutes)", 5, 1..30)
    var all by remember { mutableStateOf(keys.p.getBoolean("confirmAll", false)) }
    Row { Switch(all, { all = it; keys.p.edit().putBoolean("confirmAll", it).apply() }); Text("  Confirm every action") }
    var voice by remember { mutableStateOf(keys.p.getString("voice", "")!!) }
    OutlinedTextField(voice, { voice = it.trim(); keys.p.edit().putString("voice", voice).apply() }, label = { Text("Voice name (blank = default)") })
    var light by remember { mutableStateOf(keys.p.getBoolean("light", false)) }
    Row { Switch(light, { light = it; keys.p.edit().putBoolean("light", it).apply(); recreate() }); Text("  Light theme") }
    Text("Cursair 0.1")
  }

  @Composable fun Setting(keys: Keys, name: String, label: String, default: Int, range: IntRange) {
    var v by remember { mutableIntStateOf(keys.p.getInt(name, default)) }
    Text("$label: $v")
    Slider(v.toFloat(), { v = it.toInt(); keys.p.edit().putInt(name, v).apply() }, valueRange = range.first.toFloat()..range.last.toFloat())
  }
}
