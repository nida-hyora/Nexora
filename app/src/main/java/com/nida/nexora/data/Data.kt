package com.nida.nexora.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

val categories = listOf("Study", "Work", "Personal", "Projects", "Ideas")

@Entity
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String = "", val body: String = "", val category: String = "Study",
    val pinned: Boolean = false, val archived: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val tags: String = "", val folder: String = "", val reminder: Long = 0, val remoteId: String = ""
)

@Entity
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String, val day: Int, val done: Boolean = false
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM Note ORDER BY updatedAt DESC") fun all(): Flow<List<Note>>
    @Upsert suspend fun save(note: Note): Long
    @Query("SELECT * FROM Note") suspend fun snapshot(): List<Note>
    @Query("DELETE FROM Note WHERE id = :id") suspend fun delete(id: Int)
    @Query("SELECT * FROM Task ORDER BY day") fun tasks(): Flow<List<Task>>
    @Upsert suspend fun saveTask(task: Task)
    @Delete suspend fun deleteTask(task: Task)
}

@Database(entities = [Note::class, Task::class], version = 4, exportSchema = false)
abstract class NoteDb : RoomDatabase() {
    abstract fun dao(): NoteDao
    companion object {
        private val upgrade = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Note ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE Note ADD COLUMN folder TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE Note ADD COLUMN reminder INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val addRemoteId = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Note ADD COLUMN remoteId TEXT NOT NULL DEFAULT ''")
            }
        }
        private val open = mutableMapOf<String, NoteDb>()
        @Synchronized fun get(c: Context): NoteDb {
            val file = c.getSharedPreferences("auth", Context.MODE_PRIVATE).getString("db", null) ?: "nexora.db"
            return open.getOrPut(file) {
                Room.databaseBuilder(c.applicationContext, NoteDb::class.java, file).addMigrations(upgrade, addRemoteId).build()
            }
        }
    }
}
