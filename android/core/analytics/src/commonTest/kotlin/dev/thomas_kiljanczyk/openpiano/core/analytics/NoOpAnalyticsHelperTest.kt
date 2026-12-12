package dev.thomas_kiljanczyk.openpiano.core.analytics

import kotlin.test.Test

class NoOpAnalyticsHelperTest {

    @Test
    fun setCollectionEnabledDoesNothing() {
        NoOpAnalyticsHelper.setCollectionEnabled(true)
        NoOpAnalyticsHelper.setCollectionEnabled(false)
    }
}
