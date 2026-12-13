package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Primary Palette - Expressive Indigo, Coral, Mint & Warm Ivory
val IndigoPrimary = Color(0xFF4F46E5)
val IndigoPrimaryContainer = Color(0xFFE0E7FF)
val IndigoOnPrimaryContainer = Color(0xFF1E1B4B)

val CoralSecondary = Color(0xFFE11D48)
val CoralSecondaryContainer = Color(0xFFFFE4E6)
val CoralOnSecondaryContainer = Color(0xFF4C0519)

val MintTertiary = Color(0xFF0D9488)
val MintTertiaryContainer = Color(0xFFCCFBF1)
val MintOnTertiaryContainer = Color(0xFF042F2E)

val IvoryBackground = Color(0xFFFFFBF7)
val PureSurface = Color(0xFFFFFFFF)
val SoftLavenderSurface = Color(0xFFF3F0FF)
val SoftCreamVariant = Color(0xFFF6F2FA)
val InkOnSurface = Color(0xFF1B162C)
val MutedOnSurface = Color(0xFF5D5675)
val SubtleOutline = Color(0xFFDDD6EE)

// Dark Palette
val DarkBackground = Color(0xFF120F1E)
val DarkSurface = Color(0xFF1B172B)
val DarkSurfaceVariant = Color(0xFF27213E)
val DarkPrimary = Color(0xFF818CF8)
val DarkPrimaryContainer = Color(0xFF312E81)
val DarkOnPrimaryContainer = Color(0xFFE0E7FF)
val DarkSecondary = Color(0xFFFB7185)
val DarkSecondaryContainer = Color(0xFF881337)
val DarkOnSecondaryContainer = Color(0xFFFFE4E6)
val DarkTertiary = Color(0xFF2DD4BF)
val DarkTertiaryContainer = Color(0xFF115E59)
val DarkOnTertiaryContainer = Color(0xFFCCFBF1)
val DarkOnSurface = Color(0xFFF4F1FF)
val DarkMutedOnSurface = Color(0xFFB8B0D0)
val DarkOutline = Color(0xFF3D355C)

@Immutable
data class ChoicesExtendedColors(
  val healthColor: Color,
  val happinessColor: Color,
  val moneyColor: Color,
  val friendshipsColor: Color,
  val familyColor: Color,
  val careerColor: Color,
  val riskLow: Color,
  val riskLowContainer: Color,
  val riskMedium: Color,
  val riskMediumContainer: Color,
  val riskHigh: Color,
  val riskHighContainer: Color,
  val deltaPositive: Color,
  val deltaPositiveContainer: Color,
  val deltaNegative: Color,
  val deltaNegativeContainer: Color,
  val radarFillStart: Color,
  val radarFillEnd: Color,
  val radarStroke: Color,
  val radarGrid: Color,
  val cardOptionColors: List<Color>,
)

val LightExtendedColors =
  ChoicesExtendedColors(
    healthColor = Color(0xFF10B981),
    happinessColor = Color(0xFFF59E0B),
    moneyColor = Color(0xFF06B6D4),
    friendshipsColor = Color(0xFFF43F5E),
    familyColor = Color(0xFF8B5CF6),
    careerColor = Color(0xFF3B82F6),
    riskLow = Color(0xFF047857),
    riskLowContainer = Color(0xFFD1FAE5),
    riskMedium = Color(0xFFB45309),
    riskMediumContainer = Color(0xFFFEF3C7),
    riskHigh = Color(0xFFBE123C),
    riskHighContainer = Color(0xFFFFE4E6),
    deltaPositive = Color(0xFF059669),
    deltaPositiveContainer = Color(0xFFD1FAE5),
    deltaNegative = Color(0xFFE11D48),
    deltaNegativeContainer = Color(0xFFFFE4E6),
    radarFillStart = Color(0x706366F1),
    radarFillEnd = Color(0x45EC4899),
    radarStroke = Color(0xFF4F46E5),
    radarGrid = Color(0xFFCFC6E8),
    cardOptionColors =
      listOf(
        Color(0xFFEEF2FF),
        Color(0xFFFFF1F2),
        Color(0xFFECFDF5),
        Color(0xFFFFFBEB),
      ),
  )

val DarkExtendedColors =
  ChoicesExtendedColors(
    healthColor = Color(0xFF34D399),
    happinessColor = Color(0xFFFBBF24),
    moneyColor = Color(0xFF22D3EE),
    friendshipsColor = Color(0xFFFB7185),
    familyColor = Color(0xFFA78BFA),
    careerColor = Color(0xFF60A5FA),
    riskLow = Color(0xFF6EE7B7),
    riskLowContainer = Color(0xFF064E3B),
    riskMedium = Color(0xFFFCD34D),
    riskMediumContainer = Color(0xFF78350F),
    riskHigh = Color(0xFFFDA4AF),
    riskHighContainer = Color(0xFF881337),
    deltaPositive = Color(0xFF34D399),
    deltaPositiveContainer = Color(0xFF064E3B),
    deltaNegative = Color(0xFFFB7185),
    deltaNegativeContainer = Color(0xFF881337),
    radarFillStart = Color(0x75818CF8),
    radarFillEnd = Color(0x50FB7185),
    radarStroke = Color(0xFFA5B4FC),
    radarGrid = Color(0xFF3F3760),
    cardOptionColors =
      listOf(
        Color(0xFF232042),
        Color(0xFF351D2B),
        Color(0xFF17302C),
        Color(0xFF322819),
      ),
  )

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
