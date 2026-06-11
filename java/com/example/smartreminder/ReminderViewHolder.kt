package com.example.smartreminder

import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ReminderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
    // Находим текстовые поля в макете карточки
    val tvContent: TextView = view.findViewById(R.id.tvReminderContent)
    val tvTime: TextView = view.findViewById(R.id.tvReminderTime)
}