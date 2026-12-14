package com.example.clima.model

data class GeocodingResponse(
    val results: List<CityResult>? = null
)

data class CityResult(
    val name: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val country: String? = null,
    val admin1: String? = null
)