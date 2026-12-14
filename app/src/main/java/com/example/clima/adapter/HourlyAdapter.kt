package com.example.clima.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.clima.databinding.ItemHourlyBinding
import com.example.clima.model.HourlyItem
import com.example.clima.util.WeatherUtils
import kotlin.math.roundToInt
class HourlyAdapter(
    private var items: List<HourlyItem> = emptyList()
) : RecyclerView.Adapter<HourlyAdapter.HourlyViewHolder>() {

    private var isDay = true

    inner class HourlyViewHolder(
        private val binding: ItemHourlyBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HourlyItem) {
            binding.apply {
                tvHour.text = WeatherUtils.formatHour(item.time)
                tvHourEmoji.text = WeatherUtils.getWeatherEmoji(item.weatherCode, item.isDay)
                tvHourTemp.text = "${item.temperature.roundToInt()}°C"
                val primary = Color.parseColor(if (isDay) "#0F172A" else "#F1F5F9")
                val secondary = Color.parseColor(if (isDay) "#64748B" else "#94A3B8")
                root.setCardBackgroundColor(Color.parseColor(if (isDay) "#FFFFFF" else "#1E293B"))
                root.strokeWidth = 0
                tvHour.setTextColor(secondary)
                tvHourTemp.setTextColor(primary)

            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HourlyViewHolder {
        val binding = ItemHourlyBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HourlyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HourlyViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun updateItems(newItems: List<HourlyItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun setDayMode(day: Boolean) {
        isDay = day
        notifyDataSetChanged()
    }

}
