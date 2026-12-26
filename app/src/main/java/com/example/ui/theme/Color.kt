package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Deep brown → near-black ambient palette
val OliveBronze = Color(0xFF2B231B)
val OliveBronzeLight = Color(0xFF3A3025)
val OliveBronzeMid = Color(0xFF1F1914)
val OliveBronzeDeep = Color(0xFF13100D)
val OliveUmberDark = Color(0xFF0A0908)

// Restrained single accent (active toggle, key progress indicator, primary CTA)
val PeachChampagne = Color(0xFFF5C982)
val PeachGlow = Color(0xFFFFDFAA)
val PeachDim = Color(0xFFC49E62)
val PeachSoft = Color(0x26F5C982)

val PureBlack = Color(0xFF000000)
val PureWhite = Color(0xFFFFFFFF)

// Surface contrast hierarchy (replaces white border outlines)
val SurfaceElevated = Color(0xFF1E1A16)
val SurfaceElevatedHigh = Color(0xFF26211C)
val SurfaceFillSubtle = Color(0xFFFFFFFF).copy(alpha = 0.08f)
val SurfaceFillMedium = Color(0xFFFFFFFF).copy(alpha = 0.12f)
val SurfaceDivider = Color(0xFFFFFFFF).copy(alpha = 0.08f)

val GlassCardFill = SurfaceElevated.copy(alpha = 0.90f)
val GlassCardFillLight = SurfaceFillMedium
val GlassCardFillActive = Color(0xFF2B251F)
val GlassBorder = Color.Transparent
val GlassBorderStrong = Color(0xFFFFFFFF).copy(alpha = 0.14f)
val GlassBorderSubtle = Color(0xFFFFFFFF).copy(alpha = 0.06f)
val GlassSheetFill = Color(0xFF1A1612).copy(alpha = 0.96f)
val CreamSurface = Color(0xFF2C2620)
val CreamTextMuted = Color(0xB3FFFFFF)

// Typography opacity hierarchy
val TextPrimary = PureWhite
val TextSectionTitle = PureWhite.copy(alpha = 0.90f)
val TextOnOlive = PureWhite
val TextOnOliveSecondary = PureWhite.copy(alpha = 0.60f)
val TextOnOliveMuted = PureWhite.copy(alpha = 0.45f)

// Muted semantic indicators (used mainly for small dots / status badges)
val BucketRed = Color(0xFFE07A7A)
val BucketRedSoft = Color(0x24E07A7A)
val BucketRedDarkSoft = Color(0x33E07A7A)

val BucketYellow = PeachChampagne
val BucketYellowSoft = Color(0x24F5C982)
val BucketYellowDarkSoft = Color(0x33F5C982)

val BucketGreen = Color(0xFF8CCB8A)
val BucketGreenSoft = Color(0x248CCB8A)
val BucketGreenDarkSoft = Color(0x338CCB8A)

val BlueprintRoseNode = Color(0xFFD69DC7)
val BlueprintLine = Color(0xFFFFFFFF).copy(alpha = 0.28f)
