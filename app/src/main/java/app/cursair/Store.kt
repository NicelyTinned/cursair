package app.cursair
import android.app.Application
import androidx.room.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import org.json.*

fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }

@Entity data class Session(val goal: String, val status: String, val actions: String,
  val time: Long = System.currentTimeMillis(), @PrimaryKey(autoGenerate = true) val id: Long = 0)

@Dao interface SessionDao {
  @Query("SELECT * FROM Session ORDER BY time DESC, id DESC LIMIT 200") fun all(): Flow<List<Session>>
  @Insert suspend fun insert(s: Session)
  @Query("DELETE FROM Session") suspend fun clear()
}

@Database(entities = [Session::class], version = 1, exportSchema = false)
abstract class Db : RoomDatabase() { abstract fun sessions(): SessionDao }

class SessionStore(private val dao: SessionDao, private val scope: CoroutineScope) {
  val all = dao.all()
  fun add(s: Session) { scope.launch { dao.insert(s) } }
  fun clear() { scope.launch { dao.clear() } }
}

/** Hand-wired dependency container: builds each object once and hands it out. */
class App : Application() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  val keys by lazy { Keys(this) }
  val sessions by lazy { SessionStore(Room.databaseBuilder(this, Db::class.java, "cursair.db").build().sessions(), scope) }
}
