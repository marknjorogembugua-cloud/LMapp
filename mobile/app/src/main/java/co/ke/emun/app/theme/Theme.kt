package co.ke.emun.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = BrandTeal,
    onPrimary = SurfaceLight,
    secondary = BrandGold,
    onSecondary = BrandInk,
    background = SurfaceLight,
    onBackground = BrandInk,
    surface = SurfaceLight,
    onSurface = BrandInk,
    surfaceVariant = SurfaceLight,
    onSurfaceVariant = BrandMuted,
    error = ErrorRed,
)

private val DarkColors = darkColorScheme(
    primary = BrandTeal,
    onPrimary = SurfaceDark,
    secondary = BrandGold,
    onSecondary = BrandInk,
    background = SurfaceDark,
    onBackground = SurfaceLight,
    surface = SurfaceDark,
    onSurface = SurfaceLight,
    surfaceVariant = SurfaceDark,
    onSurfaceVariant = BrandMuted,
    error = ErrorRed,
)

/**
 * Material 3 theme. Dynamic color (Android 12+ wallpaper-derived palette) is
 * deliberately NOT used — the brand teal/gold identity should look the same
 * on every device rather than drift with the user's wallpaper.
 */
@Composable
fun EmunTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = EmunTypography,
        content = content,
    )
}
