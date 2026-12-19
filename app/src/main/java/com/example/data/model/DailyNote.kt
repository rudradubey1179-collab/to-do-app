package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_notes")
data class DailyNote(
  @PrimaryKey
  val date: String, // "yyyy-MM-dd"
  val note: String,
  val updatedAt: Long = System.currentTimeMillis()
)
