package com.example.habittracker.data

interface SecureKeyStore {
    fun getOrCreateKey(): ByteArray
}

interface BiometricGate {
    suspend fun authenticate(reason: String): Boolean
}

class MemorySecureKeyStore : SecureKeyStore {
    private val key = ByteArray(32) { index -> (index * 7 + 3).toByte() }
    override fun getOrCreateKey(): ByteArray = key.copyOf()
}

class AcceptBiometricGate : BiometricGate {
    override suspend fun authenticate(reason: String): Boolean = true
}

class HabitSdk(
    val repository: HabitRepository,
    val engineName: String,
    val keyStore: SecureKeyStore,
    val biometrics: BiometricGate,
)
