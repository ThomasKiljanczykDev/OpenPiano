package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain

import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleLanguageCode
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.languageCode
import platform.Foundation.uppercaseStringWithLocale

@OptIn(BetaInteropApi::class)
actual fun languageAutonym(localeTag: String): String {
    val locale = NSLocale(localeIdentifier = localeTag)
    val name = locale.displayNameForKey(NSLocaleLanguageCode, locale.languageCode) ?: return localeTag
    return NSString.create(string = name.take(1)).uppercaseStringWithLocale(locale) + name.drop(1)
}
