package com.example.clima.util

object WeatherUtils {

    fun getWeatherDescription(code: Int?, isDay: Boolean): String {
        if (!isDay && code == 0) return "🌙 Despejado"
        if (!isDay && code in 1..3) return "☁️ Parcialmente nublado"
        return when (code) {
            0 -> "☀️ Despejado"
            1, 2, 3 -> "⛅ Parcialmente nublado"
            45, 48 -> "🌫️ Niebla"
            51, 53, 55, 56, 57 -> "🌦️ Llovizna"
            61, 63, 65, 66, 67 -> "🌧️ Lluvia"
            71, 73, 75, 77 -> "❄️ Nieve"
            80, 81, 82 -> "🌧️ Chubascos"
            85, 86 -> "🌨️ Chubascos de nieve"
            95, 96, 99 -> "⛈️ Tormenta eléctrica"
            else -> "🌡️ Clima variable"
        }
    }

    fun getWeatherEmoji(code: Int?, isDay: Boolean): String {
        if (!isDay && code == 0) return "🌙"
        if (!isDay && code in 1..3) return "☁️"
        return when (code) {
            0 -> "☀️"
            1, 2, 3 -> "⛅"
            45, 48 -> "🌫️"
            51, 53, 55, 56, 57, 80, 81, 82 -> "🌦️"
            61, 63, 65, 66, 67 -> "🌧️"
            71, 73, 75, 77, 85, 86 -> "❄️"
            95, 96, 99 -> "⛈️"
            else -> "🌡️"
        }
    }

    // Extrae solo "14:00" de "2026-12-12T14:00"
    fun formatHour(isoTime: String): String {
        return isoTime.substringAfter("T", isoTime)
    }
}