package com.example.smartreminder

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    var content: String,      // Текст заметки
    val timeInMillis: Long    // Время в миллисекундах для точности
)