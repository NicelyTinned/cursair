package app.cursair
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoreTest {
  @Test fun savesAndClears() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, Db::class.java).build()
    val dao = db.sessions()
    dao.insert(Session("open clock", "Done", "tap"))
    assertEquals("open clock", dao.all().first().single().goal)
    dao.clear()
    assertEquals(0, dao.all().first().size)
    db.close()
  }
}
