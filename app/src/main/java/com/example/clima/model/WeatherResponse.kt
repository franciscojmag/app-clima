package com.example.clima.model

import com.google.gson.annotations.SerializedName

data class WeatherResponse(
    val current: CurrentWeather? = null,
    val hourly: HourlyWeather? = null,
    val daily: DailyWeather? = null
)
data class CurrentWeather(
    val time: String? = null,
    @SerializedName("temperature_2m")
    val temperature: Double? = null,
    @SerializedName("apparent_temperature")
    val apparentTemperature: Double? = null,
    @SerializedName("is_day")
    val isDay: Int? = null, // 1 = día, 0 = noche
    @SerializedName("weather_code")
    val weatherCode: Int? = null
)
data class HourlyWeather(
    val time: List<String>? = null,
    @SerializedName("temperature_2m")
    val temperatures: List<Double>? = null,
    @SerializedName("weather_code")
    val weatherCodes: List<Int>? = null,
    @SerializedName("is_day")
    val isDay: List<Int>? = null
)
data class DailyWeather(
    val time: List<String>? = null,
    @SerializedName("temperature_2m_max")
    val maxTemperatures: List<Double>? = null,
    @SerializedName("temperature_2m_min")
    val minTemperatures: List<Double>? = null
)