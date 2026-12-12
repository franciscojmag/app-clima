package com.example.clima.model

data class HourlyItem(
    val time: String,
    val temperature: Double,
    val weatherCode: Int,
    val isDay: Boolean
)