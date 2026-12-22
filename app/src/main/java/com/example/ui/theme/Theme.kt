package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TrfLightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = PureWhite,
    primaryContainer = SageMint,
    onPrimaryContainer = DeepPineText,
    secondary = BrassGold,
    onSecondary = PureWhite,
    secondaryContainer = AmberWash,
    onSecondaryContainer = AmberText,
    tertiary = ActionEmerald,
    onTertiary = PureWhite,
    tertiaryContainer = EmeraldWash,
    onTertiaryContainer = EmeraldText,
    background = WarmAlabaster,
    onBackground = InkCharcoal,
    surface = PureWhite,
    onSurface = InkCharcoal,
    surfaceVariant = CoolMist,
    onSurfaceVariant = SlateMuted,
    outline = BorderLine,
    outlineVariant = BorderSoft,
    error = AlertRed,
    onError = PureWhite,
    errorContainer = AlertRedWash,
    onErrorContainer = AlertRed
)

private val ColorErrorDark = androidx.compose.ui.graphics.Color(0xFFFFB4AB)

private val TrfDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = AmberText,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkSecondary,
    tertiary = DarkPrimary,
    onTertiary = DarkOnPrimary,
    tertiaryContainer = DarkPrimaryContainer,
    onTertiaryContainer = DarkOnPrimaryContainer,
    background = DarkCanvas,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
    error = ColorErrorDark,
    onError = DarkCanvas
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TRFAttendanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TrfDarkColorScheme else TrfLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
