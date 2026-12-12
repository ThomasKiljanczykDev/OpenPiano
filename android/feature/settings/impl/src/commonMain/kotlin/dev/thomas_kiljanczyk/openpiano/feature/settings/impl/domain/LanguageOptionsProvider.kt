package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain

interface LanguageOptionsProvider {
    fun options(): List<LanguageOption>
}
