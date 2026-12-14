package com.example.clima.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.content.res.ColorStateList
import androidx.core.content.ContextCompat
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
                val textColor = ContextCompat.getColor(
                    binding.root.context,
                    if (visited) com.example.clima.R.color.status_visited_text else com.example.clima.R.color.status_to_visit_text
                )
                val backgroundColor = ContextCompat.getColor(
                    binding.root.context,
                    if (visited) com.example.clima.R.color.status_visited_background else com.example.clima.R.color.status_to_visit_background
                )
                tvVisitStatus.setTextColor(textColor)
                tvVisitStatus.backgroundTintList = ColorStateList.valueOf(
                    backgroundColor
                )
                val actionColor = ContextCompat.getColor(binding.root.context, com.example.clima.R.color.clima_accent)
                btnVisitStatus.setTextColor(actionColor)
                btnVisitNote.setTextColor(actionColor)
                tvVisitNote.text = visit.note.ifBlank { "Sin nota" }
                tvVisitDate.text = formatVisitDate(visit)
                btnVisitStatus.setOnClickListener { view ->
                    animatePress(view) { onStatus(visit) }
                }
                btnVisitNote.setOnClickListener { view ->
                    animatePress(view) { onNote(visit) }
                }
            }
        }
    }

    private fun animatePress(view: View, onPressed: () -> Unit) {
        view.animate().cancel()
        view.animate()
            .scaleX(0.94f)
            .scaleY(0.94f)
            .alpha(0.72f)
            .setDuration(70L)
            .withEndAction {
                onPressed()
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(150L)
                    .setInterpolator(OvershootInterpolator(2.5f))
                    .start()
            }
            .start()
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
