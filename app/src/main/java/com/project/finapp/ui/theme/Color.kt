package com.project.finapp.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val LightScheme = lightColorScheme(
    primary = Color(0xFF0B6E69),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2EFE9),
    onPrimaryContainer = Color(0xFF00201E),
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF0E1514),
    surface = Color.White,
    onSurface = Color(0xFF0E1514),
    surfaceVariant = Color(0xFFE6EEEC),
    onSurfaceVariant = Color(0xFF4A5C59),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F7F6),
    surfaceContainer = Color(0xFFECF2F0),
    surfaceContainerHigh = Color(0xFFE6EEEC),
    surfaceContainerHighest = Color(0xFFDDE7E4),
    outline = Color(0xFF7A8C89),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val DarkScheme = darkColorScheme(
    primary = Color(0xFF6FD6CF),
    onPrimary = Color(0xFF00201E),
    primaryContainer = Color(0xFF00504C),
    onPrimaryContainer = Color(0xFFB2EFE9),
    background = Color(0xFF0E1514),
    onBackground = Color(0xFFE0EBE8),
    surface = Color(0xFF162120),
    onSurface = Color(0xFFE0EBE8),
    surfaceVariant = Color(0xFF223130),
    onSurfaceVariant = Color(0xFFBCCBC8),
    surfaceContainerLowest = Color(0xFF0A1110),
    surfaceContainerLow = Color(0xFF121D1C),
    surfaceContainer = Color(0xFF1B2826),
    surfaceContainerHigh = Color(0xFF223130),
    surfaceContainerHighest = Color(0xFF2B3B39),
    outline = Color(0xFF6B7D7A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// Semantic colors. Mid-tones so text stays readable on both light and dark surfaces.
val GREEN = Color(0xFF388E3C)
val RED = Color(0xFFD32F2F)
val BLUE = Color(0xFF1976D2)
val PURPLE = Color(0xFF8E24AA)
val HEADER_GRADIENT = listOf(Color(0xFF0B6E69), Color(0xFF1B998B))