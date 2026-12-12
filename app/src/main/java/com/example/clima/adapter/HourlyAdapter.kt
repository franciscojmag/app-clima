package com.example.clima.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.clima.databinding.ItemHourlyBinding
import com.example.clima.model.HourlyItem
import com.example.clima.util.WeatherUtils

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
                tvHourTemp.text = "${item.temperature}°C"
                val primary = if (isDay) Color.parseColor("#18343B") else Color.parseColor("#F2F5F7")
                val secondary = if (isDay) Color.parseColor("#52666A") else Color.parseColor("#C0CDD5")
                root.setCardBackgroundColor(
                    if (isDay) Color.WHITE else Color.parseColor("#1B2B3C")
                )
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
