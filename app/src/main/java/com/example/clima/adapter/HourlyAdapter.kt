package com.example.clima.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.clima.databinding.ItemHourlyBinding
import com.example.clima.model.HourlyItem
import com.example.clima.util.WeatherUtils

class HourlyAdapter(
    private var items: List<HourlyItem> = emptyList()
) : RecyclerView.Adapter<HourlyAdapter.HourlyViewHolder>() {

    inner class HourlyViewHolder(
        private val binding: ItemHourlyBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HourlyItem) {
            binding.apply {
                tvHour.text = WeatherUtils.formatHour(item.time)
                tvHourEmoji.text = WeatherUtils.getWeatherEmoji(item.weatherCode)
                tvHourTemp.text = "${item.temperature}°C"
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
}