package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = VillaDeepBlue,
  onPrimary = Color.White,
  primaryContainer = VillaSkyContainer,
  onPrimaryContainer = VillaNavy,
  secondary = VillaNavy,
  onSecondary = Color.White,
  secondaryContainer = VillaSurfaceVariant,
  onSecondaryContainer = VillaNavy,
  tertiary = VillaHorizonGold,
  onTertiary = Color.White,
  tertiaryContainer = VillaGoldContainer,
  onTertiaryContainer = VillaOnGoldContainer,
  background = VillaCloudBg,
  onBackground = VillaNavy,
  surface = VillaCardSurface,
  onSurface = VillaNavy,
  surfaceVariant = VillaSurfaceVariant,
  onSurfaceVariant = Color(0xFF475C72),
  outline = VillaOutline,
  error = VillaCoral,
  onError = Color.White,
  errorContainer = VillaCoralContainer,
  onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColorScheme = darkColorScheme(
  primary = VillaSkyBlue,
  onPrimary = VillaNavy,
  primaryContainer = Color(0xFF0A4A8A),
  onPrimaryContainer = VillaSkyContainer,
  secondary = VillaSkyContainer,
  onSecondary = VillaNavy,
  secondaryContainer = VillaDarkSurfaceVariant,
  onSecondaryContainer = Color(0xFFD6E4F2),
  tertiary = VillaHorizonGold,
  onTertiary = VillaNavy,
  tertiaryContainer = Color(0xFF5C3A06),
  onTertiaryContainer = VillaGoldContainer,
  background = VillaDarkBg,
  onBackground = Color(0xFFEBF3FC),
  surface = VillaDarkSurface,
  onSurface = Color(0xFFEBF3FC),
  surfaceVariant = VillaDarkSurfaceVariant,
  onSurfaceVariant = Color(0xFFA7BED6),
  outline = VillaDarkOutline,
  error = Color(0xFFFCA5A5),
  onError = Color(0xFF7F1D1D),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = VillaCoralContainer,
)

private val VillaShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VillaTravelTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = VillaTypography,
    shapes = VillaShapes,
    content = content,
  )
}
