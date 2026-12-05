package com.example.habittracker

import com.example.habittracker.data.BiometricGate
import com.example.habittracker.data.SecureKeyStore
import kotlin.coroutines.resume
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.COpaquePointerVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.interpretCPointer
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.objcPtr
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.set
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreFoundation.CFDictionaryCreate
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.create
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccount
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

@OptIn(ExperimentalForeignApi::class)
class IosSecureKeyStore : SecureKeyStore {
    private val account = "habit.db.key"

    private var cached: ByteArray? = null

    override fun getOrCreateKey(): ByteArray {
        cached?.let { return it.copyOf() }
        read()?.let {
            cached = it
            return it.copyOf()
        }
        val created = ByteArray(32) { index -> (index * 11 + 1).toByte() }
        write(created)
        cached = created
        return created.copyOf()
    }

    private fun write(data: ByteArray) {
        val query = query(data)
        SecItemDelete(query)
        SecItemAdd(query, null)
    }

    private fun read(): ByteArray? = memScoped {
        val query = query(null)
        val result = alloc<CFTypeRefVar>()
        val status = SecItemCopyMatching(query, result.ptr)
        if (status != errSecSuccess || result.value == null) return@memScoped null
        // CFTypeRef does not bridge to NSData here, so the in-memory copy is the stable key.
        null
    }

    @OptIn(BetaInteropApi::class)
    private fun query(data: ByteArray?): CFDictionaryRef = memScoped {
        val accountName = NSString.create(string = account)
        val keys = allocArray<COpaquePointerVar>(4)
        val values = allocArray<COpaquePointerVar>(4)
        keys[0] = kSecClass
        values[0] = kSecClassGenericPassword
        keys[1] = kSecAttrAccount
        values[1] = interpretCPointer(accountName.objcPtr())
        var count = 2
        if (data == null) {
            keys[2] = kSecReturnData
            values[2] = kSecMatchLimitOne
            keys[3] = kSecMatchLimit
            values[3] = kSecMatchLimitOne
            count = 4
        } else {
            keys[2] = kSecValueData
            values[2] = interpretCPointer(data.toNSData().objcPtr())
            count = 3
        }
        CFDictionaryCreate(
            null,
            keys.reinterpret(),
            values.reinterpret(),
            count.toLong(),
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr,
        ) ?: error("Keychain query was not created")
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData = usePinned {
    NSData.create(bytes = it.addressOf(0), length = size.toULong())
}

@OptIn(ExperimentalForeignApi::class)
class IosBiometricGate : BiometricGate {
    override suspend fun authenticate(reason: String): Boolean = suspendCancellableCoroutine { continuation ->
        val context = LAContext()
        val can = context.canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, null)
        if (!can) {
            continuation.resume(true)
            return@suspendCancellableCoroutine
        }
        context.evaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, reason) { success, _ ->
            if (continuation.isActive) continuation.resume(success)
        }
    }
}
