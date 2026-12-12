package dev.thomas_kiljanczyk.openpiano.core.common

import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

actual fun logWarning(tag: String, message: String, throwable: Throwable) {
    Log.w(tag, message, throwable)
}
