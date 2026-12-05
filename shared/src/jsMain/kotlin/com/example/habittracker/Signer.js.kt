package com.example.habittracker

actual fun signPayload(bytes: ByteArray): String = portableSha256(bytes)
