package dev.thomas_kiljanczyk.openpiano.core.datastore.proto

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
import kotlinx.coroutines.CoroutineScope
import okio.FileSystem
import okio.Path

const val USER_PREFERENCES_FILE = "user_preferences.pb"

fun userPreferencesDataStore(
    fileSystem: FileSystem,
    scope: CoroutineScope,
    producePath: () -> Path,
): DataStore<UserPreferences> = DataStoreFactory.create(
    storage = OkioStorage(fileSystem, UserPreferencesSerializer, producePath = producePath),
    corruptionHandler = ReplaceFileCorruptionHandler { UserPreferencesSerializer.defaultValue },
    scope = scope,
)
