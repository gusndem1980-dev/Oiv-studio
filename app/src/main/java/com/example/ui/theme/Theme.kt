package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val OivDarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldAccent,
    secondary = AmberGold,
    onSecondary = Color(0xFF281A00),
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberGold,
    tertiary = ElectricCyan,
    onTertiary = Color(0xFF001F2E),
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = ElectricCyan,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianBg,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceLevel2,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CodeBackground,
    surfaceContainerLow = SurfaceLevel1,
    surfaceContainer = SurfaceLevel1,
    surfaceContainerHigh = SurfaceLevel2,
    surfaceContainerHighest = SurfaceLevel3,
    outline = HairlineBorder,
    outlineVariant = HairlineSubtle,
    error = CrimsonDanger,
    onError = Color(0xFF3A0004),
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonDanger
)

val OivShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun OivStudioTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = OivDarkColorScheme,
        typography = OivTypography,
        shapes = OivShapes,
        content = content
    )
}
