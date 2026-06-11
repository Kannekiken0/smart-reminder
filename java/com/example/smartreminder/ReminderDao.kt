package com.example.smartreminder

import androidx.room.*

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders")
    fun getAll(): List<Reminder>

    @Insert
    fun insert(reminder: Reminder)

    @Delete
    fun delete(reminder: Reminder)

    @Update
    fun update(reminder: Reminder)
}