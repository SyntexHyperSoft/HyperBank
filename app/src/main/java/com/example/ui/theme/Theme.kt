package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HyperBankColorScheme = darkColorScheme(
    primary = QuantumCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ActiveNavy,
    onPrimaryContainer = StarlightWhite,
    secondary = HyperCobalt,
    onSecondary = StarlightWhite,
    secondaryContainer = ElevatedNavy,
    onSecondaryContainer = ElectricBlue,
    tertiary = NeonAzure,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = StarlightWhite,
    surface = MidnightAbyss,
    onSurface = StarlightWhite,
    surfaceVariant = DeepSapphire,
    onSurfaceVariant = CoolSlate,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = MidnightAbyss,
    surfaceContainer = DeepSapphire,
    surfaceContainerHigh = ElevatedNavy,
    surfaceContainerHighest = ActiveNavy,
    outline = HairlineBlue,
    outlineVariant = HairlineBlue.copy(alpha = 0.45f),
    error = CrimsonPulse,
    onError = StarlightWhite
)

private val HyperBankShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun HyperBankTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HyperBankColorScheme,
        typography = HyperTypography,
        shapes = HyperBankShapes,
        content = content
    )
}
