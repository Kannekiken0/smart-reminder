package com.example.smartreminder

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

// Адаптер наследуется от базового класса RecyclerView.Adapter
class ReminderAdapter(
    var reminders: List<Reminder>,
    private val onItemClick: (Reminder) -> Unit
) : RecyclerView.Adapter<ReminderAdapter.ReminderViewHolder>() {

    // Этот класс находит элементы (ID) внутри твоей карточки item_reminder.xml
    class ReminderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvContent: TextView = view.findViewById(R.id.tvReminderContent)
        val tvTime: TextView = view.findViewById(R.id.tvReminderTime)
    }

    // Здесь мы создаем новую карточку из XML
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReminderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_reminder, parent, false)
        return ReminderViewHolder(view)
    }

    // Здесь мы наполняем карточку реальными данными
    override fun onBindViewHolder(holder: ReminderViewHolder, position: Int) {
        val reminder = reminders[position]
        holder.tvContent.text = reminder.content

        // Превращаем миллисекунды обратно в красивое время HH:mm
        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        val dateString = sdf.format(Date(reminder.timeInMillis))
        holder.tvTime.text = dateString

        holder.itemView.setOnClickListener {
            onItemClick(reminder) // Передаем объект напоминания при клике
        }
    }

    override fun getItemCount(): Int {
        return reminders.size
    }

    // Метод для обновления данных, когда мы добавим новую заметку
    @SuppressLint("NotifyDataSetChanged")
    fun updateData(newReminders: List<Reminder>) {
        this.reminders = newReminders
        notifyDataSetChanged() // Приказывает списку перерисоваться
    }
}
