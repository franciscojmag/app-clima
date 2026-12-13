package com.example.clima.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import android.content.res.ColorStateList
import android.graphics.Color
import androidx.recyclerview.widget.RecyclerView
import com.example.clima.databinding.ItemVisitBinding
import com.example.clima.model.Visit
import java.text.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

class VisitAdapter(
    private val onStatus: (Visit) -> Unit,
    private val onNote: (Visit) -> Unit
) : RecyclerView.Adapter<VisitAdapter.VisitHolder>() {
    private var items: List<Visit> = emptyList()
    fun submitList(list: List<Visit>) { items = list; notifyDataSetChanged() }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VisitHolder(
        ItemVisitBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )
    override fun getItemCount() = items.size
    override fun onBindViewHolder(holder: VisitHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class VisitHolder(private val binding: ItemVisitBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(visit: Visit) {
            binding.apply {
                tvVisitPlace.text = listOf(visit.placeName, visit.country).filter { it.isNotBlank() }.joinToString(", ")
                tvVisitStatus.text = visit.status
                val visited = visit.status == Visit.STATUS_VISITED
                tvVisitStatus.setTextColor(Color.parseColor(if (visited) "#166534" else "#1D4ED8"))
                tvVisitStatus.backgroundTintList = ColorStateList.valueOf(
                    Color.parseColor(if (visited) "#DCFCE7" else "#DBEAFE")
                )
                tvVisitNote.text = visit.note.ifBlank { "Sin nota" }
                tvVisitDate.text = formatVisitDate(visit)
                btnVisitStatus.setOnClickListener { onStatus(visit) }
                btnVisitNote.setOnClickListener { onNote(visit) }
            }
        }
    }

    private fun formatVisitDate(visit: Visit): String {
        if (visit.label.isNotBlank()) {
            return runCatching {
                LocalDate.parse(visit.label)
                    .format(DateTimeFormatter.ofPattern("d 'de' MMM yyyy", Locale.forLanguageTag("es-MX")))
            }.getOrDefault(visit.label)
        }
        return if (visit.createdAt > 0) {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(visit.createdAt))
        } else {
            "Fecha sin etiqueta"
        }
    }
}
