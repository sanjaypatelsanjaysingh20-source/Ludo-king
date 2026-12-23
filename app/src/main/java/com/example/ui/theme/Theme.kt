package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LudoRoyalColorScheme =
  darkColorScheme(
    primary = ImperialGold,
    onPrimary = OnImperialGold,
    primaryContainer = ImperialGoldDeep,
    onPrimaryContainer = OnImperialGold,
    secondary = LudoBlue,
    onSecondary = TextOnNavy,
    secondaryContainer = RoyalNavyElevated,
    onSecondaryContainer = TextOnNavy,
    tertiary = LudoGreen,
    onTertiary = TextOnNavy,
    background = RoyalNavyDeep,
    onBackground = TextOnNavy,
    surface = RoyalNavyBase,
    onSurface = TextOnNavy,
    surfaceVariant = RoyalNavyCard,
    onSurfaceVariant = TextMutedOnNavy,
    outline = RoyalBorder,
    error = DangerCoral,
    onError = RoyalNavyDeep,
  )

val LudoShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
  )

@Composable
fun LudoKingTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = LudoRoyalColorScheme,
    typography = LudoTypography,
    shapes = LudoShapes,
    content = content,
  )
}
