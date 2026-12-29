package com.ultron.ai.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromUser: Boolean,
    val text: String,
    val time: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val time: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val triggerAt: Long
)

@Entity(tableName = "memories")
data class Memory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fact: String
)

@Dao
interface UltronDao {
    @Query("SELECT * FROM messages ORDER BY id") fun messages(): Flow<List<Message>>
    @Query("SELECT * FROM (SELECT * FROM messages ORDER BY id DESC LIMIT :limit) ORDER BY id")
    suspend fun recentMessages(limit: Int): List<Message>
    @Insert suspend fun add(message: Message)
    @Query("DELETE FROM messages") suspend fun clearMessages()

    @Query("SELECT * FROM notes ORDER BY id DESC") fun notes(): Flow<List<Note>>
    @Insert suspend fun add(note: Note)
    @Delete suspend fun delete(note: Note)

    @Query("SELECT * FROM reminders ORDER BY triggerAt") fun reminders(): Flow<List<Reminder>>
    @Query("SELECT * FROM reminders") suspend fun allReminders(): List<Reminder>
    @Insert suspend fun add(reminder: Reminder): Long
    @Delete suspend fun delete(reminder: Reminder)
    @Query("DELETE FROM reminders WHERE id = :id") suspend fun deleteReminder(id: Long)

    @Query("SELECT * FROM memories ORDER BY id") fun memories(): Flow<List<Memory>>
    @Query("SELECT * FROM (SELECT * FROM memories ORDER BY id DESC LIMIT 50) ORDER BY id")
    suspend fun recentMemories(): List<Memory>
    @Insert suspend fun add(memory: Memory)
    @Delete suspend fun delete(memory: Memory)
}

@Database(entities = [Message::class, Note::class, Reminder::class, Memory::class], version = 1, exportSchema = false)
abstract class UltronDatabase : RoomDatabase() {
    abstract fun dao(): UltronDao

    companion object {
        @Volatile private var instance: UltronDatabase? = null

        fun get(context: Context): UltronDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, UltronDatabase::class.java, "ultron.db")
                .build().also { instance = it }
        }
    }
}
