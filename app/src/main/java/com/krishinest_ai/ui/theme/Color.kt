package com.krishinest_ai.ui.theme

import androidx.compose.ui.graphics.Color

// Core brand tokens
val EmeraldPrimary = Color(0xFF0A5030)
val EmeraldDeep = Color(0xFF063A22)
val Emerald700 = Color(0xFF0F6B41)
val Emerald600 = Color(0xFF168A55)
val AccentGreen = Color(0xFF4CAF50)
val MintLight = Color(0xFFE8F5EE)
val MintContainer = Color(0xFFD6EDE0)

// Backwards-friendly aliases used across screens
val Emerald900 = EmeraldDeep
val Emerald800 = EmeraldPrimary
val Emerald100 = MintContainer
val Emerald50 = MintLight
val Leaf = AccentGreen
val Sun = Color(0xFFF2B84B)

// Light neutrals
val LightBackground = Color(0xFFFAFCF9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF0F6F2)
val LightInk = Color(0xFF0F1A14)
val LightInkSoft = Color(0xFF4B5C52)
val LightOutline = Color(0xFFC8D8CE)
val LightOutlineVariant = Color(0xFFE1ECE5)
val ErrorLight = Color(0xFFD32F2F)
val ErrorContainerLight = Color(0xFFFFEBEE)

// Dark neutrals
val DarkBackground = Color(0xFF0D1510)
val DarkSurface = Color(0xFF141F19)
val DarkSurfaceVariant = Color(0xFF1D2C23)
val DarkPrimary = Color(0xFF66D18F)
val DarkOnPrimary = Color(0xFF042615)
val DarkPrimaryContainer = Color(0xFF10482C)
val DarkOnPrimaryContainer = Color(0xFFCDEFD9)
val DarkInk = Color(0xFFEDF4EF)
val DarkInkSoft = Color(0xFFA7B8AE)
val DarkOutline = Color(0xFF33473C)
val DarkOutlineVariant = Color(0xFF23342B)
val ErrorDark = Color(0xFFEF5350)
val ErrorContainerDark = Color(0xFF4A1818)

// Legacy singletons (kept where static emerald surfaces are intended)
val Ink = LightInk
val InkSoft = LightInkSoft
val Outline = LightOutline
val Surface = LightSurface
val Canvas = LightBackground
val ErrorRed = ErrorLight
