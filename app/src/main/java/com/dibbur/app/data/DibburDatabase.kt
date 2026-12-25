package com.dibbur.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "transcripts")
data class TranscriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val languageMode: String = LanguageMode.YESHIVISH_HEBREW_ENGLISH.name,
    val durationMs: Long = 0L,
    val audioFilePath: String? = null,
)

@Entity(tableName = "dictionary_entries")
data class DictionaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val spokenForm: String,
    val replacementForm: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface TranscriptDao {
    @Query("SELECT * FROM transcripts ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<TranscriptEntity>>

    @Query("SELECT * FROM transcripts WHERE text LIKE '%' || :query || '%' ORDER BY createdAtMillis DESC")
    fun search(query: String): Flow<List<TranscriptEntity>>

    @Query("SELECT * FROM transcripts ORDER BY createdAtMillis DESC")
    suspend fun getAllSnapshot(): List<TranscriptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TranscriptEntity): Long

    @Query("DELETE FROM transcripts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transcripts")
    suspend fun clearAll()
}

@Dao
interface DictionaryDao {
    @Query("SELECT * FROM dictionary_entries ORDER BY spokenForm COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<DictionaryEntryEntity>>

    @Query("SELECT * FROM dictionary_entries")
    suspend fun getAllSnapshot(): List<DictionaryEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DictionaryEntryEntity): Long

    @Query("DELETE FROM dictionary_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [TranscriptEntity::class, DictionaryEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DibburDatabase : RoomDatabase() {
    abstract fun transcriptDao(): TranscriptDao
    abstract fun dictionaryDao(): DictionaryDao

    companion object {
        @Volatile
        private var INSTANCE: DibburDatabase? = null

        fun getInstance(context: Context): DibburDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DibburDatabase::class.java,
                    "dibbur.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
