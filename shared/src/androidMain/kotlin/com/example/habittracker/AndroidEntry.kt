package com.example.habittracker

import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import com.example.habittracker.data.BiometricGate
import com.example.habittracker.data.SecureKeyStore
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.content.ContextCompat
import java.security.SecureRandom

object AndroidEntry {
    var activity: FragmentActivity? = null
}

class AndroidSecureKeyStore : SecureKeyStore {
    override fun getOrCreateKey(): ByteArray {
        val activity = AndroidEntry.activity ?: return ByteArray(32) { 7 }
        val prefs = activity.getSharedPreferences("habit.keys", android.content.Context.MODE_PRIVATE)
        val secret = keystoreKey()
        val existing = prefs.getString("wrapped", null)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        if (existing == null) {
            val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
            cipher.init(Cipher.ENCRYPT_MODE, secret)
            val payload = cipher.iv + cipher.doFinal(raw)
            prefs.edit().putString("wrapped", Base64.encodeToString(payload, Base64.NO_WRAP)).apply()
            return raw
        }
        val payload = Base64.decode(existing, Base64.NO_WRAP)
        cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(128, payload.copyOfRange(0, 12)))
        return cipher.doFinal(payload.copyOfRange(12, payload.size))
    }

    private fun keystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "habit-db"
        if (!keyStore.containsAlias(alias)) {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
            generator.init(spec)
            generator.generateKey()
        }
        return keyStore.getKey(alias, null) as SecretKey
    }
}

class AndroidBiometricGate : BiometricGate {
    override suspend fun authenticate(reason: String): Boolean {
        val activity = AndroidEntry.activity ?: return true
        val manager = BiometricManager.from(activity)
        val can = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        if (can != BiometricManager.BIOMETRIC_SUCCESS) return true
        return suspendCancellableCoroutine { continuation ->
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) continuation.resume(true)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (continuation.isActive) continuation.resume(false)
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(reason)
                .setNegativeButtonText("Cancel")
                .build()
            prompt.authenticate(info)
        }
    }
}
