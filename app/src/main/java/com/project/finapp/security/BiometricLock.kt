package com.project.finapp.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

// True if the phone has a screen lock (PIN, pattern, password, or fingerprint)
fun phoneHasScreenLock(context: Context): Boolean {
    val km = context.getSystemService(KeyguardManager::class.java)
    return km?.isDeviceSecure == true
}

// Shows the phone's own unlock prompt: fingerprint or face if set up, otherwise the screen lock.
// onResult(true) only when the user authenticates successfully.
fun requestDeviceAuth(
    activity: FragmentActivity,
    title: String,
    onResult: (Boolean) -> Unit
) {
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onResult(true)
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            onResult(false)
        }
    }

    val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
    val builder = BiometricPrompt.PromptInfo.Builder().setTitle(title)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        builder.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
    } else {
        // Android 8 to 10 use the older call for allowing the screen lock
        @Suppress("DEPRECATION")
        builder.setDeviceCredentialAllowed(true)
    }

    prompt.authenticate(builder.build())
}