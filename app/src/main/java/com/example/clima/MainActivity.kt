package com.example.clima
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import android.Manifest
import android.location.Geocoder
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.clima.adapter.HourlyAdapter
import com.example.clima.databinding.ActivityMainBinding
import com.example.clima.data.VisitRepository
import com.example.clima.model.HourlyItem
import com.example.clima.model.Visit
import com.example.clima.model.WeatherResponse
import com.example.clima.network.RetrofitClient
import com.example.clima.util.WeatherUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.annotation.SuppressLint
import java.util.Locale
import kotlin.math.roundToInt
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val visitRepository = VisitRepository()
    private val hourlyAdapter = HourlyAdapter()

    private var lastWeatherResponse: WeatherResponse? = null
    private var currentCityName: String? = null
    private var currentCountry: String? = null
    private var currentLat: Double? = null
    private var currentLon: Double? = null
    private var isDayTheme = true
    private var namePromptShown = false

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
        promptForNameIfNeeded()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(android.content.Intent(this, AuthActivity::class.java))
            finish()
            return
        }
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
            val user = FirebaseAuth.getInstance().currentUser
            if (city == null || lat == null || lon == null || user == null) {
                Toast.makeText(this, "Primero consulta el clima de un lugar", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            binding.btnSavePlace.isEnabled = false
            val visit = Visit(
                uid = user.uid,
                placeName = city,
                country = currentCountry.orEmpty(),
                latitude = lat,
                longitude = lon,
                status = Visit.STATUS_TO_VISIT,
                label = LocalDate.now().toString(),
                note = "",
                temperature = lastWeatherResponse?.current?.temperature,
                createdAt = System.currentTimeMillis()
            )
            visitRepository.save(visit) { error ->
                binding.btnSavePlace.isEnabled = true
                Toast.makeText(this,
                    if (error == null) "Lugar guardado en tu diario" else "No se pudo guardar: ${error.localizedMessage ?: "revisa tu conexión"}",
                    Toast.LENGTH_LONG).show()
            }
        }

        binding.btnOpenDiary.setOnClickListener {
            startActivity(android.content.Intent(this, DiaryActivity::class.java).apply {
                putExtra(DiaryActivity.EXTRA_PLACE_NAME, currentCityName)
                putExtra(DiaryActivity.EXTRA_LATITUDE, currentLat ?: 0.0)
                putExtra(DiaryActivity.EXTRA_LONGITUDE, currentLon ?: 0.0)
            })
        }

        binding.btnSignOut.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(android.content.Intent(this, AuthActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
        renderAccountHeader()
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
            promptForNameIfNeeded()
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

        setLoading(true, "Buscando tu ubicación…")
        hideStatusMessage()

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) showLocationWeather(location.latitude, location.longitude)
                else loadLastKnownLocation()
            }
            .addOnFailureListener {
                loadLastKnownLocation()
            }
    }

    private fun loadLastKnownLocation() {
        @SuppressLint("MissingPermission")
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) showLocationWeather(location.latitude, location.longitude)
                else {
                    setLoading(false)
                    showStatusMessage("No se pudo obtener la señal GPS. Intenta buscar una ciudad manualmente.")
                }
            }
            .addOnFailureListener {
                setLoading(false)
                showStatusMessage("Error al obtener ubicación. Usa la búsqueda manual.")
            }
    }

    private fun showLocationWeather(latitude: Double, longitude: Double) {
        lifecycleScope.launch {
            val place = withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    val address = Geocoder(this@MainActivity, Locale.forLanguageTag("es-MX"))
                        .getFromLocation(latitude, longitude, 1)
                        ?.firstOrNull()
                    val city = listOf(
                        address?.locality,
                        address?.subAdminArea,
                        address?.subLocality,
                        address?.adminArea
                    ).firstOrNull { !it.isNullOrBlank() }
                    city to address?.countryName
                } catch (_: Exception) {
                    null to null
                }
            }

            val cityName = place.first?.takeIf { it.isNotBlank() } ?: run {
                val coordsLabel = String.format(Locale.getDefault(), "%.2f, %.2f", latitude, longitude)
                "Mi ubicación ($coordsLabel)"
            }
            loadWeather(
                cityName = cityName,
                country = place.second.orEmpty(),
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    private fun searchCityByName() {
        if (!binding.btnSearch.isEnabled) return
        val query = binding.etCitySearch.text.toString().trim()

        if (query.isEmpty()) {
            Toast.makeText(this, "Escribe el nombre de una ciudad", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true, "Buscando la ciudad…")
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
        setLoading(true, "Consultando el pronóstico…")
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
        val tempText = current?.temperature?.let { "${it.roundToInt()}°C" } ?: "--°C"
        val apparentText = current?.apparentTemperature?.let { "Sensación térmica: ${it.roundToInt()}°C" }
            ?: "Sensación térmica: --°C"
        val minText = daily?.minTemperatures?.firstOrNull()?.let { "${it.roundToInt()}°C" } ?: "--"
        val maxText = daily?.maxTemperatures?.firstOrNull()?.let { "${it.roundToInt()}°C" } ?: "--"

        binding.apply {
            tvCityName.text = title
            tvCurrentTemp.text = tempText
            tvApparentTemp.text = apparentText
            tvMinMaxTemp.text = "Mín: $minText  |  Máx: $maxText"
            val isDayNow = current?.isDay != 0
            tvWeatherIcon.text = WeatherUtils.getWeatherEmoji(current?.weatherCode, isDayNow)
            tvWeatherDesc.text = WeatherUtils.getWeatherDescription(current?.weatherCode, isDayNow)
                .substringAfter(" ")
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
            cardAccount.setCardBackgroundColor(surface)
            cardSearch.setCardBackgroundColor(surface)
            cardWeather.setCardBackgroundColor(c("#2563EB", "#1E293B"))
            tvCityName.setTextColor(text)
            tvGreeting.setTextColor(text)
            tvAccountEmail.setTextColor(soft)
            tvHourlyTitle.setTextColor(text)
            etCitySearch.setTextColor(text)
            etCitySearch.setHintTextColor(soft)
            btnSearch.iconTint = accent
            btnMyLocation.setTextColor(accent)
            btnOpenDiary.setTextColor(accent)
            btnSignOut.setTextColor(accent)
            btnSignOut.strokeColor = accent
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
        val nowHour = lastWeatherResponse?.current?.time?.take(13).orEmpty()
        val filtered = mutableListOf<HourlyItem>()
        for (i in times.indices) {
            if (times[i].take(13) < nowHour) continue
            if (times[i].startsWith(selectedDate)) {
                val temp = temps.getOrNull(i) ?: continue
                val code = codes.getOrNull(i) ?: -1
                val isDay = hourly.isDay?.getOrNull(i) != 0
                filtered.add(HourlyItem(times[i], temp, code, isDay))
            }
        }
        hourlyAdapter.updateItems(filtered)
    }

    private fun setLoading(isLoading: Boolean, message: String = "Cargando…") {
        binding.tvWeatherLoading.text = message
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

    private fun renderAccountHeader() {
        val user = FirebaseAuth.getInstance().currentUser
        val name = user?.displayName?.trim()?.takeIf { it.isNotEmpty() }
        binding.tvGreeting.text = name?.let { "Hola, $it" } ?: "¡Hola!"
        binding.tvAccountEmail.text = when {
            user?.isAnonymous == true -> "Cuenta de invitado · sesión activa"
            user?.email != null -> user.email
            else -> "Cuenta conectada"
        }
    }

    private fun promptForNameIfNeeded() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        if (user.isAnonymous) return
        if (!user.displayName.isNullOrBlank() || namePromptShown) return
        namePromptShown = true

        val nameInput = EditText(this).apply {
            hint = "Tu nombre"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setSingleLine(true)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Personaliza tu saludo")
            .setMessage("¿Cómo te gustaría que te llamemos en la app?")
            .setView(nameInput)
            .setNegativeButton("Ahora no", null)
            .setPositiveButton("Guardar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = nameInput.text?.toString()?.trim().orEmpty()
                if (name.isBlank()) {
                    nameInput.error = "Escribe tu nombre"
                    return@setOnClickListener
                }
                val profile = UserProfileChangeRequest.Builder().setDisplayName(name).build()
                user.updateProfile(profile).addOnCompleteListener(this) { result ->
                    if (result.isSuccessful) {
                        renderAccountHeader()
                        dialog.dismiss()
                    } else {
                        Toast.makeText(this, "No se pudo guardar el nombre. Inténtalo de nuevo.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
    }
}
