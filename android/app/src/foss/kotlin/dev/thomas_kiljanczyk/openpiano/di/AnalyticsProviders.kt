package dev.thomas_kiljanczyk.openpiano.di

import dev.thomas_kiljanczyk.openpiano.core.analytics.AnalyticsHelper
import dev.thomas_kiljanczyk.openpiano.core.analytics.NoOpAnalyticsHelper
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class)
@BindingContainer
internal object AnalyticsProviders {

    @Provides
    fun providesAnalyticsHelper(): AnalyticsHelper = NoOpAnalyticsHelper
}
