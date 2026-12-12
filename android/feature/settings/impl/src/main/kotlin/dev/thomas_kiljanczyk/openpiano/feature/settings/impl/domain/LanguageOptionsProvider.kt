package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

interface LanguageOptionsProvider {
    fun options(): List<LanguageOption>
}

@ContributesBinding(AppScope::class)
class ResourceLanguageOptionsProvider(private val context: Context) : LanguageOptionsProvider {
    override fun options(): List<LanguageOption> = SupportedLanguages.options(context.resources)
}
