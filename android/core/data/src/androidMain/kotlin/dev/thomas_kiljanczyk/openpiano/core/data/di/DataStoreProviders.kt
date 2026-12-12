package dev.thomas_kiljanczyk.openpiano.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStoreFile
import dev.thomas_kiljanczyk.openpiano.core.common.di.ApplicationScope
import dev.thomas_kiljanczyk.openpiano.core.common.di.Dispatcher
import dev.thomas_kiljanczyk.openpiano.core.common.di.OpenPianoDispatcher
import dev.thomas_kiljanczyk.openpiano.core.datastore.proto.USER_PREFERENCES_FILE
import dev.thomas_kiljanczyk.openpiano.core.datastore.proto.UserPreferences
import dev.thomas_kiljanczyk.openpiano.core.datastore.proto.userPreferencesDataStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.plus
import okio.FileSystem
import okio.Path.Companion.toOkioPath

@ContributesTo(AppScope::class)
@BindingContainer
object DataStoreProviders {

    @Provides
    @SingleIn(AppScope::class)
    fun providesUserPreferencesDataStore(
        context: Context,
        @Dispatcher(OpenPianoDispatcher.IO) dispatcher: CoroutineDispatcher,
        @ApplicationScope scope: CoroutineScope,
    ): DataStore<UserPreferences> = userPreferencesDataStore(
        fileSystem = FileSystem.SYSTEM,
        scope = scope + dispatcher,
        producePath = { context.dataStoreFile(USER_PREFERENCES_FILE).toOkioPath() },
    )
}
