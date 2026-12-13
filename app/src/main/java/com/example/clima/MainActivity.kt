package com.example.clima
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import android.Manifest
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.clima.adapter.HourlyAdapter
import com.example.clima.databinding.ActivityMainBinding
import com.example.clima.model.HourlyItem
import com.example.clima.model.WeatherResponse
import com.example.clima.network.RetrofitClient
import com.example.clima.util.WeatherUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import java.util.Locale
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val hourlyAdapter = HourlyAdapter()

    private var lastWeatherResponse: WeatherResponse? = null
    private var currentCityName: String? = null
    private var currentCountry: String? = null
    private var currentLat: Double? = null
    private var currentLon: Double? = null
    private var isDayTheme = true

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            fetchCurrentLocation()
        } else {
            showStatusMessage("Permiso de ubicación denegado. Puedes buscar una ciudad manualmente.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setupRecyclerView()
        setupListeners()
        requestLocationAndLoadWeather()
    }

    private fun setupRecyclerView() {
        binding.rvHourly.apply {
            layoutManager = LinearLayoutManager(
                this@MainActivity,
                LinearLayoutManager.HORIZONTAL,
                false
            )
            adapter = hourlyAdapter
        }
    }

    private fun setupListeners() {
        binding.btnSearch.setOnClickListener {
            searchCityByName()
        }

        binding.etCitySearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchCityByName()
                true
            } else {
                false
            }
        }

        binding.btnMyLocation.setOnClickListener {
            requestLocationAndLoadWeather()
        }

        binding.btnSavePlace.setOnClickListener {
            val city = currentCityName
            val lat = currentLat
            val lon = currentLon
            if (city == null || lat == null || lon == null) {
                Toast.makeText(this, "Primero consulta el clima de un lugar", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // Aquí conectaremos el Intent hacia la Activity del Diario de tu compañero
            Toast.makeText(this, "Listo para guardar: $city ($lat, $lon)", Toast.LENGTH_SHORT).show()
        }

        binding.btnOpenDiary.setOnClickListener {
            // Aquí conectaremos el Intent hacia DiaryActivity de tu compañero
            Toast.makeText(this, "Aquí se abrirá el Diario de visitas", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestLocationAndLoadWeather() {
        val hasFine = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarse = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            fetchCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun fetchCurrentLocation() {
        val hasFine = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) return

        setLoading(true)
        hideStatusMessage()

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                location?.let { loc ->
                    lifecycleScope.launch {
                        val address = getAddress(loc.latitude, loc.longitude)
                        val place = address?.locality
                            ?: address?.subAdminArea
                            ?: address?.adminArea
                            ?: "Mi ubicación"

                        loadWeather(
                            cityName = place,
                            country = address?.countryName ?: "",
                            latitude = loc.latitude,
                            longitude = loc.longitude
                        )
                    }
                } ?: run {
                    setLoading(false)
                    showStatusMessage("No se pudo obtener la señal GPS. Intenta buscar una ciudad manualmente.")
                }
            }
            .addOnFailureListener {
                setLoading(false)
                showStatusMessage("Error al obtener ubicación. Usa la búsqueda manual.")
            }
    }
    @Suppress("DEPRECATION")
    private suspend fun getAddress(lat: Double, lon: Double): Address? =
        withContext(Dispatchers.IO) {
            try {
                Geocoder(this@MainActivity, Locale.forLanguageTag("es-MX"))
                    .getFromLocation(lat, lon, 1)
                    ?.firstOrNull()
            } catch (e: IOException) {
                null
            }
        }

    private fun searchCityByName() {
        if (!binding.btnSearch.isEnabled) return
        val query = binding.etCitySearch.text.toString().trim()

        if (query.isEmpty()) {
            Toast.makeText(this, "Escribe el nombre de una ciudad", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        hideStatusMessage()

        lifecycleScope.launch {
            try {
                val geoResponse = RetrofitClient.geocodingApi.searchCity(query)
                val firstCity = geoResponse.results?.firstOrNull()

                val lat = firstCity?.latitude
                val lon = firstCity?.longitude

                if (firstCity == null || lat == null || lon == null) {
                    setLoading(false)
                    showStatusMessage("No se encontró la ciudad \"$query\". Intenta con otro nombre.")
                    return@launch
                }

                loadWeather(
                    cityName = firstCity.name ?: query,
                    country = firstCity.country ?: "",
                    latitude = lat,
                    longitude = lon
                )
            } catch (e: Exception) {
                setLoading(false)
                showStatusMessage("Error de red al buscar la ciudad. Revisa tu conexión a internet.")
            }
        }
    }

    private fun loadWeather(cityName: String, country: String, latitude: Double, longitude: Double) {
        setLoading(true)
        hideStatusMessage()

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.weatherApi.getForecast(latitude, longitude)
                lastWeatherResponse = response
                currentCityName = cityName
                currentCountry = country
                currentLat = latitude
                currentLon = longitude

                displayWeather(cityName, country, response)
            } catch (e: Exception) {
                showStatusMessage("No se pudo cargar el clima. Verifica tu conexión a internet.")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun displayWeather(cityName: String, country: String, response: WeatherResponse) {
        val current = response.current
        val daily = response.daily

        val title = if (country.isNotBlank()) "$cityName, $country" else cityName
        val tempText = current?.temperature?.let { "$it°C" } ?: "--°C"
        val apparentText = current?.apparentTemperature?.let { "Sensación térmica: $it°C" }
            ?: "Sensación térmica: --°C"
        val minText = daily?.minTemperatures?.firstOrNull()?.let { "$it°C" } ?: "--"
        val maxText = daily?.maxTemperatures?.firstOrNull()?.let { "$it°C" } ?: "--"

        binding.apply {
            tvCityName.text = title
            tvCurrentTemp.text = tempText
            tvApparentTemp.text = apparentText
            tvMinMaxTemp.text = "Mín: $minText  |  Máx: $maxText"
            tvWeatherDesc.text = WeatherUtils.getWeatherDescription(current?.weatherCode, current?.isDay != 0)
        }

        val isDay = (current?.isDay ?: 1) == 1
        applyDayNightTheme(isDay)
        setupDayChips(daily?.time.orEmpty())
    }

    private fun applyDayNightTheme(isDay: Boolean) {
        isDayTheme = isDay
        fun c(day: String, night: String) = Color.parseColor(if (isDay) day else night)

        val text = c("#0F172A", "#F1F5F9")
        val soft = c("#64748B", "#94A3B8")
        val accent = ColorStateList.valueOf(c("#2563EB", "#60A5FA"))
        val surface = c("#FFFFFF", "#1E293B")

        binding.apply {
            rootLayout.setBackgroundColor(c("#F3F7FC", "#0F172A"))
            cardSearch.setCardBackgroundColor(surface)
            cardWeather.setCardBackgroundColor(c("#2563EB", "#1E293B"))
            tvCityName.setTextColor(text)
            tvHourlyTitle.setTextColor(text)
            etCitySearch.setTextColor(text)
            etCitySearch.setHintTextColor(soft)
            btnSearch.iconTint = accent
            btnMyLocation.setTextColor(accent)
            btnOpenDiary.setTextColor(accent)
            btnSavePlace.backgroundTintList = accent
            btnSavePlace.setTextColor(c("#FFFFFF", "#0F172A"))
            tvStatusMessage.setBackgroundColor(c("#FEE2E2", "#450A0A"))
            tvStatusMessage.setTextColor(c("#B91C1C", "#FECACA"))
            tvDayNightBadge.text = if (isDay) "☀️ Día" else "🌙 Noche"
        }
        hourlyAdapter.setDayMode(isDay)
        WindowCompat.getInsetsController(window, binding.root).apply {
            isAppearanceLightStatusBars = isDay
            isAppearanceLightNavigationBars = isDay
        }
    }

    private fun setupDayChips(days: List<String>) {
        binding.chipGroupDays.removeAllViews()
        if (days.isEmpty()) {
            hourlyAdapter.updateItems(emptyList())
            return
        }

        days.forEachIndexed { index, dayDate ->
            val chip = Chip(this).apply {
                text = if (index == 0) "Hoy" else formatDay(dayDate)
                isCheckable = true
                isChecked = (index == 0)
                val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
                chipBackgroundColor = ColorStateList(states, intArrayOf(
                    Color.parseColor(if (isDayTheme) "#2563EB" else "#60A5FA"),
                    Color.parseColor(if (isDayTheme) "#FFFFFF" else "#1E293B")
                ))
                setTextColor(ColorStateList(states, intArrayOf(
                    Color.parseColor(if (isDayTheme) "#FFFFFF" else "#0F172A"),
                    Color.parseColor(if (isDayTheme) "#0F172A" else "#F1F5F9")
                )))
                chipStrokeWidth = 0f
                isCheckedIconVisible = false
                setOnClickListener {
                    filterHoursByDay(dayDate)
                }
            }
            binding.chipGroupDays.addView(chip)
        }

        filterHoursByDay(days.first())
    }

    // "2026-12-13" -> "dom 13"
    private fun formatDay(date: String): String =
        LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE d", Locale.forLanguageTag("es-MX")))

    private fun filterHoursByDay(selectedDate: String) {
        val hourly = lastWeatherResponse?.hourly ?: return
        val times = hourly.time.orEmpty()
        val temps = hourly.temperatures.orEmpty()
        val codes = hourly.weatherCodes.orEmpty()

        val filtered = mutableListOf<HourlyItem>()
        for (i in times.indices) {
            if (times[i].startsWith(selectedDate)) {
                val temp = temps.getOrNull(i) ?: continue
                val code = codes.getOrNull(i) ?: -1
                val isDay = hourly.isDay?.getOrNull(i) != 0
                filtered.add(HourlyItem(times[i], temp, code, isDay))
            }
        }
        hourlyAdapter.updateItems(filtered)
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnSearch.isEnabled = !isLoading
        binding.btnMyLocation.isEnabled = !isLoading
    }

    private fun showStatusMessage(message: String) {
        binding.tvStatusMessage.apply {
            text = message
            visibility = View.VISIBLE
        }
    }

    private fun hideStatusMessage() {
        binding.tvStatusMessage.visibility = View.GONE
    }
}
