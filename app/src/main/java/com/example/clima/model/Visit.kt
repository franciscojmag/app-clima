package com.example.clima.model

data class Visit(
    val id: String = "",
    val uid: String = "",
    val placeName: String = "",
    val country: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = STATUS_TO_VISIT,
    val label: String = "",
    val note: String = "",
    val temperature: Double? = null,
    val createdAt: Long = 0L
) {
    companion object {
        const val STATUS_TO_VISIT = "Por visitar"
        const val STATUS_VISITED = "Visitado"
    }
}
