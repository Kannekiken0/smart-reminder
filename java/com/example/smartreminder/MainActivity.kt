package com.example.smartreminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.room.Room
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Calendar
import java.util.*


class MainActivity : AppCompatActivity() {

    // Создаем переменную для базы данных
    private lateinit var db: AppDatabase
    private lateinit var adapter: ReminderAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        initDatabase()
        setupRecyclerView()
        setupFab()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                101
            )
        }
    }
        private fun initDatabase() {
            db = AppDatabase.getDatabase(this)
        }
    private fun setupRecyclerView() {
        Thread {
            val initialData = db.reminderDao().getAll()
            runOnUiThread {
                adapter = ReminderAdapter(initialData) { reminder ->
                    showEditDialog(reminder) // ВОТ ЗДЕСЬ функция станет активной (синей)!
                }
                val recyclerView: RecyclerView = findViewById(R.id.recyclerView)
                recyclerView.adapter = adapter

                // --- ДОБАВЛЯЕМ УДАЛЕНИЕ ЗДЕСЬ ---
                val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(
                    0,
                    ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT // Реагируем на свайп влево и вправо
                ) {
                    override fun onMove(
                        recyclerView: RecyclerView,
                        viewHolder: RecyclerView.ViewHolder,
                        target: RecyclerView.ViewHolder
                    ): Boolean = false // Нам не нужно перетаскивание вверх/вниз

                    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                        // 1. Находим позицию карточки, которую свайпнули
                        val position = viewHolder.adapterPosition
                        val reminderToDelete = adapter.reminders[position]

                        // 2. Удаляем из базы данных в фоновом потоке
                        Thread {
                            db.reminderDao().delete(reminderToDelete)

                            // Получаем свежий список после удаления
                            val updatedList = db.reminderDao().getAll()

                            // 3. Обновляем экран в главном потоке
                            runOnUiThread {
                                adapter.updateData(updatedList)
                                Toast.makeText(this@MainActivity, "Напоминание удалено", Toast.LENGTH_SHORT).show()
                            }
                        }.start()
                    }
                }

                // Прикрепляем помощника к нашему списку
                val itemTouchHelper = ItemTouchHelper(itemTouchHelperCallback)
                itemTouchHelper.attachToRecyclerView(recyclerView)
                // --------------------------------
            }
        }.start()
    }
    private fun setupFab() {
        val fab: View = findViewById(R.id.fabAdd)
        fab.setOnClickListener {
            // 1. Сначала выбираем ДАТУ
            val datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Выберите дату")
                .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                .build()

            datePicker.show(supportFragmentManager, "DATE_PICKER")

            datePicker.addOnPositiveButtonClickListener { dateSelection ->
                // 2. После даты выбираем ВРЕМЯ
                val timePicker = MaterialTimePicker.Builder()
                    .setTimeFormat(TimeFormat.CLOCK_24H)
                    .setTitleText("Выберите время")
                    .build()

                timePicker.show(supportFragmentManager, "TIME_PICKER")

                timePicker.addOnPositiveButtonClickListener {
                    val calendar = Calendar.getInstance()
                    calendar.timeInMillis = dateSelection // Устанавливаем выбранный день
                    calendar.set(Calendar.HOUR_OF_DAY, timePicker.hour)
                    calendar.set(Calendar.MINUTE, timePicker.minute)
                    calendar.set(Calendar.SECOND, 0)
                    showCreateDialog(calendar) // Передаем и дату, и время
                }
            }
        }
    }

    private fun showReminderInputDialog(existingReminder: Reminder? = null) {
        val input = EditText(this)
        // Если мы редактируем, сразу вставляем старый текст в поле
        if (existingReminder != null) {
            input.setText(existingReminder.content)
        }
        input.hint = "Изменить напоминание"

        AlertDialog.Builder(this)
            .setTitle(if (existingReminder == null) "Новое напоминание" else "Редактирование")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val newText = input.text.toString()

                Thread {
                    if (existingReminder == null) {
                        // Код для создания нового (уже у тебя есть)
                        // ...
                    } else {
                        // ОБНОВЛЯЕМ существующее
                        existingReminder.content = newText
                        db.reminderDao().update(existingReminder)
                    }

                    val updatedList = db.reminderDao().getAll()
                    runOnUiThread {
                        adapter.updateData(updatedList)
                    }
                }.start()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
    private fun saveAndScheduleReminder(noteText: String, timeInMillis: Long) {
        // 1. Создаем объект с полной датой и временем
        val newReminder = Reminder(content = noteText, timeInMillis = timeInMillis)

        Thread {
            db.reminderDao().insert(newReminder)
            val updatedList = db.reminderDao().getAll()

            runOnUiThread {
                adapter.updateData(updatedList)
                Toast.makeText(this, "Сохранено на выбранную дату!", Toast.LENGTH_SHORT).show()
            }
        }.start()

        // Передаем полную дату в будильник
        scheduleAlarm(noteText, timeInMillis)
    }
    private fun scheduleAlarm(noteText: String, timeInMillis: Long) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, ReminderReceiver::class.java).apply {
            putExtra("REASON", noteText)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            timeInMillis.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // ПРОВЕРКА РАЗРЕШЕНИЯ (убирает красную ошибку)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                // Если разрешения нет, отправляем пользователя в настройки системы
                val intentSettings = Intent().apply {
                    action = android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                }
                startActivity(intentSettings)
                return // Выходим, пока пользователь не даст разрешение
            }
        }

        // Теперь можно ставить будильник безопасно
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            timeInMillis,
            pendingIntent
        )
    }
    private fun showCreateDialog(calendar: Calendar) {
        val input = EditText(this)
        AlertDialog.Builder(this)
            .setTitle("Новое напоминание")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                saveAndScheduleReminder(input.text.toString(), calendar.timeInMillis)
            }
            .show()
    }
    private fun showEditDialog(reminder: Reminder) {
        val input = EditText(this)
        input.setText(reminder.content)
        AlertDialog.Builder(this)
            .setTitle("Редактирование")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                reminder.content = input.text.toString()
                Thread {
                    db.reminderDao().update(reminder)
                    val updatedList = db.reminderDao().getAll()
                    runOnUiThread { adapter.updateData(updatedList) }
                }.start()
            }
            .show()
    }
}



