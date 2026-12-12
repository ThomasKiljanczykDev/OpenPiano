package dev.thomas_kiljanczyk.openpiano.core.datastore.proto

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import okio.BufferedSink
import okio.BufferedSource
import okio.IOException

object UserPreferencesSerializer : OkioSerializer<UserPreferences> {

    override val defaultValue: UserPreferences = UserPreferences()

    override suspend fun readFrom(source: BufferedSource): UserPreferences =
        try {
            UserPreferences.ADAPTER.decode(source)
        } catch (exception: IOException) {
            throw CorruptionException("Unable to read UserPreferences", exception)
        }

    override suspend fun writeTo(t: UserPreferences, sink: BufferedSink) {
        UserPreferences.ADAPTER.encode(sink, t)
    }
}
