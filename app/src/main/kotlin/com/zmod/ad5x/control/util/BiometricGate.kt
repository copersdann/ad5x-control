package com.zmod.ad5x.control.util

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Biometric / device-credential gate for destructive printer actions. */
object BiometricGate {
    fun authenticate(context: Context, enabled: Boolean = true, onSuccess: () -> Unit) {
        if (!enabled) { onSuccess(); return }
        val activity = context as? FragmentActivity ?: run { onSuccess(); return }
        val authenticator = BiometricManager.from(activity).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        if (authenticator != BiometricManager.BIOMETRIC_SUCCESS) {
            // No biometrics configured — fall back to the existing confirmation dialog.
            onSuccess()
            return
        }
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Подтверждение")
            .setSubtitle("Опасное действие с принтером")
            .setNegativeButtonText("Отмена")
            .build()
        prompt.authenticate(info)
    }
}
