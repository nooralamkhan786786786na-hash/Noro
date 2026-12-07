package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NoorDarkColorScheme = darkColorScheme(
    primary = ElectricAmethyst,
    onPrimary = Color.White,
    primaryContainer = DeepRoyalViolet,
    onPrimaryContainer = SoftLilac,
    secondary = NeonLavender,
    onSecondary = ObsidianVoid,
    secondaryContainer = GlassVioletSurface,
    onSecondaryContainer = SoftLilac,
    tertiary = ChampagneGold,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = Color(0xFFF6F0FF),
    surface = DeepPlumSurface,
    onSurface = Color(0xFFF6F0FF),
    surfaceVariant = ElevatedVioletCard,
    onSurfaceVariant = MutedLavender,
    outline = VioletBorder,
    outlineVariant = Color(0xFF2B184F),
    error = CrimsonLoss,
    onError = Color.White
)

private val NoorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NoorSocialTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NoorDarkColorScheme,
        typography = NoorTypography,
        shapes = NoorShapes,
        content = content
    )
}
