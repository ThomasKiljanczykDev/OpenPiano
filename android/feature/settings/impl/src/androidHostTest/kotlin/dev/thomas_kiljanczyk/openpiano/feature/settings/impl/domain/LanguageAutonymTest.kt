package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageAutonymTest {

    @Test
    fun `autonym is already capitalised for languages that start uppercase`() {
        assertEquals("Deutsch", languageAutonym("de"))
        assertEquals("English", languageAutonym("en"))
    }

    @Test
    fun `autonym capitalises languages whose display name starts lowercase`() {
        assertEquals("Polski", languageAutonym("pl"))
        assertEquals("Español", languageAutonym("es"))
        assertEquals("Français", languageAutonym("fr"))
    }

    @Test
    fun `autonym for a region tag uses the language, not the region`() {
        assertEquals("Português", languageAutonym("pt-BR"))
    }
}
