package com.example.clima

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.clima.databinding.ActivityAuthBinding
import com.example.clima.util.ThemePreferences
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest

class AuthActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAuthBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private var creatingAccount = false

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyAuthCursorColor()
        if (auth.currentUser != null) { openWeather(); return }
        renderMode()
        binding.btnAuth.setOnClickListener { authenticate() }
        binding.btnSwitchAuth.setOnClickListener {
            creatingAccount = !creatingAccount
            renderMode()
        }
        binding.btnAnonymous.setOnClickListener { signInAnonymously() }
        binding.btnForgotPassword.setOnClickListener { sendPasswordResetEmail() }
    }

    private fun applyAuthCursorColor() {
        val cursorColor = ContextCompat.getColor(this, R.color.clima_accent)
        val cursor = ContextCompat.getDrawable(this, R.drawable.cursor_clima)
            ?.mutate()
            ?.apply { setTint(cursorColor) }
        cursor?.let {
            binding.etEmail.textCursorDrawable = it.constantState?.newDrawable()?.mutate() ?: it
            binding.etPassword.textCursorDrawable = it.constantState?.newDrawable()?.mutate() ?: it
            binding.etName.textCursorDrawable = it.constantState?.newDrawable()?.mutate() ?: it
        }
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
        btnForgotPassword.visibility = if (creatingAccount) View.GONE else View.VISIBLE
        tvAuthMessage.visibility = View.GONE
    }

    private fun authenticate() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        if (creatingAccount && name.isBlank()) {
            showError("Escribe tu nombre para personalizar tu cuenta.")
            return
        }
        if (email.isBlank()) {
            showError("Escribe tu correo electrónico.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Escribe un correo electrónico válido, por ejemplo nombre@correo.com.")
            return
        }
        if (password.isBlank()) {
            showError("Escribe tu contraseña.")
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
                    showError(authErrorMessage(result.exception, isRegistration = true))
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
                else showError(authErrorMessage(result.exception))
            }
        }
    }

    private fun setBusy(isBusy: Boolean, message: String = "Validando tus datos…") {
        binding.tvAuthLoading.text = message
        binding.authLoadingOverlay.visibility = if (isBusy) View.VISIBLE else View.GONE
        binding.btnAuth.isEnabled = !isBusy
        binding.btnSwitchAuth.isEnabled = !isBusy
        binding.btnAnonymous.isEnabled = !isBusy
        binding.btnForgotPassword.isEnabled = !isBusy
    }

    private fun sendPasswordResetEmail() {
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        if (email.isBlank()) {
            showError("Escribe tu correo electrónico para enviarte el enlace.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Revisa el formato del correo electrónico e inténtalo de nuevo.")
            return
        }

        setBusy(true, "Enviando enlace de recuperación…")
        auth.sendPasswordResetEmail(email).addOnCompleteListener(this) { result ->
            setBusy(false)
            if (result.isSuccessful) {
                showSuccess("Si $email tiene una cuenta, recibirás un enlace para restablecer la contraseña.")
            } else {
                showError(authErrorMessage(result.exception))
            }
        }
    }

    private fun signInAnonymously() {
        setBusy(true, "Preparando tu sesión de invitado…")
        auth.signInAnonymously().addOnCompleteListener(this) { result ->
            setBusy(false)
            if (result.isSuccessful) openWeather()
            else showError(authErrorMessage(result.exception, isAnonymous = true))
        }
    }

    private fun authErrorMessage(
        exception: Exception?,
        isRegistration: Boolean = false,
        isAnonymous: Boolean = false
    ): String = when (exception) {
        is FirebaseAuthInvalidCredentialsException ->
            "El correo o la contraseña no son correctos. Revísalos e intenta de nuevo."
        is FirebaseAuthInvalidUserException ->
            "No encontramos una cuenta con ese correo. Verifica el dato o crea una cuenta."
        is FirebaseAuthUserCollisionException ->
            "Ya existe una cuenta con ese correo. Prueba iniciar sesión."
        is FirebaseAuthWeakPasswordException ->
            "La contraseña debe tener al menos 6 caracteres."
        is FirebaseTooManyRequestsException ->
            "Hubo demasiados intentos. Espera un momento y vuelve a probar."
        is FirebaseNetworkException ->
            "No hay conexión a internet. Revisa tu red e inténtalo de nuevo."
        else -> when {
            isAnonymous -> "No se pudo iniciar como invitado. Revisa tu conexión e inténtalo otra vez."
            isRegistration -> "No se pudo crear la cuenta. Revisa los datos e inténtalo otra vez."
            else -> "No se pudo completar el acceso. Revisa tus datos e inténtalo otra vez."
        }
    }

    private fun showError(message: String) = showAuthMessage(message, success = false)

    private fun showSuccess(message: String) = showAuthMessage(message, success = true)

    private fun showAuthMessage(message: String, success: Boolean) = binding.tvAuthMessage.apply {
        text = message
        setBackgroundColor(ContextCompat.getColor(
            this@AuthActivity,
            if (success) R.color.message_success_background else R.color.message_error_background
        ))
        setTextColor(ContextCompat.getColor(
            this@AuthActivity,
            if (success) R.color.message_success_text else R.color.message_error_text
        ))
        visibility = View.VISIBLE
    }

    private fun openWeather() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
