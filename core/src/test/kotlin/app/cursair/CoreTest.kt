package app.cursair
import org.junit.Assert.*
import org.junit.Test
class CoreTest {
  @Test fun rejectsUnknownAndOutOfRange() {
    assertNull(Core.parse("shell", mapOf("id" to 0), 3))
    assertNull(Core.parse("tap", mapOf("id" to 3), 3))
    assertNotNull(Core.parse("tap", mapOf("id" to 2.0), 3))
  }
  @Test fun confirmsRiskyAndUnlabelled() {
    assertTrue(Core.needsConfirm(Act("tap", 0), "Send message"))
    assertTrue(Core.needsConfirm(Act("tap", 0), ""))
    assertFalse(Core.needsConfirm(Act("tap", 0), "Search"))
  }
  @Test fun guardsCoordinates() {
    assertNull(Core.parse("tap_at", mapOf("x" to 1001, "y" to 1), 0))
    assertTrue(Core.needsConfirm(Act("tap_at", x = 1, y = 1), ""))
  }
  @Test fun prefers() { assertEquals("b", Core.pick("preferred", listOf("a", "b"), 0, "b")) }
  @Test fun guardsWebActions() {
    assertNull(Core.parse("web_tap", mapOf("id" to 0), 5))
    assertNotNull(Core.parse("web_tap", mapOf("id" to 0), 0, 1))
    assertTrue(Core.needsConfirm(Act("web_tap", 0), "Buy now"))
    assertTrue(Core.matches("CLOCK", "open clock"))
  }
  @Test fun rotates() {
    assertEquals(listOf("a", "b", "a"), (0..2).map { Core.roundRobin(listOf("a", "b"), it) })
  }
}
