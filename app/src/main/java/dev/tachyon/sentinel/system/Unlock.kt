package dev.tachyon.sentinel.system

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal

/**
 * Asks Android for the fingerprint, face or PIN the phone already uses, then runs [onOk].
 * A phone with no screen lock has nothing to check against, so PRIVATE simply opens.
 */
fun unlockPrivate(ctx: Context, onOk: () -> Unit) {
    if (!ctx.getSystemService(KeyguardManager::class.java).isDeviceSecure) return onOk()
    runCatching {
        BiometricPrompt.Builder(ctx).setTitle("Unlock PRIVATE").setSubtitle("Your private units")
            .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL).build()
            .authenticate(CancellationSignal(), ctx.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onOk()
            })
    }
}
