package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain

/** The language's own name, capitalised in its own locale. Turkish "i" breaks a locale-invariant capital. */
expect fun languageAutonym(localeTag: String): String
