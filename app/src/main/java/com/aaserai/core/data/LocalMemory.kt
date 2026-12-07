package com.aaserai.core.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages")
data class ChatMessage(@PrimaryKey(autoGenerate = true) val id: Long = 0, val role: String, val content: String, val createdAt: Long = System.currentTimeMillis())

@Dao
interface MessageDao {
    @Insert suspend fun insert(message: ChatMessage)
    @Query("SELECT * FROM messages ORDER BY createdAt, id") fun observe(): Flow<List<ChatMessage>>
    @Query("DELETE FROM messages") suspend fun clear()
}

@Database(entities = [ChatMessage::class], version = 1, exportSchema = false)
abstract class AaserDatabase : RoomDatabase() {
    abstract fun messages(): MessageDao
    companion object {
        @Volatile private var instance: AaserDatabase? = null
        fun get(context: Context): AaserDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AaserDatabase::class.java, "aaser-memory.db").build().also { instance = it }
        }
    }
}
