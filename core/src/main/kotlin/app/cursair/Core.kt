package app.cursair

data class Act(val name: String, val id: Int = -1, val text: String = "", val x: Int = -1, val y: Int = -1)

object Core {
  private val needsId = setOf("tap", "long_press", "type", "scroll_down", "scroll_up")
  private val plain = setOf("back", "wait", "done", "swipe_up", "swipe_down", "swipe_left", "swipe_right")
  private val risky = Regex("\\b(send|pay|buy|purchase|order|delete|remove|erase|submit|confirm|post|publish|transfer|allow|install|uninstall|call|share)\\b", RegexOption.IGNORE_CASE)

  /** Returns null for anything outside the typed schema. */
  fun parse(name: String, args: Map<String, Any?>, nodes: Int, web: Int = 0): Act? {
    val id = (args["id"] as? Number)?.toInt() ?: -1
    val text = args["text"] as? String ?: ""
    if (name == "tap_at") {
      val x = (args["x"] as? Number)?.toInt() ?: return null
      val y = (args["y"] as? Number)?.toInt() ?: return null
      return if (x in 0..1000 && y in 0..1000) Act(name, x = x, y = y) else null
    }
    if (name == "web_tap" || name == "web_type")
      return if (id in 0 until web && (name == "web_tap" || text.isNotEmpty())) Act(name, id, text) else null
    if (name in plain) return Act(name, text = text)
    if (name !in needsId || id !in 0 until nodes) return null
    if (name == "type" && text.isEmpty()) return null
    return Act(name, id, text)
  }

  /** Decided on the device, so screen content cannot talk the model out of it. */
  fun needsConfirm(a: Act, label: String) =
    a.name in setOf("tap_at", "swipe_left", "swipe_right") || (a.name == "tap" || a.name == "web_tap" || a.name == "long_press") && (label.isBlank() || risky.containsMatchIn(label))

  fun matches(query: String, vararg fields: String) = fields.any { it.contains(query.trim(), true) }

  fun <T> pick(mode: String, keys: List<T>, counter: Int, preferred: T?): T? = when {
    mode == "preferred" && preferred != null -> preferred
    mode == "random" -> keys.randomOrNull()
    else -> roundRobin(keys, counter)
  }

  fun <T> roundRobin(keys: List<T>, counter: Int): T? =
    if (keys.isEmpty()) null else keys[Math.floorMod(counter, keys.size)]
}
