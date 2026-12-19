package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.DailyNote
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyNoteDao {

  @Query("SELECT * FROM daily_notes WHERE date = :date LIMIT 1")
  fun getNoteForDate(date: String): Flow<DailyNote?>

  @Query("SELECT * FROM daily_notes WHERE date = :date LIMIT 1")
  suspend fun getNoteForDateSync(date: String): DailyNote?

  @Query("SELECT * FROM daily_notes ORDER BY date DESC")
  suspend fun getAllNotesList(): List<DailyNote>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveNote(note: DailyNote)

  @Query("DELETE FROM daily_notes WHERE date = :date")
  suspend fun deleteNoteForDate(date: String)
}
