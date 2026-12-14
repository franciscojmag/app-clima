package com.example.clima.util

import android.content.Context
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.example.clima.R

object ClimaDialogStyler {
    fun apply(dialog: AlertDialog, context: Context) {
        dialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_surface)
        val accent = ContextCompat.getColor(context, R.color.clima_accent)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(accent)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(accent)
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.setTextColor(accent)
    }
}
