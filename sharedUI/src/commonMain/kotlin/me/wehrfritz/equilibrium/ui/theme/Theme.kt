package me.wehrfritz.equilibrium.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Material 3 schemes tinted around the teal accent (#4A7D82 light, #558A90 dark), so no default purple leaks into containers or surfaces. */
private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF4A7D82),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCE8EB),
    onPrimaryContainer = Color(0xFF001F22),
    secondary = Color(0xFF4B6366),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCEE7EA),
    onSecondaryContainer = Color(0xFF071F22),
    tertiary = Color(0xFF56607F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE1FF),
    onTertiaryContainer = Color(0xFF121B38),
    background = Color(0xFFF5FAFB),
    onBackground = Color(0xFF171D1E),
    surface = Color(0xFFF5FAFB),
    onSurface = Color(0xFF171D1E),
    surfaceVariant = Color(0xFFDBE4E5),
    onSurfaceVariant = Color(0xFF3F484A),
    surfaceTint = Color(0xFF4A7D82),
    inverseSurface = Color(0xFF2B3133),
    inverseOnSurface = Color(0xFFECF2F3),
    inversePrimary = Color(0xFF9ECFD5),
    outline = Color(0xFF6F797A),
    outlineVariant = Color(0xFFBFC8CA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEFF5F6),
    surfaceContainer = Color(0xFFE9EFF0),
    surfaceContainerHigh = Color(0xFFE3E9EA),
    surfaceContainerHighest = Color(0xFFDEE3E5),
    surfaceBright = Color(0xFFF5FAFB),
    surfaceDim = Color(0xFFD6DBDC),
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF558A90),
    onPrimary = Color(0xFF0B1F21),
    primaryContainer = Color(0xFF304F53),
    onPrimaryContainer = Color(0xFFCCE8EB),
    secondary = Color(0xFFB2CBCE),
    onSecondary = Color(0xFF1D3437),
    secondaryContainer = Color(0xFF334B4E),
    onSecondaryContainer = Color(0xFFCEE7EA),
    tertiary = Color(0xFFBEC6EA),
    onTertiary = Color(0xFF283050),
    tertiaryContainer = Color(0xFF3E4766),
    onTertiaryContainer = Color(0xFFDDE1FF),
    background = Color(0xFF0E1415),
    onBackground = Color(0xFFDEE3E5),
    surface = Color(0xFF0E1415),
    onSurface = Color(0xFFDEE3E5),
    surfaceVariant = Color(0xFF3F484A),
    onSurfaceVariant = Color(0xFFBFC8CA),
    surfaceTint = Color(0xFF558A90),
    inverseSurface = Color(0xFFDEE3E5),
    inverseOnSurface = Color(0xFF2B3133),
    inversePrimary = Color(0xFF306A70),
    outline = Color(0xFF899294),
    outlineVariant = Color(0xFF3F484A),
    surfaceContainerLowest = Color(0xFF090F10),
    surfaceContainerLow = Color(0xFF171D1E),
    surfaceContainer = Color(0xFF1B2122),
    surfaceContainerHigh = Color(0xFF252B2C),
    surfaceContainerHighest = Color(0xFF303637),
    surfaceBright = Color(0xFF343A3B),
    surfaceDim = Color(0xFF0E1415),
)

@Composable
fun EquilibriumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
