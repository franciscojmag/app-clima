package com.example.clima

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.clima.adapter.VisitAdapter
import com.example.clima.data.VisitRepository
import com.example.clima.databinding.ActivityDiaryBinding
import com.example.clima.model.Visit
import com.example.clima.util.ThemePreferences
import com.example.clima.util.ClimaDialogStyler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration

class DiaryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDiaryBinding
    private val repository = VisitRepository()
    private var listener: ListenerRegistration? = null
    private var allVisits: List<Visit> = emptyList()
    private var filter = "Todos"
    private val uid get() = FirebaseAuth.getInstance().currentUser?.uid
    private val adapter by lazy {
        VisitAdapter(::toggleStatus, ::editNote)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferences.apply(this)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityDiaryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val density = resources.displayMetrics.density
            val horizontalPadding = (20 * density).toInt()
            val topPadding = (20 * density).toInt()
            val bottomPadding = (12 * density).toInt()
            view.setPadding(
                horizontalPadding + bars.left,
                topPadding + bars.top,
                horizontalPadding + bars.right,
                bottomPadding + bars.bottom
            )
            insets
        }
        binding.rvVisits.layoutManager = LinearLayoutManager(this)
        binding.rvVisits.adapter = adapter
        binding.btnFilterVisits.setOnClickListener {
            filter = when (filter) { "Todos" -> Visit.STATUS_TO_VISIT; Visit.STATUS_TO_VISIT -> Visit.STATUS_VISITED; else -> "Todos" }
            binding.btnFilterVisits.text = "Ver: ${filterLabel()}"
            renderVisits()
        }
        binding.btnBackWeather.setOnClickListener { finish() }
        val userId = uid
        if (userId == null) { finish(); return }
        val user = FirebaseAuth.getInstance().currentUser
        binding.tvDiaryAccount.text = "Diario de visitas"
        binding.tvDiaryUser.text = user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email
            ?: "Cuenta conectada"
        val sharedPlace = intent.getStringExtra(EXTRA_PLACE_NAME)
        if (!sharedPlace.isNullOrBlank()) {
            binding.tvDiaryContext.text = "Clima consultado en $sharedPlace"
            binding.tvDiaryContext.visibility = View.VISIBLE
        } else binding.tvDiaryContext.visibility = View.GONE
        binding.progressDiary.visibility = View.VISIBLE
        listener = repository.observe(userId, { visits ->
            binding.progressDiary.visibility = View.GONE
            allVisits = visits
            renderVisits()
        }, { error ->
            binding.progressDiary.visibility = View.GONE
            binding.tvDiaryEmpty.text = "No se pudo cargar el diario: ${error.localizedMessage ?: "revisa tu conexión"}"
            binding.tvDiaryEmpty.visibility = View.VISIBLE
        })
    }

    private fun renderVisits() {
        val visible = when (filter) {
            Visit.STATUS_TO_VISIT -> allVisits.filter { it.status == Visit.STATUS_TO_VISIT }
            Visit.STATUS_VISITED -> allVisits.filter { it.status == Visit.STATUS_VISITED }
            else -> allVisits
        }
        adapter.submitList(visible)
        binding.tvVisitsTitle.text = "Lugares guardados · ${visible.size}"
        binding.tvDiaryEmpty.text = if (allVisits.isEmpty()) {
            "Aún no hay lugares guardados.\nConsulta el clima y toca “Guardar lugar” para añadir el primero."
        } else {
            "No hay lugares con el filtro seleccionado."
        }
        binding.tvDiaryEmpty.visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun filterLabel() = when (filter) {
        Visit.STATUS_TO_VISIT -> "Por visitar"
        Visit.STATUS_VISITED -> "Visitados"
        else -> "Todos"
    }

    private fun toggleStatus(visit: Visit) {
        val userId = uid ?: return
        val next = if (visit.status == Visit.STATUS_TO_VISIT) Visit.STATUS_VISITED else Visit.STATUS_TO_VISIT
        repository.update(userId, visit.id, next, visit.note) { error ->
            if (error != null) Toast.makeText(this, "No se actualizó el estado: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun editNote(visit: Visit) {
        val input = EditText(this).apply {
            setText(visit.note)
            hint = "Nota opcional"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 2
        }
        val dialog = AlertDialog.Builder(this).setTitle("Nota del lugar").setView(input)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar") { _, _ ->
                val userId = uid ?: return@setPositiveButton
                repository.update(userId, visit.id, visit.status, input.text?.toString()?.trim().orEmpty()) { error ->
                    Toast.makeText(this, if (error == null) "Nota guardada" else "No se pudo guardar la nota", Toast.LENGTH_SHORT).show()
                }
            }.create()
        dialog.show()
        ClimaDialogStyler.apply(dialog, this)
    }

    override fun onDestroy() { listener?.remove(); super.onDestroy() }

    companion object {
        const val EXTRA_PLACE_NAME = "com.example.clima.EXTRA_PLACE_NAME"
        const val EXTRA_LATITUDE = "com.example.clima.EXTRA_LATITUDE"
        const val EXTRA_LONGITUDE = "com.example.clima.EXTRA_LONGITUDE"
    }
}
