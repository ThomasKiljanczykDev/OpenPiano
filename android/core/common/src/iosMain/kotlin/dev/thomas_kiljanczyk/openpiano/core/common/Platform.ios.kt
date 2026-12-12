package dev.thomas_kiljanczyk.openpiano.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSLog

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

actual fun logWarning(tag: String, message: String, throwable: Throwable) {
    NSLog("%@: %@: %@", tag, message, throwable.toString())
}
