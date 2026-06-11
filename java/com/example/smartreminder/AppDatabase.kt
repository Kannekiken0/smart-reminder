package com.example.smartreminder

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Reminder::class], version = 1)
abstract class AppDatabase : RoomDatabase() {

    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Именно этот метод «горит красным» в MainActivity
        fun getDatabase(context: Context): AppDatabase {
            // Если база уже создана — возвращаем её, если нет — создаем новую
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_reminder_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}