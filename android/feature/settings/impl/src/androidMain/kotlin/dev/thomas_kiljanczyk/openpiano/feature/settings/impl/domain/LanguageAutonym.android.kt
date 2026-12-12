package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain

import java.util.Locale

actual fun languageAutonym(localeTag: String): String {
    val locale = Locale.forLanguageTag(localeTag)
    return locale.getDisplayLanguage(locale)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}
