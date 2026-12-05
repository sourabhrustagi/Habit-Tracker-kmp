package com.example.habittracker

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.refTo
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

@OptIn(ExperimentalForeignApi::class)
actual fun signPayload(bytes: ByteArray): String {
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    if (bytes.isEmpty()) {
        CC_SHA256(null, 0u, digest.refTo(0))
    } else {
        bytes.usePinned { pinned ->
            CC_SHA256(pinned.addressOf(0), bytes.size.toUInt(), digest.refTo(0))
        }
    }
    return digest.joinToString("") { it.toString(16).padStart(2, '0') }
}
