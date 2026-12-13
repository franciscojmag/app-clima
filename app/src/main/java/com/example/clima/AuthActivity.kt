package com.example.clima

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.clima.databinding.ActivityAuthBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class AuthActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAuthBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private var creatingAccount = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (auth.currentUser != null) { openWeather(); return }
        renderMode()
        binding.btnAuth.setOnClickListener { authenticate() }
        binding.btnSwitchAuth.setOnClickListener {
            creatingAccount = !creatingAccount
            renderMode()
        }
        binding.btnAnonymous.setOnClickListener { signInAnonymously() }
    }

    private fun renderMode() = binding.apply {
        tvAuthTitle.text = if (creatingAccount) "Crear cuenta" else "Iniciar sesión"
        tvAuthSubtitle.text = if (creatingAccount) "Crea tu perfil para guardar tus lugares" else "Accede a tu cuenta para continuar"
        tvAuthFooter.text = if (creatingAccount) {
            "Tu diario quedará vinculado a esta cuenta."
        } else {
            "Puedes entrar como invitado; su diario queda ligado a esa sesión."
        }
        tilName.visibility = if (creatingAccount) View.VISIBLE else View.GONE
        btnAnonymous.visibility = if (creatingAccount) View.GONE else View.VISIBLE
        btnAuth.text = if (creatingAccount) "Registrarme" else "Entrar"
        btnSwitchAuth.text = if (creatingAccount) "Ya tengo cuenta · Iniciar sesión" else "Crear una cuenta nueva"
        tvAuthError.visibility = View.GONE
    }

    private fun authenticate() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        if (creatingAccount && name.isBlank()) {
            showError("Escribe tu nombre para personalizar tu cuenta.")
            return
        }
        if (email.isBlank() || password.isBlank()) {
            showError("Escribe tu correo y contraseña.")
            return
        }
        if (password.length < 6) {
            showError("La contraseña debe tener al menos 6 caracteres.")
            return
        }
        setBusy(true, if (creatingAccount) "Creando tu cuenta…" else "Verificando tu acceso…")
        if (creatingAccount) {
            auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(this) { result ->
                val user = if (result.isSuccessful) result.result?.user else null
                if (!result.isSuccessful || user == null) {
                    setBusy(false)
                    showError(result.exception?.localizedMessage ?: "No se pudo crear la cuenta. Revisa tus datos.")
                    return@addOnCompleteListener
                }

                setBusy(true, "Guardando tu perfil…")
                val profile = UserProfileChangeRequest.Builder().setDisplayName(name).build()
                user.updateProfile(profile).addOnCompleteListener(this) { profileResult ->
                    setBusy(false)
                    if (profileResult.isSuccessful) openWeather()
                    else showError("La cuenta se creó, pero no se pudo guardar tu nombre. Intenta iniciar sesión de nuevo.")
                }
            }
        } else {
            auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(this) { result ->
                setBusy(false)
                if (result.isSuccessful) openWeather()
                else showError(result.exception?.localizedMessage ?: "No se pudo iniciar sesión. Revisa tus datos.")
            }
        }
    }

    private fun setBusy(isBusy: Boolean, message: String = "Validando tus datos…") {
        binding.tvAuthLoading.text = message
        binding.authLoadingOverlay.visibility = if (isBusy) View.VISIBLE else View.GONE
        binding.btnAuth.isEnabled = !isBusy
        binding.btnSwitchAuth.isEnabled = !isBusy
        binding.btnAnonymous.isEnabled = !isBusy
    }

    private fun signInAnonymously() {
        setBusy(true, "Preparando tu sesión de invitado…")
        auth.signInAnonymously().addOnCompleteListener(this) { result ->
            setBusy(false)
            if (result.isSuccessful) openWeather()
            else showError(result.exception?.localizedMessage
                ?: "No se pudo iniciar como invitado. Revisa la configuración de Firebase.")
        }
    }

    private fun showError(message: String) = binding.tvAuthError.apply {
        text = message
        visibility = View.VISIBLE
    }

    private fun openWeather() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
