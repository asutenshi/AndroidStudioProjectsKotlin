package com.example.recyclerview

import android.graphics.Color
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView

class ColorViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val tv: TextView = itemView.findViewById(R.id.color)

    init {
        itemView.setOnClickListener {
            Toast.makeText(itemView.context, tv.text, Toast.LENGTH_SHORT).show()
        }
    }

    fun bindTo(color: Int) {
        tv.setBackgroundColor(color)
        tv.setTextColor(if (ColorUtils.calculateLuminance(color) < 0.5) Color.WHITE else Color.BLACK)
        tv.text = itemView.context.getString(R.string.template, color)
    }
}
