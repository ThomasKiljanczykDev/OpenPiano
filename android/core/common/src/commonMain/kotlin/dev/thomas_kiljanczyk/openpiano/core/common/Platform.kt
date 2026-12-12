package dev.thomas_kiljanczyk.openpiano.core.common

import kotlinx.coroutines.CoroutineDispatcher

/** `Dispatchers.IO`, which common code cannot reference. */
expect val ioDispatcher: CoroutineDispatcher

expect fun logWarning(tag: String, message: String, throwable: Throwable)
