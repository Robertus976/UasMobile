package com.example.uasmobile

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class EventAdapter(
    private var events: MutableList<Event>,
    private val onEventClick: (Event) -> Unit,
    private val onEventLongClick: (Event) -> Unit
) : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {

    class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvDate: TextView = itemView.findViewById(R.id.tvDateBadge)
        val tvLocation: TextView = itemView.findViewById(R.id.tvLocation)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatusBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_event, parent, false)
        return EventViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = events[position]
        holder.tvTitle.text = event.title
        holder.tvDate.text = "${event.date} | ${event.time}"
        holder.tvLocation.text = event.location
        holder.tvStatus.text = event.status.uppercase()

        // Dynamic Color Badge berdasarkan status
        val (bgColor, textColor) = when (event.status.lowercase()) {
            "upcoming" -> "#bee3f8" to "#2c5282"  // Biru muda
            "ongoing" -> "#c6f6d5" to "#22543d"   // Hijau muda
            "completed" -> "#e2e8f0" to "#2d3748" // Abu-abu
            else -> "#fed7d7" to "#742a2a"        // Merah muda (cancelled)
        }

        holder.tvStatus.background.setTint(Color.parseColor(bgColor))
        holder.tvStatus.setTextColor(Color.parseColor(textColor))

        // Click Listeners
        holder.itemView.setOnClickListener { onEventClick(event) }
        holder.itemView.setOnLongClickListener {
            onEventLongClick(event)
            true
        }
    }

    override fun getItemCount() = events.size

    fun updateList(newEvents: List<Event>) {
        events.clear()
        events.addAll(newEvents)
        notifyDataSetChanged()
    }
}