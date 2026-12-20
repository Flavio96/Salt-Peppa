package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaDark,
    onPrimary = OnTerracottaDark,
    primaryContainer = ApricotContainerDark,
    onPrimaryContainer = OnApricotContainerDark,
    secondary = BasilSageDark,
    onSecondary = OnBasilSageDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = OnSageContainerDark,
    tertiary = SaffronAmberDark,
    onTertiary = OnSaffronAmberDark,
    tertiaryContainer = SaffronContainerDark,
    onTertiaryContainer = OnSaffronContainerDark,
    background = EspressoNight,
    onBackground = CreamInk,
    surface = CocoaSurface,
    onSurface = CreamInk,
    surfaceVariant = MochaSurface,
    onSurfaceVariant = LatteText,
    surfaceContainerLowest = EspressoNight,
    surfaceContainerLow = CocoaSurface,
    surfaceContainer = MochaSurface,
    surfaceContainerHigh = RoastedSurface,
    surfaceContainerHighest = RoastedSurface,
    outline = CocoaOutline,
    outlineVariant = SubtleCocoaOutline,
    error = ErrorCrimsonDark,
    errorContainer = ErrorContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = OnTerracotta,
    primaryContainer = ApricotContainer,
    onPrimaryContainer = OnApricotContainer,
    secondary = BasilSage,
    onSecondary = OnBasilSage,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = SaffronAmber,
    onTertiary = OnSaffronAmber,
    tertiaryContainer = SaffronContainer,
    onTertiaryContainer = OnSaffronContainer,
    background = WarmParchment,
    onBackground = EspressoInk,
    surface = SoftCream,
    onSurface = EspressoInk,
    surfaceVariant = OatmealSurface,
    onSurfaceVariant = UmberText,
    surfaceContainerLowest = SoftCream,
    surfaceContainerLow = WarmParchment,
    surfaceContainer = OatmealSurface,
    surfaceContainerHigh = LinenSurface,
    surfaceContainerHighest = LinenSurface,
    outline = WarmOutline,
    outlineVariant = SubtleOutline,
    error = ErrorCrimson,
    errorContainer = ErrorContainerLight,
)

val RicettarioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun RicettarioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = RicettarioShapes,
        content = content,
    )
}
