package dev.thomas_kiljanczyk.openpiano.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier

private val LightScheme = lightColorScheme(
    primary = Amber,
    onPrimary = Ebony,
    background = SlateLight,
    surface = Ivory,
)

private val DarkScheme = darkColorScheme(
    primary = Amber,
    onPrimary = Ebony,
    background = Slate,
    surface = Ebony,
)

/** The system color scheme, or null where the platform has none. */
@Composable
internal expect fun dynamicColorScheme(darkTheme: Boolean): ColorScheme?

@Composable
fun OpenPianoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = (if (dynamicColor) dynamicColorScheme(darkTheme) else null)
        ?: if (darkTheme) DarkScheme else LightScheme

    CompositionLocalProvider(
        LocalKeyColors provides if (darkTheme) DarkKeyColors else LightKeyColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OpenPianoTypography,
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                content = content,
            )
        }
    }
}
